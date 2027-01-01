#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ViewProj;

out vec3 vPos;
out vec2 vUv;
out vec4 vColor;

void main() {
    gl_Position = ViewProj * vec4(Position, 1.0);
    vPos = Position;
    vUv = UV0;
    vColor = Color;
}
