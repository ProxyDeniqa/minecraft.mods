package com.newyear.trailer;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.newyear.ModEntities;
import com.newyear.ModItems;
import com.newyear.Outfit;
import com.newyear.OutfitMenu;
import com.newyear.SnowState;
import com.newyear.Winter;
import com.newyear.client.OutfitScreen;
import com.newyear.entity.DedMoroz;
import com.newyear.entity.Sled;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.slf4j.Logger;

import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/** Режиссёр: часы игры идут по кадрам, каждый кадр ровно 1/30 секунды, поэтому съёмка плавная на любом железе. */
@EventBusSubscriber(modid = "newyear", value = Dist.CLIENT)
public final class Film {
    private static final Logger LOG = LogUtils.getLogger();
    private static final boolean ON = Boolean.getBoolean("newyear.trailer");
    private static final String[] NAMES = {"a_snow", "b_sled", "c_outfits", "d_ui", "e_fight", "f_blizzard", "g_moroz", "h_night"};
    private static final int[] FRAMES = {99, 66, 72, 54, 69, 51, 66, 114};
    private static final int[] TIME = {3500, 4500, 5500, 5500, 9000, 6000, 12700, 18000};
    private static final AtomicLong CLOCK = new AtomicLong();
    private static final List<Entity> CAST = new ArrayList<>();
    private static final RandomSource R = RandomSource.create(5);
    private static boolean clock;
    private static int shot = -1, frame, settle, warm, id = -5000, lastSnow;
    private static int vx, vy, vz, sx, g, sz;
    private static Process ffmpeg;
    private static OutputStream pipe;
    private static List<int[]> columns;

    private static double t() {
        return frame / 30.0D;
    }

    private static double ease(double k) {
        k = Mth.clamp(k, 0.0D, 1.0D);
        return k * k * (3.0D - 2.0D * k);
    }

