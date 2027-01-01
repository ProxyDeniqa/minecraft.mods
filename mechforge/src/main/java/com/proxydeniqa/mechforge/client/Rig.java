package com.proxydeniqa.mechforge.client;

/**
 * Рисует детали в своей системе координат, которую можно двигать и поворачивать, как в редакторе моделей.
 * Y вверх, перёд в сторону -Z, X вправо. Не зависит от Minecraft.
 */
public abstract class Rig {
    /** Принимает четырёхугольник: 4 вершины xyz, 4 пары uv (0..1), нормаль, яркость, свечение 0..1 и номер краски. */
    public interface Sink {
        void quad(float[] xyz, float[] uv, float nx, float ny, float nz, float shade, float glow, int paint);
    }

    // kinds > 0 - пластина: у каждой грани свои края, взятые от краёв плитки. Рядом по горизонтали лежит столько её вариантов.
    /** Материал: участок текстуры (в единицах модели) и чем он красится: 0 = своим цветом, 1 = броня, 2 = вставки, 3 = неон, 4 = свет ядра. */
    public record Mat(int u, int v, int w, int h, int paint, float glow, int kinds) {
        Mat(int u, int v, int w, int h, int paint, float glow) {
            this(u, v, w, h, paint, glow, 0);
        }
    }

    /** Сторона текстуры в единицах модели. */
    static final float TEX = 256;
    /** Пикселей текстуры на единицу модели. Единица - это 1/8 блока, поэтому выходит 16 на блок, как в ванили. */
    static final int DENSE = 2;
    static final float RAD = (float) (Math.PI / 180);

    private final Sink sink;

    protected final Sink sink() {
        return sink;
    }

    private final float[] xyz = new float[12];
    private final float[] uv = new float[8];
    private final float[][] stack = new float[32][12];
    private int top;
    /** Порядковый номер детали: от него зависит, какой кусок текстуры ей достанется. */
    private int serial;
    /** Яркость неона и всего остального. */
    public float neon = 1;
    public float shade = 1;
    public float shift;
    /** Насколько далеко смотрят: 0 = вблизи, 1 = пластины без краёв и мелочей, 2 = ещё и без самых мелких граней. */
    public int far;
    /** Прибавка к номеру краски: у чужой детали свои цвета. */
    public int dye;
    /** Чем рисовать броню вместо обычной: ржавчина титана или металл трофея. null = как есть. */
    public Mat coat;
    /** То же для вставок. */
    public Mat lace;
    /** Иней на гранях, которые смотрят вверх: 0 = нет, до половины редкий, дальше густой. */
    public float rime;
    /** Единица модели - 1/16 блока, а у текстуры единица вдвое крупнее. Держит 16 пикселей на блок. */
    private static final float GRAIN = 2;
    private static final Mat RIME = new Mat(40, 32, 8, 16, 0, 0);
    private static final Mat SNOW = new Mat(48, 24, 16, 8, 0, 0);

    protected Rig(Sink sink) {
        this.sink = sink;
        float[] m = stack[0];
        m[0] = m[4] = m[8] = 1;
    }

    public static float sin(float v) {
        return (float) Math.sin(v);
    }

    public static float cos(float v) {
        return (float) Math.cos(v);
    }

    public static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static float clamp01(float v) {
        return Math.max(0, Math.min(1, v));
    }

    public static float smooth(float a, float b, float p) {
        float t = clamp01((p - a) / (b - a));
        return t * t * (3 - 2 * t);
    }

    // ---------- Система координат: три оси (столбцы) и сдвиг ----------

    public final void push() {
        System.arraycopy(stack[top], 0, stack[top + 1], 0, 12);
        top++;
    }

    public final void pop() {
        top--;
    }

    public final void move(float x, float y, float z) {
        float[] m = stack[top];
        for (int i = 0; i < 3; i++) {
            m[9 + i] += m[i] * x + m[3 + i] * y + m[6 + i] * z;
        }
    }

    /** Дальше всё крупнее или мельче в k раз. Пиксели текстуры остаются прежними. */
    public final void size(float k) {
        for (int i = 0; i < 9; i++) {
            stack[top][i] *= k;
        }
    }

    private void spin(int a, int b, float degrees) {
        float[] m = stack[top];
        float c = cos(degrees * RAD);
        float s = sin(degrees * RAD);
        for (int i = 0; i < 3; i++) {
            float p = m[a * 3 + i];
            float q = m[b * 3 + i];
            m[a * 3 + i] = p * c + q * s;
            m[b * 3 + i] = q * c - p * s;
        }
    }

    /** Плюс = перёд поднимается, рука вниз уходит вперёд. */
    public final void turnX(float degrees) {
        spin(1, 2, degrees);
    }

