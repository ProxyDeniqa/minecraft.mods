#version 150

#moj_import <mechforge:plasma.glsl>

// The beam is a volume, not a tube: every pixel marches through moving plasma.
uniform sampler2D SceneDepth;
uniform mat4 InvViewProj;
uniform vec2 Screen;
uniform vec3 BeamA;
uniform vec3 BeamB;
uniform float Radius;
uniform float Power;
uniform float Fade;
uniform float Time;
// Neon of the mech, saturated.
uniform vec3 Tint;

// 1 = full, 0 = light graphics.
uniform float Quality;

in vec3 vPos;
in vec2 vUv;
in vec4 vColor;

out vec4 fragColor;

void main() {
    // Only the far side of the box, so the camera may stand inside it.
    if (gl_FrontFacing) {
        discard;
    }
    vec2 uv = gl_FragCoord.xy / Screen;
    vec4 far = InvViewProj * vec4(uv * 2.0 - 1.0, texture(SceneDepth, uv).r * 2.0 - 1.0, 1.0);
    float limit = length(far.xyz / far.w);
    vec3 rd = normalize(vPos);
    vec3 axis = BeamB - BeamA;
    float len = length(axis);
    vec3 d = axis / len;
    float big = Radius * 2.8;

    // Ray against an endless cylinder around the axis.
    vec3 o = -BeamA;
    vec3 rp = rd - d * dot(rd, d);
    vec3 op = o - d * dot(o, d);
    float a = max(dot(rp, rp), 1e-5);
    float b = dot(rp, op);
    float disc = b * b - a * (dot(op, op) - big * big);
    if (disc <= 0.0) {
        discard;
    }
    float root = sqrt(disc);
    float t0 = max((-b - root) / a, 0.05);
    float t1 = min((-b + root) / a, limit);
    // Cut by the two end planes.
    float along = dot(rd, d);
    float start = dot(o, d);
    if (abs(along) > 1e-4) {
        float p0 = (-min(Radius, 2.0) * 0.6 - start) / along;
        float p1 = (len + Radius * 0.8 - start) / along;
        t0 = max(t0, min(p0, p1));
        t1 = min(t1, max(p0, p1));
    }
    if (t1 <= t0) {
        discard;
    }
    vec3 side = normalize(abs(d.y) > 0.95 ? vec3(1.0, 0.0, 0.0) : cross(d, vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(side, d);
    int steps = Quality > 0.5 ? 18 : 11;
    float dt = (t1 - t0) / float(steps);
    float t = t0 + dt * hash12(gl_FragCoord.xy + fract(Time) * 61.0);
    vec3 sum = vec3(0.0);
    vec3 deep = Tint * 0.62 + Tint.gbr * 0.16;
    vec3 pale = Tint * 0.5 + 0.5;
    float speed = 0.75 + 0.65 * Power;
    for (int i = 0; i < steps; i++) {
        vec3 p = o + rd * t;
        float s = dot(p, d);
        vec2 q = vec2(dot(p, side), dot(p, up));
        // Narrow at the jaws, swelling where it slams into the target.
        float grow = mix(min(0.45, 1.0 / Radius), 1.0, smoothstep(0.0, min(Radius * 5.0, 34.0), s)) * (1.0 + 0.55 * smoothstep(len - Radius * 5.0, len, s));
        float r = length(q) / (Radius * grow);
        // Whole beam slowly twists, the noise races along it.
        float turn = s * 0.22 / Radius - Time * 0.16;
        vec2 w = mat2(cos(turn), -sin(turn), sin(turn), cos(turn)) * q / (Radius * grow);
        vec3 flow = vec3(w * 1.5, s * 0.33 / Radius - Time * speed);
        float warp = noise3(flow * 0.8 + 3.0);
        float vein = ridge3(flow * vec3(1.35, 1.35, 0.7) + warp * 1.7);
        // Shock diamonds: standing pinches of pressure in the core.
        float pinch = 1.0 + 0.3 * sin(s * 2.3 / Radius - Time * 0.5) * (0.5 + 0.5 * Power);
        float core = exp(-pow(r / (0.46 * pinch), 2.0) * 1.6);
        float e1 = (r - 0.85) / 0.33;
        float e2 = (r - 1.45) / 0.5;
        float sheath = exp(-e1 * e1);
        float wisps = exp(-e2 * e2);
        vec3 e = mix(vec3(1.0), Tint, 0.10) * core * (1.8 + 1.5 * Power);
        e += mix(deep, Tint * 1.15, smoothstep(0.35, 0.75, warp)) * sheath * (0.10 + 1.9 * pow(vein, 4.0));
        e += pale * sheath * pow(max(vein - 0.45, 0.0) * 1.8, 6.0) * 2.4;
        e += (deep * 1.1) * wisps * pow(vein, 5.0) * 1.0;
        e += (deep * 0.8) * exp(-r * 1.7) * 0.16;
        float ends = smoothstep(-min(Radius, 2.0) * 0.6, min(Radius, 2.0) * 0.4, s) * smoothstep(len + Radius * 0.8, len, s);
        sum += e * ends;
        t += dt;
    }
    fragColor = vec4(clamp(sum * dt / Radius * Fade * 0.95, 0.0, 60.0), 1.0);
}
