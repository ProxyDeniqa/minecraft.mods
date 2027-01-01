// Shared by the fog march and the final mix.
float hash13(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float noise3(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = mix(mix(hash13(i), hash13(i + vec3(1, 0, 0)), f.x), mix(hash13(i + vec3(0, 1, 0)), hash13(i + vec3(1, 1, 0)), f.x), f.y);
    float b = mix(mix(hash13(i + vec3(0, 0, 1)), hash13(i + vec3(1, 0, 1)), f.x), mix(hash13(i + vec3(0, 1, 1)), hash13(i + vec3(1, 1, 1)), f.x), f.y);
    return mix(a, b, f.z);
}

uniform float Bend; // how far the rift bends: 1 on layer 1, 0.6 on layer 2

// Signed distance in blocks to the edge of the rift in the vault: below zero = open sky. Same numbers as land/Edge.java.
float gap(vec2 p, vec4 rift) {
    float u = dot(p, rift.xy);
    float v = dot(p, vec2(-rift.y, rift.x));
    float q = max(0.0, 1.0 - u * u / (rift.z * rift.z));
    float w = rift.w * pow(q, 0.6) * (1.0 + 0.24 * sin(u * 0.06) + 0.14 * sin(u * 0.17 + 2.0) + 0.07 * sin(u * 0.43));
    return abs(v - Bend * (14.0 * sin(u * 0.021) + 6.0 * sin(u * 0.053 + 1.0))) - w + max(0.0, abs(u) - rift.z);
}

// Thick bright fog must not burn out to flat white.
vec3 tone(vec3 c) {
    float bright = max(c.r, max(c.g, c.b));
    return bright > 0.0 ? c * ((1.0 - exp(-bright * 1.15)) / bright * 0.92) : c;
}
