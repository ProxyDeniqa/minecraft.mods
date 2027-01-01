package com.proxydeniqa.mechforge;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Код сборки: EXO-XXXXXX-XXXXXX. В нём детали и краски, а уровней нет: их каждый качает сам. Не зависит от Minecraft.
 * 32 бита деталей, 12 бит красок, 4 бита левой руки и 12 бит проверки: опечатку код замечает.
 * Коды до 2.0 начинались с MECH и бывали трёх видов. Их только читаем, детали переводит Legacy.
 */
public final class BuildCode {
    public static final int NONE = 0;
    public static final int GOOD = 1;
    /** Код верный, но в нём есть деталь, которой в этой версии мода нет. */
    public static final int NEWER = 2;

    /** Что нашлось в тексте. build есть только у GOOD. */
    public record Found(int state, Build build) {}

    /** Без I, L, O и U: их путают с цифрами и друг с другом. */
    private static final String LETTERS = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
    /** Русские буквы, которые выглядят как латинские: код могли набрать не в той раскладке. */
    private static final String RUSSIAN = "АВЕКМНОРСТХ";
    private static final String LATIN = "ABEKMHOPCTX";
    private static final Pattern SHAPE = Pattern.compile("(?<![0-9A-Z])EX[O0]2[\\s_\\-\u2010-\u2015]{0,3}((?:[0-9A-Z][\\s_\\-\u2010-\u2015]?){11}[0-9A-Z])(?![0-9A-Z])");
    // Из 2.0 и 2.1: та же запись, но спина и хвост отдельно.
    private static final Pattern EXO_SHAPE = Pattern.compile(SHAPE.pattern().replace("]2[", "]["));
    // До 2.0: короткий, с ядром не Импульс и с разными руками.
    private static final Pattern OLD_SHAPE = Pattern.compile("(?<![0-9A-Z])MECH[\\s_\\-\u2010-\u2015]{0,3}((?:[0-9A-Z][\\s_\\-\u2010-\u2015]?){9}[0-9A-Z])(?![0-9A-Z])");
    private static final Pattern LONG_SHAPE = Pattern.compile(OLD_SHAPE.pattern().replace("{9}", "{11}"));
    private static final Pattern LEFT_SHAPE = Pattern.compile(LONG_SHAPE.pattern().replace("MECH", "MECH[L1]"));
    private static final long BIG_MASK = (1L << 48) - 1;
    private static final long LONG_MASK = (1L << 44) - 1;
    private static final int LONGEST = 4000;

    public static String of(Build build) {
        long bits = build.parts() & 0xFFFFFFFFL;
        for (int channel = 0; channel < 3; channel++) {
            bits |= (long) nearest(channel, build.paint(channel)) << 32 + channel * 4;
        }
        bits |= (long) build.left() << 44;
        int check = newCheck(bits);
        // Перемешиваем, чтобы у похожих сборок коды были разными.
        return letters((bits ^ newMask(check)) << 12 | check);
    }

    /** Две группы букв через дефис. */
    private static String letters(long all) {
        StringBuilder out = new StringBuilder("EXO2");
        for (int i = 11; i >= 0; i--) {
            if ((i + 1) % 6 == 0) {
                out.append('-');
            }
            out.append(LETTERS.charAt((int) (all >> i * 5 & 31)));
        }
        return out.toString();
    }

    /** Ищет код в любом тексте: можно вставить всё сообщение из чата. */
    public static Found read(String text) {
        String clean = latin(text.length() > LONGEST ? text.substring(0, LONGEST) : text);
        for (Pattern shape : new Pattern[] {SHAPE, EXO_SHAPE, LEFT_SHAPE, LONG_SHAPE, OLD_SHAPE}) {
            Matcher matcher = shape.matcher(clean);
            while (matcher.find()) {
                String letters = matcher.group(1).replaceAll("[^0-9A-Z]", "").replace('O', '0').replace('I', '1').replace('L', '1');
                Found found = shape == SHAPE || shape == EXO_SHAPE ? decode(letters, shape == EXO_SHAPE) : old(letters, shape == LEFT_SHAPE);
                if (found.state != NONE) {
                    return found;
                }
            }
        }
        return new Found(NONE, null);
    }

    /** Похоже ли на начало кода: пока его набирают в поле имени, имя робота не трогаем. */
    public static boolean begins(String text) {
        return latin(text).startsWith("EXO-") || latin(text).startsWith("EXO2-") || latin(text).startsWith("MECH-") || latin(text).startsWith("MECHL-");
    }

