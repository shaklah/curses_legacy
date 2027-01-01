#version 150

uniform sampler2D DiffuseSampler;
uniform sampler2D ParticleSampler;
uniform sampler2D EntitySampler;
uniform float SeparateParticles;
uniform float DesaturateFactor;
uniform float SpreadFactor;
uniform float DarkenFactor;
uniform float TintFactor;
uniform vec3 TintColor;

in vec2 texCoord;

out vec4 fragColor;

vec3 spread(vec3 color, float factor) {
    float level = dot(color, vec3(0.2126, 0.7152, 0.0722));
    float slope = smoothstep(0.15, 0.82, level) - 0.62;
    return clamp(color * (1.0 + slope * factor), 0.0, 1.0);
}

vec3 desaturate(vec3 color, float factor) {
    float grey = dot(color, vec3(0.2126, 0.7152, 0.0722));
    return mix(color, vec3(grey), clamp(factor, 0.0, 1.0));
}

void main() {
    vec4 texel = texture(DiffuseSampler, texCoord);
    vec3 rgb = clamp(texel.rgb, 0.0, 1.0);

    rgb = spread(rgb, SpreadFactor);
    float cursed = 1.0 - step(1.5, abs(texel.a * 255.0 - 250.0));
    if (SeparateParticles > 0.5) {
        float entityAlpha = texture(EntitySampler, texCoord).a;
        cursed = max(cursed, 1.0 - step(1.5, abs(entityAlpha * 255.0 - 250.0)));
        float particleAlpha = texture(ParticleSampler, texCoord).a;
        cursed = max(cursed, 1.0 - step(1.5, abs(particleAlpha * 255.0 - 250.0)));
    }
    float preserve = cursed;
    rgb = desaturate(rgb, DesaturateFactor * (1.0 - preserve));

    float luminance = dot(rgb, vec3(0.299, 0.587, 0.114));
    float tonalWeight = smoothstep(0.0, 0.17, luminance) * (1.0 - 0.83 * smoothstep(0.35, 0.96, luminance));
    float tintWeight = clamp(TintFactor, 0.0, 1.0) * tonalWeight * 0.62;
    vec3 shaded = rgb * 0.70 + TintColor * (0.08 + 0.56 * luminance);
    rgb = mix(rgb, shaded, tintWeight);

    rgb *= 1.0 - clamp(DarkenFactor, 0.0, 0.50) * (1.0 - preserve);

    fragColor = vec4(clamp(rgb, 0.0, 1.0), 1.0);
}
