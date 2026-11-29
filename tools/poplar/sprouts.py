"""The shelf mushroom sprout's models and blockstate, and a check that every face shows its texture 1:1.

    python -I tools/poplar/sprouts.py            write the models and blockstate, then check
    python -I tools/poplar/sprouts.py check      check only (the sprout's and the shelf mushroom's models)

The sprout (gamedropsbackport:shelf_mushroom_sprout) is three smaller shelf mushrooms, made for north (its support to
the south, at z 16): a nub, a small cap with its stem, a cap a little smaller than the small mushroom's. Every element
is whole pixels, and every face shows the small mushroom's texture (shelf_mushroom_stage0, 32x32, so a texel is half a
uv unit) at one texel a pixel: a smaller face takes a part of the small mushroom's face, from the same corner, never
the whole face squeezed.

inset 0 to 4: the sprout moved that many pixels toward its support, so its back sits on a Dynamic Trees branch of
radius 8 - inset (the block computes inset in getActualState from what is behind it).
"""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
MODELS = os.path.join(ROOT, "src/main/resources/assets/gamedropsbackport/models/block")
STATES = os.path.join(ROOT, "src/main/resources/assets/gamedropsbackport/blockstates")
TEXELS_PER_UV = 2  # a 32x32 texture

# North-facing, in pixels: (from, to) for the cap and (optionally) the stem.
STAGES = [
    {"cap": ([7, 9, 14], [9, 11, 16])},
    {"cap": ([6, 9, 13], [10, 11, 16]), "stem": ([7, 8, 14], [9, 9, 16])},
    {"cap": ([4, 9, 11], [12, 11, 16]), "stem": ([6, 8, 13], [10, 9, 16])},
]
INSETS = 5


def face_size(face, frm, to):
    dx, dy, dz = (to[0] - frm[0], to[1] - frm[1], to[2] - frm[2])
    if face in ("north", "south"):
        return dx, dy
    if face in ("east", "west"):
        return dz, dy
    return dx, dz


def crop(uv, w, h):
    """The part of a face's uv rect the size of a w x h pixel face, from the rect's first corner, its direction kept."""
    u0, v0, u1, v1 = uv
    su = 1 if u1 >= u0 else -1
    sv = 1 if v1 >= v0 else -1
    return [u0, v0, u0 + su * w / TEXELS_PER_UV, v0 + sv * h / TEXELS_PER_UV]


def write():
    base = json.load(open(os.path.join(MODELS, "shelf_mushroom_stage0.json")))
    src = {"cap": base["elements"][0], "stem": base["elements"][1]}
    for stage, parts in enumerate(STAGES):
        for inset in range(INSETS):
            elements = []
            for name, (frm, to) in parts.items():
                frm = [frm[0], frm[1], frm[2] + inset]
                to = [to[0], to[1], to[2] + inset]
                faces = {}
                for face, f in src[name]["faces"].items():
                    if face == "south":
                        continue  # against its support
                    w, h = face_size(face, frm, to)
                    faces[face] = {"uv": crop(f["uv"], w, h), "texture": f["texture"]}
                elements.append({"name": name, "from": frm, "to": to, "faces": faces})
            model = {"textures": {"particle": base["textures"]["particle"], "small": base["textures"]["small"]}, "elements": elements}
            path = os.path.join(MODELS, "shelf_mushroom_sprout_stage%d_inset%d.json" % (stage, inset))
            with open(path, "w", newline="\n") as out:
                out.write(json.dumps(model, indent=2) + "\n")
    for stage in range(len(STAGES)):
        old = os.path.join(MODELS, "shelf_mushroom_sprout_stage%d.json" % stage)
        if os.path.exists(old):
            os.remove(old)
    variants = {}
    for facing, y in (("north", None), ("south", 180), ("west", 270), ("east", 90)):
        for inset in range(INSETS):
            for stage in range(len(STAGES)):
                v = {"model": "gamedropsbackport:shelf_mushroom_sprout_stage%d_inset%d" % (stage, inset)}
                if y:
                    v["y"] = y
                variants["facing=%s,inset=%d,stage=%d" % (facing, inset, stage)] = v
    with open(os.path.join(STATES, "shelf_mushroom_sprout.json"), "w", newline="\n") as out:
        out.write(json.dumps({"variants": variants}, indent=2) + "\n")


def check():
    """Every face of the sprout's and the shelf mushroom's models: whole pixels, its uv the face's size at 1:1."""
    bad = 0
    names = sorted(n for n in os.listdir(MODELS) if n.startswith("shelf_mushroom") and n.endswith(".json"))
    for n in names:
        model = json.load(open(os.path.join(MODELS, n)))
        for e in model.get("elements", []):
            frm, to = e["from"], e["to"]
            whole = all(float(c).is_integer() for c in frm + to)
            for face, f in e["faces"].items():
                w, h = face_size(face, frm, to)
                u0, v0, u1, v1 = f["uv"]
                uw, vh = abs(u1 - u0) * TEXELS_PER_UV, abs(v1 - v0) * TEXELS_PER_UV
                rot = f.get("rotation", 0) in (90, 270)
                if rot:
                    uw, vh = vh, uw
                if not whole or uw != w or vh != h:
                    bad += 1
                    print("%s %s %s: face %gx%g px, texture %gx%g texels%s" % (n, e.get("name", "?"), face, w, h, uw, vh,
                                                                            "" if whole else ", not whole pixels"))
    print("%d models checked, %d faces not 1:1" % (len(names), bad))
    return bad


if __name__ == "__main__":
    if len(sys.argv) < 2 or sys.argv[1] != "check":
        write()
    sys.exit(1 if check() else 0)
