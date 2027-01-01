package com.proxydeniqa.mechforge;
import java.nio.file.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
@Mod(value = "mechforge", dist = net.neoforged.api.distmarker.Dist.CLIENT)
public class DevScene {
    int t = -60; boolean made; Mech mech; String shot; int swing0;
    public DevScene() { NeoForge.EVENT_BUS.addListener(this::tick); NeoForge.EVENT_BUS.addListener(this::frame); }
    static void log(String s) { System.out.println("[scene] " + s); }
    void frame(RenderFrameEvent.Post e) { if (shot != null) { String n = shot; shot = null; try (var i = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) { Files.createDirectories(Path.of("shots")); i.writeToFile(Path.of("shots/" + n + ".png")); } catch (Exception x) { x.printStackTrace(); } } }
    void tick(ClientTickEvent.Post e) {
        Minecraft m = Minecraft.getInstance();
        if (m.level == null) {
            if (m.screen instanceof TitleScreen && !made) { made = true;
                m.createWorldOpenFlows().createFreshLevel("scene" + System.currentTimeMillis() % 100000, new LevelSettings("scene", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(1, false, false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), m.screen); }
            return; }
        t++;
        var sv = m.getSingleplayerServer();
        int now = t;
        if (sv != null && t >= 0) sv.execute(() -> { try { server(now, sv.getPlayerList().getPlayers().get(0)); } catch (Throwable x) { x.printStackTrace(); } });
        client(m);
    }
    void server(int t, ServerPlayer p) throws Exception {
        ServerLevel w = p.serverLevel(); BlockPos o = new BlockPos(0, -60, 0);
        switch (t) {
            case 0 -> { w.setDayTime(3000); w.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server); w.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
                p.teleportTo(w, 0.5, -60, 9.5, 180, 0); w.setBlock(o.south(4), MechForgeMod.HANGAR.get().defaultBlockState(), 3); }
            case 10 -> { stand(w, 3.6, -58.6, 4.6, 141.5F, -7); stand(w, 3.4, -57.6, -4.2, 38, 2); stand(w, 6.4, -58.6, 4.2, 115, -8); }
            case 20 -> { Garage.assemble(p, o.south(4), Build.START, ""); mech = Garage.mech(w, p.getUUID()); w.setBlock(o.south(4), Blocks.AIR.defaultBlockState(), 3); mech.moveTo(0.5, -60, 0.5, 0, 0); }
            case 130 -> { p.teleportTo(w, 0.5, -60, 5, 180, 0); mech.mobInteract(p, net.minecraft.world.InteractionHand.MAIN_HAND); }
            case 262 -> { mech.order(p, MechNetwork.CHEST); p.containerMenu.getSlot(3).set(new ItemStack(Items.DIAMOND, 7)); }
            case 300 -> p.closeContainer();
            case 310 -> { w.setDayTime(12600); mech.order(p, MechNetwork.FIRE_ON); }
            case 380 -> mech.order(p, MechNetwork.FIRE_OFF);
        }
    }
    java.util.List<Integer> eyes = new java.util.ArrayList<>();
    void stand(ServerLevel w, double x, double y, double z, float yaw, float pitch) { var a = EntityType.ARMOR_STAND.create(w); a.setNoGravity(true); a.setInvisible(true); a.moveTo(x, y - 1.7775, z, yaw, pitch); a.setYHeadRot(yaw); w.addFreshEntity(a); eyes.add(a.getId()); }
    void eye(Minecraft m, int i) { m.setCameraEntity(m.level.getEntity(eyes.get(i))); }
    static int Mth(double v) { return (int) Math.floor(v); }
    void stone(ServerLevel w) { int n = 0; for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(mech.position()).offset(-4, 0, 2), BlockPos.containing(mech.position()).offset(4, 6, 10))) n += w.getBlockState(q).is(Blocks.STONE) ? 1 : 0; log("stone " + n); }
    String save() { var tag = new net.minecraft.nbt.CompoundTag(); mech.addAdditionalSaveData(tag); return "Left=" + tag.getInt("Left"); }
    void view(Minecraft m, float y, float x) { m.player.setYRot(y); m.player.setXRot(x); }
    void client(Minecraft m) {
        if (t == 5) m.options.hideGui = false;
        switch (t) {
            case 200 -> { m.options.hideGui = true; view(m, 0, 4); eye(m, 0); }
            case 255 -> shot = "a";
            case 258 -> eye(m, 1);
            case 288 -> { m.setScreen(null); shot = "b0"; }
            case 292 -> shot = "b";
            case 305 -> { eye(m, 2); view(m, 0, 8); }
            case 352 -> shot = "c";
            case 362 -> shot = "c2";
            case 385 -> m.stop();
        }
    }
    Mech mechOf(Minecraft m) { return (Mech) m.player.getVehicle(); }
}
