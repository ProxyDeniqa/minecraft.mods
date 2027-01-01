import com.proxydeniqa.deepwell.client.*;
import com.proxydeniqa.deepwell.life.Mind.Act;
import java.util.*;

/** Походка: стоящая лапа не скользит, поза не ломается, мёртвый засыпает. */
public class GaitTest {
    static int bad;
    static void check(String s, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + s); if (!ok) bad++; }
    static Anatomy body() {
        Anatomy a = new Anatomy(); a.stand = 8; a.low = 4; a.chestZ = -3; a.tails = 5; a.tailLong = 3; a.stride = 0.5F; a.lunge = 5; a.gape = 30;
        a.legs = new Anatomy.Leg[] {new Anatomy.Leg(-3, 0, -5, 5, 5, 1, 0), new Anatomy.Leg(3, 0, -5, 5, 5, 1, 1), new Anatomy.Leg(-3, 0, 5, 5, 5, -1, 1), new Anatomy.Leg(3, 0, 5, 5, 5, -1, 0)};
        return a;
    }
    public static void main(String[] v) {
        Gait.Ground hills = (x, y, z) -> Math.floor(z) % 3 == 0 ? 0.5 : 0;
        for (float speed : new float[] {0.05F, 0.15F, 0.35F}) {
            Gait g = new Gait(body(), 5); Gait.In in = new Gait.In(); in.ground = hills; in.act = Act.WANDER;
            float[] was = null; double slide = 0, reach = 0; int steps = 0; boolean nan = false; int n = body().legs.length;
            for (int t = 0; t < 400; t++) {
                in.z = t * speed; in.y = Math.floor(in.z) % 3 == 0 ? 0.5 : 0; g.tick(in); steps += g.steps;
                float[] p = g.pose(1); for (float f : p) nan |= Float.isNaN(f) || Math.abs(f) > 400;
                int at = p.length - n * 3; int still = 0;
                if (was != null && t > 20) for (int i = 0; i < n; i++) {
                    double wz = in.z - p[at + i * 3 + 2] / 8, oz = in.z - speed - was[at + i * 3 + 2] / 8;
                    if (Math.abs(wz - oz) < 1e-3) still++; reach = Math.max(reach, Math.abs(p[at + i * 3 + 2] - body().legs[i].z()));
                }
                slide += still; was = p;
            }
            check(String.format("скорость %.2f: шагов %d, лап стоит без скольжения %.1f из 4, дальше всего %.1f", speed, steps, slide / 379, reach), !nan && steps > 20 && slide / 379 > (speed < 0.3 ? 1.6 : 0.8) && reach < 12);
        }
        Gait g = new Gait(body(), 5); Gait.In in = new Gait.In(); in.ground = (x, y, z) -> 0;
        for (int t = 0; t < 60; t++) g.tick(in);
        float calm = g.pose(1)[4]; g.flinch(1, 0, 0.5F); g.tick(in); g.tick(in); float hit = Math.abs(g.pose(1)[4] - calm);
        for (int t = 0; t < 60; t++) g.tick(in);
        check("вздрогнул (" + hit + "°) и успокоился", hit > 3 && Math.abs(g.pose(1)[4]) < 4);
        in.wounds = 1; for (int t = 0; t < 40; t++) g.tick(in);
        check("раненый перекошен", Math.abs(g.pose(1)[4]) > 1.5);
        in.wounds = 0; g.die(in, 1, 0); float[] p = null, q = null;
        for (int t = 0; t < 80; t++) { q = p; g.tick(in); p = g.pose(1); }
        check(String.format("упал на бок: крен %.0f, высота %.1f", p[4], p[1]), Math.abs(p[4]) > 45 && p[1] < 6 && p[1] > -1);
        double move = 0; for (int i = 0; i < 6; i++) move = Math.max(move, Math.abs(p[i] - q[i]));
        check("и затих (" + move + ")", move < 0.6);
        System.out.println(bad == 0 ? "GaitTest: всё верно" : "GaitTest: ошибок " + bad); System.exit(bad == 0 ? 0 : 1);
    }
}
