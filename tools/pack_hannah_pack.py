#!/usr/bin/env python3
"""Pack the redo-v2 Hannah video set into a staging pack.

Mirrors tools/pack_dancer_video.py (Amy's v1.1.0 pack) exactly:
same transcode (512x800), same backdrop repaint to the standard
green, same accent/figure/feet measurement on the final files,
same anchor 0.6338. The pipeline itself is NOT rewritten — this
script imports pack_dancer_video as a module and monkeypatches
its SRC_DIR / OUT_DIR, then drives its pack_clip() per clip.

Output layout (staging, mirrors app/src/main/assets/dancer_video/
for Amy):
    pack-hannah/src/main/assets/dancer_video/
        dance-h<N>.mp4 + dance-h<N>.accents.json   (20 clips)
        invite.mp4 / celebrate.mp4 / clap.mp4 / idle.mp4
        (+ .accents.json for each, as pack_clip writes them)

idle.mp4 is synthesized exactly like the Amy pack: the invite
master's first frame held 4.0 s at 24 fps, then run through the
same transcode/repaint/measure path.

Excluded by the user's deletion order: h1, h2, h9 (their warp
sources do not exist and they must never be packed).

dance-h21 has no warp file: H21 kept its generated filename.
The source below is the only media-generation file named for
Hannah H21; its slug matches hannah_prompt_h21_fast_snaps.txt
("fast snaps" — rapid cross-step kicks and snappy footwork),
its sibling .json (media-generation-hannah-h21-fast-snaps-
1796767511.json) is present, it probes 704x1232 / 24 fps /
240 frames like every other master, and the audit stills
h21_sheet.png in actions/ show Hannah (twin buns with pink
flowers, yellow floral embroidered outfit, gold shoes) in the
identical start/end stance the prompt demands.

Usage: python3 tools/pack_hannah_pack.py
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
# redo-v2 actions dir; output goes to the Hannah staging pack.
pdv.SRC_DIR = 'dancers/redo-v2/actions'
pdv.OUT_DIR = 'pack-hannah/src/main/assets/dancer_video'
OUT_DIR = pdv.OUT_DIR

DANCE = {
    **{f'dance-h{n}': f'hannah_h{n}_warp.mp4'
       for n in [3, 4, 5, 6, 7, 8, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20]},
    # H21 kept its generated filename (no warp file exists).
    'dance-h21': 'media-generation-hannah-h21-fast-snaps-0-faee319f-b670-4261-9ca9-bc953f5f5301.mp4',
    **{f'dance-h{n}': f'hannah_h{n}_warp.mp4' for n in [22, 23]},
}
SPECIALS = {
    'invite': 'hannah_invite_warp.mp4',
    'celebrate': 'hannah_celebrate_warp.mp4',
    # Clap-only loop cut from the celebrate master (frames
    # 122-161 of 240, 1.667 s, no jump: bbox bottom constant
    # across the window; quarter-scale 176x308 wrap step 17.32
    # vs internal steps mean 17.37 / max 30.93 — the closest
    # wrap-to-mean window in the clapping section, exactly two
    # ~20-frame clap cycles). Cut with select +
    # setpts=N/(24*TB) so start_time = 0. See
    # hannah_clap_loop.mp4 in actions/.
    'clap': 'hannah_clap_loop.mp4',
}


def main():
    assert len(DANCE) == 20, f'expected 20 dance clips, got {len(DANCE)}'
    for banned in ('dance-h1', 'dance-h2', 'dance-h9'):
        assert banned not in DANCE, f'{banned} must never be packed'
    for name, src in list(DANCE.items()) + list(SPECIALS.items()):
        p = os.path.join(pdv.SRC_DIR, src)
        assert os.path.isfile(p), f'{name}: source missing: {p}'
    os.makedirs(OUT_DIR, exist_ok=True)

    # idle: the invite master's first frame, held 4 s — the
    # same synthesis as pack_dancer_video.main().
    idle_src = '/tmp/pack-hannah-idle-master.mp4'
    subprocess.run(['ffmpeg', '-v', 'error', '-y',
                    '-i', os.path.join(pdv.SRC_DIR, SPECIALS['invite']),
                    '-frames:v', '1', '/tmp/pack-hannah-idle-frame.png'],
                   check=True)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-loop', '1', '-t', '4',
                    '-framerate', '24', '-i', '/tmp/pack-hannah-idle-frame.png']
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
            'method': 'hannah pack: the invite clip first frame held (stance '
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
