#version 150

#moj_import <mechforge:plasma.glsl>

// Puts the frame together: light on the world, bent air, shock waves, glow.
uniform sampler2D Scene;
uniform sampler2D SceneDepth;
uniform sampler2D Glow;
uniform sampler2D Bloom;
uniform mat4 ViewProj;
uniform mat4 InvViewProj;
uniform vec2 Screen;
uniform float Time;
uniform vec3 Origin;
uniform vec3 BeamA;
uniform vec3 BeamB;
uniform float Radius;
uniform float BeamLight;
uniform float Dark;
uniform float Warp;
// Columns: position and brightness / colour.
uniform mat4 Lights;
uniform mat4 LightColors;
// Columns: centre and radius / strength, thickness, kind (0 sphere, 1 ground), colour mix.
uniform mat4 Shocks;
uniform mat4 ShockInfo;
uniform mat4 ShockColors;
uniform vec3 Tint;

// 1 = full, 0 = light graphics.
uniform float Quality;

in vec2 uv;

out vec4 fragColor;

vec3 place(vec2 at) {
    vec4 p = InvViewProj * vec4(at * 2.0 - 1.0, texture(SceneDepth, at).r * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

vec3 closest(vec3 p, vec3 a, vec3 b) {
    vec3 ba = b - a;
    return a + ba * clamp(dot(p - a, ba) / max(dot(ba, ba), 1e-4), 0.0, 1.0);
}

// Smallest distance from the view ray to the beam and how far along the ray it is.
vec2 nearBeam(vec3 rd) {
    vec3 ba = BeamB - BeamA;
    float b = dot(rd, ba);
    float c = dot(ba, ba);
    float e = dot(ba, -BeamA);
    float d = dot(rd, -BeamA);
    float k = c - b * b;
    float s = k > 1e-4 ? clamp((e - b * d) / k, 0.0, 1.0) : 0.0;
    vec3 q = BeamA + ba * s;
    float t = max(dot(q, rd), 0.0);
    return vec2(length(q - rd * t), t);
}

void main() {
    float depth = texture(SceneDepth, uv).r;
    bool sky = depth > 0.999999;
    vec3 pos = place(uv);
    float limit = length(pos);
    vec3 rd = pos / limit;
    vec2 shift = vec2(0.0);
    vec3 add = vec3(0.0);
    float tear = 0.0;
    vec2 beam = nearBeam(rd);

    // Hot air trembles around the beam.
    if (BeamLight > 0.0 && beam.y < limit + 1.0) {
        float near = exp(-beam.x / (Radius * 2.2 + 0.3));
        vec2 n = vec2(noise3(vec3(uv * Screen / 26.0, Time * 0.42)), noise3(vec3(uv * Screen / 26.0 + 40.0, Time * 0.42))) - 0.5;
        shift += n * near * Warp * 0.035;
    }

    for (int i = 0; i < 4; i++) {
        vec4 s = Shocks[i];
        vec4 info = ShockInfo[i];
        if (info.x <= 0.0) {
            continue;
        }
        vec3 tint = mix(ShockColors[i].rgb, ShockColors[i].rgb * 0.5 + 0.5, info.w * 0.8);
        if (info.z > 1.5) {
            tint = mix(vec3(1.3, 0.42, 0.10), vec3(1.2, 0.85, 0.4), info.w);
        }
        if (mod(info.z, 2.0) < 0.5) {
            float along = dot(s.xyz, rd);
            float miss = length(s.xyz - rd * along);
            float x = (miss - s.w) / info.y;
            if (along > 0.0 && along - s.w * 0.2 < limit) {
                float wave = exp(-x * x);
                vec4 c = ViewProj * vec4(s.xyz, 1.0);
                vec2 from = uv - (c.xy / max(c.w, 0.01) * 0.5 + 0.5);
                from.x *= Screen.x / Screen.y;
                vec2 dir = from / max(length(from), 1e-4);
                shift -= dir * x * wave * info.x * 0.11;
                tear += wave * info.x;
                // The inner side of the shell glows with torn plasma.
                vec3 hit = normalize(rd * along - s.xyz + 1e-4);
                float torn = ridge3(hit * 5.0 + Time * 0.02);
                add += tint * exp(-(x + 0.7) * (x + 0.7) * 3.0) * (0.05 + 0.9 * pow(torn, 5.0)) * info.x * smoothstep(0.8, 3.0, s.w / info.y);
            }
        } else if (!sky) {
            vec3 q = pos - s.xyz;
            float dist = length(q.xz);
            float band = smoothstep(s.w * 0.5 + 6.0, 0.0, abs(q.y));
            float x = (dist - s.w) / info.y;
            float front = exp(-x * x * 2.0);
            float ang = atan(q.z, q.x);
            float comb = noise3(vec3(cos(ang) * 9.0, sin(ang) * 9.0, dist * 0.25 - Time * 0.1));
            // Behind the front the ground stays cracked with light for a moment.
            vec3 wp = floor((pos + Origin) * 16.0) / 16.0;
            float veins = pow(ridge3(wp * 0.55), 7.0) * smoothstep(0.0, -4.0, x) * smoothstep(-9.0, -3.0, x);
            add += (tint * front * (0.25 + 0.9 * comb) + (tint + 0.4) * 0.45 * exp(-x * x * 14.0) + tint * veins * 1.6) * band * info.x;
            shift += normalize(uv - 0.5 + 1e-4) * front * band * info.x * 0.012;
        }
    }

    shift *= Quality;
    tear *= Quality;
    vec2 at = clamp(uv + shift, 0.001, 0.999);
    // Never pull a near object over a far one.
    vec3 scene = texture(Scene, at).rgb;
    float split = min(tear * 0.006, 0.008);
    if (split > 0.0002) {
        scene.r = texture(Scene, clamp(at + vec2(split, 0.0), 0.001, 0.999)).r;
        scene.b = texture(Scene, clamp(at - vec2(split, 0.0), 0.001, 0.999)).b;
    }

    // Real light on real blocks, position and slope restored from depth.
    vec3 lit = vec3(0.0);
    if (!sky) {
        // Light graphics: no slope, every side of a block is lit the same.
        vec3 n = vec3(0.0);
        if (Quality > 0.5) {
        vec2 px = 1.0 / Screen;
        vec3 l = place(uv - vec2(px.x, 0.0));
        vec3 r = place(uv + vec2(px.x, 0.0));
        vec3 d = place(uv - vec2(0.0, px.y));
        vec3 u = place(uv + vec2(0.0, px.y));
        vec3 dx = dot(r - pos, r - pos) < dot(pos - l, pos - l) ? r - pos : pos - l;
        vec3 dy = dot(u - pos, u - pos) < dot(pos - d, pos - d) ? u - pos : pos - d;
        n = normalize(cross(dx, dy) + 1e-9);
        n = dot(n, pos) > 0.0 ? -n : n;
        }
        if (BeamLight > 0.0) {
            vec3 to = closest(pos, BeamA, BeamB) - pos;
            float dist = length(to);
            float face = Quality > 0.5 ? max(0.0, dot(n, to / max(dist, 1e-3)) * 0.8 + 0.2) : 0.42;
            lit += (Tint + 0.18) * face * BeamLight / (1.0 + dist * dist * 0.045);
        }
        for (int i = 0; i < 4; i++) {
            if (Lights[i].w > 0.0) {
                vec3 to = Lights[i].xyz - pos;
                float dist = length(to);
                float face = Quality > 0.5 ? max(0.0, dot(n, to / max(dist, 1e-3)) * 0.85 + 0.15) : 0.42;
                lit += LightColors[i].rgb * face * Lights[i].w / (1.0 + dist * dist * 0.03);
            }
        }
    }
    float peak = max(scene.r, max(scene.g, scene.b));
    vec3 albedo = scene / (peak * 0.75 + 0.22);
    // Light hangs in the air too.
    if (BeamLight > 0.0) {
        float seen = smoothstep(-3.0, 1.0, limit - beam.y);
        add += Tint * 0.5 * BeamLight * 0.11 / (1.0 + beam.x * beam.x * 0.30) * seen;
    }

    scene *= 1.0 - Dark * 0.62 * (0.7 + 0.6 * length(uv - 0.5));
    vec3 glow = texture(Glow, at).rgb + texture(Bloom, at).rgb * 0.085 * Quality;
    vec3 light = glow + add + albedo * lit;
    // Overbright light burns towards white instead of clipping.
    fragColor = vec4(1.0 - (1.0 - clamp(scene, 0.0, 1.0)) * exp(-light), 1.0);
}
