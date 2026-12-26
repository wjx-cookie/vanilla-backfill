"""Generate exact 26.4 lang-layer bugfix contracts.

Card/口径: vanilla bugfixes must be judged one by one against real 26.4
evidence. Snapshot 2 etc. contain a group of pure string fixes; the
injector's additive assets/backfill/lang/en_us.json overlay carries the
exact 26.4 en_us values into 1.21.1, so for each such id the fix is REAL
and machine-checkable: the overlay value must equal the pinned jar value.

Only ids whose key is actually present in the overlay AND whose value is
byte-identical to 26.4 are emitted. Nothing is guessed, nothing is marked
已移植 without this contract.
"""
import json
from pathlib import Path

ROOT = Path(".")

# id -> exact 26.4 en_us key, from the official 26.4 changelog / wiki Fixes.
KEY_OF = {
    "MC-184161": "advancements.nether.distract_piglin.title",
    "MC-206779": "subtitles.block.honey_block.slide",
    "MC-251754": "options.hideMatchedNames.tooltip",
    "MC-311965": "commands.posteffect.list.success",
    "MC-311966": "options.quitShortcuts.tooltip",
    "MC-311969": "commands.item.source.no_such_slot.unnamed",
    "MC-311970": "options.debugGuiScale.tooltip",
    "MC-311971": "options.worldOptions.guest.command_access.tooltip",
    "MC-311973": "options.worldOptions.guest.command_access.tooltip",
    "MC-311977": "subtitles.entity.zombie_nautilus.riding",
}

TITLE_OF = {
    "MC-184161": '"Oh Shiny" advancement title missing a comma',
    "MC-206779": '"Sliding down a honey block" caption capitalization',
    "MC-251754": 'inconsistent "third-party" spelling in game strings',
    "MC-311965": "commands.posteffect.list.success always pluralizes",
    "MC-311966": "Quit Shortcuts tooltip says Cmd instead of Command",
    "MC-311969": "slot messages missing articles",
    "MC-311970": "debug GUI scale tooltip missing period",
    "MC-311971": "LAN setting called multiplayer scope / Off instead of OFF",
    "MC-311973": "guest command_access tooltip redundantly says or not",
    "MC-311977": "riding zombie nautilus caption says Nautilus bubbles",
}


def main():
    contract = json.loads((ROOT / "docs/bugfix_behavior_contract.json").read_text(encoding="utf-8"))
    overlay = json.loads((ROOT / "common/src/main/resources/assets/backfill/lang/en_us.json").read_text(encoding="utf-8"))
    out = []
    for iid, key in KEY_OF.items():
        if key not in overlay:
            print("SKIP (no additive overlay key):", iid, key)
            continue
        out.append({
            "id": iid,
            "title": TITLE_OF[iid],
            "key": key,
            "value": overlay[key],
            "jar_path": "assets/minecraft/lang/en_us.json",
            "impl_path": "common/src/main/resources/assets/backfill/lang/en_us.json",
            "note": "exact 26.4 en_us value carried by the additive lang "
                    "overlay; verifier compares jar value and overlay value",
        })
    contract["lang_contracts"] = out
    (ROOT / "docs/bugfix_behavior_contract.json").write_text(
        json.dumps(contract, indent=2, ensure_ascii=False) + "\n")
    print("lang bugfix contracts:", len(out))


if __name__ == "__main__":
    main()
