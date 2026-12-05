#version 150

// 1.20.1: core-shader port of Veil's pinwheel/shaders/program/levitite/levitite.vsh PLUS the
// levitite.tcsh/levitite.tesh tessellation stages, with aeronautics:levitite_utils inlined
// (vanilla core shaders only support #moj_import for minecraft: includes).
//
// TODO 1.20.1 Veil-render deferred (tessellation): the upstream pipeline subdivided every quad
// 4x4 in the tess-control stage and ran the ghost-nudge / shimmer-noise math per SUB-vertex in
// the tess-eval stage, which let a single block face wobble and bend internally. Vanilla 1.20.1
// core shaders have no tessellation stages, so that math is folded HERE and evaluated only at
// the 4 original quad corners: the per-block wobble, drag response and shimmer magnitude are
// identical, but displacement/shimmer now interpolates linearly across each face (no intra-face
// bending). Restore the tcsh/tesh pair when the real Veil shader pipeline is ported.
//
// Deviations from the upstream GLSL, all intentional:
//  - veil:fog fog_distance(pos, shape) -> vanilla fog_distance(ModelViewMat, pos, shape)
//    (same value: pos is camera-relative and the view rotation preserves length).
//  - veil:light block_brightness -> sable_block_brightness (copied verbatim from the sable
//    backport's sable_chunk.vsh, which is the 1.20.1 port of the same Veil helper).
//  - upstream used inverse(NormalMat) because Veil fed the FORWARD camera-view rotation; the
//    sable 1.20.1 dispatcher (applyShadingUniforms) feeds the INVERSE already, so no inverse().
//  - gl_Position/vertexDistance ordering: upstream projected in the tess-eval stage; we project
//    at the end of this stage after applying the folded displacement.

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;
uniform sampler2D Noise;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ChunkOffset;
uniform int FogShape;

uniform mat3 NormalMat;
uniform float SableEnableNormalLighting;
uniform float SableSkyLightScale;

uniform float time;
uniform int onSublevel;
uniform int layerIndex;
uniform float gravityStrength;

// ---- inlined aeronautics:levitite_utils (pinwheel/shaders/include/levitite_utils.glsl) ----
uniform vec3 offset;
uniform vec3 linearVelocity;
uniform vec3 angularVelocity;
uniform vec3 sublevelPosition;
uniform mat3 currentOrientation;
uniform float materialTransitionSpeed;
uniform mat3 materialMatrixSlow;
uniform mat3 materialMatrixFast;

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
out float ghostLayerFullness;
out float ghostNoiseMagnitude;

vec3 getLocalPosition(vec3 relativePos)
{
    return relativePos - offset;
}
vec3 getVelocity(vec3 pos)
{
    return linearVelocity - cross(pos, angularVelocity);
}
vec3 getGlobalPosition(vec3 localPos)
{
    return currentOrientation * localPos + sublevelPosition;
}
vec3 getDragState(vec3 vel)
{
    float x2 = dot(vel, vel) / (materialTransitionSpeed * materialTransitionSpeed);
    float Q = exp(-1.5 * x2);
    float Q2 = -0.446260320297; // = -2*exp(-1.5)

    float h0 = dot(vel, materialMatrixFast * vel);
    float h1 = dot(vel, materialMatrixSlow * vel);
    float h10 = h1 - h0;

    float peak = Q2 * h10 + h0;

    float D = peak > 0.0 ? ((1.0 - 3.0 * x2) * Q * h10 + h0) / peak : 0.0; //derivative of drag function x*(exp(-1.5*x^2/s^2)*h10+h0) normalized to unit magnitude

    D = max(D, 0.0);

    return vec3(Q, 1.0 - Q, D);
}
// ---- end levitite_utils ----

// ---- inlined from upstream levitite.tesh ----
vec3 getNoiseFromPositionAndTime(vec4 p, vec3 noiseScale)
{
    //matrices divisible by 10 to allow position to tile using sufficiently high power of ten wrapping distance
    mat2 R1 = mat2(25, 3, 2, 15) / 10.0;
    mat2 R2 = mat2(15, 1, 2, -25) / 10.0;

    mat3 M1 = mat3(
    10, 2, -1,
    4, 10, -5,
    -3, -2, 10
    ) / 10.0;

    //linearly transform position input to avoid artificial-looking repetition
    mat3 M2 = transpose(M1);
    vec4 p1 = vec4(M1 * p.xyz, p.w);
    vec4 p2 = vec4(M2 * p.xyz, p.w);

    //each coordinate gets a positive and negative noise slice on the two other coordinates, offset by time
    //noise textures from https://opengameart.org/content/700-noise-textures
    vec3 noiseOutX = texture(Noise, R1 * p1.zw).xyz - texture(Noise, R2 * p2.yw).xyz;
    vec3 noiseOutY = texture(Noise, R1 * p1.xw).xyz - texture(Noise, R2 * p2.zw).xyz;
    vec3 noiseOutZ = texture(Noise, R1 * p1.yw).xyz - texture(Noise, R2 * p2.xw).xyz;
    mat3 mat = mat3(noiseOutX, noiseOutY, noiseOutZ);
    return transpose(mat) * noiseScale;
}
// ---- end levitite.tesh helpers ----

