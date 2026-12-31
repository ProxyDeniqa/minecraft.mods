package com.newyear;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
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
import java.util.List;

/** Обратный отсчёт и салют в полночь по настоящим часам. */
public final class Midnight {
    private static final FireworkExplosion.Shape[] SHAPES = FireworkExplosion.Shape.values();
    private static ZonedDateTime target;
    private static long lastShown = Long.MAX_VALUE;
    private static int show;

    static void init() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> {
            target = null;
            show = 0;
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
