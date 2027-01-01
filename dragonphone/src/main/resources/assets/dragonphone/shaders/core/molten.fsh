#version 150

#moj_import <dragonphone:plasma.glsl>

// Rock burning through: charred crust that splits into glowing fissures.
// Pass 0 darkens the block, pass 1 adds the light. Snapped to 16 texels per block.
uniform float Pass;
uniform float Time;
uniform vec3 Origin;

in vec3 vPos;
in vec2 vUv;
in vec4 vColor;

out vec4 fragColor;

vec2 cell(vec2 i) {
    return hash22(mod(i, 128.0));
}

// Distance to the nearest border between random cells.
float cracks(vec2 p) {
    vec2 n = floor(p);
    vec2 f = fract(p);
    vec2 best = vec2(0.0);
    float md = 9.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 g = vec2(x, y);
            vec2 r = g + cell(n + g) - f;
            float d = dot(r, r);
            if (d < md) {
                md = d;
                best = r;
            }
        }
    }
    float edge = 9.0;
    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            vec2 g = vec2(x, y);
            vec2 r = g + cell(n + g) - f;
            vec2 k = r - best;
            if (dot(k, k) > 0.0001) {
                edge = min(edge, dot(0.5 * (best + r), normalize(k)));
            }
        }
    }
    return edge;
}

void main() {
    float heat = vColor.a;
    if (heat < 0.012) {
        discard;
    }
    vec3 n = abs(vColor.rgb * 2.0 - 1.0);
    vec3 p = vPos + Origin;
    vec2 q = n.x > 0.5 ? p.zy : n.y > 0.5 ? p.xz : p.xy;
    q = (floor(q * 16.0) + 0.5) / 16.0;
    float big = cracks(q * 1.05);
    float small = cracks(q * 2.7 + 11.0);
    float rough = noise3(vec3(q * 4.0, 2.0));
    // Fissures open with heat, small ones appear later.
    float open = max(heat * 0.21 * (0.5 + rough), 0.002);
    float line = smoothstep(open, open * 0.25, big);
    line = max(line, smoothstep(0.30, 0.75, heat) * smoothstep(open * 0.8, open * 0.1, small) * 0.85);
    // Near the end the crust itself melts and starts to crawl.
    float flow = fbm3(vec3(q * 2.2, Time * 0.025) + noise3(vec3(q * 3.0, Time * 0.02)) * 0.8);
    float melt = smoothstep(0.62, 1.0, heat + (flow - 0.5) * 0.35);
    float t = clamp(max(line * (0.35 + 0.62 * heat), melt * (0.62 + 0.38 * flow)), 0.0, 1.0) * smoothstep(0.0, 0.10, heat);
    t *= 0.93 + 0.07 * sin(Time * 0.35 + rough * 20.0);
    if (Pass < 0.5) {
        float burnt = smoothstep(0.02, 0.4, heat) * (0.55 + 0.35 * rough);
        fragColor = vec4(vec3(0.045, 0.03, 0.06), burnt * (1.0 - t * 0.6));
    } else {
        float around = smoothstep(open * 3.2, 0.0, big) * heat * 0.22;
        fragColor = vec4(heatColor(t) * t * 1.15 + heatColor(0.42) * around * around * 2.2, 1.0);
    }
}
