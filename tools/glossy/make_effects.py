#!/usr/bin/env python3
"""
Writes the Glossy Look's effect files (src/main/resources/assets/polychrome/post_effect/
glossy_<strength>[_z01].json). They all use shaders/post/glossy.fsh; only the numbers differ.
Minecraft reads effect numbers from the JSON, so tuning = edit here, run this, rebuild.

Run:  python3 tools/glossy/make_effects.py
"""
import json
import math
import os

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "polychrome", "post_effect")

# reflections, smoothing, sheen, clarity
STRENGTHS = {
    "subtle": [0.30, 0.35, 0.06, 0.10],
    "glossy": [0.55, 0.55, 0.10, 0.15],
    "mirror": [0.85, 0.70, 0.14, 0.18],
}

# Minecraft's default 70 degree vertical FOV; near plane 0.05; a generous far plane; rays up to 48 blocks
CAMERA = [math.tan(math.radians(70) / 2), 0.05, 1024.0, 48.0]


def effect(numbers, zero_to_one):
    vec4 = lambda name, v: {"name": name, "type": "vec4", "value": v}
    return {
        "targets": {"swap": {}},
        "passes": [
            {
                "vertex_shader": "minecraft:core/screenquad",
                "fragment_shader": "polychrome:post/glossy",
                "inputs": [
                    {"sampler_name": "In", "target": "minecraft:main"},
                    {"sampler_name": "Depth", "target": "minecraft:main", "use_depth_buffer": True},
                ],
                "output": "swap",
                "uniforms": {"GlossConfig": [vec4("Gloss", numbers), vec4("Camera", [round(c, 5) for c in CAMERA]),
                                               vec4("DepthMode", [1.0 if zero_to_one else 0.0, 0.0, 0.0, 0.0])]},
            },
            {
                "vertex_shader": "minecraft:core/screenquad",
                "fragment_shader": "minecraft:post/blit",
                "inputs": [{"sampler_name": "In", "target": "swap"}],
                "uniforms": {"BlitConfig": [vec4("ColorModulate", [1.0, 1.0, 1.0, 1.0])]},
                "output": "minecraft:main",
            },
        ],
    }


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    # two depth ranges: OpenGL without clip control (-1..1, e.g. macOS) and 0..1 (others);
    # the mod asks the graphics device which one it has and picks the matching file
    for name, numbers in STRENGTHS.items():
        for z01 in (False, True):
            path = os.path.join(OUT, "glossy_%s%s.json" % (name, "_z01" if z01 else ""))
            with open(path, "w") as f:
                json.dump(effect(numbers, z01), f, indent=2)
                f.write("\n")
    print("wrote", len(STRENGTHS) * 2, "effects to", os.path.normpath(OUT))
