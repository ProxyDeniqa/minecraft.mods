#version 150

#moj_import <kairossuit:plasma.glsl>

// Kind 4: afterimage. 5: flying blade arc. 6: supernova shell.
// Kind 0: sparks and lightning ribbons. 1: plasma ball. 2: lens streak. 3: glass cells of the shield. Alpha = how much the air bends.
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
    float air = 0.0;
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
    } else if (Kind > 5.5) {
        float flat0 = sqrt(max(0.0, 1.0 - vUv.y * vUv.y));
        vec3 n = vec3(cos(vUv.x) * flat0, vUv.y, sin(vUv.x) * flat0);
        float dist = length(vPos);
        float rim = pow(max(0.0, 1.0 - abs(dot(n, vPos / max(dist, 1e-3)))), 2.2);
        float bend = noise3(n * 2.6 + Time * 0.03);
        float v1 = ridge3(n * 4.5 + bend * 1.8 - vec3(0.0, Time * 0.06, 0.0));
        float v2 = ridge3(n * 10.0 - bend * 2.0);
        c = mix(tint, vec3(0.44, 0.22, 1.1), smoothstep(0.35, 0.75, bend)) * (0.04 + 0.65 * rim + 0.35 * v1 * v1);
        c += vec3(0.85, 1.0, 0.96) * (pow(v1, 9.0) * 1.1 + pow(v2, 12.0) * 0.6) * (0.35 + rim);
        c *= smoothstep(0.3, 3.0, dist);
        air = 0.8 * v1 * min(power, 1.0);
    } else if (Kind > 4.5) {
        float x = vUv.x;
        float tips = smoothstep(0.0, 0.16, vUv.y) * smoothstep(1.0, 0.84, vUv.y);
        float streaks = fbm3(vec3(vUv.y * 26.0, x * 2.2 - Time * 0.30, 3.0));
        float edge = exp(-x * 9.0);
        c = vec3(0.90, 1.0, 0.97) * edge * 2.4;
        c += mix(tint, vec3(0.42, 0.20, 1.15), smoothstep(0.15, 0.85, x)) * (1.0 - x) * (0.30 + 1.3 * smoothstep(0.38, 0.75, streaks));
        c *= tips;
        air = (1.0 - x) * tips * 0.9;
    } else if (Kind > 3.5) {
        vec3 n = normalize(cross(dFdx(vPos), dFdy(vPos)) + 1e-9);
        float rim = pow(max(0.0, 1.0 - abs(dot(n, normalize(vPos)))), 1.8);
        float scan = 0.55 + 0.45 * sin(vUv.y * 55.0 - Time * 0.9);
        c = tint * (0.10 + 0.75 * rim) * scan;
    } else if (Kind > 2.5) {
        // One cell is a glass prism: outer face, inner face and bevels. The slope comes from the geometry itself.
        float id = floor((vUv.y + 0.5) / 4.0);
        float side = floor(vUv.y + 0.5) - id * 4.0;
        float u = vUv.x;
        float dist = length(vPos);
        vec3 n = normalize(cross(dFdx(vPos), dFdy(vPos)) + 1e-9);
        float face = abs(dot(n, vPos / max(dist, 1e-3)));
        float rim = pow(max(0.0, 1.0 - face), 2.0);
        float flow = fbm3(vPos * 2.2 + vec3(id * 0.17, -Time * 0.05, Time * 0.03));
        if (side < 0.5) {
            float edge = smoothstep(0.86, 0.98, u);
            float inner = exp(-pow((u - 0.60) / 0.035, 2.0));
            float scan = pow(0.5 + 0.5 * sin(u * 9.0 - Time * 0.35 + id * 0.7), 14.0);
            c = tint * (0.035 + 0.28 * rim + 0.16 * flow * flow) + (tint * 0.7 + 0.3) * (edge * 0.75 + inner * 0.22 + scan * 0.10);
            air = 0.55 * (1.0 - u * u);
        } else if (side < 1.5) {
            c = tint * (0.015 + 0.10 * rim + 0.30 * smoothstep(0.90, 1.0, u));
        } else {
            c = tint * (0.16 + 0.55 * rim + 0.35 * smoothstep(0.75, 1.0, abs(u * 2.0 - 1.0))) + vec3(0.30, 0.16, 0.75) * flow * rim;
            air = 0.25 * u;
        }
        vec2 at = gl_FragCoord.xy / Screen;
        vec4 far = InvViewProj * vec4(at * 2.0 - 1.0, texture(SceneDepth, at).r * 2.0 - 1.0, 1.0);
        float gap = max(0.0, length(far.xyz / far.w) - dist);
        c += (tint * 0.7 + 0.3) * exp(-gap * 16.0) * 0.8;
        c *= smoothstep(0.25, 0.9, dist);
    } else {
        float w = exp(-abs(vUv.y) * 26.0) * pow(max(0.0, 1.0 - abs(vUv.x)), 2.5);
        c = tint * w * 0.55 + (tint * 0.5 + 0.5) * 0.5 * exp(-abs(vUv.y) * 90.0) * pow(max(0.0, 1.0 - abs(vUv.x)), 5.0);
    }
    fragColor = vec4(max(c, 0.0) * power, air);
}
