#version 150

// 1.20.1: core-shader port of Veil's pinwheel/shaders/program/burner_flame.vsh. The Veil original
// used explicit attribute locations and Veil's veil:fog include (2-arg fog_distance on a
// camera-relative position). Vanilla 1.20.1 core shaders take attributes from the JSON and the
// 3-arg fog_distance; ModelViewMat is identity at the block-entity draw (the camera transform is
// baked into the pose stack), so fog_distance(ModelViewMat, pos, shape) matches the upstream value.

#moj_import <fog.glsl>

in vec3 Position;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

out vec2 texCoord0;
out float vertexDistance;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexDistance = fog_distance(ModelViewMat, Position, FogShape);

    texCoord0 = UV0;
}
