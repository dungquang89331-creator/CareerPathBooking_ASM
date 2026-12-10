'use strict';
(() => {
  // On older browsers a closed native select can only paint one line. Size
  // it to a wrapping copy of its selected text. The select stays interactive.
  const refresh = [];
  if (!window.CSS?.supports('appearance', 'base-select')) {
    document.querySelectorAll('select.wrap-select').forEach(select => {
      const container = document.createElement('span');
      const text = document.createElement('span');
      container.className = 'select-display';
      text.className = 'select-value';
      text.setAttribute('aria-hidden', 'true');
      select.before(container);
      container.append(text, select);
      const sync = () => { text.textContent = select.selectedOptions[0]?.text ?? ''; };
      select.addEventListener('change', sync);
      select.addEventListener('input', sync);
      select.form?.addEventListener('reset', () => requestAnimationFrame(sync));
      refresh.push(sync);
    });
  }
  document.querySelectorAll('.cart-edit').forEach(form => {
    const note = form.querySelector('.schedule-note');
    const fields = [...form.querySelectorAll('select,input[type=date]')];
    const saved = fields.map(field => field.tagName === 'SELECT'
      ? [...field.options].find(option => option.defaultSelected)?.value ?? ''
      : field.defaultValue);
    const sync = () => { note.hidden = fields.every((field, i) => field.value === saved[i]); };
    form.addEventListener('input', sync);
    form.addEventListener('change', sync);
    form.addEventListener('reset', () => requestAnimationFrame(sync));
    refresh.push(sync);
  });
  refresh.forEach(sync => sync());
  window.addEventListener('pageshow', () => refresh.forEach(sync => sync()));

  // Both widgets normally mount on body. A reserved row keeps them reachable
  // on narrow booking pages, while the desktop launchers retain their position.
  if (document.body?.classList.contains('booking-flow')) {
    window.addEventListener('load', () => {
      const footer = document.querySelector('.site-footer');
      const widgets = ['.cp-music', '.cp-chat'].map(s => document.querySelector(s)).filter(Boolean);
      if (!footer || !widgets.length) return;
      const row = document.createElement('div');
      row.className = 'booking-tools';
      footer.before(row);
      row.append(...widgets);
    }, {once:true});
  }
})();
