#version 150

#moj_import <kairossuit:plasma.glsl>

// Burn mark in block-sized pixels. Pass 0: soot. Pass 1: glowing cracks that cool down.
uniform sampler2D SceneDepth;
uniform mat4 InvViewProj;
uniform vec2 Screen;
uniform float Pass;
uniform float Time;

in vec3 vPos;
in vec2 vUv;
in vec4 vColor;

out vec4 fragColor;

void main() {
    vec2 at = gl_FragCoord.xy / Screen;
    vec4 far = InvViewProj * vec4(at * 2.0 - 1.0, texture(SceneDepth, at).r * 2.0 - 1.0, 1.0);
    // The mark lies on the block and never hangs over its edge.
    if (length(far.xyz / far.w - vPos) > 0.03 + 0.012 * length(vPos)) {
        discard;
    }
    float size = vColor.b * 8.0;
    float grid = 16.0 * size;
    vec2 p = (floor(vUv * grid) + 0.5) / grid;
    float seed = vColor.g * 91.0;
    float r = length(p);
    float n = fbm3(vec3(p * size * 3.0, seed));
    float body = smoothstep(0.95, 0.35, r + (n - 0.5) * 0.9);
    if (Pass < 0.5) {
        fragColor = vec4(vec3(0.030, 0.034, 0.045), body * (0.45 + 0.45 * n) * vColor.a);
        return;
    }
    float heat = vColor.r;
    float crack = ridge3(vec3(p * size * 5.0, seed + 3.0));
    float t = heat * (1.25 - r) * (0.45 + 0.9 * pow(crack, 2.0)) * body;
    vec3 c = mix(vec3(0.10, 0.03, 0.34), vec3(0.06, 0.85, 0.55), smoothstep(0.12, 0.42, t));
    c = mix(c, vec3(1.7, 2.4, 2.1), smoothstep(0.45, 0.95, t));
    fragColor = vec4(c * smoothstep(0.03, 0.35, t) * 1.3 * vColor.a, 0.0);
}
