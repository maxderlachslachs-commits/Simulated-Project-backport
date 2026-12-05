#version 150

// 1.20.1 core-shader port of assets/simulated/pinwheel/shaders/program/laser_pointer/lens.vsh.
// Attributes are bound by name from the .json "attributes" list here, so upstream's explicit
// layout(location = N) qualifiers are dropped. Upstream also declared a ChunkOffset uniform and an
// "out vec2 texCoord" varying that it never wrote or read; both are gone. veil:light and veil:fog map
// onto vanilla's light.glsl / fog.glsl, which carry minecraft_sample_lightmap and fog_distance with
// the same signatures.
#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
out vec4 vertexLight;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    vertexDistance = fog_distance(ModelViewMat, Position, FogShape);
    vertexColor = Color;
    vertexLight = minecraft_sample_lightmap(Sampler2, UV2);
    texCoord0 = UV0;
}
