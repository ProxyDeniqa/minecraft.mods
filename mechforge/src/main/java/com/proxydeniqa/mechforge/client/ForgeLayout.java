package com.proxydeniqa.mechforge.client;

import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.MechTuning;
import com.proxydeniqa.mechforge.Skill;
import com.proxydeniqa.mechforge.Price;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Раскладка меню ангара: что где нарисовано и куда нажали. Не зависит от Minecraft, поэтому её можно проверить картинкой. */
public final class ForgeLayout {
    public interface Paint {
        void fill(int x0, int y0, int x1, int y1, int color);

        void text(String text, int x, int y, int color);

        /** Предмет 16 на 16: материал из Price и число в углу. */
        void item(int kind, int x, int y, String count);

        int width(String text);

        /** Перевод по ключу из lang. */
        String word(String key);
    }

    /** Что умеет нажатая область. */
    private record Spot(int x0, int y0, int x1, int y1, int kind, int a, int b) {
        boolean has(double x, double y) {
            return x >= x0 && x < x1 && y >= y0 && y < y1;
        }
    }

    public static final int NOTHING = 0;
    public static final int CHANGED = 1;
    public static final int BUILD = 2;
    /** Нажали «+» у слота raised, и материалов хватает. */
    public static final int RAISE = 3;
    /** Код сборки: взять свой, вставить чужой. */
    public static final int COPY = 4;
    public static final int PASTE = 5;

    private static final int PART = 1;
    private static final int COLOR = 2;
    private static final int RANDOM = 3;
    private static final int GO = 4;
    private static final int PLUS = 5;
    private static final int TAKE = 6;
    private static final int GIVE = 7;

    // Цвета окна верстака
    private static final int BACK = 0xC0101010;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int BUTTON = 0xFFA8A8A8;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADE = 0xFF555555;
    private static final int EDGE = 0xFF373737;
    private static final int TEXT = 0xFF202020;
    private static final int DIM = 0xFF505050;
    private static final int GOOD = 0xFF1C6E22;
    private static final int BAD = 0xFFA81C1C;
    private static final int BAR = 0xFF4E7FA8;

    private final int width;
    private final int height;
    private final List<Spot> spots = new ArrayList<>();
    private final Random random = new Random();
    public Build build;
    /** С чем сравниваем полоски: последняя собранная сборка. */
    private Build old;
    /** Материалы и старые чипы в сумке, порядок как в Price. owned - детали, за которые уже заплачено. free - творческий режим, всё бесплатно. */
    public int[] have = new int[Price.KINDS];
    public long owned;
    /** Трофеи с титанов: такие детали работают на уровень выше. */
    public long trophies;
    public boolean free;
    /** Слот, на чей «+» наведена мышь, или -1. Тогда меню показывает деталь уже прокачанной. */
    private int aim = -1;
    public int raised;
    /** Вариант детали под мышью: слот * 16 + вариант, -1 = нет. Про него рассказывает подсказка. */
    private int told = -1;
    /** Сообщение над полом: код и подсказка. Пока есть note, оно видно. */
    public String note = "";
    public String hint = "";
    public boolean wrong;

    // Середина: здесь крутится робот
    public final int left;
    public final int right;
    public final int top;
    public final int bottom;
    private final int side;

    public ForgeLayout(int width, int height, Build build) {
        this.width = width;
        this.height = height;
        this.build = build;
        this.old = build;
        side = Math.max(104, Math.min(150, width * 27 / 100));
        left = side + 6;
        right = width - side - 6;
        top = 26;
        bottom = height - 62;
    }

    /** Что рисовать: сборку как есть или, если мышь на «+», с уже поднятым уровнем. */
    public Build shown() {
        return aim >= 0 ? build.raised(aim) : build;
    }

    /** Сервер поднял уровень. */
    public void levels(int levels) {
        build = build.leveled(levels).crowned(trophies);
        old = old.leveled(levels);
        if (aim >= 0 && !build.upgradable(aim)) {
            aim = -1;
        }
    }

