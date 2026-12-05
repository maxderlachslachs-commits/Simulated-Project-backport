#version 150

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ChunkOffset;
uniform int FogShape;

// Sable dynamic directional shading uniforms.
// NormalMat holds the INVERSE of the camera-view rotation (set once per frame by the sub-level
// dispatcher). SableEnableNormalLighting toggles the effect (1.0 on). SableSkyLightScale scales the
// sky-light component of the lightmap coordinate.
uniform mat3 NormalMat;
uniform float SableEnableNormalLighting;
uniform float SableSkyLightScale;

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
out vec4 normal;

// Minecraft's per-face directional shade ramp (down 0.5 / north-south 0.8 / east-west 0.6 / up 1.0),
// evaluated on a WORLD-space normal and weighted by |component| so the result stays in [0.5, 1.0] and
// is exact for axis-aligned face normals.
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
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    vertexDistance = fog_distance(ModelViewMat, pos, FogShape);
    vertexColor = Color * minecraft_sample_lightmap(Sampler2, ivec2(vec2(UV2) * vec2(1.0, SableSkyLightScale)));

    // The mesh was baked with vanilla directional shading forced off (getShade -> 1.0) and flat-face
    // normals emitted straight up; here we recover the world-space normal and re-apply the face ramp so
    // shading follows the sub-level's live rotation. NormalMat = inverse(cameraViewRotation), so
    // NormalMat * (ModelViewMat * Normal) cancels the camera view and leaves the world-oriented normal.
    vec3 worldNormal = NormalMat * (ModelViewMat * vec4(Normal, 0.0)).xyz;
    vertexColor.rgb *= mix(vec3(1.0), vec3(sable_block_brightness(worldNormal)), SableEnableNormalLighting);

    texCoord0 = UV0;
    normal = ProjMat * ModelViewMat * vec4(Normal, 0.0);
}
