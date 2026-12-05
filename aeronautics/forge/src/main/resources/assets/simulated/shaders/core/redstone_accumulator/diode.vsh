#version 150

// 1.20.1 core-shader port of assets/simulated/pinwheel/shaders/program/redstone_accumulator/diode.vsh.
// Attributes bind by name here, so upstream's layout(location = N) qualifiers are dropped, as are a
// ChunkOffset uniform and a texCoord varying that upstream declared but never used (plus its
// commented-out texCoord1). veil:light and veil:fog map onto vanilla's light.glsl / fog.glsl.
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
out float litFrac;
out vec4 vertexColor;
out vec2 texCoord0;
out vec4 vertexLight;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    // Color.a is NOT transparency. RedstoneAccumulatorRenderer packs the lit amount into it via
    // .color(255, 255, 255, getLitAmount(be, partialTicks)), and it is consumed below as the blend
    // factor between the unlit and lit halves of the sprite. The alpha handed to the fragment stage is
    // forced back to 1 for exactly that reason.
    litFrac = Color.a;

    vertexDistance = fog_distance(ModelViewMat, Position, FogShape);
    vertexColor = vec4(Color.rgb, 1.);
    vertexLight = minecraft_sample_lightmap(Sampler2, UV2);
    texCoord0 = UV0;
}
