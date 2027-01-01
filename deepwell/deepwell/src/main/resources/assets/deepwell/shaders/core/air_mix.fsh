#version 150

#moj_import <deepwell:air.glsl>

// Full-size pass: the stone vault with its bright rift, far hills in the haze, living light on blocks, and the fog on top.
uniform sampler2D Scene;
uniform sampler2D SceneDepth;
uniform sampler2D FogMap;
uniform mat4 InvViewProj;
uniform vec2 Screen;
uniform vec3 Cam;
uniform vec4 Shaft;     // where the haze swallows the land, vault height, water level, brightness
uniform vec4 Rift;
uniform vec4 Sun;
uniform vec3 Rock;
uniform vec3 Fog;
uniform vec4 Marks;     // the Pillar (x, z), the waterfall (x, z)
uniform sampler2D Land; // map of the whole layer: colour and height
uniform sampler2D Above; // the hills and islands over the pit
uniform sampler2D Mouth; // the shore of the island pit: blocks to the shore * 2 + 20
uniform vec3 AirColor;
uniform vec3 SkyColor;
uniform vec4 Sky;       // night 0..1, rain 0..1, far land 0..1, fog on or off
uniform vec4 Drift;
uniform float Dim;      // how much darker the world itself is down here
uniform float Layer;
uniform float Pack;     // 1 = a shader pack made the frame: leave its blocks and its fog alone, draw only what the world does not have
uniform vec3 Sea;       // far water
uniform mat4 Bells0;    // layer 2: giant stone bells under the vault (x, z, lower edge, radius)
uniform mat4 Bells1;
uniform mat4 Bells2;
uniform mat4 Bells3;
uniform mat4 Posts0;    // charging pillars: x, z, ground, 1
uniform mat4 Posts1;
uniform mat4 Lamps0;
uniform mat4 Lamps1;
uniform mat4 Lamps2;
uniform mat4 Glow0;
uniform mat4 Glow1;
uniform mat4 Glow2;

in vec2 uv;
out vec4 fragColor;

vec3 lightOn(mat4 lamps, mat4 glows, vec3 at, vec3 normal) {
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 4; i++) {
        vec4 lamp = lamps[i];
        if (lamp.w <= 0.0) {
            continue;
        }
        vec3 to = lamp.xyz - at;
        float d = length(to);
        float fade = max(0.0, 1.0 - d / lamp.w);
        sum += glows[i].rgb * glows[i].a * fade * fade * (0.3 + 0.7 * max(0.0, dot(normal, to / max(d, 0.01))));
    }
    return sum;
}

