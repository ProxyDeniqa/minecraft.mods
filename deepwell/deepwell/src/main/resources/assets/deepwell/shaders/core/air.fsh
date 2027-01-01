#version 150

#moj_import <deepwell:air.glsl>

// Half-size pass: marches the view ray through the fog. rgb = light gathered on the way, a = how much of the world is still visible.
uniform sampler2D SceneDepth;
uniform mat4 InvViewProj;
uniform vec3 Cam;       // camera, measured from the middle of the shaft; y is a plain height
uniform vec4 Shaft;     // where the haze swallows the land, vault height, water level, brightness of the rift
uniform vec4 Rift;      // turn (cos, sin), half length, half width
uniform vec3 AirColor;
uniform vec3 MistColor;
uniform vec3 Fog;       // density, mist density, mist height
uniform vec4 Sun;       // light from the hole, w = power
uniform float Layer;
uniform vec4 Drift;     // how far the wind carried the fog (x, z), time, veil 0..1
uniform mat4 Push;      // four things that part the mist: xyz from the camera, w = radius
uniform mat4 Lamps0;
uniform mat4 Lamps1;
uniform mat4 Lamps2;
uniform mat4 Glow0;
uniform mat4 Glow1;
uniform mat4 Glow2;

in vec2 uv;
out vec4 fragColor;

vec3 halo(mat4 lamps, mat4 glows, vec3 dir, float far) {
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 4; i++) {
        vec4 lamp = lamps[i];
        if (lamp.w <= 0.0) {
            continue;
        }
        // Light scattered by the air along the ray has an exact formula, no steps needed.
        float b = dot(lamp.xyz, dir);
        float h = sqrt(max(0.0, dot(lamp.xyz, lamp.xyz) - b * b) + 0.5);
        float lit = (atan((far - b) / h) + atan(b / h)) / h;
        sum += glows[i].rgb * glows[i].a * max(0.0, lit - 1.6 / lamp.w) * 0.085 * mix(0.16, 1.0, smoothstep(1.0, 6.0, length(lamp.xyz))); // a lantern in your own hand must not fill the eyes
    }
    return sum;
}

void main() {
    float depth = texture(SceneDepth, uv).r;
    vec4 p = InvViewProj * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec3 at = p.xyz / p.w;
    float real = length(at);
    vec3 dir = at / max(real, 1.0e-4);
    float far = depth >= 1.0 ? 420.0 : min(real, 420.0);

    const int STEPS = 26;
    // Screen dither hides the steps.
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float seen = 1.0;
    vec3 sum = vec3(0.0);
    float was = 0.0;
    float time = Drift.z;
    for (int i = 0; i < STEPS; i++) {
        // Short steps near the eye, long ones far away.
        float k = (float(i) + jitter) / float(STEPS);
        float t = far * k * k;
        float size = far * (float(i) + 1.0) / float(STEPS);
        size = size * size / far;
        float width = size - was;
        was = size;
        vec3 q = Cam + dir * t;
        vec3 n = vec3(q.x - Drift.x, q.y, q.z - Drift.y);
        float high = q.y - Shaft.z;
        float cloud = noise3(n * vec3(0.045, 0.07, 0.045) + vec3(0.0, time * 0.002, 0.0)) * 0.65 + noise3(n * vec3(0.16, 0.22, 0.16) - vec3(0.0, time * 0.006, 0.0)) * 0.35;
        // The mist has a surface with waves, not just a gradient.
        float level = Fog.z * (0.15 + 1.75 * cloud * cloud + 0.35 * cloud);
        float mist = Fog.y * smoothstep(level, level * 0.25, high) * (0.35 + cloud);
        for (int j = 0; j < 4; j++) {
            if (Push[j].w > 0.0) {
                float d = length((dir * t - Push[j].xyz) * vec3(1.0, 0.6, 1.0)) / Push[j].w;
                mist *= mix(smoothstep(0.55, 1.25, d), 1.0, step(1.25, d));
                mist *= 1.0 + 0.7 * exp(-pow((d - 1.35) * 5.0, 2.0)); // what was pushed away piles up around
            }
        }
        // Haze lies on the land and thins out upwards, so the vault stays visible.
        float air = Fog.x * (0.55 + 0.9 * cloud) * mix(0.1, 1.0, exp(-max(0.0, high - 45.0) / 45.0));
        float veil = Drift.w * Drift.w * 0.22;
        float dens = air + mist + veil;
        if (Layer > 1.5) {
            dens *= smoothstep(-7.0, -1.0, high); // under the water line there is only ground: no fog to add
        }

        float below = max(0.0, Shaft.y - q.y);
        // Separate shafts of light: the ragged edge breaks the light into columns that slowly wander.
        vec2 slope = q.xz + vec2(0.16, 0.09) * below;
        float r = gap(slope, Rift);
        float beams = 0.0;
        if (r < 14.0) { // no light falls outside the band: skip the costly part
            beams = smoothstep(0.16, 0.52, noise3(vec3(slope * 0.045, time * 0.0012)) * noise3(vec3(slope * 0.13 + 7.0, time * 0.002)));
        }
        float lit = smoothstep(6.0 + below * 0.02, -8.0, r) * exp(-below * 0.0012) * Sun.w * (0.16 + 0.9 * beams);
        vec3 color = mix(AirColor, MistColor, clamp(mist / max(dens, 1.0e-5), 0.0, 1.0)) * (0.1 + 0.9 * Shaft.w) + Sun.rgb * lit;
        float gone = exp(-dens * width);
        sum += seen * (1.0 - gone) * color;
        // Dust in the beam is visible even where the air is clean.
        sum += seen * Sun.rgb * lit * width * 0.0012;
        seen *= gone;
        if (seen < 0.01) {
            break;
        }
    }
    float thick = 0.5 + 0.5 * smoothstep(Fog.z * 2.0, 0.0, Cam.y - Shaft.z);
    sum += (halo(Lamps0, Glow0, dir, far) + halo(Lamps1, Glow1, dir, far) + halo(Lamps2, Glow2, dir, far)) * thick;
    fragColor = vec4(tone(sum), seen);
}
