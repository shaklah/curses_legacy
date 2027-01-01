#version 150

uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

void main() {
    vec4 source = texture(Sampler0, texCoord0);
    if (source.a * vertexColor.a < 0.1) discard;
    fragColor = vec4(source.rgb, 250.0 / 255.0);
}
