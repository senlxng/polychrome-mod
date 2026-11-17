#version 330

// Polychrome Focus Mode: a clean, slightly glossy look on top of the darkened world.
//  - soft glow around bright things (entities are lit fully, the world is dark, so mostly them)
//  - light sharpening so edges stay crisp
//  - a gentle S-curve and a touch more colour
//  - a faint vignette that pulls the eye to the middle

uniform sampler2D InSampler;

in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform FocusConfig {
    float Gloss;
    float Sharpen;
    float Contrast;
    float Vignette;
};

out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

vec3 tap(vec2 offset) {
    return texture(InSampler, texCoord + offset).rgb;
}

void main() {
    vec2 px = 1.0 / InSize;
    vec3 colour = tap(vec2(0.0));

    // sharpen: push away from the average of the 4 neighbours
    vec3 near = (tap(vec2(px.x, 0.0)) + tap(vec2(-px.x, 0.0)) + tap(vec2(0.0, px.y)) + tap(vec2(0.0, -px.y))) * 0.25;
    colour += (colour - near) * Sharpen;

    // gloss: 8 directions x 2 distances, only the bright parts add light back
    float scale = max(InSize.y / 540.0, 1.0);
    vec3 glow = vec3(0.0);
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.7853982;
        vec2 dir = vec2(cos(a), sin(a)) * px * scale;
        vec3 s1 = tap(dir * 3.0);
        vec3 s2 = tap(dir * 7.0);
        glow += s1 * max(dot(s1, LUMA) - 0.7, 0.0) * 0.6;
        glow += s2 * max(dot(s2, LUMA) - 0.7, 0.0) * 0.4;
    }
    colour += glow * (Gloss / 8.0) * 3.0; // only the brightest parts (lit mobs/players) glow

    // clean tone curve + a little saturation
    colour = clamp(colour, 0.0, 1.0);
    colour = mix(colour, colour * colour * (3.0 - 2.0 * colour), Contrast);
    float l = dot(colour, LUMA);
    colour = mix(vec3(l), colour, 1.0 + Contrast * 0.5);

    // vignette
    vec2 d = texCoord - 0.5;
    colour *= 1.0 - dot(d, d) * Vignette;

    fragColor = vec4(clamp(colour, 0.0, 1.0), 1.0);
}
