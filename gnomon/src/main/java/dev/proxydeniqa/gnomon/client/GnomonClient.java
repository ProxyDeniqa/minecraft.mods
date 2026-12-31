package dev.proxydeniqa.gnomon.client;

import com.google.gson.JsonParser;
import dev.proxydeniqa.gnomon.Gnomon;
import dev.proxydeniqa.gnomon.ModEntities;
import dev.proxydeniqa.gnomon.boss.FxEntity;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Gnomon.ID, dist = Dist.CLIENT)
public final class GnomonClient {
    private static final Map<String, Mesh> MESHES = new HashMap<>();

    public GnomonClient(IEventBus bus) {
        if (Boolean.getBoolean("gnomon.clienttest")) NeoForge.EVENT_BUS.register(new ClientTest());
        bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener((ResourceManagerReloadListener) GnomonClient::load));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            ModEntities.BOSSES.values().forEach(type -> e.registerEntityRenderer(type.get(), BossRenderer::new));
            e.registerEntityRenderer(ModEntities.FX.get(), FxRenderer::new);
        });
        bus.addListener((RegisterColorHandlersEvent.Item e) -> ModEntities.EGGS.values().forEach(egg -> e.register((stack, layer) -> 0xFF000000 | ((DeferredSpawnEggItem) stack.getItem()).getColor(layer), egg.get())));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> FxEntity.shake = Math.max(0, FxEntity.shake * 0.86F - 0.01F));
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> {
            if (FxEntity.shake <= 0 || Minecraft.getInstance().level == null) return;
            double t = Minecraft.getInstance().level.getGameTime() + e.getPartialTick();
            e.setPitch(e.getPitch() + (float) Math.sin(t * 2.9) * FxEntity.shake);
            e.setYaw(e.getYaw() + (float) Math.sin(t * 2.3 + 1) * FxEntity.shake);
            e.setRoll(e.getRoll() + (float) Math.sin(t * 1.9 + 2) * FxEntity.shake * 0.8F);
        });
    }

    static int meshCount() {
        return MESHES.size();
    }

    static Mesh mesh(String name) {
        return MESHES.get(name);
    }

    private static void load(ResourceManager manager) {
        MESHES.clear();
        manager.listResources("mesh", id -> id.getNamespace().equals(Gnomon.ID) && id.getPath().endsWith(".json")).forEach((id, resource) -> {
            String name = id.getPath().substring("mesh/".length(), id.getPath().length() - ".json".length());
            try (Reader reader = resource.openAsReader()) {
                MESHES.put(name, new Mesh(name, JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (IOException | RuntimeException e) {
                Gnomon.LOG.error("Could not read mesh {}", id, e);
            }
        });
        Gnomon.LOG.info("Gnomon meshes loaded: {}", MESHES.size());
    }
}
