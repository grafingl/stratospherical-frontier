#version 150
in vec3 Position;
uniform vec4 Rect;
out vec2 uv;
void main() {
    uv = Position.xy;
    gl_Position = vec4((Rect.xy + Rect.zw * uv) * 2.0 - 1.0, 0.0, 1.0);
}
