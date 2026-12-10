'use strict';
// Use existing animated CareerPath CSS for genuine pending requests only.
(() => {
  let overlay, label, pending = 0;
  function ensure() {
    if (overlay) return;
    overlay = document.createElement('div');
    overlay.className = 'cp-loader'; overlay.hidden = true;
    overlay.setAttribute('role', 'status'); overlay.setAttribute('aria-live', 'polite');
    // Do not trap or intercept input while a background task runs.
    overlay.style.pointerEvents = 'none';
    const inner = document.createElement('div'); inner.className = 'cp-loader-inner';
    const word = document.createElement('div'); word.className = 'cp-loader-text';
    word.setAttribute('aria-hidden','true');
    [...'CareerPath'].forEach((letter,i) => {
      const span = document.createElement('span'); span.textContent = letter;
      span.style.animationDelay = `${i * 0.08}s`; word.append(span);
    });
    label = document.createElement('div'); label.className = 'cp-loader-label';
    inner.append(word,label); overlay.append(inner); document.body.append(overlay);
  }
  function show(message = 'Đang xử lý…') { ensure(); pending++; label.textContent = message; overlay.hidden = false; }
  function hide() { pending = Math.max(0, pending-1); if (overlay && !pending) overlay.hidden = true; }
  window.addEventListener('pagehide', () => { pending=0; if (overlay) overlay.hidden=true; });
  window.CareerPathLoader = {show,hide};
})();
