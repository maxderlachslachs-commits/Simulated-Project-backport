#version 150

// 1.20.1 core-shader port of assets/simulated/pinwheel/shaders/program/laser/laser.vsh.
// Upstream declared the attributes with explicit layout locations; vanilla binds them by name from
// the .json "attributes" list instead, and the UV element of POSITION_TEX_COLOR is named UV0.

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out float vertexDistance;
out vec2 lengthData;
out vec4 vertexColor;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    // Identical to vanilla fog_distance(ModelViewMat, Position, 0) — kept inline, as upstream wrote it.
    vertexDistance = length((ModelViewMat * vec4(Position, 1.0)).xyz);
    lengthData = UV0;
    vertexColor = Color;
}
