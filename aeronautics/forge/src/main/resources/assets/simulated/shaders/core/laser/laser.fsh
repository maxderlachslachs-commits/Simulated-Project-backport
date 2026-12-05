#version 150

// 1.20.1 core-shader port of assets/simulated/pinwheel/shaders/program/laser/laser.fsh.
// Upstream's "#include veil:fog" is vanilla's fog.glsl here — it carries linear_fog_fade with the
// same signature. The deferred-renderer markers (#veil:normal / #veil:albedo) and the unused normal
// constant are dropped: the shimmed Veil has no g-buffer stage for them to feed.
#moj_import <fog.glsl>

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;

in float vertexDistance;
// x always     (length + 0.5) / length
// y ranges [0, (length + 0.5) / length]
in vec2 lengthData;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float endTaper = (lengthData.x - 1.0) / (lengthData.y - 1.0);
    vec4 color = vertexColor;
    color.a *= (1.0 - max(endTaper, 0.0));

    fragColor = color * ColorModulator * linear_fog_fade(vertexDistance, FogStart, FogEnd);
}
