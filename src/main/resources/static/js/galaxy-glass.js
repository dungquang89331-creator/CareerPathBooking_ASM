'use strict';
// Only decorative effects; no business data, handlers or theme state are changed.
(() => {
  const nav = document.getElementById('siteNav');
  let scrollFrame = 0;
  const syncNav = () => {
    scrollFrame = 0;
    nav?.classList.toggle('gg-scrolled', window.scrollY > 24);
  };
  if (nav) {
    syncNav();
    window.addEventListener('scroll', () => {
      if (!scrollFrame) scrollFrame = requestAnimationFrame(syncNav);
    }, {passive:true});
  }
  const motion = matchMedia('(prefers-reduced-motion: reduce)');
  const fine = matchMedia('(hover:hover) and (pointer:fine)');
  // package-card and btn-primary already have pointer glow / ripple in original JS.
  const panels = [...document.querySelectorAll('.hero-copy,.hero-art,.info-card,.metric-card,.quick-links a,.stats-strip,.form-card,.filter-panel,.order-summary,.detail-block,.cta-panel')];
  panels.forEach(panel => {
    panel.classList.add('gg-reflect');
    let frame = 0, x = 0, y = 0;
    const clear = () => {
      if (frame) cancelAnimationFrame(frame);
      frame = 0;
      panel.classList.remove('gg-lit');
    };
    panel.addEventListener('pointermove', event => {
      if (motion.matches || !fine.matches || event.pointerType === 'touch') {clear(); return;}
      x = event.clientX; y = event.clientY;
      if (!frame) frame = requestAnimationFrame(() => {
        frame = 0;
        if (motion.matches || !fine.matches) {clear(); return;}
        const rect = panel.getBoundingClientRect();
        panel.style.setProperty('--gg-x', `${x - rect.left}px`);
        panel.style.setProperty('--gg-y', `${y - rect.top}px`);
        panel.classList.add('gg-lit');
      });
    }, {passive:true});
    panel.addEventListener('pointerleave', clear, {passive:true});
    panel.addEventListener('pointercancel', clear, {passive:true});
    motion.addEventListener?.('change', clear);
    fine.addEventListener?.('change', clear);
  });
})();
