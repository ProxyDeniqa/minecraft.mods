package com.newyear;

import com.mojang.logging.LogUtils;
import com.newyear.entity.DedMoroz;
import com.newyear.entity.Sled;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/** Ставит сцены и снимает их. Только для задачи runClientTest. */
public final class SelfTestClient {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String[] ALL = {"1_outfit_front", "2_outfit_back", "3_outfit_screen", "4_inventory", "5_decor", "6_moroz_sled", "7_riding", "8_blizzard", "9_salute", "10_hats"};
    /** короткий прогон: только салют */
    private static final boolean FAST = true;
    private static final String[] SHOTS = FAST ? new String[]{ALL[0], ALL[8]} : ALL;
    private static final List<Entity> SPAWNED = new ArrayList<>();
    private static int ticks, shot = -1, wait;

    static void register() {
        NeoForge.EVENT_BUS.addListener(SelfTestClient::onTick);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        if (shot >= SHOTS.length || ++ticks < 100) return;
        if (ticks == 100) mc.setScreen(null);
        mc.options.hideGui = shot < 0 || shot >= SHOTS.length || !SHOTS[shot].startsWith("9");
        if (SHOTS.length > 3 && shot == 3 && wait == 15) mc.setScreen(new InventoryScreen(mc.player));
        if (wait-- > 0) return;
        if (shot >= 0) {
            Screenshot.grab(mc.gameDirectory, SHOTS[shot] + ".png", mc.getMainRenderTarget(), c -> {});
            LOG.info("CLIENTTEST shot {} screen={} winter={} blizzard={}", SHOTS[shot], mc.screen, SnowState.winter, SnowState.blizzard);
            if (mc.screen != null) mc.player.closeContainer();
        }
        if (++shot >= SHOTS.length) {
            LOG.info("CLIENTTEST DONE");
            mc.stop();
            return;
        }
        String s = SHOTS[shot];
        wait = s.startsWith("8") ? 130 : s.startsWith("9") ? 460 : 45;
        mc.options.setCameraType(s.startsWith("1_") || s.startsWith("10") ? CameraType.THIRD_PERSON_FRONT : s.startsWith("2") || s.startsWith("7") ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
        mc.getSingleplayerServer().execute(() -> {
            try {
                ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                stage(p.serverLevel(), p, s);
            } catch (Exception e) {
                LOG.error("CLIENTTEST failed", e);
            }
        });
    }

    private static void wear(ServerPlayer p, Item... items) {
        for (int i = 0; i < Outfit.SIZE; i++) Outfit.of(p).setStackInSlot(i, i < items.length && items[i] != null ? new ItemStack(items[i]) : ItemStack.EMPTY);
    }

    private static void stage(ServerLevel level, ServerPlayer p, String s) {
        SPAWNED.forEach(Entity::discard);
        SPAWNED.clear();
        p.stopRiding();
        level.setDayTime(s.startsWith("9") ? 18000 : 5000);
        int x0 = 40, z0 = 40;
        double y = -60.0D;
        if (shot == 0) {
            for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) for (int h = 0; h < 12; h++) level.setBlockAndUpdate(new BlockPos(x0 + x, -60 + h, z0 + z), Blocks.AIR.defaultBlockState());
            for (int i = 0; i < 6; i++) for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) Winter.column(level, x0 + x, z0 + z, true);
        }
        p.setGameMode(s.startsWith("4") ? GameType.SURVIVAL : GameType.CREATIVE);
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        p.teleportTo(level, x0 + 0.5D, y + 0.4D, z0 + 0.5D, 180.0F, 8.0F);
        wear(p, ModItems.SANTA_HAT.get(), ModItems.RED_SCARF.get(), ModItems.SACK.get(), ModItems.MITTENS.get(), ModItems.SKATES.get());
        BlockPos o = new BlockPos(x0, -60, z0 - 6);
        if (s.startsWith("3")) Outfit.openMenu(p);
        if (s.startsWith("5")) {
            for (int x = -5; x <= 5; x++) for (int h = 0; h < 4; h++) level.setBlockAndUpdate(o.offset(x, h, -2), Blocks.SPRUCE_PLANKS.defaultBlockState());
            var tree = ModBlocks.TREE.get().defaultBlockState();
            level.setBlockAndUpdate(o, tree);
            ModBlocks.TREE.get().setPlacedBy(level, o, tree, p, ItemStack.EMPTY);
            level.setBlockAndUpdate(o.offset(-2, 0, 1), ModBlocks.GIFT_RED.get().defaultBlockState());
            level.setBlockAndUpdate(o.offset(2, 0, 1), ModBlocks.GIFT_GREEN.get().defaultBlockState());
            level.setBlockAndUpdate(o.offset(1, 0, 2), ModBlocks.GIFT_BLUE.get().defaultBlockState());
            level.setBlockAndUpdate(o.offset(-4, 0, 1), ModBlocks.SALUTE.get().defaultBlockState());
            for (int h = 0; h < 3; h++) level.setBlockAndUpdate(o.offset(4, h, 0), ModBlocks.CANDY.get().defaultBlockState());
            for (int x = -5; x <= 5; x++) level.setBlockAndUpdate(o.offset(x, 3, -1), ModBlocks.GARLAND.get().defaultBlockState().setValue(MultifaceBlock.getFaceProperty(Direction.NORTH), true));
            level.setBlockAndUpdate(o.offset(-3, 1, -1), ModBlocks.WREATH.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH));
            level.setBlockAndUpdate(o.offset(3, 1, -1), ModBlocks.WREATH.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        }
        if (s.startsWith("6")) {
            DedMoroz m = ModEntities.MOROZ.get().create(level);
            m.setNoAi(true);
            put(level, m, x0 - 0.7D, y + 0.3D, z0 - 2.6D, 10.0F);
            m.yBodyRot = m.yHeadRot = 10.0F;
            Sled sled = ModEntities.SLED.get().create(level);
            put(level, sled, x0 + 2.4D, y + 0.3D, z0 - 3.2D, 50.0F);
        }
        if (s.startsWith("7")) {
            Sled sled = ModEntities.SLED.get().create(level);
            put(level, sled, x0 + 0.5D, y + 0.3D, z0 + 3.5D, 150.0F);
            p.startRiding(sled, true);
        }
        if (s.startsWith("8")) Winter.get(level.getServer()).blizzard(level.getServer(), 60);
        if (s.startsWith("9")) {
            Winter.get(level.getServer()).setOn(level.getServer(), true);
            Midnight.rehearse();
            p.teleportTo(level, x0 + 0.5D, y + 0.4D, z0 + 6.5D, 180.0F, -32.0F);
            for (int i = 0; i < 6; i++) {
                BlockPos b = o.offset(-9 + i * 3, 0, -6);
                level.setBlockAndUpdate(b, ModBlocks.SALUTE.get().defaultBlockState());
                level.setBlockAndUpdate(b.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            }
        }
        if (s.startsWith("10")) {
            wear(p, ModItems.SNOW_MAIDEN.get(), ModItems.BLUE_SCARF.get(), null, null, null);
            Outfit.openMenu(p);
        }
    }

    private static void put(ServerLevel level, Entity e, double x, double y, double z, float yaw) {
        e.moveTo(x, y, z, yaw, 0.0F);
        level.addFreshEntity(e);
        SPAWNED.add(e);
    }

    private SelfTestClient() {}
}
