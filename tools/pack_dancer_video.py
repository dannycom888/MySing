#!/usr/bin/env python3
"""Pack the redo-v2 Amy video set into app assets (v1.1.0).

The v1.1.0 pack replaces the rejected amy_video pack wholesale:
Amy's 22 redo-v2 dance clips + her invite and celebrate specials
+ a synthesized idle (the invite clip's first frame, held) ship
under assets/dancer_video/, and the two five-figure group clips
ship alongside (repainted, no accent JSON — the group stage
loads them by fixed path).

Every portrait clip goes through the proven pipeline:
  1. transcode the 704x1232 master to the runtime canvas
     (512x800, height-fit, sides padded with the clip's own
     backdrop green, BT.709 tags, crf 18 — the old pack's
     encode settings);
  2. repaint the backdrop to the pack's standard green in
     native YUV420 space (the redo clips' green sits at chroma
     distance ~0.27 from the shader key #0af20a — inside the
     key ramp, so un-repainted backdrops would leak at ~47%
     alpha; the repaint is the v1.0.72 fix, same constants);
  3. measure the packaged accents JSON on the FINAL file:
     accents by frame-difference energy over the figure mask
     (the pack_pipeline method), figure_height / figure_scale
     against the pack anchor 0.6338 (the on-stage height law
     does not move), feet_v by the measure_feet method.

The group clips skip step 1 (they ship at their native
1216x640) and step 3.

Usage: python3 tools/pack_dancer_video.py
"""
import json, os, subprocess, sys
import numpy as np
from PIL import Image

SRC_DIR = 'dancers/redo-v2/actions'
OUT_DIR = 'app/src/main/assets/dancer_video'
ANCHOR = 0.6338
STD_YUV = (140.0, 64.0, 40.0)
MASK_INNER = 16.0
MASK_OUTER = 40.0
ENC_ARGS = ['-an', '-c:v', 'libx264', '-crf', '18', '-pix_fmt', 'yuv420p',
            '-color_primaries', 'bt709', '-color_trc', 'bt709',
            '-colorspace', 'bt709', '-color_range', 'tv',
            '-movflags', '+faststart']
KEY = np.array([0.039, 0.949, 0.039])

DANCE = {
    'dance-a01': 'media-generation-amy-a01-hip-groove-0-cb7c047d-5122-4705-aafb-43301c08de9c.mp4',
    'dance-u3': 'media-generation-amy-u3-step-taps-0-8fb25b88-1f8e-4cf2-bb17-4f4f05a18128.mp4',
    'dance-m1': 'amy_m1_warp.mp4',
    **{f'dance-u{n}': f'amy_u{n}_warp.mp4'
       for n in [1, 2, 4, 5, 6, 7, 8, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 22]},
}
SPECIALS = {
    'invite': 'amy_invite2_warp.mp4',
    'celebrate': 'amy_celebrate_warp.mp4',
    # v1.1.4: the outro's clap-only loop — cut from the
    # celebrate master (frames 142-167 of 240, 1.083 s):
    # master-scale wrap step 2.87 vs internal steps mean
    # 0.82 / max 2.34; packed wrap 2.19 vs internal mean
    # 0.56 / max 1.87 (256x400). Cut with select +
    # setpts=N/(24*TB) so start_time = 0. See
    # amy_clap_loop.mp4 in actions/ and BUILD_REPORT v1.1.4.
    'clap': 'amy_clap_loop.mp4',
}
# v1.1.3: both group scenes are the Amy-holding-Hannah takes
# (the user's pick over the five-standing row). The clap
# source is three cycles of the 3 s seamless loop
# (group5h_cheer_clap_loop.mp4, wrap step measured at/below
# the internal step mean) pre-looped to ~9 s, so the group
# stage's repeat-one player shows it cycling continuously
# across the 10 s ceremony segment with no player restart
# at the cycle joins.
GROUPS = {
    'group-invite': 'media-generation-group5h-invite-r1-0-6df6f9f9-aa00-41fe-a9d5-63705f46879a.mp4',
    'group-clap': 'group5h_cheer_clap_loop3x.mp4',
}


def chroma(c):
    y = c[..., 0] * 0.299 + c[..., 1] * 0.587 + c[..., 2] * 0.114
    return np.stack([(c[..., 2] - y) * 0.564, (c[..., 0] * 0.713 - y * 0.713)], axis=-1)


KEY_CHROMA = chroma(KEY.reshape(1, 1, 3).astype(np.float64)).reshape(2)


