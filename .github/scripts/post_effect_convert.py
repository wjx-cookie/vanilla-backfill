"""Card posteffect, client rendering layer (deterministic lowering).

26.4 ships assets/minecraft/post_effect/<name>.json (explicit shader refs,
std140-grouped uniforms, dict targets). 1.21.1 GameRenderer.loadEffect()
reads shaders/post/<name>.json via PostChain, whose native format is
program-name passes, flat uniforms and a target-name list; 1.21.1's
shaders/program/*.json + .fsh provide the actual programs.

This is a field-for-field translation, not an invented effect: every 26.4
pass maps to one 1.21.1 pass with the same intarget/outtarget/uniform values.
Output goes to assets/backfill/shaders/post/ so the vanilla minecraft table
is never overwritten (additive namespace, same discipline as lang).
"""
import json


def lower(raw):
    d = json.loads(raw)
    out = {"targets": list(d.get("targets", {}).keys()), "passes": []}
    for p in d.get("passes", []):
        frag = p.get("fragment_shader", "")
        # minecraft:post/<program> -> 1.21.1 shaders/program/<program>.json
        name = frag.split(":")[-1].split("/")[-1] if frag else ""
        pas = {"name": name}
        inputs = p.get("inputs", [])
        if inputs:
            pas["intarget"] = inputs[0].get("target")
            if inputs[0].get("bilinear"):
                pas["use_linear_filter"] = True
            # 1.21.1 pass aux targets are named by sampler; only the primary
            # input is expressible, so extra samplers are reported as gaps.
            for extra in inputs[1:]:
                GAPS.append("post_effect pass " + name + " extra sampler "
                            + str(extra.get("sampler_name")))
        if "output" in p:
            pas["outtarget"] = p["output"]
        uniforms = []
        for group in p.get("uniforms", {}).values():
            for u in group:
                v = u.get("value")
                uniforms.append({"name": u.get("name"), "type": u.get("type"),
                                 "values": v if isinstance(v, list) else [v]})
        if uniforms:
            pas["uniforms"] = uniforms
        out["passes"].append(pas)
    return json.dumps(out, indent=2, ensure_ascii=False)


GAPS = []


def entries(zf):
    """Yield (relative dest, lowered json text) for all 26.4 post_effect files."""
    got = []
    for n in zf.namelist():
        if n.startswith("assets/minecraft/post_effect/") and n.endswith(".json"):
            name = n[len("assets/minecraft/post_effect/"):-5]
            got.append(("assets/backfill/shaders/post/" + name + ".json",
                        lower(zf.read(n).decode("utf-8"))))
    return got
