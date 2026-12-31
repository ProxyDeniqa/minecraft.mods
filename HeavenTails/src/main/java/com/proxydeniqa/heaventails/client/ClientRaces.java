package com.proxydeniqa.heaventails.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.proxydeniqa.heaventails.race.Race;
import com.proxydeniqa.heaventails.race.RaceNetwork;
import com.proxydeniqa.heaventails.race.RaceTuning;
import com.proxydeniqa.heaventails.race.Races;
import com.proxydeniqa.heaventails.race.Rank;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Всё, что видно от рас: превращение, рост черт и эффекты способностей. */
public final class ClientRaces {
    /** Плавный рост нимба или рогов и таймеры эффектов одного игрока. */
    static final class Look {
        private Race race = Race.HUMAN;
        private float grow;
        private float growOld;
        private int transform = -1;
        private Race becoming = Race.HUMAN;
        private int rage;
        private boolean shown;

        Race race() {
            return race;
        }

        float grow(float partialTick) {
            float g = Mth.lerp(partialTick, growOld, grow);
            return g * g * (3 - 2 * g);
        }
    }

    /** Светящаяся фигура в мире: столп или расходящееся кольцо. */
    private static final class Glow {
        private final Kind kind;
        private final Vec3 at;
        private int age;

        private Glow(Kind kind, Vec3 at) {
            this.kind = kind;
            this.at = at;
        }
    }

    private enum Kind {
        PILLAR(RaceTuning.PILLAR_DELAY + 14), RING(18), HELL_RING(18), GATE(RaceTuning.GATE_TICKS);

        private final int life;

        Kind(int life) {
            this.life = life;
        }
    }

    private static final Map<Player, Look> LOOKS = new WeakHashMap<>();
    private static final List<Glow> GLOWS = new ArrayList<>();

    static Look look(Player player) {
        return LOOKS.computeIfAbsent(player, p -> new Look());
    }

    private static void send(KeyMapping key, int number) {
        while (key.consumeClick()) {
            PacketDistributor.sendToServer(new RaceNetwork.Cast(number));
        }
    }

    /** Если крылья спрятаны, любая их кнопка сначала достаёт их. @return true, если так и вышло */
    static boolean revealIfHidden(Player player) {
        if (Races.of(player) == Race.HUMAN || Races.wingsOut(player) || look(player).transform >= 0) {
            return false;
        }
        PacketDistributor.sendToServer(new RaceNetwork.Cast(Races.KEY_WINGS));
        return true;
    }

    /** Чьи крылья должны быть видны прямо сейчас. */
    record Wish(Race race, boolean shown, boolean cocoon) {}

    static Wish wish(Player player) {
        Look look = look(player);
        if (look.transform >= 0) {
            boolean cocoon = look.transform >= RaceTuning.COCOON_AT && look.becoming != Race.HUMAN;
            return new Wish(cocoon ? look.becoming : Races.of(player), cocoon, cocoon);
        }
        return new Wish(Races.of(player), Races.wingsOut(player), false);
    }

