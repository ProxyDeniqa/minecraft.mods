package com.proxydeniqa.heaventails;

/**
 * Расчёт парения. Держит высоту вокруг «якоря», а взмахи слегка подбрасывают вверх и дают просесть.
 * Не зависит от Minecraft.
 */
public final class HoverController {
    private double anchorY;
    private double climb;
    private double carry;
    private double sway = 1;
    private double vx;
    private double vy;
    private double vz;

    /** Начинает парение с текущей скорости: крылья гасят её, а не останавливают мгновенно. */
    public void start(double y, double motionX, double motionY, double motionZ, double hop) {
        anchorY = y + hop;
        climb = 0;
        carry = clamp(motionY, -1.0, 0.6);
        sway = 1;
        vx = motionX;
        vz = motionZ;
    }

    /** Если упёрлись в стену, скорость берётся из игры, чтобы не «толкать» блок. */
    public void hitWall(double motionX, double motionZ) {
        vx = motionX;
        vz = motionZ;
    }

    /**
     * Один тик.
     *
     * @param wave положение тела от взмаха, -1..1
     */
    public void step(double y, double forward, double strafe, float yaw, boolean up, boolean down,
            boolean steady, double wave) {
        double length = Math.sqrt(forward * forward + strafe * strafe);
        double scale = FlightTuning.HOVER_SPEED / Math.max(1, length);
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        double wantX = (strafe * cos - forward * sin) * scale;
        double wantZ = (forward * cos + strafe * sin) * scale;
        // На большой скорости тормозим плавно, на малой останавливаемся чётко, чтобы удобно строить.
        double grip = Math.hypot(vx, vz) > 0.45 ? 0.16 : 0.35;
        vx = settle(vx + (wantX - vx) * grip);
        vz = settle(vz + (wantZ - vz) * grip);

        double wantClimb = up == down ? 0 : up ? FlightTuning.HOVER_CLIMB : -FlightTuning.HOVER_CLIMB;
        climb = settle(climb + (wantClimb - climb) * 0.4);
        carry = settle(carry * 0.72);
        anchorY += climb + carry;
        double slack = 0.6 + Math.abs(carry) * 3;
        anchorY = clamp(anchorY, y - slack, y + slack);

        sway += ((steady ? FlightTuning.HOVER_STEADY : 1) - sway) * 0.3;
        double goal = anchorY + wave * FlightTuning.HOVER_BOB * sway;
        vy = clamp((goal - y) * 0.6, -1.0, 0.7);
    }

    public double vx() {
        return vx;
    }

    public double vy() {
        return vy;
    }

    public double vz() {
        return vz;
    }

    private static double settle(double v) {
        return Math.abs(v) < 0.003 ? 0 : v;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
