#!/usr/bin/env python3
"""Pack the redo-v2 William video set into a staging pack.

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
    pack-william/src/main/assets/dancer_video/
        dance-d<N>.mp4 + .accents.json   (d1-d12, d14, d15)
        dance-panda<N>.mp4               (the 4 panda-alive)
        dance-transform.mp4              (the transform)
        invite.mp4 / celebrate.mp4 / clap.mp4 / idle.mp4
        (+ .accents.json for each, as pack_clip writes them)

idle.mp4 is synthesized exactly like the other packs: the
invite master's first frame held 4.0 s at 24 fps, then run
through the same transcode/repaint/measure path.

The dance set is the 19 approved clips: d1-d12 (d12 is the
warp finish), d14 and d15 (the user's Kling generations),
the 4 panda-alive dances (panda_dance, panda_dance2_kling,
panda_head_kling, and the unnumbered dpending_kling), and
the transform dance in its joined-with-dust finish
(william_transform_panda_joined.mp4). d13 (pommel flare)
and d16 are probes and are NOT packed; neither is the
viewing-only connect video.

Invite/celebrate are the shoulder-panda versions
(william_invite_panda_warp / william_celebrate_panda_warp);
the clap loop is william_clap_loop.mp4, cut from the
celebrate master at frames 158-183 (wrap 1.716 vs internal
mean 1.538 — see ACTIONS.md, 2026-12-13 pack prep).

Join law: William follows the Sanshiro catalogue — the
main app's DanceJoinLaw.forDancer gives him Amy's law
(250/1650/3000/300), not the Xiuying/Hannah V1 law.

Usage: python3 tools/pack_william_pack.py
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
# redo-v2 actions dir; output goes to the William staging pack.
pdv.SRC_DIR = 'dancers/redo-v2/actions'
pdv.OUT_DIR = 'pack-william/src/main/assets/dancer_video'
OUT_DIR = pdv.OUT_DIR

DANCE = {
    'dance-d1': 'william_d1_natural.mp4',
    'dance-d2': 'william_d2_natural.mp4',
    'dance-d3': 'william_d3_natural.mp4',
    'dance-d4': 'william_d4_natural.mp4',
    'dance-d5': 'william_d5_natural.mp4',
    'dance-d6': 'william_d6_natural.mp4',
    'dance-d7': 'william_d7_natural.mp4',
    'dance-d8': 'william_d8_warp.mp4',
    'dance-d9': 'william_d9_natural.mp4',
    'dance-d10': 'william_d10_natural.mp4',
    'dance-d11': 'william_d11_natural.mp4',
    'dance-d12': 'william_d12_warp.mp4',
    'dance-d14': 'william_d14_kling.mp4',
    'dance-d15': 'william_d15_kling.mp4',
    # The 4 panda-alive dances (unnumbered by design).
    'dance-panda1': 'william_panda_dance.mp4',
    'dance-panda2': 'william_panda_dance2_kling.mp4',
    'dance-panda3': 'william_panda_head_kling.mp4',
    'dance-panda4': 'william_dpending_kling.mp4',
    # The transform dance, joined finish (with the dust
    # burst — the user's picked version).
    'dance-transform': 'william_transform_panda_joined.mp4',
}
SPECIALS = {
    'invite': 'william_invite_panda_warp.mp4',
    'celebrate': 'william_celebrate_panda_warp.mp4',
    # Clap-only loop cut from the celebrate master (frames
    # 158-183 of 240, 1.083 s, grounded clapping with the
    # palm panda on his left shoulder throughout; wrap step
    # 1.716 vs internal steps mean 1.538 / max 1.956). Cut
    # with select + setpts=N/(24*TB) so start_time = 0. See
    # william_clap_loop.mp4 in actions/.
    'clap': 'william_clap_loop.mp4',
}


def main():
    assert len(DANCE) == 19, f'expected 19 dance clips, got {len(DANCE)}'
    for banned in ('dance-d13', 'dance-d16'):
        assert banned not in DANCE, f'{banned} is a probe and must never be packed'
    os.makedirs(OUT_DIR, exist_ok=True)

    # idle: the invite master's first frame, held 4 s — the
    # same synthesis as pack_dancer_video.main().
    idle_src = '/tmp/pack-william-idle-master.mp4'
    subprocess.run(['ffmpeg', '-v', 'error', '-y',
                    '-i', os.path.join(pdv.SRC_DIR, SPECIALS['invite']),
                    '-frames:v', '1', '/tmp/pack-william-idle-frame.png'],
                   check=True)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-loop', '1', '-t', '4',
                    '-framerate', '24', '-i', '/tmp/pack-william-idle-frame.png']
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
            'method': 'william pack: the invite clip first frame held (stance '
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