    /** Плюс = влево, если смотреть сверху. */
    public final void turnY(float degrees) {
        spin(2, 0, degrees);
    }

    /** Плюс = рука вниз уходит вправо. */
    public final void turnZ(float degrees) {
        spin(0, 1, degrees);
    }

    public final float[] point(float x, float y, float z) {
        float[] m = stack[top];
        return new float[] {m[0] * x + m[3] * y + m[6] * z + m[9], m[1] * x + m[4] * y + m[7] * z + m[10], m[2] * x + m[5] * y + m[8] * z + m[11]};
    }

    /** Кость от a к b: дальше Y идёт вдоль неё, -Z смотрит в сторону front. Возвращает длину. */
    public final float bone(float[] a, float[] b, float[] front) {
        float[] y = {b[0] - a[0], b[1] - a[1], b[2] - a[2]};
        float length = (float) Math.sqrt(dot(y, y));
        scale(y, 1 / Math.max(1.0E-4F, length));
        float k = dot(front, y);
        float[] z = {-(front[0] - y[0] * k), -(front[1] - y[1] * k), -(front[2] - y[2] * k)};
        scale(z, 1 / Math.max(1.0E-4F, (float) Math.sqrt(dot(z, z))));
        float[] x = {y[1] * z[2] - y[2] * z[1], y[2] * z[0] - y[0] * z[2], y[0] * z[1] - y[1] * z[0]};
        float[] m = stack[top];
        float[] r = new float[12];
        float[][] axes = {x, y, z};
        for (int c = 0; c < 3; c++) {
            for (int i = 0; i < 3; i++) {
                r[c * 3 + i] = m[i] * axes[c][0] + m[3 + i] * axes[c][1] + m[6 + i] * axes[c][2];
            }
        }
        for (int i = 0; i < 3; i++) {
            r[9 + i] = m[i] * a[0] + m[3 + i] * a[1] + m[6 + i] * a[2] + m[9 + i];
        }
        System.arraycopy(r, 0, m, 0, 12);
        return length;
    }

