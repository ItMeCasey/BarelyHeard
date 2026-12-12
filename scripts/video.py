"""Turns a recording (gradle runClient -PshowcaseRecord) into the finished video: the game's audio lined up with the
frames, and a label naming the place and the sounds playing.

    python scripts/video.py
"""
import pathlib
import subprocess

import numpy

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "neoforge-26.3/run-record/out"
VIDEO = ROOT / "video"
RATE = 48000
BIOMES, BLOCKS = 26, 12


def audio():
    """The game's audio as stereo samples. The wave file's header may be unfinished."""
    raw = subprocess.run(["ffmpeg", "-v", "error", "-ignore_length", "1", "-i", str(OUT / "game.wav"), "-ac", "2",
                          "-ar", str(RATE), "-f", "f32le", "-"], capture_output=True, check=True).stdout
    return numpy.frombuffer(raw, dtype=numpy.float32).reshape(-1, 2)


def onset(samples):
    """The marker note played just before the tour: the first short sound with silence in front of it. The longer
    noise of the world loading is passed over."""
    block = RATE // 100
    loud = numpy.abs(samples[:len(samples) // block * block].reshape(-1, block)).max(axis=1) > 0.01
    edges = numpy.flatnonzero(numpy.diff(numpy.concatenate(([0], loud.astype(numpy.int8), [0]))))
    # join runs closer together than half a second
    runs = []
    for begin, stop in edges.reshape(-1, 2):
        if runs and begin - runs[-1][1] < 50:
            runs[-1][1] = stop
        else:
            runs.append([begin, stop])
    before = 0
    for begin, stop in runs:
        if begin - before >= 120 and stop - begin < 200:
            return int(begin) * block
        before = stop
    raise SystemExit("no marker note found in the audio")


def find(samples, mark, around, reach=6):
    """Where the marker note comes back, near the given sample."""
    low = max(0, around - reach * RATE)
    window = samples[low:around + reach * RATE]
    size = len(window) + len(mark)
    match = numpy.fft.irfft(numpy.fft.rfft(window, size) * numpy.conj(numpy.fft.rfft(mark, size)), size)
    return low + int(numpy.argmax(match[:len(window)]))


def nice(sound):
    return sound.removeprefix("b_").replace("_", " ")


def clock(seconds):
    hours, rest = divmod(max(0, seconds), 3600)
    minutes, rest = divmod(rest, 60)
    return f"{int(hours)}:{int(minutes):02}:{rest:05.2f}"


def labels(states, calls, end):
    lines = ["[Script Info]", "ScriptType: v4.00+", "PlayResX: 1920", "PlayResY: 1080", "", "[V4+ Styles]",
             "Format: Name, Fontname, Fontsize, PrimaryColour, OutlineColour, BackColour, Bold, BorderStyle, Outline,"
             " Shadow, Alignment, MarginL, MarginR, MarginV",
             "Style: Place,Segoe UI,64,&H00FFFFFF,&H60000000,&H60000000,1,3,14,0,1,60,60,60", "", "[Events]",
             "Format: Layer, Start, End, Style, Text"]
    shown = []
    for i, (time, place, loops) in enumerate(states):
        kind, name = place.split(":", 1)
        title = (nice(name).capitalize() if name else "Walking") if kind == "biome" else "Block: " + nice(name)
        heard = [nice(sound) for sound in loops]
        heard += [nice(sound) for at, sound in calls if at <= time < at + 2.5 and nice(sound) not in heard]
        text = title + "\\N{\\fs38\\b0}" + (", ".join(heard) if heard else " ")
        stop = states[i + 1][0] if i + 1 < len(states) else end
        if shown and shown[-1][2] == text:
            shown[-1][1] = stop
        else:
            shown.append([time, stop, text])
    lines += [f"Dialogue: 0,{clock(a)},{clock(b)},Place,{text}" for a, b, text in shown]
    return "\n".join(lines) + "\n"


def main():
    states, calls, shots, lead, end, last = [], [], [], 0.0, 0.0, 0.0
    for line in (OUT / "sounds.log").read_text().splitlines():
        parts = line.split("|")
        time = float(parts[0])
        if parts[1] == "LEAD":
            lead = float(parts[2])
        elif parts[1] == "SEG":
            shots.append((time, float(parts[2]), float(parts[3])))
        elif parts[1] == "STATE":
            states.append((time, parts[2], [s for s in parts[3].split(",") if s]))
        elif parts[1] == "CALL":
            calls.append((time, parts[2]))
        elif parts[1] == "END":
            end, last = time, float(parts[2])
    # drop any shot past the world's 26 biome plots that is not one of the 12 block stations
    cut = shots[BIOMES:len(shots) - BLOCKS]
    skip, length = (cut[0][0], sum(shot[2] for shot in cut)) if cut else (end, 0.0)

    def moved(time):
        return time - length if time >= skip + length else time

    def kept(time):
        return not skip - 0.001 <= time < skip + length - 0.001

    shots = [(moved(video), wall, seconds) for video, wall, seconds in shots if kept(video)]
    states = [(moved(time), place, loops) for time, place, loops in states if kept(time)]
    calls = [(moved(time), sound) for time, sound in calls if kept(time)]
    end -= length
    samples = audio()
    mono = samples.mean(axis=1)
    first = onset(mono)
    start = first / RATE + lead
    again = find(mono, mono[first:first + RATE // 3], first + int((lead + last) * RATE))
    # how much longer or shorter the audio ran than the clock between the two notes
    drift = (again - first) / RATE - (lead + last)
    stretch = 1 + drift / last
    print(f"audio starts at {start:.2f}s, drift {drift:+.2f}s over {last:.0f}s")
    if abs(drift) > last * 0.02:
        raise SystemExit("the end note was not where expected, so the sound would not match the picture")

    edge = numpy.linspace(0, 1, RATE // 10, dtype=numpy.float32)[:, None]
    parts = []
    for video, wall, seconds in shots:
        at = int((start + wall * stretch) * RATE)
        # by video time, so rounding never adds up
        part = samples[at:at + round((video + seconds) * RATE) - round(video * RATE)].copy()
        part[:len(edge)] *= edge
        part[-len(edge):] *= edge[::-1]
        parts.append(part)
    track = numpy.concatenate(parts)
    peak = float(numpy.abs(track).max())
    level = float(numpy.sqrt(numpy.mean(track.astype(numpy.float64) ** 2)))
    # one gain for the whole track, so loud and quiet stay as they are in game
    gain = min(10 ** (-18 / 20) / level, 0.89 / peak)
    VIDEO.mkdir(exist_ok=True)
    (track * gain).astype(numpy.float32).tofile(VIDEO / "track.f32")
    (VIDEO / "labels.ass").write_text(labels(states, calls, end), encoding="utf-8")
    target = VIDEO / "Barely Heard - Sound Showcase.mp4"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(OUT / "frames.mp4"), "-f", "f32le", "-ar", str(RATE),
                    "-ac", "2", "-i", "track.f32", "-t", f"{end:.3f}", "-vf",
                    f"select='not(between(t,{skip - 0.001:.3f},{skip + length - 0.02:.3f}))',setpts=N/FRAME_RATE/TB,"
                    f"ass=labels.ass,fade=in:0:15,fade=out:st={end - 1:.2f}:d=1", "-af",
                    f"afade=out:st={end - 1:.2f}:d=1", "-c:v", "libx264", "-preset", "slow", "-crf", "18", "-pix_fmt",
                    "yuv420p", "-c:a", "aac", "-b:a", "256k", "-movflags", "+faststart", str(target)], cwd=VIDEO,
                   check=True)
    (VIDEO / "track.f32").unlink()
    print(f"{end:.0f}s, gain {gain:.2f}, peak before {peak:.3f}; {len(shots)} shots; wrote {target}")


main()