def shader_alpha(rgb):
    d = np.linalg.norm(chroma(rgb) - KEY_CHROMA, axis=-1)
    t = np.clip((d - 0.20) / 0.14, 0.0, 1.0)
    return t * t * (3 - 2 * t)


def probe(path):
    r = subprocess.run(['ffprobe', '-v', 'error', '-select_streams', 'v:0',
                        '-show_entries', 'stream=width,height,nb_frames,duration',
                        '-of', 'json', path], capture_output=True, text=True)
    s = json.loads(r.stdout)['streams'][0]
    return int(s['width']), int(s['height']), int(s['nb_frames']), float(s['duration'])


def stream_frames(path, w, h, pix_fmt, fps=None, scale=None):
    cmd = ['ffmpeg', '-v', 'error', '-i', path, '-map', '0:v:0', '-an']
    vf = []
    if scale:
        vf.append(f'scale={scale[0]}:{scale[1]}')
    if fps:
        vf.append(f'fps={fps}')
    if vf:
        cmd += ['-vf', ','.join(vf)]
    cmd += ['-f', 'rawvideo', '-pix_fmt', pix_fmt, '-']
    p = subprocess.Popen(cmd, stdout=subprocess.PIPE)
    n = w * h * 3 if pix_fmt == 'rgb24' else w * h * 3 // 2
    try:
        while True:
            buf = p.stdout.read(n)
            if len(buf) < n:
                break
            yield np.frombuffer(buf, dtype=np.uint8)
    finally:
        p.stdout.close()
        p.wait()


