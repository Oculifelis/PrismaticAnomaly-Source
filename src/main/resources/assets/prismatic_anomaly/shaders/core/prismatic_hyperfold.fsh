#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

mat2 rot2(float a) {
    float c = cos(a), s = sin(a);
    return mat2(c, -s, s, c);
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

// The nearest of the five spectrum stops, so no texel takes a muddy in-between blend.
vec3 snapStop(vec3 c) {
    vec3 stops[5] = vec3[5](vec3(0.659, 0.267, 1.000), vec3(1.000, 0.235, 0.651), vec3(1.000, 0.847, 0.420),
                            vec3(0.169, 0.910, 1.000), vec3(0.173, 0.937, 0.659));
    vec3 best = stops[0];
    float bd = dot(c - best, c - best);
    for (int i = 1; i < 5; i++) {
        vec3 d = c - stops[i];
        float dd = dot(d, d);
        if (dd < bd) { bd = dd; best = stops[i]; }
    }
    return best;
}

// True 4D Hyper-Polytope SDF sliced into 3D space (constantly folding in & out of W!)
float map4D(vec3 p3, float t) {
    // Lift 3D ray point into 4D space with a shifting W-hyperplane
    vec4 p = vec4(p3, sin(t * 1.15) * 0.55);

    // 4D Double-Rotation across XW, YW, and ZW planes
    p.xw *= rot2(t * 0.95);
    p.yw *= rot2(t * 1.35);
    p.zw *= rot2(t * 0.72);
    p.xy *= rot2(-t * 0.60);

    // Non-Euclidean 4D kaleidoscope fold (creates impossible shifting facets)
    for (int i = 0; i < 3; i++) {
        p = abs(p) - vec4(0.34, 0.34, 0.34, 0.28);
        p.xw *= rot2(0.75 + sin(t * 0.5) * 0.25);
        p.yz *= rot2(0.55);
    }

    // 4D Hypercube / Cross-Polytope hybrid distance
    vec4 q = abs(p) - vec4(0.24);
    float hyperBox = length(max(q, 0.0)) + min(max(max(q.x, q.y), max(q.z, q.w)), 0.0);
    float hyperOct = (abs(p.x) + abs(p.y) + abs(p.z) + abs(p.w) - 0.52) * 0.5;
    float morph = 0.5 + 0.5 * sin(t * 1.6);
    return mix(hyperBox, hyperOct, morph) - 0.04;
}

void main() {
    // One texel per 1/16 block: the renderer puts the number of texels across the quad in the red channel.
    float n = max(8.0, floor(vertexColor.r * 255.0 + 0.5));
    vec2 uv = (floor(texCoord0 * n) + 0.5) / n;
    vec2 p = (uv - 0.5) * 2.0;
    float r = length(p);
    if (r > 1.0) discard;

    float t = GameTime * 1800.0;

    vec3 ro = vec3(0.0, 0.0, 2.35);
    vec3 rd = normalize(vec3(p, -1.65));

    float dist = 0.0;
    float glow = 0.0;
    float hit = 0.0;
    vec3 hitPos = vec3(0.0);

    for (int i = 0; i < 32; i++) {
        vec3 pos = ro + rd * dist;
        float d = map4D(pos, t);
        glow += exp(-abs(d) * 14.0) * 0.055;
        if (d < 0.008) {
            hit = 1.0;
            hitPos = pos;
            break;
        }
        if (dist > 4.2) break;
        dist += max(0.015, d * 0.72);
    }

    float edgeFade = smoothstep(1.0, 0.45, r);
    float strength = clamp((glow * 0.92 + hit * 0.95) * edgeFade, 0.0, 1.0);
    // The faint haze is cut; what stays is one hard spectrum stop at one of four set brightness steps.
    if (strength < 0.38) discard;
    float level = hit > 0.5 ? (strength > 0.7 ? 0.85 : 0.6) : (strength > 0.6 ? 0.38 : 0.2);
    vec3 col = snapStop(iridescent(length(hitPos) * 1.4 - t * 0.35 + r * 0.6)) * level;

    fragColor = vec4(col, vertexColor.a) * ColorModulator;
}
