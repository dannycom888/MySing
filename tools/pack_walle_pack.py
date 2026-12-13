#!/usr/bin/env python3
"""Pack the redo-v2 WALL-E video set into a staging pack.

Mirrors tools/pack_sanshiro_pack.py (and through it
tools/pack_dancer_video.py) exactly: same transcode
(512x800), same backdrop repaint to the standard green, same
accent/figure/feet measurement on the final files, same
anchor 0.6338. The pipeline itself is NOT rewritten — this
script imports pack_dancer_video as a module and
monkeypatches its SRC_DIR / OUT_DIR, then drives its
pack_clip() per clip.

Output layout (staging, mirrors app/src/main/assets/
dancer_video/ for Amy):
    pack-walle/src/main/assets/dancer_video/
        dance-w<N>.mp4 + dance-w<N>.accents.json   (9 clips)
        invite.mp4 / celebrate.mp4 / clap.mp4 / idle.mp4
        (+ .accents.json for each, as pack_clip writes them)

idle.mp4 is synthesized exactly like the other packs: the
invite master's first frame held 4.0 s at 24 fps, then run
through the same transcode/repaint/measure path.

The dance set is the 9 user-approved Kling clips: W1 (warp
finish), W4, W5, W6, W7, W9, W12, W20, W21. W2 (space
dance), W3 (wiggles), the mechanical-ticks and march probes
were never passed and are NOT packed.

The clap loop is walle_clap_loop.mp4, cut from the
celebrate master at frames 152-177; the wrap carries a
known turn-around jump at the seam (disclosed and accepted
as-is — do not re-cut to a different window).

Usage: python3 tools/pack_walle_pack.py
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
# redo-v2 actions dir; output goes to the WALL-E staging pack.
pdv.SRC_DIR = 'dancers/redo-v2/actions'
pdv.OUT_DIR = 'pack-walle/src/main/assets/dancer_video'
OUT_DIR = pdv.OUT_DIR

DANCE = {
    'dance-w1': 'walle_w1_kling_warp.mp4',
    'dance-w4': 'walle_w4_kling.mp4',
    'dance-w5': 'walle_w5_kling.mp4',
    'dance-w6': 'walle_w6_kling.mp4',
    'dance-w7': 'walle_w7_kling.mp4',
    'dance-w9': 'walle_w9_kling.mp4',
    'dance-w12': 'walle_w12_kling.mp4',
    'dance-w20': 'walle_w20_kling.mp4',
    'dance-w21': 'walle_w21_kling.mp4',
}
SPECIALS = {
    'invite': 'walle_invite_fixed.mp4',
    'celebrate': 'media-generation-walle-celebrate-0-598ed648-9635-4b97-b49c-698b13cda8cd.mp4',
    # Clap loop cut from the celebrate master at frames
    # 152-177; the wrap carries a known turn-around jump at
    # the seam (disclosed, accepted as-is). See
    # walle_clap_loop.mp4 in actions/.
    'clap': 'walle_clap_loop.mp4',
}


def main():
    assert len(DANCE) == 9, f'expected 9 dance clips, got {len(DANCE)}'
    os.makedirs(OUT_DIR, exist_ok=True)

    # idle: the invite master's first frame, held 4 s — the
    # same synthesis as pack_dancer_video.main().
    idle_src = '/tmp/pack-walle-idle-master.mp4'
    subprocess.run(['ffmpeg', '-v', 'error', '-y',
                    '-i', os.path.join(pdv.SRC_DIR, SPECIALS['invite']),
                    '-frames:v', '1', '/tmp/pack-walle-idle-frame.png'],
                   check=True)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-loop', '1', '-t', '4',
                    '-framerate', '24', '-i', '/tmp/pack-walle-idle-frame.png']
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
            'method': 'walle pack: the invite clip first frame held (stance '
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
