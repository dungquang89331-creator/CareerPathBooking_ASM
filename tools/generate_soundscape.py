"""Render the nine original CareerPath tracks with NumPy, SciPy and FFmpeg."""
import json
import subprocess
from pathlib import Path

import numpy as np
from scipy.signal import butter, sosfilt

RATE = 44100
STATIC = Path(__file__).resolve().parents[1] / 'src/main/resources/static'
AUTHOR = 'CareerPath Soundscape'
# Original voicings in MIDI note numbers, a four-note motif and an arrangement profile.
TRACKS = [
    ('default', 'future-horizon', 'Future Horizon', 94, 'pulse',
     [[45, 60, 64, 67, 71], [41, 60, 64, 67, 69], [48, 59, 64, 67, 74], [43, 59, 62, 65, 69]], [76, 79, 71, 74]),
    ('default', 'neon-journey', 'Neon Journey', 105, 'pulse',
     [[42, 57, 61, 64, 68], [50, 57, 61, 64, 66], [45, 56, 59, 64, 69], [47, 57, 62, 66, 73]], [73, 76, 80, 78]),
    ('default', 'digital-awakening', 'Digital Awakening', 100, 'pulse',
     [[52, 55, 59, 62, 66], [48, 55, 59, 62, 64], [43, 55, 59, 66, 71], [50, 57, 60, 64, 67]], [79, 74, 83, 78]),
    ('elegant', 'morning-clouds', 'Morning Clouds', 70, 'piano',
     [[48, 55, 59, 62, 64], [45, 55, 59, 60, 64], [41, 57, 60, 64, 67], [43, 57, 60, 62, 67]], [72, 76, 74, 79]),
    ('elegant', 'ocean-dreams', 'Ocean Dreams', 65, 'ocean',
     [[46, 57, 60, 65, 69], [41, 57, 60, 64, 67], [50, 57, 60, 65, 69], [43, 58, 62, 65, 69]], [77, 72, 69, 74]),
    ('elegant', 'peaceful-aurora', 'Peaceful Aurora', 77, 'piano',
     [[51, 58, 62, 65, 67], [48, 58, 62, 63, 67], [44, 56, 60, 63, 67], [46, 57, 60, 65, 67]], [75, 77, 82, 79]),
    ('premium', 'golden-ambition', 'Golden Ambition', 92, 'cinema',
     [[49, 56, 59, 64, 68], [45, 57, 59, 64, 68], [52, 59, 63, 66, 68], [47, 56, 61, 63, 66]], [76, 80, 75, 73]),
    ('premium', 'luxury-skyline', 'Luxury Skyline', 104, 'cinema',
     [[51, 58, 61, 66, 70], [47, 58, 61, 66, 70], [54, 58, 61, 65, 68], [46, 56, 60, 65, 70]], [78, 77, 73, 82]),
    ('premium', 'endless-horizon', 'Endless Horizon', 81, 'cinema',
     [[45, 52, 55, 59, 60], [41, 53, 57, 60, 64], [48, 55, 59, 62, 64], [43, 53, 57, 62, 67]], [76, 71, 72, 67]),
]
PLAYLISTS = {
    'default': ('Future Pulse', 'future-pulse', 'bars', 'future-horizon'),
    'elegant': ('Dreamscape', 'dreamscape', 'aurora', 'ocean-dreams'),
    'premium': ('Golden Horizon', 'golden-horizon', 'gold', 'endless-horizon'),
}


def curve(x):
    return np.sin(np.pi / 2 * np.clip(x, 0, 1)) ** 2


