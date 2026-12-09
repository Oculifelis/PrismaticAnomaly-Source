#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

vec3 iridescent(float phase) {
    float p = fract(phase) * 5.0;
    vec3 c0 = vec3(0.66, 0.27, 1.00); // Neon Violet
    vec3 c1 = vec3(1.00, 0.24, 0.65); // Rose Magenta
    vec3 c2 = vec3(1.00, 0.85, 0.42); // Astral Gold
    vec3 c3 = vec3(0.17, 0.91, 1.00); // Starlight Cyan
    vec3 c4 = vec3(0.17, 0.94, 0.66); // Bioluminescent Viridian
    if (p < 1.0) return mix(c0, c1, smoothstep(0.0, 1.0, p));
    if (p < 2.0) return mix(c1, c2, smoothstep(0.0, 1.0, p - 1.0));
    if (p < 3.0) return mix(c2, c3, smoothstep(0.0, 1.0, p - 2.0));
    if (p < 4.0) return mix(c3, c4, smoothstep(0.0, 1.0, p - 3.0));
    return mix(c4, c0, smoothstep(0.0, 1.0, p - 4.0));
}

void main() {
    float t = GameTime * 2400.0;
    float u = texCoord0.x;
    float v = texCoord0.y;

    float angle = u * 6.2831853;
    float helix1 = sin(v * 14.0 - t * 4.8 + angle * 2.0) * 0.5 + 0.5;
    float helix2 = cos(v * 26.0 - t * 7.6 - angle * 3.0) * 0.5 + 0.5;
    float veins = pow(max(helix1 * 0.55 + helix2 * 0.45, 0.0), 1.7);
    float lightning = smoothstep(0.74, 0.97, helix1 * helix2 * 1.5);
    float vFade = smoothstep(0.0, 0.10, v) * (1.0 - smoothstep(3.25, 3.5, v));

    vec3 prism = iridescent(v * 0.45 - t * 0.35 + u * 0.8);
    vec3 baseCol = mix(vertexColor.rgb, prism, 0.65);
    vec3 plasma = mix(baseCol, vec3(0.99, 0.99, 1.0), veins * 0.55 + lightning * 0.85);

    float alpha = clamp((0.34 + veins * 0.68 + lightning * 0.60) * max(0.35, vFade) * vertexColor.a, 0.0, 1.0);
    if (alpha < 0.02) discard;

    fragColor = vec4(plasma, alpha) * ColorModulator;
}
