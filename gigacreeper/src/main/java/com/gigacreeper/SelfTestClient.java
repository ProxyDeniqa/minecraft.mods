package com.gigacreeper;

import com.gigacreeper.entity.BossState;
import com.gigacreeper.entity.Dynamite;
import com.gigacreeper.entity.GigaBoss;
import com.gigacreeper.entity.GuardCreeper;
import com.gigacreeper.entity.MiniCreeper;
import com.gigacreeper.entity.ThrownSword;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** Открывает мир, ставит босса в ключевые позы и делает скриншоты. Только для задачи runClientTest. */
public final class SelfTestClient {
    private static final Logger LOG = LogUtils.getLogger();
    /** имя, состояние, мечи, тик кадра, поворот босса */
    private static final Object[][] SHOTS = {
            {"1_idle", BossState.IDLE, 0, 30, 25.0F},
            {"2_back", BossState.IDLE, 0, 30, 200.0F},
            {"3_rip", BossState.THROW, 0, 7, 20.0F},
            {"4_swords", BossState.TRANSITION, 2, 50, 10.0F},
            {"5_throw", BossState.SWORD_THROW, 2, 22, 30.0F},
            {"6_kneel", BossState.FINALE, 3, 55, 35.0F},
            {"7_burn", BossState.FINALE, 3, 120, 35.0F},
            {"8_minions", BossState.IDLE, 2, 40, 0.0F}};
    private static final List<Entity> SPAWNED = new ArrayList<>();
    private static int ticks, shot = -1, wait;

    private SelfTestClient() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(SelfTestClient::onTick);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        ticks++;
        if (ticks == 60) LOG.info("CLIENTTEST world is open");
        if (ticks < 100) return;
        if (mc.screen != null) mc.setScreen(null);
        mc.options.hideGui = true;
        if (wait-- > 0) return;
        if (shot >= 0) {
            Screenshot.grab(mc.gameDirectory, SHOTS[shot][0] + ".png", mc.getMainRenderTarget(), c -> {});
            LOG.info("CLIENTTEST shot {} entities={}", SHOTS[shot][0], mc.level.getEntityCount());
        }
        if (++shot >= SHOTS.length) {
            LOG.info("CLIENTTEST DONE");
            mc.stop();
            return;
        }
        Object[] s = SHOTS[shot];
        wait = (int) s[3] + 1;
        mc.getSingleplayerServer().execute(() -> {
            try {
                stage(mc.getSingleplayerServer().overworld(), mc.getSingleplayerServer().getPlayerList().getPlayers().get(0), s);
            } catch (Exception e) {
                LOG.error("CLIENTTEST failed", e);
            }
        });
    }

    private static void stage(ServerLevel level, ServerPlayer player, Object[] s) throws Exception {
        SPAWNED.forEach(Entity::discard);
        SPAWNED.clear();
        level.setDayTime(3000);
        level.setWeatherParameters(6000, 0, false, false);
        player.setGameMode(GameType.SPECTATOR);
        double y = -60.0D;
        player.teleportTo(level, 0.5D, y + 1.6D, 9.0D, 180.0F, 3.0F);
        GigaBoss boss = ModEntities.BOSS.get().create(level);
        set(boss, "SWORDS", s[2]);
        set(boss, "STATE", s[1]);
        put(level, boss, 0.5D, y, 0.5D, (float) s[4]);
        if (s[0].equals("8_minions")) {
            for (int k = 0; k < 7; k++) {
                MiniCreeper m = ModEntities.MINI.get().create(level);
                m.setKind(k);
                put(level, m, -4.0D + k * 1.4D, y, 4.5D, 0.0F);
            }
            for (int k = 0; k < 2; k++) {
                GuardCreeper g = ModEntities.GUARD.get().create(level);
                g.setKind(k);
                put(level, g, k == 0 ? -4.5D : 5.5D, y, 1.0D, 0.0F);
            }
            Dynamite d = ModEntities.DYNAMITE.get().create(level);
            d.setNoGravity(true);
            put(level, d, -2.0D, y + 3.5D, 4.0D, 0.0F);
            ThrownSword sword = ModEntities.SWORD.get().create(level);
            put(level, sword, 3.2D, y + 3.0D, 3.5D, 0.0F);
        }
    }

    private static void put(ServerLevel level, Entity e, double x, double y, double z, float yaw) {
        e.moveTo(x, y, z, yaw, 0.0F);
        if (e instanceof Mob mob) {
            mob.setNoAi(true);
            mob.yBodyRot = yaw;
            mob.yHeadRot = yaw;
        }
        level.addFreshEntity(e);
        SPAWNED.add(e);
    }

    @SuppressWarnings("unchecked")
    private static void set(GigaBoss boss, String field, Object value) throws Exception {
        Field f = GigaBoss.class.getDeclaredField(field);
        f.setAccessible(true);
        boss.getEntityData().set((EntityDataAccessor<Object>) f.get(null), value);
    }
}
