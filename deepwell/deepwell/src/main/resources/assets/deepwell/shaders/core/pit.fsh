#version 150

#moj_import <deepwell:air.glsl>

// The way down on the island: darkness that thickens with depth, only inside the shore line.
uniform sampler2D Scene;
uniform sampler2D SceneDepth;
uniform sampler2D Shore;   // blocks to the shore * 8 + 80
uniform mat4 InvViewProj;
uniform vec3 Cam;          // from the corner of the shore map, y is a plain height
uniform vec2 Look;         // daylight, time

in vec2 uv;
out vec4 fragColor;

float shore(vec2 p) {
    vec2 m = p / vec2(288.0, 248.0);
    return any(lessThan(m, vec2(0.0))) || any(greaterThan(m, vec2(1.0))) ? -10.0 : (texture(Shore, m).r * 255.0 - 80.0) / 8.0;
}

void main() {
    vec3 color = texture(Scene, uv).rgb;
    float depth = texture(SceneDepth, uv).r;
    vec4 p = InvViewProj * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec3 at = p.xyz / p.w;
    float real = length(at);
    vec3 dir = at / max(real, 1.0e-4);
    float far = depth >= 1.0 ? 700.0 : real;
    // Only the part of the ray between the heights 58 and -58.
    float a = (58.0 - Cam.y) / dir.y, b = (-58.0 - Cam.y) / dir.y;
    float from = max(0.0, min(a, b)), to = min(far, max(a, b));
    fragColor = vec4(color, 1.0);
    if (to <= from) {
        return;
    }
    vec3 q = Cam + dir * far;
    if (depth < 1.0) { // daylight fades on the walls
        float k = smoothstep(52.0, -48.0, q.y) * smoothstep(-6.0, -1.0, shore(q.xz));
        float bright = max(color.r, max(color.g, color.b));
        color *= mix(1.0, 0.5 + 0.45 * bright * bright, k);
    }
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    if (depth >= 1.0) { // the far wall is not loaded yet: draw plain rock where it stands
        bool was = false;
        bool hit = false;
        for (int i = 0; i < 64; i++) {
            float t = from + (to - from) * (float(i) + 0.5) / 64.0;
            bool in_ = shore(Cam.xz + dir.xz * t) > 1.0;
            if (was && !in_) {
                to = t;
                hit = true;
                break;
            }
            was = was || in_;
        }
        if (hit || was && dir.y < 0.0) {
            vec3 r = Cam + dir * to;
            float k = smoothstep(52.0, -48.0, r.y);
            color = vec3(0.36, 0.36, 0.37) * (0.85 + 0.3 * noise3(r * vec3(0.12, 0.3, 0.12))) * mix(1.0, 0.45, k) * (0.1 + 0.9 * Look.x) * step(-56.5, r.y);
        }
    }
    float seen = 1.0;
    vec3 sum = vec3(0.0);
    float width = (to - from) / 18.0;
    for (int i = 0; i < 18; i++) {
        vec3 r = Cam + dir * (from + width * (float(i) + jitter));
        if (shore(r.xz) < 0.0) {
            continue;
        }
        float down = clamp((58.0 - r.y) / 116.0, 0.0, 1.0);
        float cloud = noise3(r * vec3(0.03, 0.05, 0.03) + vec3(Look.y * 0.003, Look.y * 0.001, 0.0));
        float gone = exp(-width * (0.0012 + 0.026 * pow(down, 3.6)) * (0.55 + 0.9 * cloud));
        vec3 its = mix(vec3(0.34, 0.41, 0.46), vec3(0.012, 0.015, 0.02), smoothstep(0.3, 0.97, down)) * (0.08 + 0.92 * Look.x);
        sum += seen * (1.0 - gone) * its;
        seen *= gone;
    }
    color = color * seen + sum + (hash13(vec3(gl_FragCoord.xy, Look.y)) - 0.5) / 255.0;
    fragColor = vec4(color, 1.0);
}
