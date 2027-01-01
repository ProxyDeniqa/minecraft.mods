package com.proxydeniqa.mechforge.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Подключение шейдерных эффектов к игре. Разовые: FxHost.SCENE. Долгие (луч, купол, раскалённые блоки) каждый кадр даёт Source. */
public final class FxHost {
    /** Кто поставляет долгие эффекты: см. HeadFx. */
    public interface Source {
        void clear();

        void tick(ClientLevel level);

        List<FxScene.Beam> beams(ClientLevel level, float partialTick);

        /** Заполняет купола и жертв. */
        void lasting(ClientLevel level, FxScene scene, float partialTick);

        FxMesh molten(Vec3 camera);

        void chunks(ClientLevel level, FxScene scene, PoseStack stack, Vec3 camera, float partialTick);
    }

    public static final FxScene SCENE = new FxScene();
    private static Source source;
    private static ClientLevel known;

    public static void start(IEventBus modBus, Source from) {
        source = from;
        modBus.addListener(PlasmaPipeline::register);
        NeoForge.EVENT_BUS.addListener(FxHost::tick);
        NeoForge.EVENT_BUS.addListener(FxHost::render);
    }

    public static double[] point(Vec3 v) {
        return new double[] {v.x, v.y, v.z};
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != known) {
            known = level;
            SCENE.clear();
            source.clear();
        }
        if (level == null || minecraft.isPaused()) {
            return;
        }
        Quality.tick(minecraft, !SCENE.quiet());
        source.tick(level);
        source.lasting(level, SCENE, 1);
        SCENE.tick((x, y, z) -> {
            BlockPos pos = BlockPos.containing(x, y, z);
            return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
        }, source.beams(level, 1));
    }

    private static void render(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        float t = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            source.chunks(level, SCENE, event.getPoseStack(), camera, t);
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        List<FxScene.Beam> now = source.beams(level, t);
        source.lasting(level, SCENE, t);
        FxMesh molten = source.molten(camera);
        if (now.isEmpty() && molten.size == 0 && SCENE.quiet()) {
            return;
        }
        float time = level.getGameTime() % 24000 + t;
        FxScene.Beam main = SCENE.build(point(camera), time, t, now);
        PlasmaPipeline.draw(new PlasmaPipeline.Frame(SCENE, molten, main, camera, event.getModelViewMatrix(), event.getProjectionMatrix(), time));
    }

    private FxHost() {}
}
