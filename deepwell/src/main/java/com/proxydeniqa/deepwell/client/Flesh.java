package com.proxydeniqa.deepwell.client;

import com.proxydeniqa.mechforge.client.Rig;
import java.util.HashMap;
import java.util.Map;

/** Рисует тело из Anatomy в позе Gait. Не зависит от Minecraft. */
final class Flesh extends Rig {
    private final Anatomy body;
    private final float[] p;
    private final Map<String, Mat> mats = new HashMap<>();

    private Flesh(Anatomy body, float[] pose, Sink sink) {
        super(sink);
        this.body = body;
        p = pose;
        body.skins.forEach((name, s) -> mats.put(name, new Mat(s.u(), s.v(), s.w(), s.h(), s.glow() > 0 ? 3 : 0, s.glow(), s.kinds())));
    }

    /** halfWidth - половина ширины зверя в блоках: на стене тело прижато к ней. */
    static void draw(Anatomy body, float[] pose, float halfWidth, int far, Sink sink) {
        Flesh f = new Flesh(body, pose, sink);
        f.far = far;
        f.neon = clamp01(pose[Gait.GLOW]) * 0.9F + 0.1F;
        f.all(halfWidth);
    }

    private void all(float halfWidth) {
        float climb = p[Gait.CLIMB];
        move(0, body.stand * climb, -halfWidth * 8 * climb);
        turnX(88 * climb);
        push(); // стопы живут здесь, туловище - глубже
        move(p[Gait.OX], p[Gait.OY], p[Gait.OZ]);
        turnY(p[Gait.TWIST]);
        turnX(p[Gait.PITCH]);
        turnZ(p[Gait.ROLL]);
        float[][] hips = new float[body.legs.length][];
        for (int i = 0; i < hips.length; i++) {
            Anatomy.Leg l = body.legs[i];
            push();
            if (l.z() < 0) {
                chest();
                hips[i] = inside(l.x(), l.y(), l.z() - body.chestZ);
            } else {
                hips[i] = inside(l.x(), l.y(), l.z());
            }
            pop();
        }
        pieces("hips");
        push();
        move(body.tail[0], body.tail[1], body.tail[2]);
        for (int i = 0; i < body.tails; i++) {
            turnY(p[Gait.TAIL + i * 2]);
            turnX(-p[Gait.TAIL + i * 2 + 1]);
            pieces("tail" + i);
            move(0, 0, body.tailLong);
        }
        pop();
        chest();
        pieces("chest");
        move(body.neck[0], body.neck[1], body.neck[2]);
        turnY(p[Gait.NECK_YAW] * 0.45F);
        turnX(p[Gait.NECK_PITCH] * 0.35F + body.neckRest);
        pieces("neck");
        move(0, 0, -body.neckLong);
        turnX(-body.neckRest);
        turnY(p[Gait.NECK_YAW] * 0.55F);
        turnX(p[Gait.NECK_PITCH] * 0.65F);
        turnZ(p[Gait.HEAD_ROLL]);
        pieces("head");
        push();
        move(body.jaw[0], body.jaw[1], body.jaw[2]);
        turnX(-p[Gait.JAW] * body.gape);
        pieces("jaw");
        pop();
        for (int s = -1; s <= 1; s += 2) {
            push();
            move(body.ear[0] * s, body.ear[1], body.ear[2]);
            turnY(s * -(1 - p[Gait.EAR]) * 34);
            turnZ(s * (14 - p[Gait.EAR] * 22));
            pieces(s < 0 ? "ear_left" : "ear_right");
            pop();
        }
        pop();
        for (int i = 0; i < hips.length; i++) {
            leg(i, hips[i]);
        }
    }

    private void chest() {
        move(0, 0, body.chestZ);
        turnY(p[Gait.BEND]);
    }

    /** Точка в системе стоп: туда же приходят ступни. */
    private float[] inside(float x, float y, float z) {
        return point(x, y, z);
    }

    private void leg(int i, float[] hip) {
        Anatomy.Leg l = body.legs[i];
        int at = p.length - body.legs.length * 3 + i * 3;
        // Всё считаем уже в готовых координатах модели, поэтому из общей системы выходим.
        float[] foot = point(p[at], p[at + 1], p[at + 2]);
        float[] o = point(0, 0, 0);
        float[] up = point(0, 1, 0);
        float[] fw = point(0, 0, -1);
        float[] front = {(fw[0] - o[0]) * -l.knee() + (up[0] - o[0]) * 0.15F, (fw[1] - o[1]) * -l.knee() + (up[1] - o[1]) * 0.15F, (fw[2] - o[2]) * -l.knee() + (up[2] - o[2]) * 0.15F};
        // Дальше длины ноги стопа не уходит: нога не растягивается.
        float most = (l.up() + l.low()) * 0.985F;
        float[] d = {foot[0] - hip[0], foot[1] - hip[1], foot[2] - hip[2]};
        float far = (float) Math.sqrt(dot(d, d));
        if (far > most) {
            for (int c = 0; c < 3; c++) {
                foot[c] = hip[c] + d[c] * most / far;
            }
        }
        float[] knee = knee(hip, foot, l.up(), l.low(), front);
        Flesh plain = new Flesh(body, p, sink());
        plain.neon = neon;
        plain.far = this.far;
        String kind = l.z() < 0 ? "fore" : "hind";
        plain.limb(hip, knee, front, kind + "_upper");
        plain.limb(knee, foot, front, kind + "_lower");
        float[] ahead = {fw[0] - o[0], fw[1] - o[1], fw[2] - o[2]};
        float[] above = {foot[0] + up[0] - o[0], foot[1] + up[1] - o[1], foot[2] + up[2] - o[2]};
        plain.limb(foot, above, ahead, kind + "_foot");
    }

    private void limb(float[] a, float[] b, float[] front, String name) {
        push();
        bone(a, b, front);
        pieces(name);
        pop();
    }

    private void pieces(String bone) {
        for (Anatomy.Piece one : body.pieces) {
            if (!bone.startsWith(one.bone()) || bone.length() != one.bone().length() && !one.bone().equals("tail") && !one.bone().equals("ear_")) {
                continue;
            }
            float grow = one.breath() ? 1 + 0.045F * p[Gait.BREATH] : 1;
            float thin = one.bone().equals("tail") ? 1 - 0.72F * (bone.charAt(4) - '0') / Math.max(1, body.tails) : 1;
            Mat mat = mats.get(one.mat());
            if (mat == null) {
                throw new IllegalStateException("no skin " + one.mat());
            }
            float[] a = one.a(), c = one.c();
            float g = grow * thin;
            int flip = bone.equals("ear_left") ? -1 : 1;
            for (int s = flip; ; s = -s) {
                sideTaper(mat, s, one.y0() * thin, a[0] * g, a[1], a[2] * g, a[3], one.y1() * thin * grow, c[0] * g, c[1], c[2] * g, c[3]);
                if (!one.mirror() || s == -flip) {
                    break;
                }
            }
        }
    }
}
