// Offline Web Audio synthesizer + local MP3/WAV player for Mawaqeet Desktop
window.MawaqeetAudio = (function () {
  let ctx = null;
  let audioEl = null;
  let loopTimer = null;
  let active = false;

  function ensureCtx() {
    if (!ctx) ctx = new (window.AudioContext || window.webkitAudioContext)();
    if (ctx.state === 'suspended') ctx.resume().catch(() => {});
    return ctx;
  }

  function playNotes(notes, loop) {
    const audioCtx = ensureCtx();
    let totalMs = 0;
    let t = audioCtx.currentTime + 0.03;
    notes.forEach(([freq, durMs, gainVal]) => {
      if (freq > 0) {
        const osc = audioCtx.createOscillator();
        const osc2 = audioCtx.createOscillator();
        const gain = audioCtx.createGain();
        osc.type = 'sine';
        osc2.type = 'triangle';
        osc.frequency.setValueAtTime(freq, t);
        osc2.frequency.setValueAtTime(freq * 2, t);
        const dur = durMs / 1000;
        gain.gain.setValueAtTime(0.0001, t);
        gain.gain.linearRampToValueAtTime(gainVal * 0.25, t + Math.min(0.06, dur * 0.2));
        gain.gain.exponentialRampToValueAtTime(0.0001, t + dur);
        const mix2 = audioCtx.createGain();
        mix2.gain.value = 0.22;
        osc.connect(gain);
        osc2.connect(mix2);
        mix2.connect(gain);
        gain.connect(audioCtx.destination);
        osc.start(t);
        osc2.start(t);
        osc.stop(t + dur + 0.02);
        osc2.stop(t + dur + 0.02);
      }
      t += durMs / 1000;
      totalMs += durMs;
    });
    if (loop && active) {
      loopTimer = setTimeout(() => { if (active) playNotes(notes, true, onCompleteRef); }, totalMs + 350);
    } else if (!loop && active) {
      loopTimer = setTimeout(() => {
        if (active) {
          active = false;
          if (typeof onCompleteRef === 'function') onCompleteRef();
        }
      }, totalMs + 250);
    }
  }

  let onCompleteRef = null;

  const MELODIES = {
    ADHAN_MELODY: [[293.66, 650, 0.7], [311.13, 450, 0.65], [369.99, 850, 0.85], [392.0, 950, 0.9], [0, 260, 0], [392.0, 500, 0.75], [369.99, 650, 0.7], [311.13, 550, 0.6], [293.66, 1100, 0.75]],
    TAKBEER_CHIME: [[392.0, 280, 0.75], [440.0, 260, 0.75], [523.25, 620, 0.85], [0, 220, 0], [440.0, 320, 0.7], [392.0, 750, 0.8]],
    SOFT_BELL: [[523.25, 480, 0.55], [659.25, 480, 0.5], [783.99, 800, 0.6], [0, 350, 0], [659.25, 500, 0.5], [523.25, 900, 0.55]],
    CLASSIC_ALARM: [[880.0, 220, 0.9], [0, 120, 0], [880.0, 220, 0.9], [0, 120, 0], [1046.5, 320, 1.0], [0, 500, 0]]
  };

  function play(tone, customPath, loop = false, onComplete = null) {
    stop();
    active = true;
    onCompleteRef = onComplete;
    if (tone === 'CUSTOM_AUDIO' && customPath) {
      const normalized = customPath.startsWith('file://') ? customPath : 'file:///' + customPath.replace(/\\/g, '/').replace(/^\/+/, '');
      audioEl = new Audio(normalized);
      audioEl.loop = Boolean(loop);
      if (!loop) {
        audioEl.addEventListener('ended', () => {
          active = false;
          if (typeof onComplete === 'function') onComplete();
        });
      }
      audioEl.play().catch(() => {
        playNotes(MELODIES.ADHAN_MELODY, loop);
      });
      return;
    }
    playNotes(MELODIES[tone] || MELODIES.ADHAN_MELODY, loop);
  }

  function stop() {
    active = false;
    if (loopTimer) { clearTimeout(loopTimer); loopTimer = null; }
    if (audioEl) {
      try { audioEl.pause(); audioEl.currentTime = 0; } catch (_) {}
      audioEl = null;
    }
  }

  return { play, stop };
})();
