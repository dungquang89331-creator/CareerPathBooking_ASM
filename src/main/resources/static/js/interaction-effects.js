'use strict';
// Restore only the interaction hooks already present in themes.css.
(() => {
  const reduced = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  document.addEventListener('click', event => {
    const button = event.target.closest?.('.btn-primary');
    if (!button || reduced() || button.disabled) return;
    const rect = button.getBoundingClientRect();
    const ripple = document.createElement('span');
    ripple.className = 'cp-ripple';
    ripple.setAttribute('aria-hidden', 'true');
    ripple.style.left = `${event.detail ? event.clientX - rect.left : rect.width / 2}px`;
    ripple.style.top = `${event.detail ? event.clientY - rect.top : rect.height / 2}px`;
    button.append(ripple);
    ripple.addEventListener('animationend', () => ripple.remove(), {once:true});
    setTimeout(() => ripple.remove(), 650);
  });
  document.querySelectorAll('.package-card').forEach(card => {
    card.addEventListener('pointermove', event => {
      if (reduced()) return;
      const rect = card.getBoundingClientRect();
      card.style.setProperty('--pointer-x', `${event.clientX - rect.left}px`);
      card.style.setProperty('--pointer-y', `${event.clientY - rect.top}px`);
    });
  });
})();
