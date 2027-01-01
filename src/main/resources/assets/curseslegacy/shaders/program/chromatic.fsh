#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 OutSize;
uniform float Pulse;
uniform float Factor;
uniform float Chroma;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 uv = texCoord;
    vec2 centered = uv - vec2(0.5);
    vec3 col = texture(DiffuseSampler, uv).rgb;
    float edge = smoothstep(0.22, 0.62, length(centered)) * clamp(Factor, 0.0, 1.0);
    if (edge > 0.001) {
        vec2 size = max(OutSize, vec2(1.0));
        float radius = (2.0 + 5.0 * Pulse) * clamp(size.y / 720.0, 0.5, 2.5);
        vec2 offset = normalize(centered * size) * radius * edge / size;
        vec2 limit = 0.5 / size;
        vec3 inner = texture(DiffuseSampler, clamp(uv - offset, limit, 1.0 - limit)).rgb;
        vec3 outer = texture(DiffuseSampler, clamp(uv + offset, limit, 1.0 - limit)).rgb;
        vec3 split = vec3(inner.r, col.g, outer.b);
        vec3 smear = (inner + outer) * 0.5;
        col = mix(col, mix(smear, split, Chroma), edge * (0.45 + 0.35 * Pulse));
    }
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
