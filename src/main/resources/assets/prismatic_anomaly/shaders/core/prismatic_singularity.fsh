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
    vec2 p = (texCoord0 - 0.5) * 2.0;
    float r = length(p);
    if (r > 1.0) discard;

    float t = GameTime * 2400.0;
    float a = atan(p.y, p.x);

    // Gravitational lensing swirl distortion
    float swirl = a + (2.4 / (r + 0.16)) - t * 2.8;
    float arms1 = sin(swirl * 3.0) * 0.5 + 0.5;
    float arms2 = cos(swirl * 6.0 - r * 14.0 + t * 4.0) * 0.5 + 0.5;
    float vortex = pow(max(arms1 * 0.65 + arms2 * 0.35, 0.0), 1.6);

    // Pitch-black event horizon + blazing photon ring
    float horizon = smoothstep(0.24, 0.32, r);
    float photonRing = exp(-abs(r - 0.33) * 24.0) * 2.2;
    float outerHalo = smoothstep(1.0, 0.38, r) * (0.4 + 0.6 * vortex);

    // Crackling chromatic lightning filaments
    float bolt = smoothstep(0.90, 0.99, sin(a * 11.0 + sin(r * 22.0 - t * 7.0) * 2.5));

    vec3 violet = vec3(0.69, 0.15, 1.0);
    vec3 magenta = vec3(1.0, 0.12, 0.62);
    vec3 cyan = vec3(0.0, 0.94, 1.0);
    vec3 gold = vec3(1.0, 0.84, 0.28);

    vec3 accretion = mix(violet, magenta, arms1);
    accretion = mix(accretion, cyan, arms2 * 0.65);

    vec3 col = accretion * outerHalo * horizon * 1.45;
    col += mix(gold, vec3(1.0), 0.55) * photonRing;
    col += mix(cyan, vec3(1.0), 0.5) * bolt * smoothstep(0.95, 0.35, r) * 1.6;

    float alpha = clamp((outerHalo * 0.85 + photonRing * 0.95 + bolt * 0.6) * vertexColor.a, 0.0, 1.0);
    if (alpha < 0.02) discard;

    fragColor = vec4(col, alpha) * ColorModulator;
}