    public static float dot(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static void scale(float[] a, float k) {
        a[0] *= k;
        a[1] *= k;
        a[2] *= k;
    }

    /** Колено между a и b: длины костей la и lb, выгибается в сторону front. */
    public static float[] knee(float[] a, float[] b, float la, float lb, float[] front) {
        float[] d = {b[0] - a[0], b[1] - a[1], b[2] - a[2]};
        float l = Math.max(1.0E-3F, (float) Math.sqrt(dot(d, d)));
        scale(d, 1 / l);
        float far = Math.min(l, la + lb - 0.05F);
        float along = (la * la - lb * lb + far * far) / (2 * far);
        float up = (float) Math.sqrt(Math.max(0, la * la - along * along));
        float k = dot(front, d);
        float[] f = {front[0] - d[0] * k, front[1] - d[1] * k, front[2] - d[2] * k};
        scale(f, 1 / Math.max(1.0E-4F, (float) Math.sqrt(dot(f, f))));
        return new float[] {a[0] + d[0] * along + f[0] * up, a[1] + d[1] * along + f[1] * up, a[2] + d[2] * along + f[2] * up};
    }

    // ---------- Формы ----------

    public final void box(Mat mat, float x0, float y0, float z0, float x1, float y1, float z1) {
        taper(mat, y0, x0, z0, x1, z1, y1, x0, z0, x1, z1);
    }

    /** Брусок одинаковый слева и справа: s = -1 рисует его зеркально. */
    public final void side(Mat mat, int s, float x0, float y0, float z0, float x1, float y1, float z1) {
        box(mat, Math.min(s * x0, s * x1), y0, z0, Math.max(s * x0, s * x1), y1, z1);
    }

    /** То же для скошенного бруска. */
    public final void sideTaper(Mat mat, int s, float y0, float ax0, float az0, float ax1, float az1, float y1, float bx0, float bz0, float bx1, float bz1) {
        taper(mat, y0, Math.min(s * ax0, s * ax1), az0, Math.max(s * ax0, s * ax1), az1, y1, Math.min(s * bx0, s * bx1), bz0, Math.max(s * bx0, s * bx1), bz1);
    }

    /** Скошенный брусок: прямоугольник a на высоте y0 переходит в прямоугольник b на высоте y1. */
    public final void taper(Mat mat, float y0, float ax0, float az0, float ax1, float az1, float y1, float bx0, float bz0, float bx1, float bz1) {
        serial++;
        mat = mat.paint == 1 && coat != null ? coat : mat.paint == 2 && lace != null ? lace : mat;
        float[] a = point(ax0, y0, az0);
        float[] b = point(ax1, y0, az0);
        float[] c = point(ax1, y0, az1);
        float[] d = point(ax0, y0, az1);
        float[] e = point(bx0, y1, bz0);
        float[] f = point(bx1, y1, bz0);
        float[] g = point(bx1, y1, bz1);
        float[] h = point(bx0, y1, bz1);
        face(mat, e, f, b, a, 0); // перёд
        face(mat, g, h, d, c, 1); // зад
        face(mat, f, g, c, b, 2); // право
        face(mat, h, e, a, d, 3); // лево
        face(mat, h, g, f, e, 4); // верх
        face(mat, a, b, c, d, 5); // низ
    }

    /** Многогранник вдоль Y: колёса, шарниры, сопла, купола. */
    public final void prism(Mat mat, float y0, float y1, float r0, float r1, int sides) {
        sides = far > 1 ? Math.min(5, sides) : far > 0 ? Math.min(6, sides) : sides;
        serial++;
        mat = mat.paint == 1 && coat != null ? coat : mat.paint == 2 && lace != null ? lace : mat;
        float[][] low = new float[sides][];
        float[][] high = new float[sides][];
        for (int i = 0; i < sides; i++) {
            float a = (i + 0.5F) * 2 * (float) Math.PI / sides;
            low[i] = point(cos(a) * r0, y0, sin(a) * r0);
            high[i] = point(cos(a) * r1, y1, sin(a) * r1);
        }
        for (int i = 0; i < sides; i++) {
            int j = (i + 1) % sides;
            face(mat, high[i], high[j], low[j], low[i], i);
        }
        for (int i = 1; i < sides - 1; i += 2) { // крышки из четырёхугольников
            int j = Math.min(i + 2, sides);
            if (r1 > 0.05F) {
                face(mat, high[0], high[j % sides], high[i + 1], high[i], 6);
            }
            if (r0 > 0.05F) {
                face(mat, low[0], low[i], low[i + 1], low[j % sides], 7);
            }
        }
    }

    /** Грань a-b сверху, d-c снизу. Большие грани режет на куски, чтобы пиксели были одного размера. */
    private void face(Mat mat, float[] a, float[] b, float[] c, float[] d, int number) {
        float wide = Math.max(dist(a, b), dist(d, c));
        float high = Math.max(dist(a, d), dist(b, c));
        float ex = c[0] - a[0];
        float ey = c[1] - a[1];
        float ez = c[2] - a[2];
        float fx = d[0] - b[0];
        float fy = d[1] - b[1];
        float fz = d[2] - b[2];
        float nx = ey * fz - ez * fy;
        float ny = ez * fx - ex * fz;
        float nz = ex * fy - ey * fx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        float area = wide * high;
        wide /= GRAIN;
        high /= GRAIN;
        if (l < 1.0E-3F || far > 0 && wide < 0.9F * far * far && high < 0.9F * far * far && mat.glow < 0.4F) {
            return;
        }
        if (far == 0 && rime > 0.12F && ny / l > 0.6F && mat.glow < 0.4F && mat != RIME && mat != SNOW && wide > 1.5F && high > 1.5F && l / area > 0.5F) {
            float up = 0.14F / l;
            float[][] top = new float[4][];
            float[][] low = {a, b, c, d};
            for (int i = 0; i < 4; i++) {
                top[i] = new float[] {low[i][0] + nx * up, low[i][1] + ny * up, low[i][2] + nz * up};
            }
            face(rime > 0.5F ? SNOW : RIME, top[0], top[1], top[2], top[3], number);
        }
        int columns = Math.max(1, (int) Math.ceil(wide / mat.w - 0.01F));
        int rows = Math.max(1, (int) Math.ceil(high / mat.h - 0.01F));
        float uw = fit(wide / columns, mat.w);
        float vh = fit(high / rows, mat.h);
        int mixed = serial * 31 + number * 17;
        float u = mat.u + Math.floorMod(mixed * 7, Math.round((mat.w - uw) * DENSE) + 1) / (float) DENSE;
        float v = mat.v + Math.floorMod(mixed * 5 + Math.round(shift * DENSE), Math.round((mat.h - vh) * DENSE) + 1) / (float) DENSE;
        float light = mat.paint >= 3 ? neon * shade : shade;
        if (mat.kinds > 0) {
            panel(mat, a, b, c, d, wide, high, nx / l, ny / l, nz / l, light, Math.min(wide, high) < SMALL ? 0 : Math.floorMod(serial * 7 + number * 3 + serial / 5, mat.kinds));
            return;
        }
        for (int i = 0; i < columns; i++) {
            for (int j = 0; j < rows; j++) {
                corner(0, a, b, c, d, i / (float) columns, j / (float) rows, u, v);
                corner(1, a, b, c, d, (i + 1) / (float) columns, j / (float) rows, u + uw, v);
                corner(2, a, b, c, d, (i + 1) / (float) columns, (j + 1) / (float) rows, u + uw, v + vh);
                corner(3, a, b, c, d, i / (float) columns, (j + 1) / (float) rows, u, v + vh);
                sink.quad(xyz, uv, nx / l, ny / l, nz / l, light, mat.glow * (mat.paint >= 3 ? clamp01(neon) : 1), mat.paint > 0 ? mat.paint + dye : 0);
            }
        }
    }

    /** Короче этого грань не делится: на ней видно только один край. */
    private static final float NARROW = 3;
    /** На грани уже этого заклёпки и решётки рябят: берётся чистый вариант, он первый. */
    private static final float SMALL = 4.2F;

    /** Пластина: левые куски берут левый край плитки, правые правый, так же верх и низ. Поэтому блик, тень и заклёпки всегда на своих местах. */
    private void panel(Mat mat, float[] a, float[] b, float[] c, float[] d, float wide, float high, float nx, float ny, float nz, float light, int kind) {
        int columns = far > 0 ? Math.max(1, (int) Math.ceil(wide / mat.w - 0.01F)) : pieces(wide, mat.w);
        int rows = far > 0 ? Math.max(1, (int) Math.ceil(high / mat.h - 0.01F)) : pieces(high, mat.h);
        int across = pixels(wide, columns * mat.w);
        int down = pixels(high, rows * mat.h);
        for (int i = 0; i < columns; i++) {
            int left = across * i / columns; // режем по целым пикселям: все остаются одного размера
            int right = across * (i + 1) / columns;
            float uw = (right - left) / (float) DENSE;
            float u = mat.u + kind * mat.w + (i > 0 && i == columns - 1 ? mat.w - uw : 0);
            for (int j = 0; j < rows; j++) {
                int top = down * j / rows;
                int low = down * (j + 1) / rows;
                float vh = (low - top) / (float) DENSE;
                float v = mat.v + (j > 0 && j == rows - 1 ? mat.h - vh : 0);
                corner(0, a, b, c, d, left / (float) across, top / (float) down, u, v);
                corner(1, a, b, c, d, right / (float) across, top / (float) down, u + uw, v);
                corner(2, a, b, c, d, right / (float) across, low / (float) down, u + uw, v + vh);
                corner(3, a, b, c, d, left / (float) across, low / (float) down, u, v + vh);
                sink.quad(xyz, uv, nx, ny, nz, light, mat.glow, mat.paint > 0 ? mat.paint + dye : 0);
            }
        }
    }

    /** Сколько пикселей текстуры ложится на длину. */
    private static int pixels(float size, int most) {
        return Math.max(1, Math.min(most * DENSE, (int) Math.ceil(size * DENSE - 0.1F)));
    }

    private static int pieces(float size, int most) {
        return size < NARROW ? 1 : Math.max(2, (int) Math.ceil(size / most - 0.01F));
    }

    /** Сколько текстуры берёт кусок грани такой длины: целое число пикселей, чтобы они не растягивались. */
    private static float fit(float size, int most) {
        return Math.max(1F / DENSE, Math.min(most, (float) Math.ceil(size * DENSE - 0.1F) / DENSE));
    }

    /** Лежачая картинка целиком: верх картинки в сторону -Z. */
    public final void panel(Mat mat, float x0, float y, float z0, float x1, float z1) {
        float[] a = point(x0, y, z0);
        float[] b = point(x1, y, z0);
        float[] c = point(x1, y, z1);
        float[] d = point(x0, y, z1);
        float[] m = stack[top];
        corner(0, a, b, c, d, 0, 0, mat.u, mat.v);
        corner(1, a, b, c, d, 1, 0, mat.u + mat.w, mat.v);
        corner(2, a, b, c, d, 1, 1, mat.u + mat.w, mat.v + mat.h);
        corner(3, a, b, c, d, 0, 1, mat.u, mat.v + mat.h);
        sink.quad(xyz, uv, m[3], m[4], m[5], mat.paint == 3 ? neon * shade : shade, mat.glow, mat.paint);
    }

    private void corner(int i, float[] a, float[] b, float[] c, float[] d, float s, float t, float u, float v) {
        for (int k = 0; k < 3; k++) {
            xyz[i * 3 + k] = mix(mix(a[k], b[k], s), mix(d[k], c[k], s), t);
        }
        // Чуть внутрь пикселя, чтобы не зацепить соседний материал.
        uv[i * 2] = (u + (i == 0 || i == 3 ? 0.02F : -0.02F)) / TEX;
        uv[i * 2 + 1] = (v + (i < 2 ? 0.02F : -0.02F)) / TEX;
    }

    private static float dist(float[] a, float[] b) {
        float x = a[0] - b[0];
        float y = a[1] - b[1];
        float z = a[2] - b[2];
        return (float) Math.sqrt(x * x + y * y + z * z);
    }
}