    static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            GLOWS.clear();
            return;
        }
        send(HeavenTailsClient.RACE_FIRST_KEY, Races.KEY_FIRST);
        send(HeavenTailsClient.RACE_SECOND_KEY, Races.KEY_SECOND);
        send(HeavenTailsClient.ULTIMATE_KEY, Races.KEY_ULTIMATE);
        send(HeavenTailsClient.WINGS_KEY, Races.KEY_WINGS);
        if (minecraft.isPaused()) {
            return;
        }
        GLOWS.removeIf(glow -> {
            glow.age++;
            if (glow.kind == Kind.PILLAR && glow.age == RaceTuning.PILLAR_DELAY) {
                ring(glow.at, ParticleTypes.END_ROD, 36, 0.35);
            }
            if (glow.kind == Kind.GATE) {
                // Угли летят к центру воронки.
                RandomSource random = minecraft.level.random;
                for (int i = 0; i < 4; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    double far = 2 + random.nextDouble() * (RaceTuning.GATE_RADIUS - 2);
                    Vec3 side = new Vec3(Math.cos(a), 0, Math.sin(a));
                    particle(i == 0 ? ParticleTypes.SMOKE : ParticleTypes.FLAME, glow.at.add(side.scale(far)).add(0, 0.2, 0),
                            side.scale(-0.12).add(-side.z * 0.1, 0.03, side.x * 0.1));
                }
                if (glow.age == Kind.GATE.life - 1) {
                    ring(glow.at.add(0, 0.5, 0), ParticleTypes.FLAME, 60, 0.6);
                    ring(glow.at.add(0, 0.5, 0), ParticleTypes.SMOKE, 40, 0.35);
                }
            }
            return glow.age >= glow.kind.life;
        });
    }

    static void tickPlayer(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            return;
        }
        Look look = look(player);
        look.growOld = look.grow;
        Wish wish = wish(player);
        Race now = wish.shown() ? wish.race() : Race.HUMAN;
        if (look.race != now) {
            // Старые черты сначала исчезают, потом вырастают новые.
            look.grow = Math.max(0, look.grow - 0.12F);
            if (look.grow == 0) {
                look.race = now;
            }
        } else {
            look.grow = Math.min(1, look.grow + 0.05F);
        }
        if (look.transform >= 0) {
            spiral(player, look);
            if (++look.transform > RaceTuning.TRANSFORM_TICKS) {
                look.transform = -1;
            }
        }
        RandomSource random = player.getRandom();
        // Спрятанные или только что показанные крылья оставляют след.
        boolean shown = wish.shown();
        if (shown != look.shown && look.transform < 0) {
            look.shown = shown;
            boolean devil = Races.of(player) == Race.DEVIL;
            for (int i = 0; i < 26; i++) {
                particle(devil ? i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.SMOKE : i % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.END_ROD,
                        player.position().add((random.nextDouble() - 0.5) * 2.4, 0.7 + random.nextDouble() * 1.2,
                                (random.nextDouble() - 0.5) * 2.4), new Vec3(0, shown ? 0.05 : -0.03, 0));
            }
        }
        if (look.rage > 0) {
            look.rage--;
            particle(ParticleTypes.FLAME, player.position().add((random.nextDouble() - 0.5) * 0.9, random.nextDouble() * 1.8,
                    (random.nextDouble() - 0.5) * 0.9), new Vec3(0, 0.05, 0));
        }
    }

    /** Две спирали поднимаются вокруг тела и сжимаются к концу превращения. */
    private static void spiral(Player player, Look look) {
        float t = (float) look.transform / RaceTuning.TRANSFORM_TICKS;
        boolean devil = look.becoming == Race.DEVIL;
        ParticleOptions bright = devil ? ParticleTypes.FLAME : look.becoming == Race.ANGEL ? ParticleTypes.END_ROD : ParticleTypes.CLOUD;
        double radius = 1.5 * (1 - t) + 0.45;
        for (int i = 0; i < 4; i++) {
            double angle = look.transform * 0.42 + i * Math.PI / 2;
            double height = (look.transform * 0.07 + i * 0.55) % 2.2;
            particle(i % 2 == 0 || !devil ? bright : ParticleTypes.SMOKE,
                    player.position().add(Math.cos(angle) * radius, height, Math.sin(angle) * radius), new Vec3(0, 0.02, 0));
        }
        if (look.transform == RaceTuning.TRANSFORM_TICKS) {
            ring(player.position().add(0, 1, 0), bright, 48, 0.4);
            if (look.becoming == Race.ANGEL) {
                GLOWS.add(new Glow(Kind.RING, player.position()));
            }
        }
    }

    public static void show(Player player, int what, int extra, Vec3 at) {
        Look look = look(player);
        switch (what) {
            case Races.SHOW_TRANSFORM -> {
                look.transform = 0;
                look.becoming = Race.values()[Mth.clamp(extra, 0, Race.values().length - 1)];
            }
            case Races.SHOW_PILLAR -> GLOWS.add(new Glow(Kind.PILLAR, at));
            case Races.SHOW_GRACE -> {
                GLOWS.add(new Glow(Kind.RING, at));
                ring(at.add(0, 0.2, 0), ParticleTypes.END_ROD, 40, 0.3);
            }
            case Races.SHOW_RIFT -> {
                ring(at.add(0, 0.8, 0), ParticleTypes.FLAME, 30, 0.22);
                ring(at.add(0, 0.8, 0), ParticleTypes.SMOKE, 20, 0.1);
            }
            case Races.SHOW_RAGE -> {
                look.rage = extra;
                ring(at.add(0, 0.3, 0), ParticleTypes.FLAME, 36, 0.3);
            }
            case Races.SHOW_GATE -> GLOWS.add(new Glow(Kind.GATE, at));
            case Races.SHOW_RANK -> {
                boolean devil = Races.of(player) == Race.DEVIL;
                GLOWS.add(new Glow(devil ? Kind.HELL_RING : Kind.RING, at));
                ring(at.add(0, 1, 0), devil ? ParticleTypes.FLAME : ParticleTypes.END_ROD, 50, 0.45);
                ClientFlight.state(player).flash();
            }
            case Races.SHOW_LAST_STAND -> {
                GLOWS.add(new Glow(Kind.RING, at));
                GLOWS.add(new Glow(Kind.RING, at.add(0, 1.2, 0)));
                ClientFlight.state(player).flash();
                ClientFlight.state(player).startAction(true);
            }
            default -> { }
        }
    }

    private static void ring(Vec3 at, ParticleOptions particle, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            particle(particle, at, new Vec3(Math.cos(a) * speed, 0.03, Math.sin(a) * speed));
        }
    }

    private static void particle(ParticleOptions particle, Vec3 at, Vec3 speed) {
        if (Minecraft.getInstance().level != null) {
            Minecraft.getInstance().level.addParticle(particle, at.x, at.y, at.z, speed.x, speed.y, speed.z);
        }
    }

    static void render(RenderLevelStageEvent event) {
        if (GLOWS.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(RenderType.lightning());
        PoseStack stack = event.getPoseStack();
        for (Glow glow : GLOWS) {
            stack.pushPose();
            stack.translate(glow.at.x - camera.x, glow.at.y - camera.y, glow.at.z - camera.z);
            float age = glow.age + partialTick;
            red = glow.kind == Kind.GATE || glow.kind == Kind.HELL_RING;
            if (glow.kind == Kind.PILLAR) {
                pillar(buffer, stack.last(), age);
            } else if (glow.kind == Kind.GATE) {
                gate(buffer, stack.last(), age);
            } else {
                float t = age / glow.kind.life;
                float r = (float) RaceTuning.GRACE_RADIUS * (1 - (1 - t) * (1 - t));
                hoop(buffer, stack.last(), r, r + 0.35F, 0.12F, 0, (int) (190 * (1 - t)));
                wall(buffer, stack.last(), r, 0.1F, 1.3F * (1 - t), 0, (int) (90 * (1 - t)));
            }
            stack.popPose();
        }
        buffers.endBatch(RenderType.lightning());
    }

    /** До удара на земле сжимается круг, затем вниз бьёт колонна света и тает. */
    private static void pillar(VertexConsumer buffer, PoseStack.Pose pose, float age) {
        float r = (float) RaceTuning.PILLAR_RADIUS;
        if (age < RaceTuning.PILLAR_DELAY) {
            float t = age / RaceTuning.PILLAR_DELAY;
            hoop(buffer, pose, r - 0.15F, r, 0.06F, age * 0.05F, 160);
            float inner = r * (1 - t);
            hoop(buffer, pose, inner, inner + 0.2F, 0.07F, -age * 0.08F, 200);
            wall(buffer, pose, 0.12F, 0, 26, 0, (int) (120 * t));
            return;
        }
        float t = (age - RaceTuning.PILLAR_DELAY) / (Kind.PILLAR.life - RaceTuning.PILLAR_DELAY);
        int alpha = (int) (220 * (1 - t) * (1 - t));
        wall(buffer, pose, r * (0.85F + 0.15F * t), 0, 26, age * 0.03F, alpha / 3);
        wall(buffer, pose, r * 0.55F * (1 - t * 0.5F), 0, 26, -age * 0.05F, alpha / 2);
        wall(buffer, pose, r * 0.25F * (1 - t), 0, 26, age * 0.08F, alpha);
        hoop(buffer, pose, r * t, r * t + 0.5F, 0.08F, 0, alpha);
    }

    /** Воронка: горящие кольца стягиваются к центру, над ними стоит низкая стена огня. */
    private static void gate(VertexConsumer buffer, PoseStack.Pose pose, float age) {
        float r = (float) RaceTuning.GATE_RADIUS;
        float in = Math.min(1, age / 10);
        for (int i = 0; i < 5; i++) {
            float t = (age * 0.022F + i / 5F) % 1;
            float ring = r * (1 - t) * in;
            hoop(buffer, pose, ring, ring + 0.25F + 0.5F * t, 0.06F + i * 0.004F, -age * 0.06F - t * 3, (int) (170 * t + 40));
        }
        wall(buffer, pose, r * in, 0, 1.6F, -age * 0.05F, 110);
        wall(buffer, pose, 1.3F * in, 0, 3.5F + Mth.sin(age * 0.4F) * 0.6F, age * 0.12F, 170);
        wall(buffer, pose, 0.6F * in, 0, 5.5F, -age * 0.2F, 200);
    }

    /** Цвет текущей фигуры: адский или небесный. */
    private static boolean red;
    private static final int SIDES = 16;

    /** Плоское кольцо на высоте y. */
    private static void hoop(VertexConsumer buffer, PoseStack.Pose pose, float in, float out, float y, float turn, int alpha) {
        for (int i = 0; i < SIDES; i++) {
            float a = turn + Mth.TWO_PI * i / SIDES;
            float b = turn + Mth.TWO_PI * (i + 1) / SIDES;
            quad(buffer, pose, alpha, alpha,
                    Mth.cos(a) * in, y, Mth.sin(a) * in, Mth.cos(b) * in, y, Mth.sin(b) * in,
                    Mth.cos(b) * out, y, Mth.sin(b) * out, Mth.cos(a) * out, y, Mth.sin(a) * out);
        }
    }

    /** Цилиндрическая стена света, кверху тает. */
    private static void wall(VertexConsumer buffer, PoseStack.Pose pose, float r, float y, float height, float turn, int alpha) {
        for (int i = 0; i < SIDES; i++) {
            float a = turn + Mth.TWO_PI * i / SIDES;
            float b = turn + Mth.TWO_PI * (i + 1) / SIDES;
            quad(buffer, pose, alpha, 0,
                    Mth.cos(a) * r, y, Mth.sin(a) * r, Mth.cos(b) * r, y, Mth.sin(b) * r,
                    Mth.cos(b) * r, y + height, Mth.sin(b) * r, Mth.cos(a) * r, y + height, Mth.sin(a) * r);
        }
    }

    /** Четырёхугольник с двух сторон: у первых двух вершин прозрачность near, у остальных far. */
    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, int near, int far, float... p) {
        for (int i : new int[] {0, 1, 2, 3, 3, 2, 1, 0}) {
            buffer.addVertex(pose, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).setColor(255, red ? 96 : 226, red ? 40 : 140, i < 2 ? near : far);
        }
    }

    /** Имя ранга и шкала силы справа внизу. */
    static void drawHud(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || Races.of(player) == Race.HUMAN) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        boolean devil = Races.of(player) == Race.DEVIL;
        int width = 84;
        int x = graphics.guiWidth() - width - 8;
        int y = graphics.guiHeight() - 14;
        graphics.drawString(minecraft.font, Rank.name(Races.of(player), Races.rank(player)), x, y - 12, devil ? 0xFF7A34 : 0xFFE79A);
        graphics.fill(x - 1, y - 1, x + width + 1, y + 5, 0xC0141018);
        graphics.fill(x, y, x + Math.round(width * Rank.progress(Races.power(player))), y + 4, devil ? 0xFFD8432A : 0xFFFFD864);
    }

    private ClientRaces() {}
}
