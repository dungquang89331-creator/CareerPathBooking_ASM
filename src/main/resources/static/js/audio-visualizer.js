'use strict';
(() => {
  const palettes = {
    default: ['#1b91de', '#a7faff', '#466ce8'],
    elegant: ['#ab86ed', '#f7bcff', '#7df3da'],
    premium: ['#c78a3e', '#ffe3a2', '#eaba69']
  };

  window.CareerPathVisualizer = function (mini, panel) {
    const miniContext = mini.getContext('2d');
    const panelContext = panel.getContext('2d');
    const reduced = matchMedia('(prefers-reduced-motion: reduce)');
    let config = null;
    let frame = 0;
    let lastDraw = 0;
    let bins, samples;

    function clear() {
      miniContext?.clearRect(0, 0, mini.width, mini.height);
      panelContext?.clearRect(0, 0, panel.width, panel.height);
    }

    function drawWave(ctx, width, height, color, layer = 0, amplitude = .65) {
      ctx.strokeStyle = color;
      ctx.lineWidth = layer ? 1.2 : 1.8;
      ctx.beginPath();
      for (let x = 0; x <= width; x += 2) {
        const index = (Math.round(x / width * 220) + layer * 17) % samples.length;
        const envelope = Math.sin(Math.PI * x / width);
        const y = height * (.5 + layer * .075) + samples[index] * height * amplitude * envelope;
        if (x === 0) ctx.moveTo(x, y);
        else ctx.lineTo(x, y);
      }
      ctx.stroke();
    }

    function drawSpectrum(ctx, width, height, colors, gold) {
      const gradient = ctx.createLinearGradient(0, height, width * .48, 0);
      gradient.addColorStop(0, colors[0]);
      gradient.addColorStop(.54, colors[2]);
      gradient.addColorStop(1, colors[1]);
      ctx.fillStyle = gradient;
      const step = width / 46;
      for (let i = 0; i < 46; i++) {
        const bin = Math.round((Math.exp(i / 46 * 4.5) - 1) * 1.9);
        const strength = Math.pow(bins[bin] / 255, 1.2);
        const bar = 1 + strength * height * .85;
        const top = gold ? (height - bar) / 2 : height - bar;
        ctx.fillRect(step * i, top, Math.max(2, step - 2), bar);
      }
    }

    function drawCircle(ctx, width, height, colors) {
      const bass = (bins[2] + bins[3] + bins[4]) / 765;
      ctx.strokeStyle = colors[0];
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.arc(width * .78, height / 2, 10 + bass * 9, 0, Math.PI * 2);
      ctx.stroke();
      ctx.strokeStyle = colors[1];
      ctx.beginPath();
      for (let i = 0; i < 65; i++) {
        const theta = i / 64 * Math.PI * 2;
        const radius = 17 + 17 * bins[1 + (i % 32)] / 255;
        const x = width * .78 + Math.cos(theta) * radius;
        const y = height / 2 + Math.sin(theta) * radius;
        if (i === 0) ctx.moveTo(x, y);
        else ctx.lineTo(x, y);
      }
      ctx.stroke();
    }

    function tick(now) {
      frame = 0;
      if (!config?.analyser || !config.active || reduced.matches || document.hidden) return;
      frame = requestAnimationFrame(tick);
      if (now - lastDraw < 32) return;
      lastDraw = now;
      const {analyser, expanded, mode, theme} = config;
      const colors = palettes[theme] || palettes.default;
      if (bins?.length !== analyser.frequencyBinCount) {
        bins = new Uint8Array(analyser.frequencyBinCount);
        samples = new Float32Array(analyser.fftSize);
      }
      analyser.getFloatTimeDomainData(samples);
      miniContext?.clearRect(0, 0, mini.width, mini.height);
      if (miniContext) drawWave(miniContext, mini.width, mini.height, colors[0], 0, 2.3);
      if (!expanded || !panelContext) return;
      const {width, height} = panel;
      panelContext.clearRect(0, 0, width, height);
      if (mode === 'wave' || mode === 'aurora') {
        const layers = mode === 'aurora' ? 3 : 1;
        for (let i = 0; i < layers; i++) drawWave(panelContext, width, height, colors[2 - i], i, 1.4);
      } else {
        analyser.getByteFrequencyData(bins);
        if (mode === 'circle') drawCircle(panelContext, width, height, colors);
        else drawSpectrum(panelContext, width, height, mode === 'gold' ? palettes.premium : colors, mode === 'gold');
      }
    }

    function sync() {
      cancelAnimationFrame(frame);
      frame = 0;
      clear();
      if (config?.active && config.analyser && !document.hidden && !reduced.matches) frame = requestAnimationFrame(tick);
    }

    reduced.addEventListener?.('change', sync);
    document.addEventListener('visibilitychange', sync);
    return {update(next) { config = next; sync(); }};
  };
})();
