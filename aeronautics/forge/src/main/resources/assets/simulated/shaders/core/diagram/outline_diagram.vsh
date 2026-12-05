#version 150

// 1.20.1: core-shader port of Veil's pinwheel/shaders/program/contraption_diagram/outline_diagram.vsh.
// The Veil original emits a fullscreen triangle from gl_VertexID (attribute-less draw); vanilla core
// shaders are bound to a vertex format, so DiagramOutlineShader draws a POSITION-format quad already
// in NDC instead and the identical [0,1] texCoord is derived from the position.

in vec3 Position;

uniform vec2 InSize;

out vec2 texCoord;
out vec2 oneTexel;

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    texCoord = Position.xy * 0.5 + 0.5;
    oneTexel = 1.0 / InSize;
}
