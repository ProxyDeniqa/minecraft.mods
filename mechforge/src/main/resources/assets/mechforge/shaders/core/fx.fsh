#version 150

#moj_import <mechforge:plasma.glsl>

// Kind 0: sparks and lightning ribbons. 1: plasma ball. 2: lens streak. 3: shell of the electric field.
uniform sampler2D SceneDepth;
uniform mat4 InvViewProj;
uniform vec2 Screen;
uniform float Kind;
uniform float Time;

in vec3 vPos;
in vec2 vUv;
in vec4 vColor;

out vec4 fragColor;

void main() {
    vec3 tint = vColor.rgb;
    float power = vColor.a * 4.0;
    vec3 c = vec3(0.0);
    if (Kind < 0.5) {
        float x = vUv.x;
        float tip = smoothstep(0.0, 0.12, vUv.y) * smoothstep(1.0, 0.55, vUv.y);
        c = tint * (exp(-x * x * 7.0) - 0.0009) * 0.16 + (tint * 0.55 + 0.45) * exp(-x * x * 90.0) * 1.5;
        c *= mix(1.0, tip, step(vUv.y, 1.0));
    } else if (Kind < 1.5) {
        float r = length(vUv);
        float angle = atan(vUv.y, vUv.x);
        const float ball = 0.36;
        if (r < ball) {
            float z = sqrt(ball * ball - r * r) / ball;
            vec3 n = vec3(vUv / ball, z);
            float swirl = fbm3(n * 2.6 + vec3(0.0, Time * 0.09, Time * 0.05));
            float vein = ridge3(n * 3.4 + swirl * 2.2 - vec3(Time * 0.07, 0.0, 0.0));
            float rim = pow(1.0 - z, 2.0);
            c = tint * (0.05 + 0.9 * rim * (0.12 + 1.5 * vein * vein)) + (tint * 0.6 + 0.4) * pow(vein, 5.0) * 2.0 * (0.4 + rim);
            c += (tint * 0.5 + 0.5) * pow(z, 9.0) * 1.1;
            c *= 1.0 - smoothstep(ball * 0.90, ball, r);
        }
        float out1 = max(0.0, 1.0 - r);
        // Corona: tongues that crawl outwards. Sampled on a circle, so there is no seam.
        vec3 around = vec3(cos(angle), sin(angle), 0.0) * 2.4;
        float tongue = fbm3(around + vec3(0.0, 0.0, r * 3.4 - Time * 0.11));
        float corona = smoothstep(0.42, 0.95, tongue + out1 * 0.55) * out1 * out1 * step(ball * 0.92, r);
        c += tint * corona * 1.15;
        c += tint * pow(out1, 4.0) * 0.16 * step(ball, r);
    } else if (Kind > 2.5 && vUv.y > 5.0) {
        // Re-entry fire: tongues torn off the nose and stretched along the fall.
        float s = vUv.y - 10.0;
        vec3 q = vec3(cos(vUv.x) * 1.9, sin(vUv.x) * 1.9, s * 2.6 - Time * 0.34 + vColor.g * 7.0);
        float bend = noise3(q * 1.4 + 4.0);
        float body = fbm3(q * vec3(1.6, 1.6, 0.9) + bend * 1.1);
        float lick = smoothstep(0.30 + 0.55 * s, 0.78 + 0.30 * s, body + 0.22 * (1.0 - s));
        float hot = pow(ridge3(q * vec3(2.6, 2.6, 0.8) + bend * 1.6), 4.0) * (1.0 - s);
        vec3 fire = mix(vec3(0.75, 0.06, 0.42), vec3(1.25, 0.34, 0.06), smoothstep(0.95, 0.1, s + bend * 0.35));
        c = fire * lick * 0.62 + vec3(1.5, 0.85, 0.42) * hot * (0.25 + 0.75 * lick) * 1.1;
        c += vec3(1.6, 1.0, 0.6) * exp(-s * 13.0) * 0.5;
        c *= smoothstep(1.0, 0.72, s) * smoothstep(0.4, 5.0, length(vPos));
    } else if (Kind > 2.5) {
        float flat0 = sqrt(max(0.0, 1.0 - vUv.y * vUv.y));
        vec3 n = vec3(cos(vUv.x) * flat0, vUv.y, sin(vUv.x) * flat0);
        float dist = length(vPos);
        float face = abs(dot(n, vPos / max(dist, 1e-3)));
        float rim = pow(max(0.0, 1.0 - face), 2.6);
        // Electric veins crawl over the shell: two layers sliding against each other.
        float bend = noise3(n * 3.0 + vec3(0.0, Time * 0.03, 0.0));
        float v1 = ridge3(n * 5.5 + bend * 1.9 + vec3(Time * 0.045, 0.0, -Time * 0.03));
        float v2 = ridge3(n * 11.0 - bend * 2.3 + vec3(0.0, -Time * 0.07, Time * 0.05));
        float veins = pow(v1, 12.0) * 1.5 + pow(v2, 14.0) * 0.6;
        // Pulses climb from the ground to the top.
        float ring = pow(0.5 + 0.5 * sin(vUv.y * 13.0 - Time * 0.42), 18.0);
        // Bright line where the shell meets blocks.
        vec2 at = gl_FragCoord.xy / Screen;
        vec4 far = InvViewProj * vec4(at * 2.0 - 1.0, texture(SceneDepth, at).r * 2.0 - 1.0, 1.0);
        float gap = max(0.0, length(far.xyz / far.w) - dist);
        float seam = exp(-gap * 1.5);
        float soft = smoothstep(0.4, 4.0, dist);
        c = tint * (0.012 + 0.34 * rim + 0.07 * ring) + (tint * 0.65 + 0.35) * veins * (0.30 + 0.9 * rim + 0.5 * ring);
        c += (tint * 0.62 + tint.gbr * 0.16) * rim * bend * 0.35;
        c += (tint * 0.7 + 0.3) * seam * (0.35 + 0.8 * v1);
        c *= soft;
    } else {
        float w = exp(-abs(vUv.y) * 26.0) * pow(max(0.0, 1.0 - abs(vUv.x)), 2.5);
        c = tint * w * 0.55 + (tint * 0.5 + 0.5) * 0.5 * exp(-abs(vUv.y) * 90.0) * pow(max(0.0, 1.0 - abs(vUv.x)), 5.0);
    }
    fragColor = vec4(max(c, 0.0) * power, 1.0);
}