def render(track, seed):
    theme, slug, title, bpm, style, chords, motif = track
    rng = np.random.default_rng(seed)
    beat = 60 / bpm
    bars = 32 if theme != 'elegant' else 28
    duration = bars * 4 * beat + 3
    mix = np.zeros((int(duration * RATE), 2), dtype=np.float32)

    def time(seconds):
        return np.arange(int(seconds * RATE)) / RATE

    def add(wave, start, level, pan=0, space=0):
        wave = wave * level
        start = round(start * RATE)
        for delay, send, position in [(0, 1, pan), (.177, space, -.75), (.283, space * .68, .75),
                                       (.449, space * .40, -.4), (.703, space * .22, .45)]:
            if not send:
                continue
            offset = start + round(delay * RATE)
            signal = wave[:max(0, len(mix) - offset)]
            angle = (position + 1) * np.pi / 4
            mix[offset:offset + len(signal), 0] += signal * send * np.cos(angle)
            mix[offset:offset + len(signal), 1] += signal * send * np.sin(angle)

    def note(midi, seconds, voice):
        t = time(seconds)
        phase = 2 * np.pi * 440 * 2 ** ((midi - 69) / 12) * t
        if voice == 'pad':
            motion = .64 + .36 * np.sin(2 * np.pi * .25 * t + midi)
            signal = (.59 * np.sin(phase) + .26 * np.sin(phase * 1.003) +
                      motion * (.14 * np.sin(phase * 2) + .06 * np.sin(phase * 3.002)))
            return signal * curve(t / (beat * 2)) * curve((seconds - t) / (beat * 2.2))
        if voice == 'bass':
            return (np.sin(phase) + .19 * np.sin(2 * phase)) * curve(t / .045) * curve((seconds - t) / .22)
        if voice == 'keys':
            partials = [(1, 1, .78), (2.001, .38, .42), (3.008, .18, .21), (4.02, .07, .105)]
            signal = sum(weight * np.sin(partial * phase) * np.exp(-t / decay)
                         for partial, weight, decay in partials)
            return signal * curve(t / .012) * curve((seconds - t) / .22)
        signal = np.sin(phase + .9 * np.exp(-t / .19) * np.sin(phase * 2)) + .14 * np.sin(phase * 2.006)
        return signal * curve(t / .025) * np.exp(-t / .30) * curve((seconds - t) / .18)

    drum_time = time(.34)
    kick = np.sin(2 * np.pi * (47 * drum_time + 58 * .034 * (1 - np.exp(-drum_time / .034))))
    kick *= curve(drum_time / .012) * np.exp(-drum_time / .074)
    hat_time = time(.15)
    hat = sosfilt(butter(2, [3300, 7800], fs=RATE, btype='bandpass', output='sos'), rng.normal(size=len(hat_time)))
    hat *= curve(hat_time / .008) * np.exp(-hat_time / .032)

    for bar in range(bars):
        chord_index = (bar // 2) % 4
        chord = chords[chord_index]
        start = bar * beat * 4
        full = 4 <= bar < bars - 4
        lift = 12 <= bar < 24
        if bar % 2 == 0:
            for index, pitch in enumerate(chord):
                add(note(pitch, beat * 9.2, 'pad'), start, (.076 if index == 0 else .055), (index - 2) * .34, .19)
        if full and style in ('pulse', 'cinema'):
            for offset in ([0, 1.5, 2.75] if style == 'pulse' else [0, 2]):
                add(note(chord[0] - 12, beat * 1.25, 'bass'), start + offset * beat, .13)
            for offset in ([0, 2.5] if style == 'pulse' else [0, 1, 2, 3] if lift else [0, 2]):
                add(kick, start + offset * beat, .14 if style == 'pulse' else .18)
            for offset in [1.5, 3.5]:
                add(hat, start + beat * offset, .06, .45 if offset < 2 else -.36, .14)

        if style == 'pulse':
            sequence = [1, 3, 2, 4, 2, 3, 4, 2]
            for index in (range(8) if full else range(0, 8, 2)):
                pitch = chord[sequence[(index + seed) % 8]] + (12 if lift and index % 3 == 0 else 0)
                add(note(pitch, 1.45, 'pluck'), start + beat * index / 2,
                    .066 if index % 2 == 0 else .046, (-1) ** index * .37, .24)
        else:
            for offset, degree in ([(0, 1), (1.5, 3), (2.75, 2)] if full else [(0, 2), (2, 1)]):
                add(note(chord[degree], 2.5, 'keys'), start + offset * beat, .085, .3 - offset / 5, .35)

        if bar % 2 == 1 and 1 <= bar < bars - 2:
            voice = 'pluck' if style == 'pulse' else 'keys'
            add(note(motif[(bar // 2) % 4], 2.8, voice), start + .68 * beat, .105, -.12, .36)
            if lift or bar % 4 == 3:
                add(note(motif[(bar // 2 + 1) % 4], 2.7, voice), start + (2.45 if seed % 2 else 2.85) * beat, .075, .24, .34)

    if style == 'ocean':
        t = time(duration)
        for side in range(2):
            surf = sosfilt(butter(2, [190, 930], fs=RATE, btype='bandpass', output='sos'), rng.normal(size=len(t)))
            mix[:, side] += .043 * surf * (.35 + .65 * np.sin(t * .27 + side * .8) ** 2)

    t = time(duration)
    mix *= (curve(t / 1.2) * curve((duration - t) / 4))[:, None]
    output = STATIC / 'audio' / theme / (slug + '.mp3')
    output.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run([
        'ffmpeg', '-hide_banner', '-loglevel', 'error', '-y', '-f', 'f32le',
        '-ar', str(RATE), '-ac', '2', '-i', 'pipe:0', '-af',
        'highpass=f=32,loudnorm=I=-20:TP=-2:LRA=8', '-ar', str(RATE),
        '-codec:a', 'libmp3lame', '-b:a', '112k', '-metadata', f'title={title}',
        '-metadata', f'artist={AUTHOR}', '-metadata', 'genre=Ambient',
        '-metadata', f'album=CareerPath {PLAYLISTS[theme][0]}', str(output)
    ], input=mix.astype('<f4', copy=False).tobytes(), check=True)
    return {'id': slug, 'title': title, 'artist': AUTHOR, 'bpm': bpm,
            'duration': round(duration), 'src': f'audio/{theme}/{slug}.mp3'}


if __name__ == '__main__':
    playlists = {
        key: {'title': 'CareerPath ' + name, 'art': f'images/music/{art}.svg',
              'visualizer': visualizer, 'focusTrack': focus_track, 'tracks': []}
        for key, (name, art, visualizer, focus_track) in PLAYLISTS.items()
    }
    for seed, track in enumerate(TRACKS, start=1):
        print(track[2], flush=True)
        playlists[track[0]]['tracks'].append(render(track, seed))
    (STATIC / 'data' / 'music-playlists.json').write_text(
        json.dumps(playlists, indent=2) + '\n', encoding='utf-8')
