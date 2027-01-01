package com.proxydeniqa.mechforge;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Числа деталей и приёмов, которые можно менять файлами, без кода. Не зависит от Minecraft.
 * Ключи: "arms.fists.damage", "arms.fists.price", "skill.harpoon.cost". Чего в файлах нет, то остаётся как в Build, Skill и Price.
 * Сервер читает файлы и шлёт клиентам только отличия: ходит робот у клиента, числа обязаны совпадать.
 */
public final class Numbers {
    public static final String[] SLOTS = {"head", "torso", "arms", "legs", "back", "", "motor", "core"};
    /** Размеры, время удара и высота ног сюда не входят: они завязаны на модель и анимацию. */
    private static final Set<String> FREE = Set.of("health", "weight", "range", "armor", "damage", "reach", "walk", "run", "jump", "capacity", "step", "lift",
            "cruise", "boost", "climb", "sink", "cruiseCost", "climbCost", "hoverCost", "energy", "thrift");
    private static final Map<String, String> DEFAULTS = read();
    /** Растёт с каждой переменой: роботы по ней узнают, что пора пересчитать прочность. */
    private static int version;

    private static Enum<?>[] parts(int slot) {
        return switch (slot) {
            case 0 -> Build.Head.values();
            case 1 -> Build.Torso.values();
            case 2 -> Build.Arms.values();
            case 3 -> Build.Legs.values();
            case 4 -> Build.Back.values();
            case Build.EMPTY -> new Enum<?>[0];
            case 6 -> Build.Motor.values();
            default -> Build.Core.values();
        };
    }

    private static List<Field> fields(Enum<?> part) {
        List<Field> all = new ArrayList<>();
        for (Field field : part.getDeclaringClass().getDeclaredFields()) {
            if (FREE.contains(field.getName()) && field.getType().isPrimitive()) {
                all.add(field);
            }
        }
        return all;
    }

    private static String text(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(Math.round(value * 100000) / 100000.0);
    }

    /** Все нынешние числа. */
    public static Map<String, String> read() {
        Map<String, String> all = new TreeMap<>();
        try {
            for (int slot = 0; slot < SLOTS.length; slot++) {
                for (Enum<?> part : parts(slot)) {
                    String name = SLOTS[slot] + "." + part.name().toLowerCase(Locale.ROOT) + ".";
                    for (Field field : fields(part)) {
                        all.put(name + field.getName(), text(((Number) field.get(part)).doubleValue()));
                    }
                    all.put(name + "price", price(Price.pairs(slot, part.ordinal())));
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        for (Skill skill : Skill.values()) {
            all.put("skill." + skill.id() + ".cost", text(skill.cost));
            all.put("skill." + skill.id() + ".cooldown", text(skill.cooldown));
            all.put("skill." + skill.id() + ".power", text(skill.power));
        }
        return all;
    }

    /** "iron*10+copper*8", пустая строка = даром. */
    private static String price(int[] pairs) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < pairs.length; i += 2) {
            out.append(i > 0 ? "+" : "").append(Price.NAMES[pairs[i]]).append('*').append(pairs[i + 1]);
        }
        return out.toString();
    }

    public static Map<String, String> defaults() {
        return DEFAULTS;
    }

    public static int version() {
        return version;
    }

    /** Ставит числа заново: сначала запасные, потом эти. Возвращает строки, которые не подошли, для журнала. */
    public static synchronized List<String> apply(Map<String, String> values) {
        List<String> bad = new ArrayList<>();
        DEFAULTS.forEach((key, value) -> set(key, value, value));
        values.forEach((key, value) -> {
            String base = DEFAULTS.get(key);
            if (base == null || !set(key, value, base)) {
                bad.add(key + " = " + value);
            }
        });
        version++;
        return bad;
    }

    private static boolean set(String key, String value, String base) {
        String[] path = key.split("\\.");
        try {
            if (path[0].equals("skill")) {
                Skill skill = Skill.valueOf(path[1].toUpperCase(Locale.ROOT));
                double number = number(value, base);
                switch (path[2]) {
                    case "cost" -> skill.cost = (float) number;
                    case "cooldown" -> skill.cooldown = Math.max(skill.busy, (int) Math.round(number));
                    default -> skill.power = (float) number;
                }
                return true;
            }
            int slot = List.of(SLOTS).indexOf(path[0]);
            for (Enum<?> part : parts(slot)) {
                if (!part.name().equalsIgnoreCase(path[1])) {
                    continue;
                }
                if (path[2].equals("price")) {
                    Price.set(slot, part.ordinal(), pairs(value));
                    return true;
                }
                Field field = part.getDeclaringClass().getDeclaredField(path[2]);
                double number = number(value, base);
                if (field.getType() == int.class) {
                    field.setInt(part, (int) Math.round(number));
                } else if (field.getType() == float.class) {
                    field.setFloat(part, (float) number);
                } else {
                    field.setDouble(part, number);
                }
                return true;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
        return false;
    }

    /** Опечатка в файле не должна ронять сервер: число не дальше чем в 10 раз от запасного. Где запасное ноль, там ноль и остаётся. */
    private static double number(String value, String base) {
        double number = Double.parseDouble(value);
        double usual = Double.parseDouble(base);
        if (!Double.isFinite(number)) {
            throw new NumberFormatException(value);
        }
        return Math.max(usual / 10, Math.min(usual * 10, number));
    }

    private static int[] pairs(String value) {
        if (value.isEmpty()) {
            return new int[0];
        }
        String[] all = value.split("\\+");
        int[] pairs = new int[all.length * 2];
        for (int i = 0; i < all.length; i++) {
            String[] one = all[i].split("\\*");
            pairs[i * 2] = List.of(Price.NAMES).indexOf(one[0]);
            pairs[i * 2 + 1] = Math.max(1, Math.min(999, Integer.parseInt(one[1])));
            if (pairs[i * 2] < 0) {
                throw new IllegalArgumentException(one[0]);
            }
        }
        return pairs;
    }

    /** Только отличия от запасных чисел, одной строкой: так они уходят клиенту. */
    public static String pack() {
        StringBuilder out = new StringBuilder();
        read().forEach((key, value) -> {
            if (!value.equals(DEFAULTS.get(key))) {
                out.append(key).append('=').append(value).append(';');
            }
        });
        return out.toString();
    }

    public static void unpack(String packed) {
        Map<String, String> values = new TreeMap<>();
        for (String one : packed.split(";")) {
            int at = one.indexOf('=');
            if (at > 0) {
                values.put(one.substring(0, at), one.substring(at + 1));
            }
        }
        apply(values);
    }

    private Numbers() {}
}
