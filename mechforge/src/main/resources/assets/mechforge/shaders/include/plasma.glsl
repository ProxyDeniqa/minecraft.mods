// Shared noise and colour for every plasma effect.
float hash13(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float hash12(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

vec2 hash22(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    q += dot(q, q.yzx + 33.33);
    return fract((q.xx + q.yz) * q.zy);
}

float noise3(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y);
    return mix(a, b, f.z);
}

float fbm3(vec3 p) {
    float v = 0.5 * noise3(p);
    v += 0.25 * noise3(p * 2.03 + 17.1);
    v += 0.125 * noise3(p * 4.01 + 5.7);
    return v / 0.875;
}

// Thin bright veins instead of soft clouds.
float ridge3(vec3 p) {
    float a = 1.0 - abs(2.0 * noise3(p) - 1.0);
    float b = 1.0 - abs(2.0 * noise3(p * 2.1 + 9.2) - 1.0);
    return a * a * (0.65 + 0.35 * b);
}

// Temperature of heated rock and steel, 0 = cold, 1 = white hot. HDR. Neutral, so it suits any neon.
vec3 heatColor(float t) {
    vec3 c = mix(vec3(0.06, 0.0, 0.0), vec3(0.72, 0.05, 0.01), smoothstep(0.0, 0.3, t));
    c = mix(c, vec3(1.9, 0.32, 0.04), smoothstep(0.25, 0.55, t));
    c = mix(c, vec3(3.2, 1.30, 0.28), smoothstep(0.5, 0.8, t));
    return mix(c, vec3(5.0, 4.2, 3.2), smoothstep(0.78, 1.0, t));
}
