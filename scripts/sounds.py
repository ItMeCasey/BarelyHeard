"""Turns the approved takes in sound-review/audio into the mod's ogg files and sounds.json.

Block sounds are mono so the game can place them in the world; biome loops stay stereo.
"""
import json
import pathlib
import subprocess

ROOT = pathlib.Path(__file__).resolve().parent.parent
REVIEW = ROOT / "sound-review"
ASSETS = ROOT / "common/src/main/resources/assets/barelyheard"

manifest = json.loads((REVIEW / "manifest.json").read_text())
marks = json.loads((REVIEW / "marks.json").read_text())
out = ASSETS / "sounds"
out.mkdir(exist_ok=True)
sounds = {}
for entry in manifest:
    name = entry["id"]
    if marks.get(name, {}).get("mark") != "good":
        raise SystemExit(f"{name} is not approved")
    positional = name.startswith("b_") or not entry["loop"]
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(REVIEW / "audio" / f"{name}.mp3"),
                    "-ac", "1" if positional else "2", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "4",
                    "-map_metadata", "-1", str(out / f"{name}.ogg")], check=True)
    sound = {"name": f"barelyheard:{name}", "stream": entry["loop"] and not positional}
    if name.startswith("b_"):
        sound["attenuation_distance"] = 12
    sounds[name] = {"sounds": [sound]}
(ASSETS / "sounds.json").write_text(json.dumps(sounds, indent=1) + "\n", encoding="utf-8")
print(len(sounds), "sounds")
