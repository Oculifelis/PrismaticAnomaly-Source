#version 150

// The Prismatic Rift's night sky (client/PrismaticRiftSky), drawn over the vanilla sky while the Choir of the Rift is
// out or the rift night runs. Everything comes from the view direction per pixel, so the cube's faces never show.
//   Params[0]: seconds, fade alpha (0..1), speed, opacity
//   Params[1]: bands, caustics, shafts, stars (strengths)
//   Params[2]: horizon (elevation where the light starts), hue shift, prism yaw (radians), prism height (0..1)
// Deep and High are the night colours at the horizon and the zenith.
uniform mat4 Params;
uniform vec4 Deep;
uniform vec4 High;

in vec3 skyDir;

out vec4 fragColor;

const float TAU = 6.2831853;

float hash3(vec3 p) {
    p = fract(p * 0.3183099 + vec3(0.11, 0.17, 0.23));
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

// a soft rainbow: red, gold, green, cyan, blue, violet, magenta, round again
vec3 spectrum(float h) {
    vec3 c = clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
    return c * c * (3.0 - 2.0 * c);
}

// three crossing wave trains; where they agree the light gathers into thin bright lines, like light under water
float caustic(vec2 p, float t) {
    float a = sin(dot(p, vec2(1.00, 0.00)) * 3.1 + t * 0.11);
    float b = sin(dot(p, vec2(-0.50, 0.866)) * 3.1 - t * 0.09 + 1.3);
    float c = sin(dot(p, vec2(-0.50, -0.866)) * 3.1 + t * 0.07 + 2.1);
    float k = 1.0 - abs(a + b + c) / 3.0;
    return pow(k, 7.0);
}

void main() {
    vec3 d = normalize(skyDir);
    float t = Params[0].x * Params[0].z;
    float e = d.y;

    // the night itself: deep violet, a little lighter overhead
    vec3 col = mix(Deep.rgb, High.rgb, smoothstep(-0.2, 0.85, e));
    float above = smoothstep(Params[2].x - 0.10, Params[2].x + 0.22, e);

    // slow spectral ribbons drifting across the sky, each one its own small rainbow
    vec3 axis = normalize(vec3(0.55, 0.25, 0.80));
    float warp = 0.10 * sin(d.x * 3.1 + t * 0.050) + 0.07 * sin(d.z * 4.3 - t * 0.037) + 0.05 * sin((d.x + d.z) * 7.0 + t * 0.023);
    float w = dot(d, axis) + warp;
    float r1 = pow(0.5 + 0.5 * sin(w * 7.0 + t * 0.040), 5.0);
    float r2 = pow(0.5 + 0.5 * sin(w * 11.0 - t * 0.030 + 1.7), 9.0);
    float mask = 0.55 + 0.45 * sin(dot(d, vec3(2.3, 0.0, -1.7)) + t * 0.020);
    col += spectrum(w * 1.6 + t * 0.006 + Params[2].y) * (r1 * 0.55 + r2 * 0.35) * mask * Params[1].x * above;

    // refraction caustics on the dome, split into red, green and blue like light through a prism
    vec2 p = d.xz / (abs(d.y) + 0.35) * 2.2;
    vec3 cau = vec3(caustic(p, t), caustic(p * 1.018, t), caustic(p * 1.036, t));
    cau += 0.5 * vec3(caustic(p * 0.53 + 3.7, t * 0.8), caustic(p * 0.54 + 3.7, t * 0.8), caustic(p * 0.55 + 3.7, t * 0.8));
    col += cau * mix(vec3(0.55, 0.35, 1.0), vec3(0.3, 0.9, 1.0), 0.5 + 0.5 * sin(w * 3.0)) * Params[1].y * above * 0.45;

    // the prism: a bright point high in the sky fanning a slow wheel of rainbow shafts
    float yaw = Params[2].z;
    float ph = Params[2].w;
    vec3 P = normalize(vec3(cos(yaw) * (1.0 - ph), 0.25 + ph, sin(yaw) * (1.0 - ph)));
    vec3 b1 = normalize(cross(P, vec3(0.0, 1.0, 0.0)));
    vec3 b2 = cross(P, b1);
    float cd = dot(d, P);
    float ang = atan(dot(d, b2), dot(d, b1));
    float fan = pow(0.5 + 0.5 * sin(ang * 9.0 + t * 0.020), 10.0) + 0.5 * pow(0.5 + 0.5 * sin(ang * 5.0 - t * 0.013 + 0.8), 14.0);
    float reach = smoothstep(-0.25, 0.95, cd) * (1.0 - smoothstep(0.992, 1.0, cd));
    col += spectrum(ang / TAU * 2.0 + t * 0.004 + Params[2].y) * fan * reach * Params[1].z * above * 0.6;
    float cdp = max(cd, 0.0);
    col += vec3(1.0, 0.96, 1.0) * pow(cdp, 400.0) * Params[1].z + spectrum(t * 0.01) * pow(cdp, 24.0) * 0.25 * Params[1].z;

    // stars that twinkle slowly in every colour
    vec3 g = d * 140.0;
    vec3 cell = floor(g);
    float h = hash3(cell);
    float star = step(1.0 - 0.02 * Params[1].w, h) * smoothstep(0.42, 0.0, length(fract(g) - 0.5));
    float twinkle = 0.6 + 0.4 * sin(t * 0.6 + h * 40.0);
    col += (spectrum(h * 7.0) * 0.6 + 0.4) * star * twinkle * smoothstep(-0.05, 0.10, e);

    fragColor = vec4(col, Params[0].y * Params[0].w);
}
