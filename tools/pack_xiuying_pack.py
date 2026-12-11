#!/usr/bin/env python3
"""Pack the redo-v2 Xiuying video set into a staging pack.

Mirrors tools/pack_dancer_video.py (Amy's v1.1.0 pack) exactly:
same transcode (512x800), same backdrop repaint to the standard
green, same accent/figure/feet measurement on the final files,
same anchor 0.6338. The pipeline itself is NOT rewritten — this
script imports pack_dancer_video as a module and monkeypatches
its SRC_DIR / OUT_DIR, then drives its pack_clip() per clip.

Output layout (staging, mirrors app/src/main/assets/dancer_video/
for Amy):
    pack-xiuying/src/main/assets/dancer_video/
        dance-x<N>.mp4 + dance-x<N>.accents.json   (20 clips)
        dance-moonwalk.mp4 + .accents.json         (21st dance, v1.5)
        invite.mp4 / celebrate.mp4 / clap.mp4 / idle.mp4
        (+ .accents.json for each, as pack_clip writes them)

idle.mp4 is synthesized exactly like the Amy pack: the invite
master's first frame held 4.0 s at 24 fps, then run through the
same transcode/repaint/measure path.

Excluded by the user's deletion order: x7, x16, x19 (no warp
sources exist for them and they must never be packed).

Usage: python3 tools/pack_xiuying_pack.py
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
# redo-v2 actions dir; output goes to the Xiuying staging pack.
pdv.SRC_DIR = 'dancers/redo-v2/actions'
pdv.OUT_DIR = 'pack-xiuying/src/main/assets/dancer_video'
OUT_DIR = pdv.OUT_DIR

DANCE = {
    'dance-x1': 'media-generation-xiuying-x1-cloud-hands-0-976f5a5d-059a-41d6-a0a8-fc83bda2c167.mp4',
    'dance-x23': 'media-generation-xiuying-x23-fierce-0-00ee3b9e-5da1-4089-b03a-1727273229b1.mp4',
    **{f'dance-x{n}': f'xiuying_x{n}_warp.mp4'
       for n in [2, 3, 4, 5, 6, 8, 9, 10, 11, 12, 13, 14, 15,
                 17, 18, 20, 21, 22]},
    # v1.5: the user-approved MJ-style moonwalk (no-name prompt
    # retry — the named take morphed her face; this take's face
    # check passed). Natural tail pass, no warp needed.
    'dance-moonwalk': 'xiuying_moonwalk2_natural.mp4',
}
SPECIALS = {
    'invite': 'xiuying_invite_warp.mp4',
    'celebrate': 'xiuying_celebrate_warp.mp4',
    # Clap-only loop cut from the celebrate master (frames
    # 144-159 of 240, 0.667 s, no jump: bbox bottom constant
    # across the window; master-scale 176x308 wrap step 62.02
    # vs internal steps mean 22.84 / max 26.82 — the closest
    # wrap-to-mean window in the clapping section). Cut with
    # select + setpts=N/(24*TB) so start_time = 0. See
    # xiuying_clap_loop.mp4 in actions/.
    'clap': 'xiuying_clap_loop.mp4',
}


def main():
    assert len(DANCE) == 21, f'expected 21 dance clips, got {len(DANCE)}'
    for banned in ('dance-x7', 'dance-x16', 'dance-x19'):
        assert banned not in DANCE, f'{banned} must never be packed'
    os.makedirs(OUT_DIR, exist_ok=True)

    # idle: the invite master's first frame, held 4 s — the
    # same synthesis as pack_dancer_video.main().
    idle_src = '/tmp/pack-xiuying-idle-master.mp4'
    subprocess.run(['ffmpeg', '-v', 'error', '-y',
                    '-i', os.path.join(pdv.SRC_DIR, SPECIALS['invite']),
                    '-frames:v', '1', '/tmp/pack-xiuying-idle-frame.png'],
                   check=True)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-loop', '1', '-t', '4',
                    '-framerate', '24', '-i', '/tmp/pack-xiuying-idle-frame.png']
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
            'method': 'xiuying pack: the invite clip first frame held (stance '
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
