package com.proxydeniqa.deepwell.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Тело зверя из файла assets/deepwell/bodies/имя.json. Меры в единицах модели: 1 = 1/8 блока, Y вверх, перёд -Z.
 * Новый зверь = новый файл и текстура, код анимации общий. Не зависит от Minecraft.
 */
public final class Anatomy {
    /** Нога: где крепится бедро, длины костей, куда гнётся колено (-1 вперёд, 1 назад), в какой паре шагает. */
    public record Leg(float x, float y, float z, float up, float low, float knee, int beat) {}

    /** Скошенный брусок: прямоугольник a (x0 z0 x1 z1) на высоте y0 переходит в c на высоте y1. mirror рисует его и слева. */
    public record Piece(String bone, String mat, float y0, float y1, float[] a, float[] c, boolean mirror, boolean breath) {}

    /** glow - светится сам, kinds - пластины с краями: столько вариантов плитки лежит в ряд. */
    public record Skin(int u, int v, int w, int h, float glow, int kinds) {}

    /** Высота спины над землёй. */
    public float stand;
    /** Насколько припадает к земле, когда крадётся или спит. */
    public float low;
    public float chestZ;
    public float[] neck = new float[3];
    public float neckLong;
    /** Наклон шеи в покое. */
    public float neckRest;
    public float[] jaw = new float[3];
    public float[] ear = new float[3];
    public float[] tail = new float[3];
    public int tails;
    public float tailLong;
    public float tailRest;
    /** Длина выпада и насколько широко открывается пасть. */
    public float lunge;
    public float gape;
    /** Наибольший шаг в блоках. */
    public float stride;
    public Leg[] legs = {};
    public final List<Piece> pieces = new ArrayList<>();
    public final Map<String, Skin> skins = new HashMap<>();

    public static float[] floats(List<?> list) {
        float[] out = new float[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = ((Number) list.get(i)).floatValue();
        }
        return out;
    }

    private static float f(Map<?, ?> map, String key, float or) {
        return map.get(key) instanceof Number n ? n.floatValue() : or;
    }

    /** map - обычный JSON, разобранный в Map и List. */
    public static Anatomy read(Map<?, ?> map) {
        Anatomy a = new Anatomy();
        a.stand = f(map, "stand", 8);
        a.low = f(map, "low", 4);
        a.chestZ = f(map, "chest", -3);
        a.neck = floats((List<?>) map.get("neck"));
        a.neckLong = f(map, "neck_length", 3);
        a.neckRest = f(map, "neck_rest", 0);
        a.jaw = floats((List<?>) map.get("jaw"));
        a.ear = floats((List<?>) map.get("ear"));
        a.tail = floats((List<?>) map.get("tail"));
        a.tails = (int) f(map, "tail_bones", 0);
        a.tailLong = f(map, "tail_length", 3);
        a.tailRest = f(map, "tail_rest", -15);
        a.lunge = f(map, "lunge", 5);
        a.gape = f(map, "gape", 35);
        a.stride = f(map, "stride", 0.6F);
        List<Leg> legs = new ArrayList<>();
        for (Object one : (List<?>) map.get("legs")) {
            Map<?, ?> leg = (Map<?, ?>) one;
            float[] at = floats((List<?>) leg.get("at"));
            for (int s = -1; s <= 1; s += 2) { // записана одна сторона, вторая зеркальная
                legs.add(new Leg(at[0] * s, at[1], at[2], f(leg, "upper", 4), f(leg, "lower", 4), f(leg, "knee", -1), ((int) f(leg, "beat", 0) + (s > 0 ? 1 : 0)) % 2));
            }
        }
        a.legs = legs.toArray(Leg[]::new);
        for (Map.Entry<?, ?> one : ((Map<?, ?>) map.get("skins")).entrySet()) {
            float[] v = floats((List<?>) one.getValue());
            a.skins.put((String) one.getKey(), new Skin((int) v[0], (int) v[1], (int) v[2], (int) v[3], v.length > 4 ? v[4] : 0, v.length > 5 ? (int) v[5] : 0));
        }
        for (Object one : (List<?>) map.get("pieces")) {
            Map<?, ?> p = (Map<?, ?>) one;
            float[] y = floats((List<?>) p.get("y"));
            float[] low = floats((List<?>) p.get("a"));
            float[] high = p.get("c") instanceof List<?> c ? floats(c) : low;
            a.pieces.add(new Piece((String) p.get("bone"), (String) p.get("skin"), y[0], y[1], low, high, Boolean.TRUE.equals(p.get("mirror")), Boolean.TRUE.equals(p.get("breath"))));
        }
        return a;
    }
}
