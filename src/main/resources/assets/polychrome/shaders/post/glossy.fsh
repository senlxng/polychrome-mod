#version 330
#extension GL_ARB_separate_shader_objects : require

// Polychrome Glossy Look: a clean, polished world.
//  1. Smooth: an edge-aware blur evens out the busy pixel textures on surfaces, but keeps the
//     edges between blocks/objects (it checks colour and depth before mixing a neighbour).
//  2. Reflect: each surface's direction comes from the depth buffer; a short ray is traced
//     across the screen in the reflected direction and the scene it meets is mixed in, more at
//     shallow angles (like real gloss: a floor seen from afar reflects more than one underfoot).
//  3. Sheen: a little extra clarity and a soft highlight on the reflections.
// Runs right after the world is drawn, before your hand, so the hand stays as it is.
// Strength numbers come from post_effect/glossy_*.json (tools/glossy/make_effects.py).

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(location = 0) in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform GlossConfig {
    vec4 Gloss;  // x = reflection strength, y = smoothing, z = sheen, w = clarity
    vec4 Camera; // x = tan(half vertical FOV), y = near plane, z = far plane, w = max ray length (blocks)
    vec4 DepthMode; // x = 1 if the depth range is 0..1 (else -1..1)
};

layout(location = 0) out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

// Minecraft 26.x uses REVERSED depth: near = 1, far (and the sky) = 0.
float linearDepth(float d) {
    float n = Camera.y;
    float f = Camera.z;
    if (DepthMode.x > 0.5) {
        return (f * n / (f - n)) / max(d + n / (f - n), 1e-6);
    }
    float ndc = d * 2.0 - 1.0;
    return (2.0 * n * f / (f - n)) / max(ndc + (n + f) / (f - n), 1e-6);
}

bool isSky(float d) {
    return d <= 0.000001;
}

float aspect() {
    return InSize.x / InSize.y;
}

// view-space position of a screen point (camera looks down -z)
vec3 viewPos(vec2 uv) {
    float z = linearDepth(texture(DepthSampler, uv).r);
    vec2 ndc = uv * 2.0 - 1.0;
    return vec3(ndc.x * aspect() * Camera.x * z, ndc.y * Camera.x * z, -z);
}

vec2 project(vec3 p) {
    vec2 ndc = p.xy / (-p.z) / vec2(aspect() * Camera.x, Camera.x);
    return ndc * 0.5 + 0.5;
}

void main() {
    vec2 px = 1.0 / InSize;
    float rawDepth = texture(DepthSampler, texCoord).r;
    vec3 base = texture(InSampler, texCoord).rgb;

    if (isSky(rawDepth)) { // sky: leave it alone
        fragColor = vec4(base, 1.0);
        return;
    }

    vec3 p = viewPos(texCoord);
    float dist = -p.z;

    // ---- 1. smooth surfaces (edge-aware) ----
    vec3 sum = base;
    float wsum = 1.0;
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.7853982;
        vec2 o = vec2(cos(a), sin(a)) * px * (1.5 + float(i & 1));
        vec3 c = texture(InSampler, texCoord + o).rgb;
        float dz = abs(linearDepth(texture(DepthSampler, texCoord + o).r) - dist) / max(dist, 1.0);
        vec3 dc = c - base;
        float w = exp(-dot(dc, dc) * 8.0) * step(dz, 0.04);
        sum += c * w;
        wsum += w;
    }
    vec3 col = mix(base, sum / wsum, Gloss.y);

    // ---- surface direction from depth (pick the flatter side so block edges don't smear) ----
    vec3 pxR = viewPos(texCoord + vec2(px.x, 0.0));
    vec3 pxL = viewPos(texCoord - vec2(px.x, 0.0));
    vec3 pyU = viewPos(texCoord + vec2(0.0, px.y));
    vec3 pyD = viewPos(texCoord - vec2(0.0, px.y));
    vec3 dx = abs(pxR.z - p.z) < abs(p.z - pxL.z) ? pxR - p : p - pxL;
    vec3 dy = abs(pyU.z - p.z) < abs(p.z - pyD.z) ? pyU - p : p - pyD;
    vec3 n = normalize(cross(dx, dy));
    vec3 v = normalize(p);
    if (dot(n, v) > 0.0) {
        n = -n;
    }

    // ---- 2. reflections (screen-space ray march) ----
    float cosV = clamp(dot(-v, n), 0.0, 1.0);
    float fresnel = 0.04 + 0.96 * pow(1.0 - cosV, 5.0);
    float amount = Gloss.x * mix(0.18, 1.0, fresnel) * (1.0 - smoothstep(40.0, 90.0, dist)); // far away: fade out
    amount *= smoothstep(0.25, 0.6, n.y); // only surfaces facing up on screen (floors, water, block tops)

    vec3 r = normalize(reflect(v, n));
    vec3 q = p + n * (0.02 * dist);
    float stepLen = max(0.08, dist * 0.02);
    vec3 refl = vec3(0.0);
    float hit = 0.0;
    float travelled = 0.0;
    float prevDiff = -1.0;
    vec2 huv = texCoord;
    for (int i = 0; i < 28; i++) {
        q += r * stepLen;
        travelled += stepLen;
        if (q.z > -Camera.y || travelled > Camera.w) {
            break; // behind the camera or too far
        }
        huv = project(q);
        if (huv.x < 0.0 || huv.x > 1.0 || huv.y < 0.0 || huv.y > 1.0) {
            break;
        }
        float sceneD = texture(DepthSampler, huv).r;
        float sceneZ = linearDepth(sceneD);
        float diff = -q.z - sceneZ;
        // a hit only where the ray really crosses a surface (was in front, now just behind it);
        // passing far behind an object is not a hit (that made ghost stripes)
        if (prevDiff <= 0.0 && diff > 0.0 && diff < stepLen * 1.2 + 0.1 && !isSky(sceneD)) {
            // refine: step back half by half to the surface
            vec3 a = q - r * stepLen;
            vec3 b = q;
            for (int k = 0; k < 4; k++) {
                vec3 m = (a + b) * 0.5;
                vec2 muv = project(m);
                if (-m.z > linearDepth(texture(DepthSampler, muv).r)) {
                    b = m;
                } else {
                    a = m;
                }
            }
            huv = project(b);
            hit = 1.0;
            break;
        }
        prevDiff = diff;
        stepLen *= 1.12;
    }
    if (hit > 0.0) {
        vec2 edge = min(huv, 1.0 - huv);
        float fade = smoothstep(0.0, 0.08, min(edge.x, edge.y)) * (1.0 - travelled / Camera.w);
        // two close taps: a slightly soft (not mirror-sharp) reflection
        vec2 j = px * 1.5;
        refl = (texture(InSampler, huv + j).rgb + texture(InSampler, huv - j).rgb) * 0.5;
        col = mix(col, refl, amount * fade);
    }

    // ---- 3. sheen + clarity ----
    float l = dot(col, LUMA);
    col += col * fresnel * Gloss.z;                            // soft shine at grazing angles
    col = mix(vec3(l), col, 1.0 + Gloss.w * 0.5);              // a little cleaner colour
    col = mix(col, col * col * (3.0 - 2.0 * col), Gloss.w);    // gentle contrast

    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