    @SubscribeEvent
    static void pre(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ON || mc.player == null || mc.level == null || shot < 0 || shot >= NAMES.length) return;
        camera(mc.player);
        mc.level.setRainLevel(rain());
        SnowState.winter = true;
        SnowState.blizzard = NAMES[shot].startsWith("f");
    }

    private static float rain() {
        return switch (shot) {
            case 0 -> (float) ease((t() - 0.3D) / 1.6D);
            case 5 -> 1.0F;
            case 7 -> 0.35F;
            default -> 0.6F;
        };
    }

    @SubscribeEvent
    static void post(RenderFrameEvent.Post event) {
        if (!ON) return;
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (mc.player == null || mc.level == null || server == null) return;
        try {
            if (!clock) {
                if (++warm < 60) return;
                String[] s = Files.readString(Path.of("trailer.txt")).trim().split(" ");
                vx = Integer.parseInt(s[0]); vy = Integer.parseInt(s[1]); vz = Integer.parseInt(s[2]);
                sx = Integer.parseInt(s[3]); g = Integer.parseInt(s[4]); sz = Integer.parseInt(s[5]);
                CLOCK.set(System.nanoTime());
                Util.timeSource = CLOCK::get;
                clock = true;
                mc.setScreen(null);
                next(mc, server);
                return;
            }
            if (settle > 0) {
                if (--settle % 40 == 0 && settle > 0) LOG.info("TRAILER {} settle {} sections={}", NAMES[shot], settle, mc.levelRenderer.hasRenderedAllSections());
                if (settle == 0 && !mc.levelRenderer.hasRenderedAllSections() && ++warm < 900) settle = 1;
                if (settle == 0) open(mc);
                Thread.sleep(8);
            } else {
                try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                    int[] px = image.getPixelsRGBA();
                    ByteBuffer b = ByteBuffer.allocate(px.length * 4).order(ByteOrder.LITTLE_ENDIAN);
                    b.asIntBuffer().put(px);
                    pipe.write(b.array());
                }
                if (++frame >= FRAMES[shot]) {
                    pipe.close();
                    LOG.info("TRAILER shot {} code {}", NAMES[shot], ffmpeg.waitFor());
                    next(mc, server);
                    if (shot >= NAMES.length) return;
                }
            }
            CLOCK.addAndGet(33_333_334L);
            // дождаться сервера и перестройки чанков
            for (int i = 0; i < 40 && settle == 0 && shot == 0 && !mc.levelRenderer.hasRenderedAllSections(); i++) Thread.sleep(3);
            Thread.sleep(4);
        } catch (Exception e) {
            LOG.error("TRAILER failed", e);
            Util.timeSource = System::nanoTime;
            mc.stop();
            shot = NAMES.length;
        }
    }

    private static void open(Minecraft mc) throws Exception {
        frame = 0;
        warm = 0;
        var target = mc.getMainRenderTarget();
        Files.createDirectories(Path.of("clips"));
        ffmpeg = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", target.width + "x" + target.height, "-r", "30", "-i", "-",
                "-vf", "format=yuv420p", "-c:v", "libx265", "-preset", "medium", "-crf", "21", "-x265-params", "log-level=error", "clips/" + NAMES[shot] + ".mp4").redirectOutput(ProcessBuilder.Redirect.INHERIT).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        pipe = ffmpeg.getOutputStream();
    }

    private static void next(Minecraft mc, MinecraftServer server) {
        shot++;
        frame = 0;
        warm = 0;
        lastSnow = 0;
        CAST.forEach(Entity::discard);
        CAST.clear();
        if (mc.screen != null) mc.setScreen(null);
        if (shot >= NAMES.length) {
            LOG.info("TRAILER DONE");
            Util.timeSource = System::nanoTime;
            mc.stop();
            return;
        }
        settle = shot == 0 ? 200 : 80;
        mc.options.hideGui = true;
        int now = shot;
        server.execute(() -> {
            ServerLevel level = server.overworld();
            level.setDayTime(TIME[now]);
            List<Entity> extras = new ArrayList<>();
            level.getAllEntities().forEach(e -> {
                if (e instanceof net.minecraft.world.entity.Mob) extras.add(e);
            });
            extras.forEach(Entity::discard);
            var p = server.getPlayerList().getPlayers().get(0);
            if (now == 0) {
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.teleportTo(level, vx, vy + 40, vz, 0.0F, 30.0F);
            }
            if (now == 1) {
                Winter.get(server).setOn(server, true);
                for (int i = 0; i < 4; i++) for (int[] c : cols(sx, sz, 48)) Winter.column(level, c[0], c[1], true);
            }
        });
        cast(mc);
    }

    private static List<int[]> cols(int cx, int cz, int r) {
        List<int[]> l = new ArrayList<>();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (x * x + z * z <= r * r) l.add(new int[]{cx + x, cz + z});
        return l;
    }

    // ------------------------------------------------------------ актёры

    private static void add(Minecraft mc, Entity e, double x, double y, double z, float yaw) {
        e.setId(id--);
        e.moveTo(x, y, z, yaw, 0.0F);
        mc.level.addEntity(e);
        CAST.add(e);
        face(e, yaw);
    }

    private static void face(Entity e, float yaw) {
        e.setYRot(yaw);
        e.yRotO = yaw;
        if (e instanceof LivingEntity l) l.yBodyRot = l.yBodyRotO = l.yHeadRot = l.yHeadRotO = yaw;
    }

    private static RemotePlayer actor(Minecraft mc, int skin, double x, double z, float yaw, Item... wear) {
        RemotePlayer p = new RemotePlayer(mc.level, new GameProfile(new UUID(7L, skin * 31L), "a" + skin));
        add(mc, p, sx + x, floor(), sz + z, yaw);
        for (Item i : wear) for (int s = 0; s < Outfit.SIZE; s++) if (Outfit.of(p).isItemValid(s, new ItemStack(i))) Outfit.of(p).setStackInSlot(s, new ItemStack(i));
        return p;
    }

    private static double floor() {
        return g + 0.25D;
    }

    private static void cast(Minecraft mc) {
        switch (shot) {
            case 1 -> {
                Sled s = ModEntities.SLED.get().create(mc.level);
                add(mc, s, sx - 21, floor(), sz + 7, -90.0F);
                actor(mc, 1, -21, 7, -90.0F, ModItems.SANTA_HAT.get(), ModItems.RED_SCARF.get(), ModItems.MITTENS.get()).startRiding(s, true);
                actor(mc, 4, -21, 7, -90.0F, ModItems.ELF_HAT.get(), ModItems.TINSEL.get()).startRiding(s, true);
            }
            case 2 -> {
                actor(mc, 1, -3.0D, 2, 8, ModItems.SANTA_HAT.get(), ModItems.RED_SCARF.get(), ModItems.SACK.get(), ModItems.MITTENS.get(), ModItems.SKATES.get());
                actor(mc, 4, -1.0D, 2.4D, 0, ModItems.ELF_HAT.get(), ModItems.TINSEL.get()).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CANDY_SWORD.get()));
                actor(mc, 6, 1.0D, 2.4D, 0, ModItems.SNOW_MAIDEN.get(), ModItems.BLUE_SCARF.get()).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STAFF.get()));
                actor(mc, 9, 3.0D, 2, -8, ModItems.ANTLERS.get(), ModItems.RED_SCARF.get(), ModItems.MITTENS.get()).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GIFT_GREEN.get()));
            }
            case 3 -> {
                for (int i = 0; i < Outfit.SIZE; i++) Outfit.of(mc.player).setStackInSlot(i, ItemStack.EMPTY);
                mc.setScreen(new OutfitScreen(new OutfitMenu(0, mc.player.getInventory()), mc.player.getInventory(), Component.translatable("screen.newyear.outfit")));
            }
            case 4 -> {
                actor(mc, 6, -4, 5, -90, ModItems.SNOW_MAIDEN.get(), ModItems.BLUE_SCARF.get(), ModItems.MITTENS.get()).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STAFF.get()));
                for (int i = 0; i < 5; i++) add(mc, EntityType.ZOMBIE.create(mc.level), sx + 3.0D + i % 3 * 1.3D, floor(), sz + 3.0D + i * 1.0D, 90.0F);
            }
            case 5, 6 -> {
                DedMoroz m = ModEntities.MOROZ.get().create(mc.level);
                if (shot == 5) add(mc, m, sx - 14, floor(), sz + 6, -90.0F);
                else {
                    add(mc, m, sx + 0.6D, floor(), sz + 1.0D, 10.0F);
                    actor(mc, 1, -1.4D, 3.0D, -140, ModItems.SANTA_HAT.get(), ModItems.RED_SCARF.get(), ModItems.SACK.get());
                }
            }
            case 7 -> {
                actor(mc, 1, -1.2D, 3.0D, 180, ModItems.SANTA_HAT.get(), ModItems.SACK.get());
                actor(mc, 4, 0.2D, 3.2D, 180, ModItems.ELF_HAT.get(), ModItems.RED_SCARF.get());
                actor(mc, 9, 1.6D, 3.0D, 180, ModItems.ANTLERS.get(), ModItems.BLUE_SCARF.get());
            }
            default -> {}
        }
    }

    /** После тика: новое место актёра, игра сама сгладит путь от старого. */
    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ON || mc.player == null || mc.level == null || shot < 0 || shot >= NAMES.length || !clock) return;
        double k = t() + 1.0D / 20.0D;
        boolean live = settle == 0;
        switch (shot) {
            case 0 -> {
                if (!live) return;
                if (columns == null) {
                    columns = cols(vx, vz, 92);
                    columns.sort((a, b) -> Double.compare(wave(a), wave(b)));
                }
                // волна снега расходится от камеры
                double front = (k - 0.35D) / 2.0D * 175.0D;
                int to = lastSnow;
                while (to < columns.size() && wave(columns.get(to)) < front) to++;
                List<int[]> part = new ArrayList<>(columns.subList(lastSnow, to));
                lastSnow = to;
                MinecraftServer server = mc.getSingleplayerServer();
                server.execute(() -> part.forEach(c -> {
                    int n = 2 + Math.floorMod(c[0] * 31 + c[1] * 17, 3);
                    for (int i = 0; i < n; i++) Winter.column(server.overworld(), c[0], c[1], true);
                }));
            }
            case 1 -> {
                Entity s = CAST.get(0);
                double x = sledX(live ? k : 0.0D);
                s.setPos(sx + x, floor(), sz + 7.0D + Math.sin(x * 0.16D) * 1.2D);
                face(s, -90.0F + (float) (Math.cos(x * 0.16D) * 0.192D * 57.3D));
                for (int i = 1; i < CAST.size(); i++) {
                    s.positionRider(CAST.get(i));
                    face(CAST.get(i), s.getYRot());
                }
                if (live) for (int i = 0; i < 14; i++)
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE, s.getX() - 0.6D + R.nextGaussian() * 0.3D, s.getY() + 0.1D, s.getZ() + (i % 2 == 0 ? 0.5D : -0.5D), -0.15D + R.nextGaussian() * 0.06D, 0.05D + R.nextDouble() * 0.16D, R.nextGaussian() * 0.12D);
            }
            case 2 -> {
                if (live && mc.level.getGameTime() % 12 == 0) ((LivingEntity) CAST.get(R.nextInt(4))).swing(InteractionHand.MAIN_HAND);
            }
            case 3 -> {
                if (!live) return;
                Item[] items = {ModItems.SANTA_HAT.get(), ModItems.RED_SCARF.get(), ModItems.SACK.get(), ModItems.MITTENS.get(), ModItems.SKATES.get()};
                int[] order = {0, 1, 3, 4, 2};
                for (int i = 0; i < 5; i++) if (k > 0.3D + i * 0.24D) Outfit.of(mc.player).setStackInSlot(order[i], new ItemStack(items[order[i]]));
            }
            case 4 -> {
                LivingEntity hero = (LivingEntity) CAST.get(0);
                double cast = 0.75D;
                for (int i = 1; i < CAST.size(); i++) {
                    LivingEntity z = (LivingEntity) CAST.get(i);
                    double base = 3.0D + (i - 1) % 3 * 1.3D, x;
                    if (!live) x = base;
                    else if (k < cast) x = base - k * 2.2D;
                    else x = base - cast * 2.2D + 3.2D * ease((k - cast) / 0.45D);
                    double hop = live && k > cast && k < cast + 0.45D ? Math.sin((k - cast) / 0.45D * Math.PI) * 0.7D : 0.0D;
                    z.setPos(sx + x, floor() + hop, sz + 3.0D + (i - 1));
                    face(z, 90.0F);
                    if (k < cast) z.walkAnimation.setSpeed(0.9F);
                    if (live && k > cast) {
                        z.setTicksFrozen(400);
                        if (k < cast + 0.06D) z.hurtTime = z.hurtDuration = 10;
                        mc.level.addParticle(ParticleTypes.SNOWFLAKE, z.getRandomX(0.8D), z.getRandomY(), z.getRandomZ(0.8D), 0.0D, 0.02D, 0.0D);
                    }
                }
                if (live && k > cast - 0.1D && k < cast) hero.swing(InteractionHand.MAIN_HAND);
                if (live && k > cast && k < cast + 0.4D) for (int i = 0; i < 90; i++) {
                    double sp = 0.4D + R.nextDouble() * 0.8D;
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE, hero.getX() + 0.8D, hero.getY() + 1.3D, hero.getZ() + 0.3D, sp, (R.nextDouble() - 0.5D) * 0.35D * sp, (R.nextDouble() - 0.5D) * 0.7D * sp);
                }
            }
            case 5 -> {
                DedMoroz m = (DedMoroz) CAST.get(0);
                m.setPos(sx - 14.0D + (live ? k * 3.0D : 0.0D), floor(), sz + 6.0D);
                face(m, -90.0F);
                m.walkAnimation.setSpeed(0.75F);
            }
            case 6 -> {
                if (live && k > 0.8D && k < 0.86D) ((LivingEntity) CAST.get(0)).swing(InteractionHand.MAIN_HAND);
                if (live && k > 0.9D && k < 1.3D) for (int i = 0; i < 6; i++)
                    mc.level.addParticle(ParticleTypes.FIREWORK, sx - 0.3D, floor() + 1.1D, sz + 2.1D, R.nextGaussian() * 0.09D, 0.08D + R.nextGaussian() * 0.06D, R.nextGaussian() * 0.09D);
                if (live && k > 0.95D) ((LivingEntity) CAST.get(1)).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GIFT_RED.get()));
            }
            case 7 -> {
                if (!live) return;
                int n = (int) Math.round(k * 20.0D);
                if (n % 4 == 1 || n > 60 && n % 2 == 0) {
                    int[] c = {0xFF4040, 0xFFD23C, 0x45D86A, 0x4AA3FF, 0xE85CFF, 0xFFFFFF, 0xFF8A2B};
                    var shapes = new FireworkExplosion.Shape[]{FireworkExplosion.Shape.LARGE_BALL, FireworkExplosion.Shape.LARGE_BALL, FireworkExplosion.Shape.STAR, FireworkExplosion.Shape.BURST};
                    int a = c[R.nextInt(c.length)], b = c[R.nextInt(c.length)];
                    mc.level.createFireworks(sx - 18.0D + R.nextDouble() * 38.0D, g + 12.0D + R.nextDouble() * 11.0D, sz - 25.0D - R.nextDouble() * 10.0D, 0, 0, 0,
                            List.of(new FireworkExplosion(shapes[R.nextInt(4)], IntList.of(a, b), IntList.of(b), true, n % 3 == 0)));
                }
                for (Entity e : CAST) if (n % 14 == e.getId() % 5 + 6) ((LivingEntity) e).swing(InteractionHand.MAIN_HAND);
            }
            default -> {}
        }
    }

    private static double wave(int[] c) {
        double cx = vx - 62.0D, cz = vz - 40.0D;
        return Math.hypot(c[0] - cx, c[1] - cz) + Math.floorMod(c[0] * 7919 + c[1] * 104729, 23);
    }

    private static double sledX(double k) {
        return -20.0D + k * 15.0D;
    }

    // ------------------------------------------------------------ камера

    private static void camera(LocalPlayer p) {
        double k = settle > 0 ? 0.0D : t(), u = k / (FRAMES[shot] / 30.0D);
        double f = g + 0.25D;
        Vec3 eye, look;
        switch (shot) {
            case 0 -> {
                double a = Math.toRadians(212.0D + u * 34.0D), r = 66.0D - 16.0D * ease(u);
                eye = new Vec3(vx + Math.cos(a) * r, vy + 27.0D - 7.0D * ease(u), vz + Math.sin(a) * r);
                look = new Vec3(vx, vy + 2.0D, vz);
            }
            case 1 -> {
                double x = sledX(k), swing = ease(u);
                eye = new Vec3(sx + x + 4.0D - 1.4D * swing, f + 1.25D, sz + 10.3D);
                look = new Vec3(sx + x + 0.4D, f + 1.0D, sz + 7.0D);
            }
            case 2 -> {
                eye = new Vec3(sx - 3.4D + 6.4D * ease(u), f + 1.55D, sz + 6.6D);
                look = new Vec3(sx - 1.2D + 2.4D * ease(u), f + 1.15D, sz + 2.0D);
            }
            case 3 -> {
                eye = new Vec3(sx - 6, f + 2.4D, sz + 9);
                look = new Vec3(sx, f + 2.0D, sz - 5);
            }
            case 4 -> {
                eye = new Vec3(sx - 6.3D + 1.2D * u, f + 2.1D - 0.3D * u, sz + 7.9D);
                look = new Vec3(sx + 0.6D, f + 1.0D, sz + 4.8D);
            }
            case 5 -> {
                eye = new Vec3(sx - 6.0D - 0.6D * u, f + 0.9D, sz + 7.0D);
                look = new Vec3(sx - 14.0D, f + 1.6D, sz + 6.0D);
            }
            case 6 -> {
                eye = new Vec3(sx - 3.8D + 1.6D * ease(u), f + 1.8D, sz + 7.8D - 1.0D * ease(u));
                look = new Vec3(sx + 1.4D, f + 1.5D, sz - 1.0D);
            }
            default -> {
                double e = ease(u);
                eye = new Vec3(sx - 1.0D, f + 2.0D + 1.6D * e, sz + 8.6D + 4.0D * e);
                look = new Vec3(sx, f + 4.4D + 2.6D * e, sz - 6.0D);
            }
        }
        Vec3 d = look.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        double y = eye.y - p.getEyeHeight();
        p.setPos(eye.x, y, eye.z);
        p.xo = p.xOld = eye.x;
        p.yo = p.yOld = y;
        p.zo = p.zOld = eye.z;
        p.setDeltaMovement(Vec3.ZERO);
        p.setYRot(yaw);
        p.yRotO = p.yHeadRot = p.yHeadRotO = p.yBodyRot = p.yBodyRotO = yaw;
        p.setXRot(pitch);
        p.xRotO = pitch;
    }

    private Film() {}
}
