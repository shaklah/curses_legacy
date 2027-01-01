#version 150
#moj_import <fog.glsl>
#moj_import <curseslegacy:curse_palette.glsl>

uniform sampler2D Sampler0;
uniform int MaskMode;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in float vertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec4 source = texture(Sampler0, texCoord0);
    if (source.a < 0.1) discard;
    vec4 color = source * vertexColor * ColorModulator;
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
    color *= lightMapColor;
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
    if (MaskMode == 3) {
        fragColor = linear_fog(source * ColorModulator, vertexDistance, FogStart, FogEnd, FogColor);
        fragColor.a = source.a * vertexColor.a * ColorModulator.a;
        return;
    }
    bool cursed = MaskMode == 2 || (MaskMode == 1
        ? source.a < 254.5 / 255.0
        : isCurseColor(source.rgb));
    fragColor.a = cursed ? 250.0 / 255.0 : 1.0;
}