    private boolean pays(int slot) {
        return build.upgradable(slot) && (free || Price.bill(Price.level(build.level(slot) + 1), have) != null);
    }

    /** Хватает ли на детали этой сборки, которых ещё нет. */
    private boolean affords() {
        return free || Price.bill(Price.cost(build, owned), have) != null;
    }

    /** Звать до рисования: на чей «+» смотрит мышь. */
    public void hover(double x, double y) {
        aim = -1;
        for (Spot spot : spots) {
            // Кнопки здесь с прошлого кадра: деталь уже могла дойти до высшего уровня.
            if (spot.kind == PLUS && spot.has(x, y) && build.upgradable(spot.a)) {
                aim = spot.a;
            }
        }
    }

    /** Место для поля имени: x, y, ширина. */
    public int[] nameBox() {
        int wide = Math.min(150, right - left - 12);
        return new int[] {(left + right) / 2 - wide / 2, 6, wide};
    }

    private static int light(int color, int add) {
        int r = Math.min(255, (color >> 16 & 255) + add);
        int g = Math.min(255, (color >> 8 & 255) + add);
        int b = Math.min(255, (color & 255) + add);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void frame(Paint p, int x0, int y0, int x1, int y1, int color) {
        p.fill(x0, y0, x1, y0 + 1, color);
        p.fill(x0, y1 - 1, x1, y1, color);
        p.fill(x0, y0 + 1, x0 + 1, y1 - 1, color);
        p.fill(x1 - 1, y0 + 1, x1, y1 - 1, color);
    }

    /** Выпуклая плита окна, как у верстака. */
    private static void raised(Paint p, int x0, int y0, int x1, int y1, int color) {
        p.fill(x0, y0, x1, y1, color);
        p.fill(x0, y0, x1, y0 + 1, LIGHT);
        p.fill(x0, y0, x0 + 1, y1, LIGHT);
        p.fill(x0, y1 - 1, x1, y1, SHADE);
        p.fill(x1 - 1, y0, x1, y1, SHADE);
    }

    /** Вдавленная ячейка. */
    private static void sunk(Paint p, int x0, int y0, int x1, int y1, int color) {
        p.fill(x0, y0, x1, y1, color);
        p.fill(x0, y0, x1, y0 + 1, EDGE);
        p.fill(x0, y0, x0 + 1, y1, EDGE);
        p.fill(x0, y1 - 1, x1, y1, LIGHT);
        p.fill(x1 - 1, y0, x1, y1, LIGHT);
    }

    private void spot(int x0, int y0, int x1, int y1, int kind, int a, int b) {
        spots.add(new Spot(x0, y0, x1, y1, kind, a, b));
    }

    /** Подложка: рисуется до робота. */
    public void below(Paint p) {
        p.fill(0, 0, width, height, BACK);
        raised(p, left - 2, 2, right + 2, bottom + 2, PANEL);
        sunk(p, left, top, right, bottom, 0xFF5A4630);
        // Доски за роботом.
        for (int row = 0, y = top + 1; y < bottom - 1; row++, y += 16) {
            p.fill(left + 1, Math.min(bottom - 2, y + 15), right - 1, Math.min(bottom - 1, y + 16), 0xFF3C2E1E);
            p.fill(left + 1, y, right - 1, y + 1, 0xFF69533A);
            for (int x = left + 20 + row * 37 % 64; x < right - 2; x += 64) {
                p.fill(x, y, x + 1, Math.min(bottom - 1, y + 15), 0xFF3C2E1E);
            }
        }
    }

    /** Панели и кнопки: рисуются после робота. */
    public void above(Paint p, int mouseX, int mouseY, String status) {
        spots.clear();
        told = -1;
        parts(p, mouseX, mouseY);
        stats(p);
        paints(p, mouseX, mouseY);
        purse(p);
        String cut = fit(p, status, right - left - 10);
        p.text(cut, (left + right - p.width(cut)) / 2, bottom - 10, 0xFFE0E0E0);
        if (note.isEmpty() && told >= 0) {
            tell(p, told >> 4, told & 15);
        }
        if (!note.isEmpty()) {
            String one = fit(p, note, right - left - 4);
            String two = fit(p, hint, right - left - 4);
            int half = Math.min((right - left) / 2, Math.max(p.width(one), p.width(two)) / 2 + 7);
            int middle = (left + right) / 2;
            int y = bottom - 44;
            raised(p, middle - half, y, middle + half, y + 28, PANEL);
            p.text(one, middle - p.width(one) / 2, y + 5, wrong ? BAD : TEXT);
            p.text(two, middle - p.width(two) / 2, y + 16, DIM);
        }
    }

    /** Режет текст на строки по словам. */
    private static void wrap(Paint p, String text, int wide, List<String> out) {
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && p.width(line + " " + word) > wide) {
                out.add(line.toString());
                line.setLength(0);
            }
            line.append(line.length() == 0 ? "" : " ").append(word);
        }
        out.add(fit(p, line.toString(), wide));
    }

    /** Подсказка внизу кадра: чем эта деталь отличается и какой приём даёт. */
    private void tell(Paint p, int slot, int option) {
        String part = Build.part(slot, option);
        int wide = Math.min(230, right - left - 20);
        List<String> about = new ArrayList<>();
        wrap(p, p.word("tip.mechforge." + slot + "." + part), wide, about);
        if (slot == 2) {
            wrap(p, p.word("tip.mechforge.sides"), wide, about);
        }
        if ((trophies & Price.bit(slot, option)) != 0) {
            wrap(p, p.word("tip.mechforge.trophy"), wide, about);
        }
        List<String> skill = new ArrayList<>();
        int key = Skill.key(slot);
        String title = "";
        if (key >= 0) {
            Skill now = Skill.of(build.with(slot, option), key);
            title = "[" + (key + 1) + "] " + p.word("skill.mechforge." + now.id());
            String price = key == Skill.ULTIMATE ? p.word("tip.mechforge.charge")
                    : Math.round(now.cost) + " " + p.word("tip.mechforge.energy") + ", " + now.cooldown / 20 + " " + p.word("stat.mechforge.second");
            wrap(p, p.word("skill.mechforge." + now.id() + ".text") + " (" + price + ")", wide, skill);
        }
        int tall = 8 + about.size() * 10 + (key >= 0 ? 13 + skill.size() * 10 : 0);
        int half = wide / 2 + 6;
        int middle = (left + right) / 2;
        int y = Math.max(top + 2, bottom - 16 - tall);
        raised(p, middle - half, y, middle + half, y + tall, PANEL);
        y += 5;
        for (String line : about) {
            p.text(line, middle - half + 6, y, TEXT);
            y += 10;
        }
        if (key < 0) {
            return;
        }
        y += 2;
        p.text(fit(p, title, wide), middle - half + 6, y, GOOD);
        y += 11;
        for (String line : skill) {
            p.text(line, middle - half + 6, y, DIM);
            y += 10;
        }
    }

    /** Ячейки с ценой: уровня, если мышь на «+», детали под мышью или всей сборки. Чего не хватает, то красное. */
    private void purse(Paint p) {
        int part = told;
        int[] cost;
        String title;
        if (aim >= 0) {
            cost = Price.level(build.level(aim) + 1);
            title = p.word("menu.mechforge.slot" + aim) + " " + build.level(aim) + " > " + (build.level(aim) + 1);
        } else if (part >= 0) {
            boolean mine = (owned & Price.bit(part >> 4, part & 15)) != 0;
            cost = mine ? new int[Price.KINDS] : Price.part(part >> 4, part & 15);
            title = p.word(mine ? "menu.mechforge.mine" : "menu.mechforge.price_part");
        } else {
            cost = Price.cost(build, owned);
            title = p.word("menu.mechforge.price");
        }
        int kinds = 0;
        for (int one : cost) {
            kinds += one > 0 ? 1 : 0;
        }
        if (kinds == 0 && aim < 0 && part < 0) {
            title = p.word("menu.mechforge.paid");
        }
        if (free) {
            title += ": " + p.word("menu.mechforge.free");
        }
        int row = Math.max(1, Math.min(6, (right - left - 12) / 20));
        int lines = (kinds + row - 1) / row;
        title = fit(p, title, right - left - 16);
        int wide = Math.max(p.width(title), Math.min(kinds, row) * 20 - 2) + 8;
        raised(p, left + 3, top + 3, left + 3 + wide, top + 16 + lines * 20 + (lines > 0 ? 1 : 0), PANEL);
        p.text(title, left + 7, top + 6, TEXT);
        int n = 0;
        for (int kind = 0; kind < cost.length; kind++) {
            if (cost[kind] <= 0) {
                continue;
            }
            int x = left + 7 + n % row * 20;
            int y = top + 16 + n / row * 20;
            boolean lack = !free && have[kind] < cost[kind];
            sunk(p, x, y, x + 18, y + 18, lack ? 0xFFB07070 : SLOT);
            p.item(kind, x + 1, y + 1, (lack ? "\u00a7c" : "") + cost[kind]);
            n++;
        }
    }

    static String fit(Paint p, String text, int wide) {
        String cut = text;
        while (cut.length() > 1 && p.width(cut) > wide) {
            cut = cut.substring(0, cut.length() - 1);
        }
        return cut;
    }

    private void head(Paint p, String key, int x0, int x1, int y) {
        p.text(p.word(key), x0 + 5, y + 4, TEXT);
        p.fill(x0 + 4, y + 14, x1 - 4, y + 15, SLOT);
    }

    private void parts(Paint p, int mouseX, int mouseY) {
        int x1 = side;
        raised(p, 4, 2, x1, bottom + 2, PANEL);
        head(p, "menu.mechforge.parts", 4, x1, 6);
        int y = 24;
        int tall = Math.min(34, (bottom - y) / (Build.SLOTS - 1));
        int high = Math.min(12, tall - 12);
        for (int slot = 0; slot < Build.SLOTS; slot++) {
            if (slot == Build.EMPTY) {
                continue;
            }
            // Название слота и детали в одну строку, если влезает. Иначе важнее деталь.
            String slotName = p.word("menu.mechforge.slot" + slot) + ": ";
            String partName = p.word("part.mechforge." + slot + "." + Build.part(slot, build.slot(slot)));
            if (slot == 2 && build.left() != 0) { // руки разные: правая + левая
                partName += " + " + p.word("part.mechforge.2." + Build.part(2, build.leftArm()));
            }
            int shift = p.width(slotName);
            if (shift + p.width(partName) <= x1 - 12) {
                p.text(slotName, 8, y, DIM);
            } else {
                shift = 0;
            }
            p.text(fit(p, partName, x1 - 12), 8 + shift, y, TEXT);
            // Все варианты в ряд: видно весь выбор сразу.
            int now = build.slot(slot);
            int wide = (x1 - 12 - 31) / Build.options(slot);
            for (int option = 0; option < Build.options(slot); option++) {
                int bx = 8 + option * wide;
                boolean on = option == now;
                boolean over = mouseX >= bx && mouseX < bx + wide - 2 && mouseY >= y + 10 && mouseY < y + 10 + high;
                if (over) {
                    told = slot << 4 | option;
                }
                boolean mine = free || (owned & Price.bit(slot, option)) != 0;
                if (on) {
                    sunk(p, bx, y + 10, bx + wide - 2, y + 10 + high, SLOT);
                } else {
                    raised(p, bx, y + 10, bx + wide - 2, y + 10 + high, over ? 0xFFBFCBE0 : BUTTON);
                }
                if (slot == 2 && build.left() != 0 && option == build.leftArm()) { // левая рука: синяя кромка
                    frame(p, bx, y + 10, bx + wide - 2, y + 10 + high, 0xFF2E6FD0);
                }
                if (slot == 7) { // ядро узнают по цвету
                    p.fill(bx + 1, y + 11, bx + 3, y + 9 + high, 0xFF000000 | build.with(7, option).coreColor());
                }
                if ((trophies & Price.bit(slot, option)) != 0) { // трофей: золотая кромка
                    frame(p, bx, y + 10, bx + wide - 2, y + 10 + high, 0xFFF2B632);
                }
                String number = String.valueOf(option + 1);
                p.text(number, bx + (wide - 2 - p.width(number)) / 2, y + 10 + (high - 7) / 2, on ? LIGHT : mine ? TEXT : 0xFF6E6E6E);
                spot(bx, y + 10, bx + wide - 2, y + 10 + high, PART, slot, option);
            }
            level(p, slot, x1 - 31, y + 10, high, mouseX, mouseY);
            y += tall;
        }
    }

    /** Пять делений уровня и кнопка «+». */
    private void level(Paint p, int slot, int x, int y, int high, int mouseX, int mouseY) {
        int level = build.level(slot);
        boolean empty = !build.upgradable(slot) && level < Build.TOP; // «нет» качать нечего
        for (int i = 0; i < Build.TOP; i++) {
            boolean next = aim == slot && i == level;
            p.fill(x + i * 3, y, x + i * 3 + 2, y + high, next ? 0xFF55C860 : i < level && !empty ? 0xFFD0803A : SLOT);
        }
        if (!build.upgradable(slot)) {
            return;
        }
        int bx = x + 17;
        boolean pays = pays(slot);
        boolean over = mouseX >= bx && mouseX < bx + 11 && mouseY >= y && mouseY < y + high;
        raised(p, bx, y, bx + 11, y + high, pays ? over ? 0xFF9BE59F : 0xFF72C878 : BUTTON);
        int middle = y + high / 2;
        int ink = pays ? TEXT : 0xFF7A7A7A;
        p.fill(bx + 3, middle - 1, bx + 8, middle, ink);
        p.fill(bx + 5, middle - 3, bx + 6, middle + 2, ink);
        spot(bx, y, bx + 11, y + high, PLUS, slot, 0);
    }

    private void stats(Paint p) {
        // Мышь на «+»: зелёным показываем, что даст именно этот уровень.
        Build now = build;
        Build was = old;
        if (aim >= 0) {
            old = build;
            build = shown();
        }
        numbers(p);
        build = now;
        old = was;
    }

    private void numbers(Paint p) {
        int x0 = width - side;
        int x1 = width - 4;
        raised(p, x0, 2, x1, bottom + 2, PANEL);
        head(p, "menu.mechforge.stats", x0, x1, 6);
        int y = 25;
        int tall = Math.min(23, (bottom - y) / 12);
        stat(p, x0, x1, y, "health", build.health(), old.health(), 327, String.valueOf(build.health()), true);
        stat(p, x0, x1, y += tall, "armor", build.armorPoints(), old.armorPoints(), 23, String.valueOf(build.armorPoints()), true);
        stat(p, x0, x1, y += tall, "power", build.power(), old.power(), 29, String.valueOf(Math.round(build.power())), true);
        stat(p, x0, x1, y += tall, "gun", build.gun(), old.gun(), 32, String.valueOf(Math.round(build.gun())), true);
        stat(p, x0, x1, y += tall, "tail", build.tailPower(), old.tailPower(), 21, !build.tailed() ? "-" : String.valueOf(Math.round(build.tailPower())), true);
        stat(p, x0, x1, y += tall, "speed", (float) build.run(), (float) old.run(), 0.89F, String.valueOf(Math.round(build.run() * 20)), true);
        stat(p, x0, x1, y += tall, "jump", (float) build.jump(), (float) old.jump(), 1.3F, build.jump() <= 0 ? "-" : String.valueOf(Math.round(build.jump() * build.jump() / 2 / MechTuning.GRAVITY)), true);
        stat(p, x0, x1, y += tall, "radar", build.range(), old.range(), 84, String.valueOf(Math.round(build.range())), true);
        stat(p, x0, x1, y += tall, "weight", build.load(), old.load(), 1.2F, build.weight() + "/" + build.capacity(), false);
        stat(p, x0, x1, y += tall, "energy", build.energy(), old.energy(), 8960, String.valueOf(Math.round(build.energy())), true);
        stat(p, x0, x1, y += tall, "thrift", 1 / build.thrift(), 1 / old.thrift(), 2.2F, Math.round(build.thrift() * 100) + "%", true);
        // Крылья не тянут вес: полоска красная, написано, что только планирует.
        String fly = !build.flies() ? "-" : build.onlyGlides() ? p.word("stat.mechforge.glides") : String.valueOf(Math.round(build.boost() * 20));
        stat(p, x0, x1, y += tall, "flight", (float) build.boost(), (float) old.boost(), 2.25F, fly, true, build.onlyGlides());
    }

    /** Полоска. Зелёное - прибавка против прежней сборки, красное - потеря. more = чем больше, тем лучше. */
    private void stat(Paint p, int x0, int x1, int y, String key, float now, float was, float most, String shown, boolean more) {
        stat(p, x0, x1, y, key, now, was, most, shown, more, !more && now > 1);
    }

    private void stat(Paint p, int x0, int x1, int y, String key, float now, float was, float most, String shown, boolean more, boolean over) {
        int wide = x1 - x0 - 12;
        p.text(fit(p, p.word("stat.mechforge." + key), wide - p.width(shown) - 4), x0 + 6, y, DIM);
        p.text(shown, x1 - 6 - p.width(shown), y, over ? BAD : TEXT);
        int a = Math.round(wide * Math.max(0, Math.min(1, now / most)));
        int b = Math.round(wide * Math.max(0, Math.min(1, was / most)));
        p.fill(x0 + 6, y + 9, x0 + 6 + wide, y + 12, SLOT);
        p.fill(x0 + 6, y + 9, x0 + 6 + Math.min(a, b), y + 12, over ? BAD : BAR);
        if (a > b) {
            p.fill(x0 + 6 + b, y + 9, x0 + 6 + a, y + 12, more ? 0xFF3FA548 : BAD);
        } else if (b > a) {
            p.fill(x0 + 6 + a, y + 9, x0 + 6 + b, y + 12, more ? BAD & 0x90FFFFFF : 0x903FA548);
        }
    }

    private void paints(Paint p, int mouseX, int mouseY) {
        int y0 = bottom + 4;
        raised(p, 4, y0, width - 4, height - 2, PANEL);
        int button = Math.min(120, width / 4);
        int x = 8 + Math.max(p.width(p.word("menu.mechforge.paint0")), Math.max(p.width(p.word("menu.mechforge.paint1")), p.width(p.word("menu.mechforge.paint2")))) + 6;
        int cell = Math.max(6, Math.min(16, (width - x - button - 18) / 16));
        for (int channel = 0; channel < 3; channel++) {
            int y = y0 + 5 + channel * 15;
            p.text(p.word("menu.mechforge.paint" + channel), 8, y + 2, DIM);
            for (int i = 0; i < 16; i++) {
                int color = Build.PAINTS[channel][i];
                int cx = x + i * cell;
                boolean on = build.paint(channel) == color;
                boolean over = mouseX >= cx && mouseX < cx + cell && mouseY >= y && mouseY < y + 13;
                if (on || over) {
                    p.fill(cx - 1, y - 1, cx + cell, y + 13, on ? 0xFFFFFFFF : EDGE);
                }
                p.fill(cx, y, cx + cell - 1, y + 12, light(color, 0));
                p.fill(cx, y, cx + cell - 1, y + 2, light(color, 30));
                spot(cx, y, cx + cell, y + 13, COLOR, channel, i);
            }
        }
        int bx = width - 8 - button;
        int half = (button - 3) / 2;
        // На узком экране слова не влезают: берём короткие.
        String small = p.width(p.word("menu.mechforge.paste")) > half - 6 ? "_short" : "";
        button(p, bx, y0 + 4, width - 8, y0 + 16, "menu.mechforge.random", RANDOM, BUTTON, TEXT, mouseX, mouseY);
        button(p, bx, y0 + 18, bx + half, y0 + 30, "menu.mechforge.copy" + small, TAKE, BUTTON, TEXT, mouseX, mouseY);
        button(p, width - 8 - half, y0 + 18, width - 8, y0 + 30, "menu.mechforge.paste" + small, GIVE, BUTTON, TEXT, mouseX, mouseY);
        button(p, bx, y0 + 33, width - 8, height - 8, "menu.mechforge.build", GO, affords() ? 0xFF72C878 : BUTTON, affords() ? TEXT : 0xFF6E6E6E, mouseX, mouseY);
    }

    private void button(Paint p, int x0, int y0, int x1, int y1, String key, int kind, int color, int ink, int mouseX, int mouseY) {
        boolean over = mouseX >= x0 && mouseX < x1 && mouseY >= y0 && mouseY < y1;
        raised(p, x0, y0, x1, y1, over ? light(color & 0xFFFFFF, 26) : color);
        frame(p, x0 - 1, y0 - 1, x1 + 1, y1 + 1, EDGE);
        String name = fit(p, p.word(key), x1 - x0 - 6);
        p.text(name, (x0 + x1 - p.width(name)) / 2, (y0 + y1) / 2 - 4, ink);
        spot(x0, y0, x1, y1, kind, 0, 0);
    }

    /** Правая кнопка: левая рука отдельно от правой. */
    public boolean left(double x, double y) {
        for (Spot spot : spots) {
            if (spot.has(x, y) && spot.kind == PART && spot.a == 2) {
                build = build.withLeft(spot.b).crowned(trophies);
                return true;
            }
        }
        return false;
    }

    /** Нажали мышью: что изменилось. */
    public int click(double x, double y) {
        for (Spot spot : spots) {
            if (spot.has(x, y)) {
                switch (spot.kind) {
                    case PART -> build = build.with(spot.a, spot.b).crowned(trophies);
                    case COLOR -> build = build.painted(spot.a, Build.PAINTS[spot.a][spot.b]);
                    case RANDOM -> build = new Build(random.nextInt(Build.options(0)), random.nextInt(Build.options(1)), random.nextInt(Build.options(2)), random.nextInt(Build.options(3)),
                            random.nextInt(Build.options(4)), random.nextInt(Build.options(6)), random.nextInt(Build.options(7)), build.levels(),
                            Build.PAINTS[0][random.nextInt(16)], Build.PAINTS[1][random.nextInt(16)], Build.PAINTS[2][random.nextInt(16)]).crowned(trophies);
                    case TAKE -> {
                        return COPY;
                    }
                    case GIVE -> {
                        return PASTE;
                    }
                    case PLUS -> {
                        raised = spot.a;
                        return pays(spot.a) ? RAISE : NOTHING;
                    }
                    default -> {
                        return affords() ? BUILD : NOTHING;
                    }
                }
                return CHANGED;
            }
        }
        return NOTHING;
    }

    public boolean inView(double x, double y) {
        return x >= left && x < right && y >= top && y < bottom;
    }
}
