package com.proxydeniqa.deepwell.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.proxydeniqa.deepwell.life.Wind;
import com.proxydeniqa.mechforge.client.fx.Chips;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Что летает в воздухе: пыль, листья, споры. Свои частицы движка, их несёт Wind. Живут в кубе вокруг камеры. */
final class Motes {
    private static final int MANY = 420;
    private static final float BOX = 15;
    private static final int[] LEAF = {0x6F8F3C, 0x8A9A3F, 0xA8843A, 0x5C7A45};

    private static final class Mote {
        double x, y, z, xo, yo, zo, vx, vy, vz;
        int kind; // 0 пыль, 1 лист, 2 спора
        int color;
        float size, seed, light;
        int age;
    }

    private static final List<Mote> LIST = new ArrayList<>();
    private static final Random RANDOM = new Random();

    static void clear() {
        LIST.clear();
    }

    static void tick(ClientLevel level, Vec3 eye, Mood mood, double time, List<Lamps.Lamp> lamps) {
        int want = Chips.light ? MANY / 3 : MANY;
        while (LIST.size() < want) {
            LIST.add(fresh(eye, mood));
        }
        while (LIST.size() > want) {
            LIST.removeLast();
        }
        for (int i = 0; i < LIST.size(); i++) {
            Mote m = LIST.get(i);
            m.xo = m.x;
            m.yo = m.y;
            m.zo = m.z;
            m.age++;
            double[] wind = Wind.at(m.x, m.z, time, mood.wind());
            float grip = m.kind == 1 ? 0.09F : 0.05F;
            double fall = m.kind == 1 ? -0.035 + 0.02 * Math.sin(m.age * 0.17 + m.seed) : m.kind == 2 ? 0.006 * Math.sin(m.age * 0.03 + m.seed) + 0.003 : -0.003;
            double stir = m.kind == 1 ? 0.02 : 0.006;
            m.vx += (wind[0] + stir * Math.sin(m.age * 0.11 + m.seed * 3) - m.vx) * grip;
            m.vz += (wind[1] + stir * Math.cos(m.age * 0.09 + m.seed * 5) - m.vz) * grip;
            m.vy += (fall - m.vy) * grip;
            m.x += m.vx;
            m.y += m.vy;
            m.z += m.vz;
            // Ушёл из куба - появляется с другой стороны, поэтому пустых мест нет.
            if (Math.abs(m.x - eye.x) > BOX || Math.abs(m.y - eye.y) > BOX || Math.abs(m.z - eye.z) > BOX) {
                if (m.age < 3) {
                    continue;
                }
                double wx = wrap(m.x - eye.x), wy = wrap(m.y - eye.y), wz = wrap(m.z - eye.z);
                m.x = m.xo = eye.x + wx;
                m.y = m.yo = eye.y + wy;
                m.z = m.zo = eye.z + wz;
                m.age = 3;
            }
            if ((i + level.getGameTime()) % 8 == 0) {
                BlockPos pos = BlockPos.containing(m.x, m.y, m.z);
                float light = level.getBlockState(pos).isSolid() ? 0 : level.getMaxLocalRawBrightness(pos) / 15F * 0.75F;
                for (Lamps.Lamp lamp : lamps) {
                    light += Math.max(0, 1 - lamp.at().distanceTo(new Vec3(m.x, m.y, m.z)) / lamp.reach()) * lamp.power();
                }
                m.light += (Math.min(1, light) - m.light) * 0.5F;
            }
        }
    }

    private static double wrap(double v) {
        return v > BOX ? v - BOX * 2 : v < -BOX ? v + BOX * 2 : v;
    }

    private static Mote fresh(Vec3 eye, Mood mood) {
        Mote m = new Mote();
        m.x = m.xo = eye.x + (RANDOM.nextFloat() * 2 - 1) * BOX;
        m.y = m.yo = eye.y + (RANDOM.nextFloat() * 2 - 1) * BOX;
        m.z = m.zo = eye.z + (RANDOM.nextFloat() * 2 - 1) * BOX;
        float roll = RANDOM.nextFloat();
        m.kind = roll < mood.leaves() * 0.35F ? 1 : roll > 1 - mood.spores() ? 2 : 0;
        m.color = m.kind == 1 ? LEAF[RANDOM.nextInt(LEAF.length)] : m.kind == 2 ? (RANDOM.nextInt(4) == 0 ? 0xFF9C83 : 0xF7DCCB) : 0xE8DDC4;
        m.size = m.kind == 1 ? 0.1F : m.kind == 2 ? 0.022F + RANDOM.nextFloat() * 0.02F : 0.016F + RANDOM.nextFloat() * 0.018F;
        m.seed = RANDOM.nextFloat() * 6;
        return m;
    }

    static void draw(Vec3 eye, Quaternionf camera, float t) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Vector3f right = new Vector3f(1, 0, 0).rotate(camera), up = new Vector3f(0, 1, 0).rotate(camera);
        Vector3f a = new Vector3f(), b = new Vector3f();
        for (Mote m : LIST) {
            float x = (float) (m.xo + (m.x - m.xo) * t - eye.x), y = (float) (m.yo + (m.y - m.yo) * t - eye.y), z = (float) (m.zo + (m.z - m.zo) * t - eye.z);
            float far = (float) Math.sqrt(x * x + y * y + z * z);
            float show = Math.min(1, (far - 1.2F) / 2) * Math.min(1, (BOX - far) / 4) * Math.min(1, (m.age + t) / 20);
            float glow = m.kind == 2 ? 0.55F + 0.45F * (float) Math.sin((m.age + t) * 0.06 + m.seed) : 0;
            float lit = Math.max(m.light, glow);
            float alpha = show * (m.kind == 1 ? 1 : m.kind == 2 ? 0.25F + 0.75F * glow : 0.8F * m.light);
            if (alpha <= 0.02F) {
                continue;
            }
            int red = (int) ((m.color >> 16 & 255) * lit), green = (int) ((m.color >> 8 & 255) * lit), blue = (int) ((m.color & 255) * lit);
            if (m.kind == 1) { // лист кувыркается: видно то плашмя, то ребром
                float spin = (m.age + t) * 0.13F + m.seed;
                a.set((float) Math.cos(spin), 0.35F * (float) Math.sin(spin * 0.7F), (float) Math.sin(spin)).mul(m.size);
                b.set(-0.4F * (float) Math.sin(spin), (float) Math.cos(spin * 1.3F), 0.5F).mul(m.size * 0.6F);
            } else {
                a.set(right).mul(m.size);
                b.set(up).mul(m.size);
            }
            int opaque = (int) (alpha * 255);
            buffer.addVertex(x - a.x - b.x, y - a.y - b.y, z - a.z - b.z).setColor(red, green, blue, opaque);
            buffer.addVertex(x + a.x - b.x, y + a.y - b.y, z + a.z - b.z).setColor(red, green, blue, opaque);
            buffer.addVertex(x + a.x + b.x, y + a.y + b.y, z + a.z + b.z).setColor(red, green, blue, opaque);
            buffer.addVertex(x - a.x + b.x, y - a.y + b.y, z - a.z + b.z).setColor(red, green, blue, opaque);
        }
        MeshData mesh = buffer.build();
        if (mesh == null) {
            return;
        }
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private Motes() {}
}
