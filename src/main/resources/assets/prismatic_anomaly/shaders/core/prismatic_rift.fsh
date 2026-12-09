#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(234.34, 435.345));
    p += dot(p, p + 34.23);
    return fract(p.x * p.y);
}

void main() {
    vec2 centered = texCoord0 - vec2(0.5);
    float r = length(centered) * 2.0;
    if (r > 1.0) {
        discard;
    }

    float angle = atan(centered.y, centered.x);
    float t = GameTime * 1200.0;

    // Multi-arm cosmic spiral nebula
    float spiral1 = sin(angle * 4.0 - t * 2.4 + r * 11.0) * 0.5 + 0.5;
    float spiral2 = cos(angle * 7.0 + t * 1.7 - r * 9.0) * 0.5 + 0.5;
    float nebula = smoothstep(0.15, 0.85, spiral1 * 0.6 + spiral2 * 0.4) * (1.0 - smoothstep(0.55, 0.92, r));

    // Crisp concentric rune rings with chromatic aberration
    float innerRing = smoothstep(0.56, 0.68, r) * (1.0 - smoothstep(0.71, 0.84, r));
    float outerRing = smoothstep(0.80, 0.90, r) * (1.0 - smoothstep(0.92, 1.0, r));
    float runeNotches = smoothstep(0.35, 0.85, sin(angle * 16.0 + t * 2.2) * 0.5 + 0.5);
    float counterNotches = smoothstep(0.45, 0.90, cos(angle * 10.0 - t * 3.1) * 0.5 + 0.5);

    // Dense twinkling dual-layer starfield inside the void core
    vec2 starUv = centered * 22.0;
    vec2 cell = floor(starUv);
    vec2 local = fract(starUv) - 0.5;
    float rnd = hash21(cell);
    float star = 0.0;
    if (rnd > 0.72 && r < 0.76) {
        float twinkle = 0.5 + 0.5 * sin(t * (2.5 + rnd * 6.0) + rnd * 31.4);
        float d = length(local);
        star = smoothstep(0.28, 0.01, d) * twinkle;
    }

    vec3 voidCore = vec3(0.025, 0.01, 0.06);
    vec3 cyanAccent = vec3(0.0, 0.95, 1.0);
    vec3 magentaAccent = vec3(1.0, 0.12, 0.62);
    vec3 goldAccent = vec3(1.0, 0.84, 0.28);

    vec3 col = voidCore * (1.0 - smoothstep(0.60, 0.90, r));
    col += mix(vertexColor.rgb, magentaAccent, spiral2 * 0.45) * nebula * 0.55;
    col += mix(cyanAccent, goldAccent, fract(rnd * 9.7)) * star * 1.75;
    col += mix(vertexColor.rgb, cyanAccent, 0.35) * innerRing * (0.9 + 0.65 * runeNotches);
    col += mix(goldAccent, vertexColor.rgb, 0.4) * outerRing * (0.95 + 0.55 * counterNotches);

    float coreAlpha = (1.0 - smoothstep(0.68, 0.98, r)) * 0.88;
    float alpha = clamp(max(coreAlpha, (innerRing + outerRing) * 0.98) * vertexColor.a, 0.0, 1.0);
    if (alpha < 0.02) {
        discard;
    }

    fragColor = vec4(col, alpha) * ColorModulator;
}
