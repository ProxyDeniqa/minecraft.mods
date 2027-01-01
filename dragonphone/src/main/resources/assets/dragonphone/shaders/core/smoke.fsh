#version 150

#moj_import <dragonphone:plasma.glsl>

// Rolling smoke that dissolves instead of fading and is lit by the beam.
uniform sampler2D SceneDepth;
uniform mat4 InvViewProj;
uniform vec2 Screen;
uniform vec3 LightPos;
uniform vec3 LightColor;

in vec3 vPos;
in vec2 vUv;
in vec4 vColor;

out vec4 fragColor;

float body(vec2 p, float seed, float age) {
    float r = dot(p, p);
    vec3 q = vec3(p * 1.35 + seed * 3.7, age * 1.1 + seed);
    float n = fbm3(q + noise3(q * 1.7) * 0.9);
    return n * 1.25 - r * 0.75 - 0.10 - age * 0.42;
}

void main() {
    // Seed and age ride in the whole part of the texture coordinate.
    vec2 id = floor((vUv + 2.0) / 4.0);
    vec2 p = vUv - id * 4.0;
    float age = id.y / 63.0;
    float d = body(p, id.x, age);
    if (d <= 0.0) {
        discard;
    }
    vec2 uv = gl_FragCoord.xy / Screen;
    vec4 far = InvViewProj * vec4(uv * 2.0 - 1.0, texture(SceneDepth, uv).r * 2.0 - 1.0, 1.0);
    float soft = clamp((length(far.xyz / far.w) - length(vPos)) * 0.8, 0.0, 1.0);
    // Slope of the density acts as a normal.
    vec2 e = vec2(0.09, 0.0);
    vec3 n = normalize(vec3(d - body(p + e, id.x, age), d - body(p + e.yx, id.x, age), 0.16));
    vec3 view = normalize(vPos);
    vec3 right = normalize(cross(view, vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(right, view);
    vec3 normal = right * n.x + up * n.y - view * n.z;
    vec3 to = LightPos - vPos;
    float dist = length(to);
    float lit = max(0.0, dot(normal, to / dist) * 0.65 + 0.35) / (1.0 + dist * dist * 0.02);
    float edge = smoothstep(0.35, 0.0, d);
    vec3 c = vColor.rgb * (0.55 + 0.45 * n.y) + LightColor * lit * (0.22 + 0.5 * edge);
    fragColor = vec4(c, smoothstep(0.0, 0.32, d) * vColor.a * soft);
}
