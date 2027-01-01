package com.proxydeniqa.mechforge.client.fx;

/** Трос или цепь: провисает, хлещет, цепляется за блоки, натягивается. Гарпун-кулак, захваты, паутина. Не зависит от Minecraft. */
public final class Cable {
    public final double[][] at;
    private final double[][] was;
    private final double[][] shown;
    /** Полная длина в блоках: можно менять на ходу, так трос выбирают лебёдкой. */
    public double length;

    public Cable(int points, double[] from, double[] to, double length) {
        at = new double[points][];
        was = new double[points][];
        shown = new double[points][];
        this.length = length;
        for (int i = 0; i < points; i++) {
            double t = i / (points - 1.0);
            at[i] = new double[] {from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t, from[2] + (to[2] - from[2]) * t};
            was[i] = at[i].clone();
            shown[i] = at[i].clone();
        }
    }

    /** from и to держат концы. to = null: конец свободен и болтается. */
    public void tick(double[] from, double[] to, Chips.Solid solid) {
        int n = at.length;
        for (int i = 0; i < n; i++) {
            System.arraycopy(at[i], 0, shown[i], 0, 3);
            for (int k = 0; k < 3; k++) {
                double v = (at[i][k] - was[i][k]) * 0.97;
                was[i][k] = at[i][k];
                at[i][k] += v - (k == 1 ? Bodies.GRAVITY * 0.7 : 0);
            }
        }
        double part = length / (n - 1);
        for (int pass = 0; pass < 24; pass++) {
            pin(0, from);
            if (to != null) {
                pin(n - 1, to);
            }
            for (int i = 0; i < n - 1; i++) {
                double[] a = at[i];
                double[] b = at[i + 1];
                double x = b[0] - a[0];
                double y = b[1] - a[1];
                double z = b[2] - a[2];
                double l = Math.max(1e-6, Math.sqrt(x * x + y * y + z * z));
                if (l <= part) {
                    continue; // трос не толкает, только тянет
                }
                double k = (l - part) / l * 0.5;
                a[0] += x * k;
                a[1] += y * k;
                a[2] += z * k;
                b[0] -= x * k;
                b[1] -= y * k;
                b[2] -= z * k;
            }
        }
        for (int i = 1; i < n - 1; i++) {
            double[] p = at[i];
            if (solid.at(p[0], p[1], p[2])) {
                double top = Math.floor(p[1]) + 1;
                if (!solid.at(p[0], top + 0.01, p[2])) {
                    p[1] = top + 0.02;
                } else {
                    System.arraycopy(was[i], 0, p, 0, 3);
                }
                // Трение о землю.
                was[i][0] += (p[0] - was[i][0]) * 0.6;
                was[i][2] += (p[2] - was[i][2]) * 0.6;
            }
        }
        pin(0, from);
        if (to != null) {
            pin(n - 1, to);
        }
    }

    private void pin(int i, double[] to) {
        System.arraycopy(to, 0, at[i], 0, 3);
    }

    /** Насколько натянут: 0 провис, 1 струна. */
    public double tension() {
        double[] a = at[0];
        double[] b = at[at.length - 1];
        double x = b[0] - a[0];
        double y = b[1] - a[1];
        double z = b[2] - a[2];
        return Math.min(1, Math.sqrt(x * x + y * y + z * z) / Math.max(0.01, length));
    }

    public double[] point(int i, float t) {
        double[] p = new double[3];
        for (int k = 0; k < 3; k++) {
            p[k] = shown[i][k] + (at[i][k] - shown[i][k]) * t;
        }
        return p;
    }
}
