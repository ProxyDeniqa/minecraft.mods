package com.newyear;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Обратный отсчёт и салют в полночь по настоящим часам. */
public final class Midnight {
    private static final FireworkExplosion.Shape[] SHAPES = FireworkExplosion.Shape.values();
    private static ZonedDateTime target;
    private static long lastShown = Long.MAX_VALUE;
    private static int show;
    private static String digits = "";
    private static final Map<UUID, Vec3[]> SKY = new HashMap<>();
    private static final ServerBossEvent BAR = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_20);
    /** цифры 3x5, строка на цифру, каждый символ это ряд из трёх точек */
    private static final String[] GLYPH = {"75557", "26227", "71747", "71717", "55711", "74717", "74757", "71122", "75757", "75717"};

    static void init() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> {
            target = null;
            show = 0;
            SKY.clear();
            BAR.removeAllPlayers();
            lastShown = Long.MAX_VALUE;
        });
        NeoForge.EVENT_BUS.addListener(Midnight::tick);
    }

    private static ZonedDateTime now() {
        ZoneId zone;
        try {
            zone = ZoneId.of(Config.ZONE.get());
        } catch (DateTimeException e) {
            zone = ZoneId.systemDefault();
        }
        return ZonedDateTime.now(zone);
    }

    /** Репетиция: полночь через десять секунд. */
    public static void rehearse() {
        target = now().plusSeconds(11);
        lastShown = Long.MAX_VALUE;
    }

    public static boolean showRunning() {
        return show > 0;
    }

    /** Перед полуночью и во время салюта метели не нужны: за туманом ничего не видно. */
    public static boolean needsClearView() {
        return show > 0 || lastShown < 240L;
    }

    private static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (show > 0) salute(server);
        if (server.getTickCount() % 4 != 0) return;
        ZonedDateTime now = now();
        if (target == null) {
            if (!Config.MIDNIGHT.get()) return;
            target = ZonedDateTime.of(now.getYear() + 1, 1, 1, 0, 0, 0, 0, now.getZone());
        }
        long ms = Duration.between(now, target).toMillis();
        if (ms <= 0) {
            // у репетиции в декабре год тоже будущий
            int year = now.getMonthValue() == 12 ? now.getYear() + 1 : now.getYear();
            target = null;
            // если сервер спал или часы перевели, поздравление час спустя уже не нужно
            if (ms > -3_600_000L) start(server, year);
            return;
        }
        long left = (ms + 999) / 1000;
        if (left == lastShown) return;
        bar(server, left);
        long before = lastShown;
        lastShown = left;
        if (left <= 10) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                title(p, Component.literal(String.valueOf(left)).withStyle(left <= 3 ? ChatFormatting.RED : ChatFormatting.GOLD, ChatFormatting.BOLD), null, 0, 22, 4);
                sound(p, SoundEvents.NOTE_BLOCK_BELL.value(), left <= 3 ? 1.6F : 1.0F);
            }
        } else if (before != Long.MAX_VALUE) {
            for (int m : new int[]{60, 30, 15, 10, 5, 3, 1}) if (before > m * 60L && left <= m * 60L) {
                server.getPlayerList().broadcastSystemMessage(Component.translatable("msg.newyear.minutes", m).withStyle(ChatFormatting.GOLD), false);
                server.getPlayerList().getPlayers().forEach(p -> sound(p, NewYear.BELLS.get(), 1.0F));
            }
        }
    }

    private static void start(MinecraftServer server, int year) {
        show = 1300;
        BAR.removeAllPlayers();
        digits = String.valueOf(year);
        SKY.clear();
        Winter.get(server).calm(server);
        lastShown = Long.MAX_VALUE;
        if (Config.NIGHT.get()) {
            ServerLevel level = server.overworld();
            long t = level.getDayTime() % 24000L;
            if (t < 14000L || t > 21000L) level.setDayTime(level.getDayTime() - t + (t > 21000L ? 24000L : 0L) + 17000L);
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            title(p, Component.translatable("msg.newyear.happy").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("msg.newyear.happy_sub", String.valueOf(year)).withStyle(ChatFormatting.AQUA), 5, 120, 30);
            sound(p, NewYear.JINGLE.get(), 1.0F);
            sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
            give(p, new ItemStack(ModItems.GIFT_RED.get()));
            give(p, new ItemStack(ModItems.GIFT_GREEN.get()));
            give(p, new ItemStack(ModItems.GIFT_BLUE.get()));
            give(p, new ItemStack(ModItems.SPARKLER.get(), 5));
        }
    }

    private static void salute(MinecraftServer server) {
        show--;
        if (show > 500 && show % 10 == 0) for (ServerPlayer p : server.getPlayerList().getPlayers()) year(p);
        // в конце залпы чаще
        if (show % (show < 200 ? 5 : 14) != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            ServerLevel level = p.serverLevel();
            if (level.dimensionType().hasCeiling()) continue;
            RandomSource r = level.random;
            double a = r.nextDouble() * Math.PI * 2.0D, d = 10.0D + r.nextDouble() * 18.0D;
            double x = p.getX() + Math.cos(a) * d, z = p.getZ() + Math.sin(a) * d;
            launch(level, x, Math.max(p.getY(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z))) + 8.0D, z, 1 + r.nextInt(2));
        }
    }

    /** Полоска с таймером в последний час. */
    private static void bar(MinecraftServer server, long left) {
        if (left > 3600L) {
            BAR.removeAllPlayers();
            return;
        }
        BAR.setName(Component.translatable("msg.newyear.bar", String.format("%d:%02d", left / 60, left % 60)).withStyle(ChatFormatting.GOLD));
        BAR.setProgress(Math.min(1.0F, left / 3600.0F));
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (!BAR.getPlayers().contains(p)) BAR.addPlayer(p);
    }

    /** Год огоньками в небе, у каждого там, куда он смотрел в полночь. */
    private static void year(ServerPlayer p) {
        if (p.serverLevel().dimensionType().hasCeiling()) return;
        Vec3[] at = SKY.computeIfAbsent(p.getUUID(), k -> {
            Vec3 ahead = Vec3.directionFromRotation(0.0F, p.getYRot());
            return new Vec3[]{p.position().add(ahead.scale(26.0D)).add(0.0D, 20.0D, 0.0D), new Vec3(-ahead.z, 0.0D, ahead.x)};
        });
        double step = 1.3D, width = (digits.length() * 4 - 1) * step;
        for (int d = 0; d < digits.length(); d++) for (int row = 0; row < 5; row++) {
            int bits = GLYPH[digits.charAt(d) - '0'].charAt(row) - '0';
            for (int c = 0; c < 3; c++) {
                if ((bits >> (2 - c) & 1) == 0) continue;
                Vec3 v = at[0].add(at[1].scale((d * 4 + c) * step - width / 2.0D)).add(0.0D, -row * step, 0.0D);
                p.serverLevel().sendParticles(p, ParticleTypes.END_ROD, true, v.x, v.y, v.z, 2, 0.12D, 0.12D, 0.12D, 0.0D);
            }
        }
    }

    public static void launch(Level level, double x, double y, double z, int flight) {
        RandomSource r = level.random;
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        FireworkExplosion boom = new FireworkExplosion(SHAPES[r.nextInt(SHAPES.length)], IntList.of(color(r), color(r)), IntList.of(color(r)), r.nextBoolean(), r.nextInt(3) == 0);
        rocket.set(DataComponents.FIREWORKS, new Fireworks(flight, r.nextInt(3) == 0
                ? List.of(boom, new FireworkExplosion(FireworkExplosion.Shape.LARGE_BALL, IntList.of(color(r)), IntList.of(), true, true)) : List.of(boom)));
        level.addFreshEntity(new FireworkRocketEntity(level, x, y, z, rocket));
    }

    private static int color(RandomSource r) {
        DyeColor[] c = {DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.LIGHT_BLUE, DyeColor.BLUE, DyeColor.MAGENTA, DyeColor.PINK, DyeColor.WHITE};
        return c[r.nextInt(c.length)].getFireworkColor();
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static void sound(ServerPlayer p, SoundEvent sound, float pitch) {
        p.playNotifySound(sound, SoundSource.RECORDS, 1.0F, pitch);
    }

    private static void title(ServerPlayer p, Component title, Component sub, int in, int stay, int out) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub == null ? Component.empty() : sub));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    private Midnight() {}
}