    private static String latin(String text) {
        StringBuilder out = new StringBuilder(text.toUpperCase(Locale.ROOT));
        for (int i = 0; i < out.length(); i++) {
            int at = RUSSIAN.indexOf(out.charAt(i));
            if (at >= 0) {
                out.setCharAt(i, LATIN.charAt(at));
            }
        }
        return out.toString();
    }

    /** Буквы числом, -1 = есть лишняя. */
    private static long number(String letters) {
        long all = 0;
        for (int i = 0; i < letters.length(); i++) {
            int value = LETTERS.indexOf(letters.charAt(i));
            if (value < 0) {
                return -1;
            }
            all = all << 5 | value;
        }
        return all;
    }

    private static Found decode(String letters, boolean before) {
        long all = number(letters);
        int check = (int) (all & 4095);
        long bits = all >> 12 ^ (before ? exoMask(check) : newMask(check));
        if (all < 0 || (before ? exoCheck(bits) : newCheck(bits)) != check) {
            return new Found(NONE, null);
        }
        int parts = (int) bits;
        if (before) {
            if (!Legacy.known2(parts)) {
                return new Found(NEWER, null);
            }
            parts = Legacy.parts2(parts, false);
        }
        for (int slot = 0; slot < Build.SLOTS; slot++) {
            if ((parts >> slot * 4 & 15) >= Build.options(slot)) {
                return new Found(NEWER, null);
            }
        }
        return found(parts, (int) (bits >> 32 & 4095), (int) (bits >> 44 & 15));
    }

    /** Код до 2.0. */
    private static Found old(String letters, boolean sided) {
        long all = number(letters);
        boolean big = letters.length() == 12;
        int check = (int) (all & (sided ? 4095 : big ? 65535 : 1023));
        long bits = sided ? all >> 12 ^ leftMask(check) : big ? all >> 16 ^ longMask(check) : all >> 10 ^ mask(check);
        if (all < 0 || (sided ? leftCheck(bits) : big ? longCheck(bits) : check(bits)) != check) {
            return new Found(NONE, null);
        }
        int parts = (int) (bits & 0xFFFFFFF) | (big ? (int) (bits >> 40 & 15) << 28 : 0);
        return Legacy.known(parts) ? found(Legacy.parts2(Legacy.parts(parts), false), (int) (bits >> 28 & 4095), sided ? (int) (bits >> 44 & 15) : 0) : new Found(NEWER, null);
    }

    private static Found found(int parts, int paints, int left) {
        return left > Build.options(2) ? new Found(NEWER, null)
                : new Found(GOOD, Build.of(parts, 0, Build.PAINTS[0][paints & 15], Build.PAINTS[1][paints >> 4 & 15], Build.PAINTS[2][paints >> 8 & 15], left));
    }

    private static int nearest(int channel, int color) {
        int best = 0;
        int least = Integer.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            int paint = Build.PAINTS[channel][i];
            int far = 0;
            for (int shift = 0; shift <= 16; shift += 8) {
                int d = (paint >> shift & 255) - (color >> shift & 255);
                far += d * d;
            }
            if (far < least) {
                least = far;
                best = i;
            }
        }
        return best;
    }

    private static long mix(long value) {
        value = (value ^ value >>> 30) * 0xBF58476D1CE4E5B9L;
        value = (value ^ value >>> 27) * 0x94D049BB133111EBL;
        return value ^ value >>> 31;
    }

    private static int newCheck(long bits) {
        return (int) (mix(bits + 0x45584F33) >>> 52);
    }

    private static long newMask(int check) {
        return mix(check + 0x510E527FADE682D1L) & BIG_MASK;
    }

    // Проверки старых кодов.

    private static int exoCheck(long bits) {
        return (int) (mix(bits + 0x45584F32) >>> 52);
    }

    private static long exoMask(int check) {
        return mix(check + 0x3C6EF372FE94F82BL) & BIG_MASK;
    }

    private static int check(long bits) {
        return (int) (mix(bits + 0x4D454348) >>> 54);
    }

    private static long mask(int check) {
        return mix(check + 0x9E3779B97F4A7C15L) >>> 24;
    }

    private static int longCheck(long bits) {
        return (int) (mix(bits + 0x434F5245) >>> 48);
    }

    private static long longMask(int check) {
        return mix(check + 0x7F4A7C159E3779B9L) & LONG_MASK;
    }

    private static int leftCheck(long bits) {
        return (int) (mix(bits + 0x4C454654) >>> 52);
    }

    private static long leftMask(int check) {
        return mix(check + 0x1B873593CC9E2D51L) & BIG_MASK;
    }

    private BuildCode() {}
}
