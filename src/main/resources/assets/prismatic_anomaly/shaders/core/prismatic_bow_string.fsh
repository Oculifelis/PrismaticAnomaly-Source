#version 150

// The Spectrum Longbow's string: a thin bright core with soft anti-aliased edges inside a faint glow, its colour
// drifting slowly through the five spectrum stops along the string. texCoord0.x runs along the string (0 at the upper
// tip, 1 at the lower), texCoord0.y across the ribbon (0 and 1 are the glow's outer edges, 0.5 the middle).

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

vec3 spectrum(float phase) {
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
    float x = abs(texCoord0.y * 2.0 - 1.0);
    // ribbon units per screen pixel, so the edge stays about one pixel soft at any size
    float px = max(fwidth(texCoord0.y) * 2.0, 1.0e-4);
    // core half width: a quarter of the ribbon, never thinner than about one pixel
    float core = max(0.25, 0.75 * px);
    float c = 1.0 - smoothstep(core - 0.75 * px, core + 0.75 * px, x);
    float halo = exp(-x * x * 7.0) * (1.0 - smoothstep(0.7, 1.0, x));
    // GameTime is the day fraction; x120 is one trip through the spectrum every 200 ticks (ten seconds)
    vec3 hue = spectrum(texCoord0.x * 0.55 - GameTime * 120.0);
    vec3 col = hue * halo * 0.5 + mix(hue, vec3(1.0), 0.55) * c;
    float a = vertexColor.a * ColorModulator.a;
    if (max(col.r, max(col.g, col.b)) * a < 0.002) {
        discard;
    }
    fragColor = vec4(col, a);
}
