#version 150

// 1.20.1: core-shader port of Veil's pinwheel/shaders/program/levitite/levitite.fsh — the noise
// shimmer / ghost-tint stage, ported verbatim with the veil:color hsv helpers inlined (vanilla
// core shaders only support #moj_import for minecraft: includes) and veil:fog replaced by the
// vanilla fog include.
//
// TODO 1.20.1 Veil-render deferred (framebuffer depth): upstream sampled DiffuseDepthSampler
// (the minecraft:main:depth framebuffer texture, wired by Veil) to linearize scene depth and
// fade/discard ghost layers that sink behind terrain. A vanilla core shader cannot sample the
// depth buffer of the framebuffer it is rendering into, so the depth fade is dropped (fade = 1):
// ghost layers keep full ghostAlpha where upstream softened them near intersections. The
// ProjMat/ScreenSize uniforms and the `depth` varying existed only for that fade and are dropped
// with it. Restore alongside the real Veil framebuffer pipeline.

#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

uniform int onSublevel;
uniform int layerIndex;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in float ghostLayerFullness;
in float ghostNoiseMagnitude;

out vec4 fragColor;

// ---- inlined veil:color (standard hsv<->rgb conversions) ----
vec3 rgb2hsv(vec3 c)
{
    vec4 K = vec4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
    vec4 p = mix(vec4(c.bg, K.wz), vec4(c.gb, K.xy), step(c.b, c.g));
    vec4 q = mix(vec4(p.xyw, c.r), vec4(c.r, p.yzx), step(p.x, c.r));

    float d = q.x - min(q.w, q.y);
    float e = 1.0e-10;
    return vec3(abs(q.z + (q.w - q.x) / (6.0 * d + e)), d / (q.x + e), q.x);
}

vec3 hsv2rgb(vec3 c)
{
    vec4 K = vec4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
    vec3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
    return c.z * mix(K.xxx, clamp(p - K.xxx, 0.0, 1.0), c.y);
}
// ---- end veil:color ----

vec3 getGhostColorHsv(vec3 hsv, bool forwards)
{
    hsv += forwards ? vec3(-0.45, 0.0, 0.0) : vec3(0.25, 0.0, 0.0);
    hsv.x = mod(hsv.x + 1.0, 1.0);
    hsv.z = pow(hsv.z, 0.8);
    return hsv;
}

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
    vec3 hsv = rgb2hsv(color.rgb);
    if (layerIndex == 0)
    {
        float s = exp(-ghostNoiseMagnitude);
        hsv.z = pow(hsv.z, s);
        hsv.y = pow(hsv.y, s);
        color.rgb = hsv2rgb(hsv);
    }

    if (onSublevel > 0)
    {
        float ghostAlpha = ghostLayerFullness * 0.3;
        if (layerIndex == 0)
        {
            vec3 ghostTotal = (hsv2rgb(getGhostColorHsv(hsv, false)) + hsv2rgb(getGhostColorHsv(hsv, true))).rgb;
            color.rgb -= ghostTotal * ghostAlpha * 0.2;
        } else
        {
            hsv = getGhostColorHsv(hsv, layerIndex < 0);
            color.rgb = hsv2rgb(hsv);

            // TODO 1.20.1 Veil-render deferred (framebuffer depth): upstream multiplied by a
            // smoothstep fade against the linearized main-depth sample here (and discarded
            // sub-0.001 fades); without DiffuseDepthSampler the fade is a constant 1.
            color.w *= ghostAlpha;
        }
    }
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
