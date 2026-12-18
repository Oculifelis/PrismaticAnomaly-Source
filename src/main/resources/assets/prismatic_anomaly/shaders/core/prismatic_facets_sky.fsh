#version 150

// The Thousand Facets' sky (client/FacetsSky), drawn over the vanilla sky while the boss is near. The sky turns into a
// dome of tinted glass facets with glowing seams, and the moon splits into seven coloured copies. When the boss calls
// the storm down, panes flash white and drop out of the dome. When it becomes the giant, the dome breaks: more panes
// fall away to show bright light behind them and the seams crack and burn.
//   Params[0]: seconds, fade alpha (0..1), stage (1 small, 2 storm, 3 giant; fractions while changing), opacity
//   Params[1]: facet scale, seam strength, moons strength, stars strength
//   Params[2]: moon yaw (radians), flash (0..1), hue shift, unused
// Deep and High are the night colours at the horizon and the zenith.
uniform mat4 Params;
uniform vec4 Deep;
uniform vec4 High;

in vec3 skyDir;

out vec4 fragColor;

const float TAU = 6.2831853;

float hash2(vec2 p) {
    p = fract(p * vec2(0.1031, 0.1030));
    p += dot(p, p.yx + 33.33);
    return fract((p.x + p.y) * p.x);
}

float hash3(vec3 p) {
    p = fract(p * 0.3183099 + vec3(0.11, 0.17, 0.23));
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

vec3 spectrum(float h) {
    vec3 c = clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
    return c * c * (3.0 - 2.0 * c);
}

// the boss's own glass: cyan, magenta, violet, rose, deep blue
vec3 tint(float h) {
    if (h < 0.24) return vec3(0.07, 0.40, 0.52);
    if (h < 0.48) return vec3(0.52, 0.08, 0.36);
    if (h < 0.70) return vec3(0.30, 0.12, 0.58);
    if (h < 0.86) return vec3(0.62, 0.22, 0.40);
    return vec3(0.10, 0.10, 0.30);
}

void main() {
    vec3 d = normalize(skyDir);
    float t = Params[0].x;
    float alpha = Params[0].y;
    float stage = Params[0].z;
    float e = d.y;

    vec3 col = mix(Deep.rgb, High.rgb, smoothstep(-0.2, 0.85, e));

    // stars behind the glass
    vec3 g = d * 150.0;
    float sh = hash3(floor(g));
    float star = step(0.982, sh) * smoothstep(0.42, 0.0, length(fract(g) - 0.5));
    col += (spectrum(sh * 7.0) * 0.5 + 0.5) * star * (0.6 + 0.4 * sin(t * 0.7 + sh * 40.0)) * Params[1].w * smoothstep(-0.05, 0.1, e);

    // the dome: a triangle lattice laid over the sky round the zenith, rings of panes growing toward the horizon
    float scale = Params[1].x;
    vec2 p = d.xz / (max(e, -0.05) + 0.55) * scale;
    float turn = t * 0.004;
    p = mat2(cos(turn), -sin(turn), sin(turn), cos(turn)) * p;
    vec2 s = vec2(p.x - p.y * 0.57735, p.y * 1.1547);
    vec2 cell = floor(s);
    vec2 f = fract(s);
    float upper = step(1.0, f.x + f.y);
    float edge = upper > 0.5 ? min(min(1.0 - f.x, 1.0 - f.y), f.x + f.y - 1.0) : min(min(f.x, f.y), 1.0 - f.x - f.y);
    vec2 id = cell * 2.0 + vec2(upper, 0.0);
    float h = hash2(id + 7.3);
    float h2 = hash2(id * 1.7 + 19.1);

    float dome = smoothstep(-0.06, 0.12, e);
    // panes that dropped out: some when the storm was called down, many more when the giant broke the dome
    float called = clamp(stage - 1.0, 0.0, 1.0);
    float broken = clamp(stage - 2.0, 0.0, 1.0);
    float gone = called * 0.22 + broken * 0.40;
    // the moment a pane goes it flashes white
    float edgeT = (h2 - gone) * 18.0;
    float falling = (stage > 1.0 && stage < 2.0) || (stage > 2.0 && stage < 3.0) ? exp(-edgeT * edgeT) : 0.0;
    bool hole = h2 < gone;

    vec3 glass = tint(h);
    float shade = 0.55 + 0.45 * (f.x * 0.6 + (1.0 - f.y) * 0.4);
    float seam = smoothstep(0.045, 0.0, edge) * Params[1].y;
    float glint = pow(max(0.0, sin(t * 0.35 + h * 40.0)), 24.0);

    vec3 dc;
    float da;
    if (hole) {
        // behind a fallen pane: deep night, or after the dome breaks, hot light pouring through
        vec3 behind = mix(vec3(0.05, 0.02, 0.10), vec3(1.0, 0.78, 0.95), broken);
        float rim = smoothstep(0.10, 0.0, edge);
        dc = behind * (0.6 + 0.4 * sin(t * 0.8 + h * 30.0) * broken) + vec3(1.0, 0.85, 1.0) * rim * (0.6 + broken);
        da = broken * 0.9 + rim * 0.8;
    } else {
        dc = glass * shade * 0.9 + glass * glint * 1.2;
        da = 0.62;
    }
    // seams glow, and crack wider and brighter once the dome breaks
    float crack = smoothstep(0.08 + 0.05 * broken, 0.0, edge) * broken * (0.5 + 0.5 * sin(t * 1.3 + h * 20.0));
    dc += vec3(1.0, 0.86, 1.0) * (seam * (0.55 + 0.25 * sin(t * 0.5 + h2 * 12.0)) + crack * 1.4);
    da = max(da, seam * 0.9 + crack);
    dc += vec3(1.0) * falling * 1.5;
    da = max(da, falling);
    col = mix(col, dc, clamp(da, 0.0, 1.0) * dome * Params[0].w);

    // seven coloured moons in an arc, where the moon split
    float yaw = Params[2].x;
    float moons = 0.0;
    vec3 mcol = vec3(0.0);
    for (int k = 0; k < 7; k++) {
        float el = radians(72.0 - float(k) * 7.5);
        float az = yaw + float(k) * 0.075;
        vec3 m = vec3(cos(el) * cos(az), sin(el), cos(el) * sin(az));
        float c = dot(d, m);
        float disc = smoothstep(0.99905, 0.99935, c);
        float halo = pow(max(c, 0.0), 900.0) * 0.6;
        vec3 mc = spectrum(float(k) / 7.0 + Params[2].z);
        mcol += mc * (disc * 1.2 + halo);
        moons = max(moons, disc);
    }
    col = mix(col, col + mcol, Params[1].z);

    // a flash over everything when the form changes
    col += vec3(1.0, 0.9, 1.0) * Params[2].y * 0.6;

    fragColor = vec4(col, alpha);
}
