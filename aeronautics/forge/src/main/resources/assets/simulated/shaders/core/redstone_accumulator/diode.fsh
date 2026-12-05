#version 150

// 1.20.1 core-shader port of assets/simulated/pinwheel/shaders/program/redstone_accumulator/diode.fsh.
// Upstream's Veil-bound "TextureSheet" sampler becomes Sampler0: the render type already sets
// BLOCK_SHEET_MIPPED, which puts the same block atlas in shader texture 0. veil:color_utilities is
// dropped because nothing from it was used.
//
// The second sample is offset by 16 atlas texels. diode.png is 32x16 and the model uses that single
// sprite, so the offset moves from the unlit half of the sprite into the lit half and never depends on
// where the sprite landed in the atlas — atlas packing differences between versions do not affect it.
//
// Deliberately NO alpha discard: upstream has none. Adding vanilla cutout's "< 0.1" would make the
// diode vanish at low litFrac instead of blending toward the unlit half.
#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in float litFrac;
in vec2 texCoord0;
in vec4 vertexColor;
in vec4 vertexLight;

out vec4 fragColor;

void main() {
    vec4 colA = texture(Sampler0, texCoord0) * vertexLight;
    vec4 colB = texture(Sampler0, texCoord0 + vec2(16., 0) / textureSize(Sampler0, 0));
    vec4 col = mix(colB, colA, litFrac) * vertexColor * ColorModulator;
    fragColor = linear_fog(col, vertexDistance, FogStart, FogEnd, FogColor);
}
