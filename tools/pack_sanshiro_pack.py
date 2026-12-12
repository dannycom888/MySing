#!/usr/bin/env python3
"""Pack the redo-v2 Sanshiro video set into a staging pack.

Mirrors tools/pack_xiuying_pack.py (and through it
tools/pack_dancer_video.py) exactly: same transcode
(512x800), same backdrop repaint to the standard green, same
accent/figure/feet measurement on the final files, same
anchor 0.6338. The pipeline itself is NOT rewritten — this
script imports pack_dancer_video as a module and
monkeypatches its SRC_DIR / OUT_DIR, then drives its
pack_clip() per clip.

Output layout (staging, mirrors app/src/main/assets/
dancer_video/ for Amy):
    pack-sanshiro/src/main/assets/dancer_video/
        dance-s<N>.mp4 + dance-s<N>.accents.json   (21 clips)
        invite.mp4 / celebrate.mp4 / clap.mp4 / idle.mp4
        (+ .accents.json for each, as pack_clip writes them)

idle.mp4 is synthesized exactly like the other packs: the
invite master's first frame held 4.0 s at 24 fps, then run
through the same transcode/repaint/measure path.

The dance set is the 21 user-approved clips: S1-S15,
S17-S19, S22 from the in-house redo-v2 line (warp/natural
finishes), S21 and S23 from the user's own Kling generations
(S21 phase-trim rescued to 7.667 s so its first/last frames
match). S16 and S20 were never passed (every take swept a
hand to a frame edge) and are NOT packed.

The clap loop is cut from the celebrate master
(sanshiro_celebrate_warp.mp4): frames 0-14 stance, 15-110
the cheer/jump (feet leave the floor), 111+ grounded again;
the pure-clapping section runs ~117-190. Chosen window
frames 133-156 (24 frames, 1.0 s) at master quarter scale
(176x308): wrap step 4.07 vs internal steps mean 5.97 /
max 9.35 — the wrap lands BELOW the internal mean, the
closest-to-seamless window in the section. Cut with select
+ setpts=N/(24*TB) so start_time = 0. See
sanshiro_clap_loop.mp4 in actions/.

Usage: python3 tools/pack_sanshiro_pack.py
Run from the repo root (~/workspace/shield-karaoke).
"""
import importlib.util
import json
import os
import subprocess
import sys

_HERE = os.path.dirname(os.path.abspath(__file__))
_ROOT = os.path.dirname(_HERE)
os.chdir(_ROOT)

_spec = importlib.util.spec_from_file_location(
    'pack_dancer_video', os.path.join(_HERE, 'pack_dancer_video.py'))
pdv = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(pdv)

# Monkeypatch the pipeline's directories: sources stay in the
# redo-v2 actions dir; output goes to the Sanshiro staging pack.
pdv.SRC_DIR = 'dancers/redo-v2/actions'
pdv.OUT_DIR = 'pack-sanshiro/src/main/assets/dancer_video'
OUT_DIR = pdv.OUT_DIR

_WARP = [1, 2, 3, 4, 5, 7, 8, 9, 11, 12, 13, 14, 17, 18]
_NATURAL = [6, 10, 15, 19, 22]
DANCE = {
    **{f'dance-s{n}': f'sanshiro_s{n}_warp.mp4' for n in _WARP},
    **{f'dance-s{n}': f'sanshiro_s{n}_natural.mp4' for n in _NATURAL},
    # The user's own Kling generations: S21 (phase-trim
    # rescued, 7.667 s) and S23 (full 10 s).
    'dance-s21': 'sanshiro_s21_kling.mp4',
    'dance-s23': 'sanshiro_s23_kling.mp4',
}
SPECIALS = {
    'invite': 'sanshiro_invite_bow.mp4',
    'celebrate': 'sanshiro_celebrate_warp.mp4',
    # Clap-only loop cut from the celebrate master (frames
    # 133-156 of 240, 1.0 s, pure grounded clapping; master
    # quarter-scale wrap step 4.07 vs internal steps mean
    # 5.97 / max 9.35). Cut with select + setpts=N/(24*TB)
    # so start_time = 0. See sanshiro_clap_loop.mp4 in
    # actions/.
    'clap': 'sanshiro_clap_loop.mp4',
}


