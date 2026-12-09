#version 150

in vec2 texCoord0;
in vec4 vertexColor;

float sq(float x) { return x * x; }

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(234.34, 435.345));
    p += dot(p, p + 34.23);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash21(i), hash21(i + vec2(1.0, 0.0)), f.x),
        mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), f.x),
        f.y
    );
}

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
    vec2 p = (texCoord0 - 0.5) * 2.0;
    float r = length(p);
    if (r > 1.0) discard;

    float t = GameTime * 1600.0;
    float a = atan(p.y, p.x);

    // Branching molten prismatic ground fissures
    float n1 = noise(p * 4.5 + vec2(0.0, t * 0.15));
    float n2 = noise(p * 9.0 - vec2(t * 0.2, 0.0));
    float crack1 = smoothstep(0.11, 0.015, abs(n1 - 0.5));
    float crack2 = smoothstep(0.09, 0.012, abs(n2 - 0.5));
    float radial = smoothstep(0.14, 0.015, abs(sin(a * 7.0 + n1 * 3.8))) * smoothstep(1.0, 0.15, r);
    float cracks = clamp(crack1 + crack2 * 0.75 + radial * 0.85, 0.0, 1.0);

    // Scorched arcane outer ring + molten heat core
    float outerRing = exp(-sq((r - 0.78) / 0.08)) * (0.65 + 0.35 * sin(a * 16.0 - t * 2.0));
    float heatCore = exp(-sq(r / 0.38)) * (0.75 + 0.25 * sin(t * 4.0 + n2 * 5.0));
    float edgeFade = smoothstep(1.0, 0.18, r);

    // True iridescent color-shift flowing through the fissures!
    vec3 prism = iridescent(r * 1.1 - t * 0.22 + n1 * 0.65);
    vec3 col = mix(vertexColor.rgb, prism, 0.72) * (cracks * 1.35 + outerRing * 1.1 + heatCore * 0.8);
    col += vec3(0.98, 0.99, 1.0) * (cracks * heatCore * 0.95);

    float alpha = clamp((cracks * 0.92 + outerRing * 0.75 + heatCore * 0.72 + 0.15 * edgeFade) * edgeFade * vertexColor.a, 0.0, 1.0);
    if (alpha < 0.02) discard;

    fragColor = vec4(col, alpha) * ColorModulator;
}