def measure_bg_yuv(path, w, h):
    B = 48
    ys, us, vs = [], [], []
    for raw in stream_frames(path, w, h, 'yuv420p'):
        Y = raw[:w * h].reshape(h, w)
        U = raw[w * h:w * h + (w // 2) * (h // 2)].reshape(h // 2, w // 2)
        V = raw[w * h + (w // 2) * (h // 2):].reshape(h // 2, w // 2)
        for (y0, x0) in [(0, 0), (0, w - B), (h - B, 0), (h - B, w - B)]:
            ys.append(Y[y0:y0 + B, x0:x0 + B].reshape(-1))
            us.append(U[y0 // 2:(y0 + B) // 2, x0 // 2:(x0 + B) // 2].reshape(-1))
            vs.append(V[y0 // 2:(y0 + B) // 2, x0 // 2:(x0 + B) // 2].reshape(-1))
    return (float(np.median(np.concatenate(ys))),
            float(np.median(np.concatenate(us))),
            float(np.median(np.concatenate(vs))))


def verify(path, w, h):
    B = 48
    samples = []
    for raw in stream_frames(path, w, h, 'rgb24', fps=2):
        f = raw.reshape(h, w, 3)
        blocks = [f[:B, :B], f[:B, -B:], f[-B:, :B], f[-B:, -B:],
                  f[:B, w // 2 - B // 2:w // 2 + B // 2]]
        samples.append(np.concatenate([b.reshape(-1, 3) for b in blocks]))
    px = np.concatenate(samples).astype(np.float64) / 255.0
    a = shader_alpha(px.reshape(-1, 1, 3)).reshape(-1)
    return float(np.median(a)), float((a <= 0.02).mean())


def repaint(path):
    """Repaint the backdrop of the file at [path] in place."""
    w, h, n_frames, dur = probe(path)
    y0, u0, v0 = measure_bg_yuv(path, w, h)
    tmp = path + '.repaint.mp4'
    enc = subprocess.Popen(['ffmpeg', '-v', 'error', '-y', '-f', 'rawvideo',
                            '-pix_fmt', 'yuv420p', '-s', f'{w}x{h}', '-r', '24',
                            '-i', '-',
                            '-vf', 'setparams=color_primaries=bt709:color_trc=bt709:'
                                   'colorspace=bt709:range=limited']
                           + ENC_ARGS + [tmp], stdin=subprocess.PIPE)
    count = 0
    for raw in stream_frames(path, w, h, 'yuv420p'):
        Y = raw[:w * h].reshape(h, w).astype(np.float64)
        U = raw[w * h:w * h + (w // 2) * (h // 2)].reshape(h // 2, w // 2).astype(np.float64)
        V = raw[w * h + (w // 2) * (h // 2):].reshape(h // 2, w // 2).astype(np.float64)
        dist = np.sqrt((U - u0) ** 2 + (V - v0) ** 2)
        wgt = np.clip((MASK_OUTER - dist) / (MASK_OUTER - MASK_INNER), 0.0, 1.0)
        wgt = wgt * wgt * (3 - 2 * wgt)
        U2 = wgt * STD_YUV[1] + (1 - wgt) * U
        V2 = wgt * STD_YUV[2] + (1 - wgt) * V
        wfull = np.asarray(Image.fromarray((wgt * 255).astype(np.uint8))
                           .resize((w, h), Image.BILINEAR), dtype=np.float64) / 255.0
        Y2 = wfull * STD_YUV[0] + (1 - wfull) * Y
        out = np.concatenate([np.clip(Y2, 0, 255).astype(np.uint8).reshape(-1),
                              np.clip(U2, 0, 255).astype(np.uint8).reshape(-1),
                              np.clip(V2, 0, 255).astype(np.uint8).reshape(-1)])
        enc.stdin.write(out.tobytes())
        count += 1
    enc.stdin.close()
    enc.wait()
    if enc.returncode != 0:
        raise RuntimeError(f'{path}: repaint encoder failed')
    w2, h2, n2, dur2 = probe(tmp)
    a_med, frac = verify(tmp, w, h)
    assert n2 == n_frames, f'{path}: frame count changed {n_frames} -> {n2}'
    assert abs(dur2 - dur) < 0.05, f'{path}: duration changed {dur} -> {dur2}'
    assert a_med <= 0.02 and frac >= 0.99, \
        f'{path}: repaint did not key (alpha {a_med}, frac {frac})'
    os.replace(tmp, path)
    print(f'  repaint ok: frames {count}, bg alpha_med={a_med:.4f} frac<=0.02={frac:.4f}',
          flush=True)


def transcode_portrait(src, dst):
    """704x1232 master -> 512x800 runtime canvas (height fit,
    sides padded with the clip's own backdrop green)."""
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', src,
                    '-vf', 'scale=-2:800,pad=512:800:(ow-iw)/2:0:color=0x059B48']
                   + ENC_ARGS + [dst], check=True)


def figure_mask(frame_rgb):
    """Figure = green does not dominate (the measure tools' mask)."""
    r = frame_rgb[..., 0].astype(int)
    g = frame_rgb[..., 1].astype(int)
    b = frame_rgb[..., 2].astype(int)
    return ~((g - np.maximum(r, b)) > 25)


def measure_accents(path, w, h):
    """Frame-difference energy over the figure mask, quarter
    scale, 7-frame smoothing, threshold 0.35*p99, min peak
    distance 0.25 s (the pack_pipeline method)."""
    qw, qh = w // 4, h // 4
    energies = []
    prev = None
    prev_mask = None
    for raw in stream_frames(path, qw, qh, 'rgb24', scale=(qw, qh)):
        f = raw.reshape(qh, qw, 3).astype(np.float64)
        mask = figure_mask(f)
        if prev is None:
            energies.append(0.0)
        else:
            m = mask | prev_mask
            if m.sum() > 0:
                energies.append(float(np.abs(f - prev)[m].mean()))
            else:
                energies.append(0.0)
        prev, prev_mask = f, mask
    e = np.array(energies)
    if len(e) == 0:
        return [], None
    kernel = np.ones(7) / 7.0
    es = np.convolve(e, kernel, mode='same')
    thr = 0.35 * np.percentile(es, 99)
    peaks = []
    last = -10 ** 9
    for i in range(1, len(es) - 1):
        if es[i] >= thr and es[i] >= es[i - 1] and es[i] >= es[i + 1] and i - last >= 6:
            peaks.append(i / 24.0)
            last = i
    if len(peaks) >= 3:
        intervals = np.diff(peaks)
        med = float(np.median(intervals))
        bpm = round(60.0 / med, 1) if med > 0 else None
        return [round(p, 3) for p in peaks], (med, bpm)
    return [round(p, 3) for p in peaks], None


def measure_figure(path, w, h):
    """figure_height (p75 bbox height fraction) and feet_v
    (1 - p95 bbox bottom fraction), sampled at 6 fps on a
    half-scale decode. p75, not the median: the height the
    anchor law needs is her STANDING height, and a
    squat-heavy clip (dance-u17 spends half its length in a
    deep squat) drags the median far below it — p75 lands on
    the standing plateau for every clip in the set."""
    sw, sh = w // 2, h // 2
    heights, bottoms = [], []
    for raw in stream_frames(path, sw, sh, 'rgb24', fps=6, scale=(sw, sh)):
        f = raw.reshape(sh, sw, 3)
        mask = figure_mask(f)
        rows = np.where(mask.any(axis=1))[0]
        if len(rows) == 0:
            continue
        heights.append((rows.max() - rows.min() + 1) / sh)
        bottoms.append((rows.max() + 1) / sh)
    if not heights:
        return 0.0, 0.06
    return float(np.percentile(heights, 75)), float(1.0 - np.percentile(bottoms, 95))


def pack_clip(name, src_file, group):
    src = os.path.join(SRC_DIR, src_file)
    dst = os.path.join(OUT_DIR, f'{name}.mp4')
    print(f'{name}: transcode {src_file}', flush=True)
    transcode_portrait(src, dst)
    repaint(dst)
    w, h, n_frames, dur = probe(dst)
    accents, tempo = measure_accents(dst, w, h)
    fig_h, feet_v = measure_figure(dst, w, h)
    if group == 'dance':
        bpm = tempo[1] if tempo else 0.0
        grp = 'fast' if (bpm or 0) >= 100 else 'slow'
        median_interval = tempo[0] if tempo else None
    else:
        grp = 'special'
        bpm = None
        median_interval = None
    data = {
        'clip': name,
        'group': grp,
        'fps': 24,
        'frames': n_frames,
        'duration_s': round(dur, 3),
        'accents': accents,
        'accent_count': len(accents),
        'median_interval_s': median_interval,
        'implied_bpm': bpm,
        'method': 'frame-difference energy over the figure mask, quarter-scale, '
                  '7-frame smoothing, threshold 0.35*p99, min peak distance 0.25s; '
                  'v1.1.0 redo pack: figure/feet measured on the final asset, '
                  'anchor 0.6338 (the v1.0.72 on-stage height law)',
        'figure_height': round(fig_h, 4),
        'figure_scale': round(ANCHOR / fig_h, 3) if fig_h > 0 else 1.0,
        'feet_v': round(feet_v, 3),
    }
    with open(os.path.join(OUT_DIR, f'{name}.accents.json'), 'w') as fh:
        json.dump(data, fh, indent=1)
    print(f'  -> {name}: dur {dur:.2f}s accents {len(accents)} bpm {bpm} '
          f'fig {fig_h:.3f} scale {data["figure_scale"]} feet_v {feet_v:.3f} group {grp}',
          flush=True)
    return data


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    # idle: the invite master's first frame, held 4 s.
    idle_src = '/tmp/pack-idle-master.mp4'
    subprocess.run(['ffmpeg', '-v', 'error', '-y',
                    '-i', os.path.join(SRC_DIR, SPECIALS['invite']),
                    '-frames:v', '1', '/tmp/pack-idle-frame.png'], check=True)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-loop', '1', '-t', '4',
                    '-framerate', '24', '-i', '/tmp/pack-idle-frame.png']
                   + ENC_ARGS + [idle_src], check=True)
    results = {}
    for name, src in DANCE.items():
        results[name] = pack_clip(name, src, 'dance')
    for name, src in SPECIALS.items():
        results[name] = pack_clip(name, src, 'special')
    # idle goes through the same transcode/repaint/measure path.
    print('idle: transcode synthesized master', flush=True)
    dst = os.path.join(OUT_DIR, 'idle.mp4')
    transcode_portrait(idle_src, dst)
    repaint(dst)
    w, h, n_frames, dur = probe(dst)
    fig_h, feet_v = measure_figure(dst, w, h)
    data = {
        'clip': 'idle', 'group': 'special', 'fps': 24, 'frames': n_frames,
        'duration_s': round(dur, 3), 'accents': [0.25], 'accent_count': 1,
        'median_interval_s': None, 'implied_bpm': None,
        'method': 'v1.1.0: the invite clip first frame held (stance still); '
                  'figure/feet measured on the final asset, anchor 0.6338',
        'figure_height': round(fig_h, 4),
        'figure_scale': round(ANCHOR / fig_h, 3) if fig_h > 0 else 1.0,
        'feet_v': round(feet_v, 3),
    }
    with open(os.path.join(OUT_DIR, 'idle.accents.json'), 'w') as fh:
        json.dump(data, fh, indent=1)
    results['idle'] = data
    print(f'  -> idle: dur {dur:.2f}s fig {fig_h:.3f} scale {data["figure_scale"]} '
          f'feet_v {feet_v:.3f}', flush=True)
    # group clips: native size, repaint only.
    for name, src_file in GROUPS.items():
        dst = os.path.join(OUT_DIR, f'{name}.mp4')
        print(f'{name}: copy + repaint {src_file}', flush=True)
        subprocess.run(['cp', os.path.join(SRC_DIR, src_file), dst], check=True)
        repaint(dst)
    print('ALLDONE')


if __name__ == '__main__':
    main()
