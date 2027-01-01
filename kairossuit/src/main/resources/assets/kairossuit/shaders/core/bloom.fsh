#version 150

// Mode 0 shrinks, mode 1 grows. Five sizes together make a soft wide glow.
uniform sampler2D Source;
uniform vec2 Texel;
uniform float Mode;

in vec2 uv;

out vec4 fragColor;

void main() {
    vec3 c;
    if (Mode < 0.5) {
        c = texture(Source, uv).rgb * 4.0;
        c += texture(Source, uv + Texel * vec2(-1.0, -1.0)).rgb;
        c += texture(Source, uv + Texel * vec2(1.0, -1.0)).rgb;
        c += texture(Source, uv + Texel * vec2(-1.0, 1.0)).rgb;
        c += texture(Source, uv + Texel * vec2(1.0, 1.0)).rgb;
        c /= 8.0;
    } else {
        c = texture(Source, uv + Texel * vec2(-2.0, 0.0)).rgb + texture(Source, uv + Texel * vec2(2.0, 0.0)).rgb;
        c += texture(Source, uv + Texel * vec2(0.0, -2.0)).rgb + texture(Source, uv + Texel * vec2(0.0, 2.0)).rgb;
        c += 2.0 * (texture(Source, uv + Texel * vec2(-1.0, 1.0)).rgb + texture(Source, uv + Texel * vec2(1.0, 1.0)).rgb);
        c += 2.0 * (texture(Source, uv + Texel * vec2(-1.0, -1.0)).rgb + texture(Source, uv + Texel * vec2(1.0, -1.0)).rgb);
        c /= 12.0;
    }
    fragColor = vec4(clamp(c, 0.0, 60.0), 1.0);
}