vec3 place(vec2 at, float depth) {
    vec4 p = InvViewProj * vec4(at * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

const float WORLD = 2048.0;     // size of the map of the land in blocks

vec4 land(vec2 q) {
    vec2 m = q / WORLD + 0.5;
    if (m.x < 0.002 || m.y < 0.002 || m.x > 0.998 || m.y > 0.998) {
        return vec4(Sea, Shaft.z / 255.0); // open sea
    }
    vec4 soft = texture(Land, m);
    if (Layer > 1.5) { // crowns and cliffs keep hard edges, only gentle slopes are smoothed
        vec4 hard = texelFetch(Land, ivec2(m * vec2(textureSize(Land, 0))), 0);
        return abs(hard.a - soft.a) > 0.012 ? hard : soft;
    }
    return soft;
}

// Is this point inside the far land? On layer 2 coral points of the map are crowns: they hang 24 blocks above the ground.
bool solid(vec4 c, float y) {
    float h = c.a * 255.0;
    if (Layer < 1.5) {
        return y < h;
    }
    float k = smoothstep(0.09, 0.19, c.r - c.b);
    return y < h && (y > h - 9.0 * k || k < 0.01) || y < h - 24.0 * k;
}

// The land where no chunks are loaded: walk along the ray over the height map. Returns distance or -1.
float farLand(vec3 dir, float flat_, out vec3 color) {
    float start = Shaft.x * 0.9 / max(flat_, 0.02);
    start = min(start, dir.y < -0.05 ? Shaft.x * 0.9 / -dir.y : 1.0e5); // the game also cuts blocks off by height
    if (Layer > 1.5) { // chunks that are still loading: bare ground from the map instead of a hole, no trees
        float n = 24.0;
        for (int i = 0; i < 40 && n < start; i++) {
            float y = Cam.y + dir.y * n + 3.0;
            vec4 a = land(Cam.xz + dir.xz * n);
            vec4 b = land(Cam.xz + dir.xz * n + vec2(17.0, 11.0)); // a trunk is never at both points
            a = a.a < b.a ? a : b;
            float h = a.a * 255.0 - (a.r - a.b > 0.09 ? 24.0 : 0.0);
            if (y < h) {
                color = a.r - a.b > 0.09 ? vec3(0.2, 0.18, 0.18) : a.rgb;
                return n;
            }
            n += max(2.0, (y - h) * 0.5);
        }
    }
    float t = start;
    float old = start;
    if (Cam.y > 235.0) {
        t = dir.y < 0.0 ? max(t, (Cam.y - 235.0) / -dir.y) : 9999.0;
    }
    for (int i = 0; i < 90 && t < 2600.0; i++) {
        float y = Cam.y + dir.y * t;
        if (y > 235.0 && dir.y >= 0.0) {
            return -1.0;
        }
        vec4 spot = land(Cam.xz + dir.xz * t);
        float h = spot.a * 255.0;
        if (solid(spot, y)) {
            float a = old;
            float b = t;
            for (int k = 0; k < 5; k++) {
                float mid = (a + b) * 0.5;
                if (solid(land(Cam.xz + dir.xz * mid), Cam.y + dir.y * mid)) { b = mid; } else { a = mid; }
            }
            vec4 hit = land(Cam.xz + dir.xz * b);
            color = hit.rgb;
            if (Layer > 1.5 && hit.r - hit.b > 0.09 && Cam.y + dir.y * b < hit.a * 255.0 - 12.0) {
                color = vec3(0.2, 0.18, 0.18); // the ground under a crown
            }
            return b;
        }
        old = t;
        t += max(1.5, max((y - h) * 0.45, t * 0.012));
    }
    return -1.0;
}

// Layer 2: the Organ, a bundle of stone pipes with a trail around. Same shape as Toll.post. Returns distance or -1.
float farOrgan(vec3 dir, float flat_, out vec3 color) {
    vec2 to = Marks.xy - Cam.xz;
    vec2 way = dir.xz / flat_;
    float along = dot(to, way);
    float miss = abs(dot(to, vec2(-way.y, way.x)));
    if (miss > 46.0 || along < -46.0) {
        return -1.0;
    }
    float tops[6] = float[6](205.0, 335.0, 250.0, 415.0, 290.0, 375.0);
    for (int i = 0; i < 80; i++) {
        float s = along - 46.0 + 1.15 * float(i);
        if (s < 0.0) { continue; }
        float t = s / flat_;
        float y = Cam.y + dir.y * t;
        if (y < Shaft.z || y > Shaft.y + 16.0) { continue; }
        vec2 q = Cam.xz + dir.xz * t - Marks.xy;
        float r = length(q);
        float rim = 25.0 - 8.0 * smoothstep(405.0, 425.0, y) + 14.0 * smoothstep(432.0, 464.0, y) + 20.0 * exp(-max(0.0, y - Shaft.z - 12.0) / 13.0);
        if (r > rim + 8.0) { continue; }
        float turn = (y - Shaft.z - 14.0) / 38.0 - atan(q.y, q.x) / 6.2831853;
        float above = fract(turn) * 38.0;
        float kind = 0.0;
        if (above > 34.0 && r < rim + 7.0 - (38.0 - above) * 1.7) {
            kind = 0.72;
        } else if (y > 430.0 && r < rim - 3.0 || y < Shaft.z + 40.0 && r < rim - 9.0) {
            kind = 0.95;
        } else if (r < 14.0) {
            kind = mod(y, 21.0) < 2.0 ? 1.25 : 0.85;
        } else {
            for (int k = 0; k < 6; k++) {
                float a = float(k) * 1.0471976 + 0.3;
                vec2 c = q - 16.5 * vec2(cos(a), sin(a));
                if (y <= tops[k] + 1.0 && length(c) < 7.4) {
                    kind = (mod(tops[k] - y, 24.0) < 2.0 ? 1.3 : 0.95) * (0.82 + 0.25 * dot(c / 7.4, vec2(0.6, 0.8)));
                }
            }
        }
        if (kind > 0.0) {
            color = Rock * 1.1 * kind * (0.88 + 0.12 * hash13(vec3(floor(q * 0.5), floor(y * 0.5))));
            return t;
        }
    }
    return -1.0;
}

// Giant stone bells hanging from the vault. Same shape as Toll.bell.
float farBell(vec4 bell, vec3 dir, float flat_, inout vec3 color, float best) {
    vec2 to = bell.xy - Cam.xz;
    vec2 way = dir.xz / flat_;
    float along = dot(to, way);
    if (abs(dot(to, vec2(-way.y, way.x))) > bell.w * 1.3 || along < -bell.w * 1.3) {
        return best;
    }
    for (int i = 0; i < 44; i++) {
        float s = along + bell.w * 1.3 * (float(i) / 21.5 - 1.0);
        float d = s / flat_;
        float y = Cam.y + dir.y * d;
        if (s < 0.0 || d > best || y < bell.z - 5.0 || y > Shaft.y) { continue; }
        float r = length(Cam.xz + dir.xz * d - bell.xy);
        float t = (Shaft.y - y) / (Shaft.y - bell.z);
        float k = (t - 0.3) / 0.7;
        float wide = bell.w * (k < 0.0 ? 0.15 + 0.3 * exp(-t * 16.0) : 0.2 + 0.42 * pow(min(1.0, k * 1.6), 0.55) + 0.38 * pow(k, 5.0));
        float tongue = length(vec2(r, y - bell.z - 3.0));
        if (t <= 1.0 && r < wide && (r > wide - 3.2 || t < 0.4) || tongue < bell.w * 0.2) {
            bool ring = t > 0.95 || abs(t - 0.62) < 0.02 || abs(t - 0.36) < 0.02;
            bool inside = t > 0.4 && dot(Cam.xz + dir.xz * d - bell.xy, dir.xz) > 0.0;
            color = Rock * (inside ? 0.45 : ring ? 1.2 : 0.82) * (0.86 + 0.14 * hash13(vec3(floor(r), floor(y), bell.x)));
            return d;
        }
    }
    return best;
}

// The Pillar where its blocks are too far up. Same shape as Edge.post. Returns distance or -1.
float farPost(vec3 dir, float flat_, out vec3 color) {
    vec2 to = Marks.xy - Cam.xz;
    vec2 way = dir.xz / flat_;
    float along = dot(to, way);
    float miss = abs(dot(to, vec2(-way.y, way.x)));
    if (miss > 48.0 || along < -48.0) {
        return -1.0;
    }
    for (int i = 0; i < 48; i++) {
        float s = along - 48.0 + 2.0 * float(i);
        if (s < 0.0) { continue; }
        float t = s / flat_;
        float y = Cam.y + dir.y * t;
        if (y < Shaft.z || y > 640.0) { continue; }
        vec2 q = Cam.xz + dir.xz * t - Marks.xy;
        float r = 17.0 + 27.0 * exp(-max(0.0, y - Shaft.z - 12.0) / 20.0) + 12.0 * smoothstep(425.0, 462.0, y) + 2.5 * sin(y * 0.047) + 1.5 * sin(y * 0.13 + 1.0);
        float a = atan(q.y, q.x);
        float turn = (y - Shaft.z - 14.0) / 38.0 - a / 6.2831853;
        float above = fract(turn) * 38.0;
        float rib = r * (1.0 + 0.15 * cos(3.0 * (a + y * 0.021)));
        float edge = above > 34.0 ? r + 8.0 - (38.0 - above) * 1.2 : above < 10.0 ? r * 0.86 : rib;
        if (length(q) < edge) {
            float step_ = 0.86 + 0.14 * hash13(vec3(floor(a * r * 0.5), floor(y * 0.5), 3.0));
            color = Rock * 1.05 * step_ * (above > 34.0 ? 0.78 : 0.95) * (0.8 + 0.2 * dot(q / max(length(q), 1.0), vec2(0.6, 0.8)));
            return t;
        }
    }
    return -1.0;
}

// How much of a thing at this distance is seen through the haze. The haze lies low, so from above the land is clear.
float clear(float far, float y) {
    float thick = min(1.0, 80.0 / max(1.0, abs(y - Cam.y)));
    return exp(-far * Fog.x * thick);
}

float relief(vec2 p) {
    return noise3(vec3(p * vec2(0.013, 0.017), 1.0)) * 0.62 + noise3(vec3(p * 0.045, 5.0)) * 0.38;
}

// The vault: pale rock with long folds, and the rift with sky behind it.
vec3 vault(vec3 dir) {
    float rise = Shaft.y - Cam.y;
    if (dir.y < 0.015 || rise <= 0.0) {
        return AirColor * (0.1 + 0.9 * Shaft.w) * 0.6;
    }
    vec2 q = Cam.xz + dir.xz / dir.y * rise;
    float g = gap(q, Rift);
    // Rock is made of blocks: hanging ledges of different height, lit from the side of the rift.
    vec2 b = floor(q / 4.0) * 4.0;
    vec2 side = normalize(vec2(-Rift.y, Rift.x)) * (dot(q, vec2(-Rift.y, Rift.x)) > 0.0 ? -7.0 : 7.0);
    float here = floor(relief(b) * 9.0) / 9.0;
    float next = floor(relief(b + side) * 9.0) / 9.0;
    float grain = hash13(vec3(floor(q), 2.0));
    vec3 rock = Rock * (0.62 + 0.62 * here + 0.7 * clamp(here - next, -0.35, 0.35) + 0.05 * grain) * pow(Shaft.w, 1.4);
    rock += SkyColor * Rock * 1.5 * exp(-max(0.0, g) / 26.0) + SkyColor * 0.12 * exp(-max(0.0, g) / 90.0);
    vec2 cell = floor(dir.xz / dir.y * 90.0);
    float star = step(0.985, hash13(vec3(cell, 3.0))) * (0.6 + 0.4 * sin(Drift.z * 0.08 + hash13(vec3(cell, 9.0)) * 40.0));
    vec3 sky = mix(SkyColor, vec3(dot(SkyColor, vec3(0.33))) * 0.8, Sky.y) + star * Sky.x * (1.0 - Sky.y);
    return mix(rock, sky, smoothstep(0.8, -0.8, g));
}

// The band of light that falls through the rift.
void sunlit(inout vec3 color, vec3 at) {
    float below = max(0.0, Shaft.y - at.y - Cam.y);
    float band = smoothstep(10.0, -10.0, gap(Cam.xz + at.xz + vec2(0.16, 0.09) * below, Rift));
    color *= mix(vec3(1.0), 0.88 + Sun.rgb * 0.3 * band, min(1.0, Sun.w) * smoothstep(0.0, 6.0, below));
}

// A thin thread of light over a charging pillar, to find it from afar.
vec3 thread(vec4 post, vec3 dir, float seen) {
    if (post.w < 0.5) {
        return vec3(0.0);
    }
    vec2 to = post.xy - Cam.xz;
    float flat_ = max(length(dir.xz), 1.0e-3);
    vec2 way = dir.xz / flat_;
    float s = dot(to, way);
    float far = s / flat_;
    if (s < 0.0 || far > seen) {
        return vec3(0.0);
    }
    float high = Cam.y + dir.y * far - post.z - 12.0;
    float wide = 0.35 + s * 0.0016;
    float miss = abs(dot(to, vec2(-way.y, way.x))) / wide;
    float light = exp(-miss * miss) + 0.18 * exp(-miss * 0.5);
    light *= smoothstep(-1.0, 3.0, high) * smoothstep(95.0, 10.0, high) * smoothstep(8.0, 40.0, s) * exp(-s * 0.0016);
    return (Layer > 1.5 ? vec3(1.0, 0.62, 0.48) : vec3(1.0, 0.72, 0.30)) * light * (0.5 + 0.08 * sin(Drift.z * 0.06 + high * 0.2));
}

// ---------- the throat over the rift of layer 1 ----------
// Real blocks stand up to 512 (EdgeGenerator.neck). Above them the same walls go on here and slowly take the shape of the pit on the island.

const float MORPH = 144.0; // same as Edge.MORPH
const float ROOF = 512.0;  // the top of the real blocks
const float RIM = 690.0;   // the shore of the island

float shore(vec2 p) {
    vec2 m = (p + vec2(142.0, 119.0)) / vec2(288.0, 248.0); // Pit.MID - Pit.X0, Z0
    return any(lessThan(m, vec2(0.0))) || any(greaterThan(m, vec2(1.0))) ? -10.0 : (texture(Mouth, m).r * 255.0 - 20.0) / 2.0;
}

// Blocks to the wall: below zero = open. Same as Edge.throat.
float throat(vec3 q) {
    float t = clamp((q.y - Shaft.y) / MORPH, 0.0, 1.0);
    float wall = mix(gap(q.xz, Rift), -shore(q.xz), t);
    return wall + 2.6 * (noise3(vec3(q.x * 0.1, q.y * 0.07, q.z * 0.1)) * 2.0 - 1.0) + 1.5 * (noise3(vec3(0.5, q.y * 0.17, (q.x + q.z) * 0.02)) * 2.0 - 1.0);
}

vec3 heaven(vec3 dir) {
    vec2 cell = floor(dir.xz / max(dir.y, 0.05) * 90.0);
    float star = step(0.985, hash13(vec3(cell, 3.0))) * (0.6 + 0.4 * sin(Drift.z * 0.08 + hash13(vec3(cell, 9.0)) * 40.0));
    return mix(SkyColor, vec3(dot(SkyColor, vec3(0.33))) * 0.8, Sky.y) + star * Sky.x * (1.0 - Sky.y);
}

// Everything that stands and floats over the pit on the island, taken from the real world (tools/deep/pit/sky).
// Four maps 512x512, one block each: land (colour, top), lower floating layer (colour, bottom), second one, tops of both. Heights from the old water, 62.
bool above(vec3 dir, float start, float day, inout vec3 color) {
    if (textureSize(Above, 0).x != 1024) {
        return false;
    }
    float t = start;
    float low = Cam.y + dir.y * t - RIM;
    for (int i = 0; i < 260; i++) {
        float next = t + 1.6 + (t - start) * 0.004;
        vec3 q = Cam + dir * next;
        float high = q.y - RIM;
        ivec2 c = ivec2(floor(q.xz)) + 256; // the middle of the maps is the middle of the pit
        if (low > 255.0 || c.x < 0 || c.y < 0 || c.x > 511 || c.y > 511) {
            return false;
        }
        vec4 land_ = texelFetch(Above, c, 0);
        vec4 one = texelFetch(Above, c + ivec2(512, 0), 0);
        vec4 two = texelFetch(Above, c + ivec2(0, 512), 0);
        vec2 tops = texelFetch(Above, c + ivec2(512, 512), 0).rg * 255.0;
        vec3 its = vec3(-1.0);
        float face = 0.8;
        if (land_.a > 0.0 && low < land_.a * 255.0) {
            its = land_.rgb;
            face = 0.62 + 0.2 * noise3(vec3(floor(q / 3.0)) * 0.7);
        } else if (one.a > 0.0 && high >= one.a * 255.0 && low < tops.x) {
            its = one.rgb;
            face = low <= one.a * 255.0 ? 0.5 : 0.72; // the underside is in shadow
        } else if (two.a > 0.0 && high >= two.a * 255.0 && low < tops.y) {
            its = two.rgb;
            face = low <= two.a * 255.0 ? 0.5 : 0.72;
        }
        if (its.r >= 0.0) {
            its *= face * (0.86 + 0.28 * hash13(floor(q))) * day;
            color = mix(SkyColor, its, exp(-next * 0.0009));
            return true;
        }
        low = high;
        t = next;
    }
    return false;
}

// Walks up the throat from the distance t. Returns 0 - fell out below the vault, 1 - wall, 2 - sky.
int climb(vec3 dir, inout float t, float day, out vec3 color) {
    color = vec3(0.0);
    float old = t;
    for (int i = 0; i < 72; i++) {
        vec3 q = Cam + dir * t;
        if (q.y < Shaft.y - 0.5) {
            return 0;
        }
        if (q.y > RIM) {
            break;
        }
        float wall = throat(q);
        if (wall > 0.0) {
            for (int k = 0; k < 5; k++) {
                float mid = (old + t) * 0.5;
                if (throat(Cam + dir * mid) > 0.0) { t = mid; } else { old = mid; }
            }
            q = Cam + dir * t;
            vec3 b = floor(q + dir * 0.05);
            float big = q.y > 560.0 ? 4.0 : 2.0; // far up single blocks melt into noise: bigger ledges keep the wall made of cubes
            vec3 c = floor((q + dir * 0.05) / big);
            float lit = 0.5 + 0.5 * sign(noise3(c * vec3(0.55, 0.8, 0.55)) - noise3((c + vec3(0.0, 1.0, 0.0)) * vec3(0.55, 0.8, 0.55)));
            float grain = (0.9 + 0.2 * hash13(b)) * (0.8 + 0.24 * hash13(c + 7.0) + 0.16 * lit);
            float fold = 0.75 + 0.5 * noise3(b * vec3(0.09, 0.22, 0.09));
            float up = smoothstep(Shaft.y, RIM, q.y);
            // Down here the pale rock of the layer, higher the grey stone of the island, on the very top earth, grass and cherry trees.
            vec3 rock = mix(vec3(0.60, 0.575, 0.51), vec3(0.38, 0.39, 0.41), smoothstep(515.0, 600.0, q.y)); // the first colour is the vault stone, as the game lights it
            float soil = smoothstep(RIM - 6.0, RIM + 10.0, q.y + 14.0 * (noise3(b * 0.07) - 0.5));
            vec3 land = mix(vec3(0.30, 0.22, 0.15), vec3(0.24, 0.33, 0.13), step(0.42, noise3(b * vec3(0.12, 0.2, 0.12) + 3.0)));
            color = mix(rock, land, soil) * grain * fold * mix(mix(0.95, 0.5, smoothstep(508.0, 575.0, q.y)), 1.0, smoothstep(570.0, RIM, q.y)) * day;
            // Air of the shaft: the farther, the more of its own dim colour.
            vec3 air = mix(tone(AirColor * (0.1 + 0.9 * Shaft.w)) * 0.55, SkyColor, 0.25 + 0.5 * up);
            color = mix(air, color, exp(-max(0.0, q.y - max(Cam.y, Shaft.y)) * 0.0032));
            return 1;
        }
        old = t;
        t += max(1.2, -wall * 0.62);
    }
    if (dir.y <= 0.0) {
        return 0;
    }
    color = heaven(dir);
    above(dir, max(0.0, (RIM - Cam.y) / dir.y), day, color);
    t = 1.0e5;
    return 2;
}

// Torn mist where real stone ends and the painted one begins.
void seam(inout vec3 color, vec3 dir, float far) {
    float a = (ROOF - 16.0 - Cam.y) / dir.y;
    float b = (ROOF + 26.0 - Cam.y) / dir.y;
    float from = max(0.0, min(a, b));
    float to = min(far, max(a, b));
    if (to <= from || abs(dir.y) < 1.0e-3) {
        return;
    }
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float width = min(to - from, 160.0) / 9.0;
    float seen = 1.0;
    for (int i = 0; i < 9; i++) {
        vec3 q = Cam + dir * (from + width * (float(i) + jitter));
        vec3 n = q - vec3(Drift.x, 0.0, Drift.y);
        float cloud = noise3(n * vec3(0.03, 0.05, 0.03) + vec3(0.0, Drift.z * 0.002, 0.0)) * 0.65 + noise3(n * vec3(0.11, 0.15, 0.11)) * 0.35;
        float layer = smoothstep(ROOF - 16.0, ROOF - 1.0, q.y) * smoothstep(ROOF + 26.0, ROOF + 6.0, q.y);
        float edge = smoothstep(-34.0, -4.0, mix(gap(q.xz, Rift), -shore(q.xz), clamp((q.y - Shaft.y) / MORPH, 0.0, 1.0))); // thick at the walls, thin in the middle
        seen *= exp(-width * layer * (0.012 + 0.09 * edge) * smoothstep(0.3, 0.62, cloud + 0.16 * edge));
    }
    vec3 mist = mix(tone(AirColor * (0.1 + 0.9 * Shaft.w)), SkyColor, 0.3) * 0.8;
    color = mix(mist, color, seen);
}

void main() {
    vec3 color = texture(Scene, uv).rgb;
    float depth = texture(SceneDepth, uv).r;
    vec3 at = place(uv, depth);
    vec3 dir = normalize(at);
    bool first = Layer < 1.5 && Sky.z > 0.0; // the throat stands only over the real layer 1
    float open_ = depth >= 1.0 ? 1.0e5 : length(at); // how far the eye sees up the throat
    if (depth >= 1.0) {
        color = vault(dir);
        int way = 0;
        if (first) {
            float t = Cam.y >= Shaft.y ? 0.0 : dir.y > 0.015 ? (Shaft.y - Cam.y) / dir.y : -1.0;
            vec3 its;
            float brim = t > 0.0 ? 0.0 : 90.0; // not inside the comparison: Veil rewrites shaders and loses such brackets
            if (t >= 0.0 && gap(Cam.xz + dir.xz * t, Rift) < brim) {
                float low = t;
                way = climb(dir, t, 0.25 + 0.75 * Shaft.w, its);
                if (way > 0) {
                    float flat_ = max(length(dir.xz), 1.0e-3);
                    vec3 root;
                    float post = farPost(dir, flat_, root);
                    if (post > 0.0 && post < t) { // the Pillar goes up through the throat
                        t = post;
                        its = root * (0.12 + 0.88 * Shaft.w) * 0.7;
                    }
                    if (low > 0.0) { // seen from the land: the same haze as on the vault
                        vec3 haze = tone(AirColor * (0.1 + 0.9 * Shaft.w));
                        its = mix(haze, its, clear(low, Shaft.y) * smoothstep(0.0, 0.3, dir.y));
                    }
                    color = its;
                    open_ = t;
                }
            } else {
                open_ = 0.0;
            }
        }
        if (way > 0) {
            // done: nothing of the land is behind the walls
        } else if (Sky.z > 0.0) {
            float flat_ = max(length(dir.xz), 1.0e-3);
            vec3 haze = tone(AirColor * (0.1 + 0.9 * Shaft.w));
            float day = 0.12 + 0.88 * Shaft.w;
            color = mix(color, haze, smoothstep(0.3, 0.0, dir.y));
            vec3 its;
            float far = 1.0e5;
            float post = Layer > 1.5 ? farOrgan(dir, flat_, its) : farPost(dir, flat_, its);
            if (post > 0.0) {
                far = post;
                color = its * day;
            }
            if (Layer > 1.5 && dir.y > -0.1) {
                for (int i = 0; i < 4; i++) {
                    far = farBell(Bells0[i], dir, flat_, its, far);
                    far = farBell(Bells1[i], dir, flat_, its, far);
                    far = farBell(Bells2[i], dir, flat_, its, far);
                    far = farBell(Bells3[i], dir, flat_, its, far);
                }
                if (far < 9.0e4) {
                    color = its * day;
                }
            }
            vec2 to = Marks.zw + 0.5 - Cam.xz; // the waterfall
            float s = dot(to, dir.xz / flat_);
            float miss = abs(dot(to, vec2(-dir.z, dir.x) / flat_));
            float y = Cam.y + dir.y * s / flat_;
            float wide = Layer > 1.5 ? 1.8 : 3.0;
            if (s > 0.0 && miss < wide && s / flat_ < far && y > Shaft.z && y < Shaft.y + 5.0) {
                color = mix(color, (Layer > 1.5 ? vec3(0.66, 0.56, 0.57) : vec3(0.60, 0.74, 0.69)) * day, 0.5);
            }
            float ground = farLand(dir, flat_, its);
            if (ground > 0.0 && ground < far) {
                far = ground;
                color = mix(its, its * its, 0.45) * vec3(1.02, 0.97, 0.96) * day * Dim;
            }
            if (far < 9.0e4) {
                sunlit(color, dir * far);
                color = mix(haze, color, clear(max(0.0, far - (Sky.w > 0.5 ? 420.0 : 0.0)), Cam.y + dir.y * far));
            }
        }
    } else if (Pack < 0.5) {
        color *= Dim;
        sunlit(color, at);
        // Neighbour pixels give the direction of the surface.
        vec3 n = normalize(cross(dFdx(at), dFdy(at)));
        n = dot(n, dir) > 0.0 ? -n : n;
        vec3 lit = lightOn(Lamps0, Glow0, at, n) + lightOn(Lamps1, Glow1, at, n) + lightOn(Lamps2, Glow2, at, n);
        float bright = max(color.r, max(color.g, color.b));
        vec3 own = color / (bright + 0.045); // its own colour, even in the dark
        color += own * lit * 1.6 * (1.0 - 0.6 * bright);
    } else if (Sky.z > 0.0) { // a shader pack: only the last chunks sink into the haze, so that they meet the painted land without a seam
        float far = length(at);
        color = mix(tone(AirColor * (0.1 + 0.9 * Shaft.w)), color, mix(1.0, clear(far, at.y + Cam.y), smoothstep(0.4, 1.0, far / Shaft.x)));
    }
    if (first && open_ > 0.0 && (Cam.y > Shaft.y || dir.y > 0.015)) {
        seam(color, dir, open_);
    }
    if (Sky.w > 0.5) {
        // The fog map is half size: take the neighbours that lie at the same depth.
        vec2 texel = 2.0 / Screen;
        float here = depth >= 1.0 ? 440.0 : length(at);
        vec4 sum = vec4(0.0);
        float all = 0.0;
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                vec2 o = uv + vec2(x, y) * texel;
                float dz = texture(SceneDepth, o).r;
                float there = dz >= 1.0 ? 440.0 : length(place(o, dz));
                float w = 1.0 / (0.02 + abs(there - here) / max(here, 1.0));
                sum += texture(FogMap, o) * w;
                all += w;
            }
        }
        sum /= all;
        color = color * sum.a + sum.rgb;
    }
    if (Sky.z > 0.0 && (Pack < 0.5 || depth >= 1.0)) {
        if (Sky.w < 0.5 && depth < 1.0 && Pack < 0.5) { // light graphics: the same haze by a formula, without the march
            color = mix(tone(AirColor * (0.1 + 0.9 * Shaft.w)), color, clear(length(at), at.y + Cam.y));
        }
        color = clamp(color, 0.0, 1.0); // brighter than one would turn the curve over: red goes out and the lamp becomes cyan
        color = mix(color, color * color * (3.0 - 2.0 * color), 0.3); // a little more depth in the shadows
    }
    if (Sky.z > 0.0) {
        float seen = depth >= 1.0 ? 1.0e5 : length(at);
        for (int i = 0; i < 4; i++) {
            color += (thread(Posts0[i], dir, seen) + thread(Posts1[i], dir, seen)) * (1.0 - 0.5 * color);
        }
    }
    // Hides colour banding in the dark.
    color += (hash13(vec3(gl_FragCoord.xy, Drift.z)) - 0.5) / 255.0;
    fragColor = vec4(color, 1.0);
}
