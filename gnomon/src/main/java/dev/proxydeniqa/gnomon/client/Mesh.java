package dev.proxydeniqa.gnomon.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.proxydeniqa.gnomon.Gnomon;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/** A skinned-by-bone mesh with baked 20 fps animations, exported by tools/bosses/build.py. Units: 16 = 1 block, front = -Z. */
final class Mesh {
    static final int CHANNELS = 9;

    record Bone(int parent, float px, float py, float pz, float[] quads, float[] normals) {}

    /** {@code tracks[bone]} holds rotation, translation and scale per frame, or null when the bone rests. */
    record Animation(int length, boolean loop, float[][] tracks) {}

    final ResourceLocation texture;
    final ResourceLocation glow;
    final float scale;
    final Bone[] bones;
    final Map<String, Animation> animations = new HashMap<>();
    final int head;

    Mesh(String name, JsonObject json) {
        texture = Gnomon.id("textures/mesh/" + name + ".png");
        glow = json.get("glow").getAsBoolean() ? Gnomon.id("textures/mesh/" + name + "_glow.png") : null;
        scale = json.get("scale").getAsFloat();
        JsonArray list = json.getAsJsonArray("bones");
        bones = new Bone[list.size()];
        int foundHead = -1;
        for (int i = 0; i < bones.length; i++) {
            JsonObject b = list.get(i).getAsJsonObject();
            float[] pivot = floats(b.getAsJsonArray("v"));
            float[] quads = floats(b.getAsJsonArray("q"));
            bones[i] = new Bone(b.get("p").getAsInt(), pivot[0], pivot[1], pivot[2], quads, normals(quads));
            if (b.get("n").getAsString().equals("head")) foundHead = i;
        }
        head = foundHead;
        json.getAsJsonObject("anims").entrySet().forEach(e -> animations.put(e.getKey(), animation(e.getValue().getAsJsonObject())));
    }

    private Animation animation(JsonObject json) {
        int length = json.get("len").getAsInt();
        float[][] tracks = new float[bones.length][];
        json.getAsJsonObject("b").entrySet().forEach(e -> {
            float[] out = new float[(length + 1) * CHANNELS];
            JsonObject t = e.getValue().getAsJsonObject();
            fill(out, t.getAsJsonArray("r"), 0, 0);
            fill(out, t.getAsJsonArray("t"), 3, 0);
            fill(out, t.getAsJsonArray("s"), 6, 1);
            tracks[Integer.parseInt(e.getKey())] = out;
        });
        return new Animation(length, json.get("loop").getAsBoolean(), tracks);
    }

    private static void fill(float[] out, JsonArray in, int channel, float rest) {
        for (int f = 0; f < out.length / CHANNELS; f++) {
            for (int i = 0; i < 3; i++) out[f * CHANNELS + channel + i] = in == null ? rest : in.get(f * 3 + i).getAsFloat();
        }
    }

    private static float[] floats(JsonArray a) {
        float[] out = new float[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsFloat();
        return out;
    }

    private static float[] normals(float[] q) {
        float[] out = new float[q.length / 20 * 3];
        for (int i = 0, o = 0; i < q.length; i += 20, o += 3) {
            // the diagonals stay valid for quads with one collapsed edge
            float ax = q[i + 10] - q[i], ay = q[i + 11] - q[i + 1], az = q[i + 12] - q[i + 2];
            float bx = q[i + 15] - q[i + 5], by = q[i + 16] - q[i + 6], bz = q[i + 17] - q[i + 7];
            float nx = by * az - bz * ay, ny = bz * ax - bx * az, nz = bx * ay - by * ax;
            float len = Math.max(1e-6F, Mth.sqrt(nx * nx + ny * ny + nz * nz));
            out[o] = nx / len;
            out[o + 1] = ny / len;
            out[o + 2] = nz / len;
        }
        return out;
    }

    float[] rest() {
        float[] pose = new float[bones.length * CHANNELS];
        for (int b = 0; b < bones.length; b++) for (int i = 6; i < 9; i++) pose[b * CHANNELS + i] = 1;
        return pose;
    }

    /** Samples an animation at a time in ticks. */
    float[] sample(String name, float time) {
        float[] pose = rest();
        Animation a = animations.get(name);
        if (a == null) return pose;
        float t = a.loop ? Mth.positiveModulo(time, a.length) : Mth.clamp(time, 0, a.length);
        int f = Math.min((int) t, a.length - 1);
        float k = t - f;
        for (int b = 0; b < bones.length; b++) {
            float[] track = a.tracks[b];
            if (track == null) continue;
            for (int i = 0; i < CHANNELS; i++) pose[b * CHANNELS + i] = Mth.lerp(k, track[f * CHANNELS + i], track[(f + 1) * CHANNELS + i]);
        }
        return pose;
    }

    static void blend(float[] from, float[] to, float k) {
        for (int i = 0; i < to.length; i++) to[i] = i % CHANNELS < 3 ? Mth.rotLerp(k, from[i], to[i]) : Mth.lerp(k, from[i], to[i]);
    }

    void draw(PoseStack stack, VertexConsumer out, float[] pose, int light, int overlay, int colour) {
        PoseStack.Pose[] done = new PoseStack.Pose[bones.length];
        for (int b = 0; b < bones.length; b++) {
            Bone bone = bones[b];
            int o = b * CHANNELS;
            stack.pushPose();
            if (bone.parent >= 0) {
                stack.last().pose().set(done[bone.parent].pose());
                stack.last().normal().set(done[bone.parent].normal());
            }
            stack.translate(bone.px + pose[o + 3], bone.py + pose[o + 4], bone.pz + pose[o + 5]);
            if (pose[o] != 0 || pose[o + 1] != 0 || pose[o + 2] != 0) {
                stack.mulPose(new Quaternionf().rotationYXZ(pose[o + 1] * Mth.DEG_TO_RAD, pose[o] * Mth.DEG_TO_RAD, pose[o + 2] * Mth.DEG_TO_RAD));
            }
            if (pose[o + 6] != 1 || pose[o + 7] != 1 || pose[o + 8] != 1) stack.scale(pose[o + 6], pose[o + 7], pose[o + 8]);
            stack.translate(-bone.px, -bone.py, -bone.pz);
            PoseStack.Pose last = stack.last();
            done[b] = last.copy();
            float[] q = bone.quads;
            float[] n = bone.normals;
            for (int i = 0, m = 0; i < q.length; i += 20, m += 3) {
                for (int v = i; v < i + 20; v += 5) {
                    out.addVertex(last, q[v], q[v + 1], q[v + 2]).setColor(colour).setUv(q[v + 3], q[v + 4]).setOverlay(overlay).setLight(light).setNormal(last, n[m], n[m + 1], n[m + 2]);
                }
            }
            stack.popPose();
        }
    }
}