def main():
    assert len(DANCE) == 21, f'expected 21 dance clips, got {len(DANCE)}'
    for banned in ('dance-s16', 'dance-s20'):
        assert banned not in DANCE, f'{banned} must never be packed'
    os.makedirs(OUT_DIR, exist_ok=True)

    # idle: the invite master's first frame, held 4 s — the
    # same synthesis as pack_dancer_video.main().
    idle_src = '/tmp/pack-sanshiro-idle-master.mp4'
    subprocess.run(['ffmpeg', '-v', 'error', '-y',
                    '-i', os.path.join(pdv.SRC_DIR, SPECIALS['invite']),
                    '-frames:v', '1', '/tmp/pack-sanshiro-idle-frame.png'],
                   check=True)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-loop', '1', '-t', '4',
                    '-framerate', '24', '-i', '/tmp/pack-sanshiro-idle-frame.png']
                   + pdv.ENC_ARGS + [idle_src], check=True)

    results = {}
    failures = {}
    for name, src in DANCE.items():
        try:
            results[name] = pdv.pack_clip(name, src, 'dance')
        except Exception as e:  # keep packing the rest; report at the end
            failures[name] = f'{type(e).__name__}: {e}'
            print(f'  !! {name} FAILED: {failures[name]}', flush=True)
    for name, src in SPECIALS.items():
        try:
            results[name] = pdv.pack_clip(name, src, 'special')
        except Exception as e:
            failures[name] = f'{type(e).__name__}: {e}'
            print(f'  !! {name} FAILED: {failures[name]}', flush=True)

    # idle goes through the same transcode/repaint/measure path.
    print('idle: transcode synthesized master', flush=True)
    try:
        dst = os.path.join(OUT_DIR, 'idle.mp4')
        pdv.transcode_portrait(idle_src, dst)
        pdv.repaint(dst)
        w, h, n_frames, dur = pdv.probe(dst)
        fig_h, feet_v = pdv.measure_figure(dst, w, h)
        data = {
            'clip': 'idle', 'group': 'special', 'fps': 24, 'frames': n_frames,
            'duration_s': round(dur, 3), 'accents': [0.25], 'accent_count': 1,
            'median_interval_s': None, 'implied_bpm': None,
            'method': 'sanshiro pack: the invite clip first frame held (stance '
                      'still); figure/feet measured on the final asset, '
                      'anchor 0.6338',
            'figure_height': round(fig_h, 4),
            'figure_scale': round(pdv.ANCHOR / fig_h, 3) if fig_h > 0 else 1.0,
            'feet_v': round(feet_v, 3),
        }
        with open(os.path.join(OUT_DIR, 'idle.accents.json'), 'w') as fh:
            json.dump(data, fh, indent=1)
        results['idle'] = data
        print(f'  -> idle: dur {dur:.2f}s fig {fig_h:.3f} '
              f'scale {data["figure_scale"]} feet_v {feet_v:.3f}', flush=True)
    except Exception as e:
        failures['idle'] = f'{type(e).__name__}: {e}'
        print(f'  !! idle FAILED: {failures["idle"]}', flush=True)

    print('--- per-clip summary ---', flush=True)
    for name, d in results.items():
        print(f'{name}: figureHeight {d["figure_height"]} '
              f'figureScale {d["figure_scale"]} feetV {d["feet_v"]} '
              f'bpm {d["implied_bpm"]} group {d["group"]}', flush=True)
    if failures:
        print(f'FAILURES: {failures}', flush=True)
        sys.exit(1)
    print('ALLDONE')


if __name__ == '__main__':
    main()