// Copied verbatim from sable's sable_chunk.vsh — the 1.20.1 port of Veil's block_brightness:
// Minecraft's per-face directional shade ramp (down 0.5 / north-south 0.8 / east-west 0.6 / up 1.0),
// evaluated on a WORLD-space normal and weighted by |component| so the result stays in [0.5, 1.0].
float sable_block_brightness(vec3 n) {
    float up = max(n.y, 0.0);
    float down = max(-n.y, 0.0);
    float xc = abs(n.x);
    float zc = abs(n.z);
    float sum = up + down + xc + zc;
    if (sum < 1e-4) {
        return 1.0;
    }
    return (up * 1.0 + down * 0.5 + zc * 0.8 + xc * 0.6) / sum;
}

void main() {

    vec3 pos = Position + ChunkOffset;
    if (onSublevel > 0)
    {
        vec3 localVelocity = getVelocity(pos - offset);
        float lv = length(localVelocity);
        localVelocity *= (1.0 - exp(-lv / materialTransitionSpeed)) / (lv + 0.001);
        pos += localVelocity * float(onSublevel) * float(layerIndex) * 0.15;
    }

    vertexDistance = fog_distance(ModelViewMat, pos, FogShape);
    vertexColor = Color * minecraft_sample_lightmap(Sampler2, ivec2(vec2(UV2) * vec2(1.0, SableSkyLightScale)));
    vertexColor.rgb *= mix(vec3(1.0), vec3(sable_block_brightness(NormalMat * (ModelViewMat * vec4(Normal, 0.0)).xyz)), SableEnableNormalLighting);

    texCoord0 = UV0;

    // ---- folded upstream levitite.tesh main() (per original vertex instead of per sub-vertex) ----
    vec3 localPos = getLocalPosition(pos);
    vec3 vel = getVelocity(localPos);
    float l = onSublevel > 0 ? length(vel) : 0.0;
    float falloff = exp(-l / materialTransitionSpeed);
    float gravityScale = 1.0 - exp(-gravityStrength / 3.0);
    ghostLayerFullness = (1.0 - falloff * falloff) * gravityScale;
    ghostNoiseMagnitude = 0.0;

    if (layerIndex != 0)
    {
        vec3 p = localPos;
        float t = time / 200.0;
        p /= 50.0;

        //drag vector has low speed component, complement of that, and lastly the transition spike
        vec3 drag = getDragState(vel);
        //these are mapped to the noise textures in the order of mid, low and high frequency
        //such that the noise is fairly mobile at low speeds, frantic at the transition and calm at higher speeds
        vec3 modifier = drag.yxz * vec3(0.4, 0.3, 0.2);

        vec3 nudge = getNoiseFromPositionAndTime(vec4(p, t), modifier);
        if (l > 0.0001) //squish the noise offsets to move more along the direction of motion as the speed increases
            nudge = mix(vel * dot(nudge, vel) / dot(vel, vel), nudge, mix(1.0, 0.1, (1.0 - falloff) * (1.0 - falloff)));
        nudge *= ghostLayerFullness;
        pos += nudge;
    } else
    {
        //keep slight noisy shimmer for stationary blocks, otherwise use similar scaling as the noisy vertex offsets
        vec3 drag = onSublevel > 0 ? getDragState(vel) : vec3(1.0, 0.0, 0.0);
        float t = time / 500.0;
        vec3 localNoise = getNoiseFromPositionAndTime(vec4(localPos / 10.0, t), vec3(1.0, 0.0, 0.0) * vec3(0.7, 1.0, 1.0));
        vec3 pg = getGlobalPosition(localPos);
        vec3 n = getNoiseFromPositionAndTime(vec4(pg / 10.0, t), drag.yxz * vec3(0.7, 1.0, 1.0));
        n = mix(localNoise, n, gravityScale);
        ghostNoiseMagnitude = abs(n.x + n.y + n.z) * max(0.3, ghostLayerFullness);
    }

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    //slight offset towards the camera to avoid z-fighting with the stationary fallback blocks
    gl_Position.z -= 0.00001;
}
