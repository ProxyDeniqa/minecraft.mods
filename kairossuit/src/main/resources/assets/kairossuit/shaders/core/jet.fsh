#version 150

#moj_import <kairossuit:plasma.glsl>

// A jet flame as a volume: white core with shock diamonds, mint fire, violet tail. The wind bends it.
uniform sampler2D SceneDepth;
uniform mat4 InvViewProj;
uniform vec2 Screen;
uniform vec3 JetA;
uniform vec3 JetD;
uniform vec3 Drag;
uniform float Length;
uniform float Radius;
uniform float Power;
uniform float Seed;
uniform float Time;

in vec3 vPos;

out vec4 fragColor;

void main() {
    if (gl_FrontFacing) {
        discard;
    }
    vec2 uv = gl_FragCoord.xy / Screen;
    vec4 far = InvViewProj * vec4(uv * 2.0 - 1.0, texture(SceneDepth, uv).r * 2.0 - 1.0, 1.0);
    float limit = length(far.xyz / far.w);
    vec3 rd = normalize(vPos);
    float big = Radius * 3.0 + length(Drag);
    vec3 o = -JetA;
    vec3 rp = rd - JetD * dot(rd, JetD);
    vec3 op = o - JetD * dot(o, JetD);
    float a = max(dot(rp, rp), 1e-5);
    float b = dot(rp, op);
    float disc = b * b - a * (dot(op, op) - big * big);
    if (disc <= 0.0) {
        discard;
    }
    float root = sqrt(disc);
    float t0 = max((-b - root) / a, 0.05);
    float t1 = min((-b + root) / a, limit);
    float along = dot(rd, JetD);
    float start = dot(o, JetD);
    if (abs(along) > 1e-4) {
        float p0 = -start / along;
        float p1 = (Length - start) / along;
        t0 = max(t0, min(p0, p1));
        t1 = min(t1, max(p0, p1));
    }
    if (t1 <= t0) {
        discard;
    }
    const int STEPS = 18;
    float dt = (t1 - t0) / float(STEPS);
    float t = t0 + dt * hash12(gl_FragCoord.xy + fract(Time) * 61.0);
    vec3 sum = vec3(0.0);
    float air = 0.0;
    for (int i = 0; i < STEPS; i++) {
        vec3 p = o + rd * t;
        float s = clamp(dot(p, JetD), 0.0, Length);
        float x = s / Length;
        vec3 q = p - JetD * s - Drag * x * x;
        // Tight at the nozzle, swelling, then torn apart.
        float wide = Radius * (0.62 + 1.25 * sqrt(x) - 0.75 * x * x);
        float r = length(q) / wide;
        vec3 flow = q / Radius * 0.75 + JetD * (s / Radius * 0.42 - Time * (1.1 + 0.5 * Power)) + Seed * 13.0;
        float n = fbm3(flow);
        float vein = ridge3(flow * 1.4 + n * 1.4);
        float fire = smoothstep(0.20 + 0.52 * x + 0.34 * r, 0.62 + 0.50 * x + 0.34 * r, n + 0.36);
        float beads = pow(0.5 + 0.5 * cos(s / Radius * 2.2 - 0.6), 5.0) * (1.0 - smoothstep(0.1, 0.7, x));
        float core = exp(-r * r * 7.0) * pow(1.0 - x, 1.6);
        vec3 e = vec3(0.86, 1.0, 0.96) * core * (1.2 + 2.6 * beads);
        vec3 tint = mix(vec3(0.05, 0.95, 0.62), vec3(0.34, 0.16, 1.15), smoothstep(0.18, 0.85, x + 0.22 * r));
        e += tint * fire * exp(-r * r * 1.3) * (0.55 + 1.3 * vein * vein) * (1.0 - x * x);
        sum += e;
        air += n * exp(-r * r * 1.1) * (1.0 - x);
        t += dt;
    }
    float k = dt / Radius;
    fragColor = vec4(clamp(sum * k * 0.95 * Power, 0.0, 40.0), min(air * k * 0.30, 1.2) * min(Power, 1.0));
}
