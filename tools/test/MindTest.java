import com.proxydeniqa.deepwell.life.*;
import com.proxydeniqa.deepwell.life.Mind.*;
import java.util.*;

/** Решения зверей без Minecraft: каждая сцена - маленькая история с ожидаемым концом. */
public class MindTest {
    static int bad;
    static List<Noise> quiet = List.of();
    static Seen man(double x, double z, float speed, boolean sneaks) {
        return new Seen(7, x, 0, z, 1, speed, sneaks, true, 1, 0, 0, false, true);
    }
    static void check(String what, boolean ok, Mind m) {
        System.out.println((ok ? "ok   " : "FAIL ") + what + "  [" + m.act + String.format(" alarm %.2f fear %.2f hunger %.2f]", m.alarm(), m.fear, m.hunger));
        if (!ok) bad++;
    }
    static Act run(Mind m, int seconds, List<Seen> seen, List<Noise> noise) {
        for (int i = 0; i < seconds * 4; i++) m.think(5, 0, 0, 0, 0, 1, seen, i % 2 == 0 ? noise : quiet, false, 0, false);
        return m.act;
    }
    public static void main(String[] a) {
        Mind g = new Mind(Nature.GNAWER);
        run(g, 5, List.of(), quiet);
        check("один: спокоен", g.act == Act.REST || g.act == Act.WANDER, g);
        run(g, 4, List.of(man(0, -9, 0.1F, false)), quiet);
        check("человек за спиной вдали: не замечен", g.alarm() < Mind.ALERT, g);
        g = new Mind(Nature.GNAWER);
        run(g, 1, List.of(man(0, 12, 0.1F, false)), quiet);
        float one = g.alarm();
        run(g, 3, List.of(man(0, 12, 0.1F, false)), quiet);
        check("подозрение растёт постепенно", one < 0.5F && g.alarm() > one, g);
        Mind s = new Mind(Nature.GNAWER);
        run(s, 4, List.of(man(0, 12, 0.05F, true)), quiet);
        check("крадущийся заметен слабее", s.alarm() < g.alarm(), s);
        run(g, 3, List.of(man(0, 4, 0.2F, false)), quiet);
        check("подошёл близко: предупреждает или бежит", g.act == Act.WARN || g.act == Act.FLEE, g);
        g = new Mind(Nature.GNAWER);
        run(g, 3, List.of(new Seen(9, 0, 0, 8, 8, 0.2F, false, true, 1, 0, 0, false, false)), quiet);
        check("робот рядом: бежит", g.act == Act.FLEE, g);
        g = new Mind(Nature.GNAWER);
        g.fed(7); g.hunger = 0.1F;
        run(g, 5, List.of(man(0, 4, 0.05F, false)), quiet);
        check("кормивший: не боится", g.act != Act.FLEE && g.act != Act.WARN, g);
        g.hit(7, 0, 0, 3, 0.1F);
        g.hit(7, 0, 0, 3, 0.2F);
        run(g, 1, List.of(man(0, 3, 0.05F, false)), quiet);
        check("ударил: доверие потеряно", g.act == Act.FLEE || g.act == Act.HUNT || g.act == Act.WARN, g);

        Mind l = new Mind(Nature.LISTENER);
        run(l, 5, List.of(man(0, 9, 0, false)), quiet);
        check("слепень: замерший рядом не найден", l.alarm() < Mind.ALERT, l);
        run(l, 1, List.of(man(0, 9, 0.1F, false)), List.of(new Noise(0, 0, 9, 10)));
        check("слепень: шаги насторожили", l.act != Act.HUNT && l.alarm() >= Mind.ALERT, l);
        run(l, 4, List.of(man(0, 9, 0.2F, false)), List.of(new Noise(0, 0, 9, 16)));
        check("слепень: шумишь - охотится", l.act == Act.HUNT, l);
        l = new Mind(Nature.LISTENER);
        run(l, 2, List.of(man(0, 9, 0, false)), List.of(new Noise(20, 0, 0, 24)));
        check("слепень: колокольчик в стороне уводит", l.focus != null && l.focus.id == Mind.GHOST && l.act == Act.CHECK, l);
        run(l, 25, List.of(man(0, 9, 0, false)), quiet);
        check("слепень: тишина - успокоился", l.act != Act.HUNT && l.act != Act.CHECK, l);
        Mind far = new Mind(Nature.LISTENER);
        run(far, 3, List.of(man(0, 60, 0.2F, false)), List.of(new Noise(0, 0, 60, 16)));
        check("слепень: далёкие шаги не слышны", far.alarm() == 0, far);
        g = new Mind(Nature.GNAWER); g.fatigue = 1;
        run(g, 3, List.of(), quiet);
        check("устал: лёг спать", g.act == Act.SLEEP, g);
        run(g, 1, List.of(), List.of(new Noise(0, 0, 6, 40)));
        check("грохот будит", g.act != Act.SLEEP, g);
        g = new Mind(Nature.GNAWER); g.hunger = 0.9F;
        for (int i = 0; i < 20; i++) g.think(5, 0, 0, 0, 0, 1, List.of(), quiet, true, 0, false);
        check("голоден и рядом еда: ест", g.act == Act.EAT, g);
        // Не дёргается: за минуту покоя не больше 6 смен дела.
        g = new Mind(Nature.GNAWER); int changes = 0; Act was = g.act;
        for (int i = 0; i < 240; i++) { g.think(5, 0, 0, 0, 0, 1, List.of(), quiet, true, 0, false); if (g.act != was) { changes++; was = g.act; } }
        check("не дёргается (смен за минуту " + changes + ")", changes <= 6, g);
        System.out.println(bad == 0 ? "MindTest: всё верно" : "MindTest: ошибок " + bad);
        System.exit(bad == 0 ? 0 : 1);
    }
}
