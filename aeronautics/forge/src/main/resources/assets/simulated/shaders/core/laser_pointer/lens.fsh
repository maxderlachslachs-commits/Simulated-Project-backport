#version 150

// 1.20.1 core-shader port of assets/simulated/pinwheel/shaders/program/laser_pointer/lens.fsh.
// Upstream sampled a custom "TextureSheet" sampler that Veil bound to the block atlas from the shader
// .json. Vanilla has no such binding, but the render type already sets BLOCK_SHEET_MIPPED, which puts
// that same atlas in shader texture 0 — so the sampler is Sampler0 here and no texture block is needed.
// Upstream's "#include veil:color_utilities" is dropped: nothing from it was used.
#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec4 vertexLight;

out vec4 fragColor;

const vec3 low_color = vec3(0.24, 0.184, 0.29);
const vec3 high_color = vec3(0.96, 0.91, 1.0);

void main() {
    vec4 textureCol = texture(Sampler0, texCoord0);
    if (textureCol.a == 0) {
        discard;
    }

    vec3 col_in = vertexColor.rgb * 0.9 + 0.05;

    // 0.5 gives vertex color. darker is mixed with black. lighter is mixed with white
    float lightness = textureCol.r;

    vec3 col;
    if (lightness < 0.5) {
        col = mix(col_in, low_color, (0.5 - lightness) * 2.0);
    } else {
        col = mix(col_in, high_color, (lightness - 0.5) * 2.0);
    }

    vec4 finalColor = vec4(col, 1.0) * vertexLight * ColorModulator;

    fragColor = linear_fog(finalColor, vertexDistance, FogStart, FogEnd, FogColor);
}
