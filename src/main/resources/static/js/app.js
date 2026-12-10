'use strict';
(() => {
  const nav = document.querySelector('#siteNav');
  const toggle = document.querySelector('[data-mobile-toggle]');
  if (nav && toggle) {
    const compact = window.matchMedia('(max-width: 1239px)');
    const setOpen = (shown) => {
      nav.classList.toggle('nav-open', shown);
      toggle.setAttribute('aria-expanded', String(shown));
      toggle.setAttribute('aria-label', shown ? 'Đóng menu / Close menu' : 'Mở menu / Open menu');
      toggle.textContent = shown ? '✕' : '☰';
    };
    nav.classList.add('nav-enhanced');
    setOpen(false);
    toggle.addEventListener('click', () => setOpen(!nav.classList.contains('nav-open')));
    nav.addEventListener('keydown', event => {
      if (event.key === 'Escape' && nav.classList.contains('nav-open')) {
        setOpen(false);
        toggle.focus();
      }
    });
    compact.addEventListener('change', () => {
      const restoreFocus = compact.matches && nav.contains(document.activeElement)
        && document.activeElement !== toggle && !document.activeElement.closest('.brand');
      setOpen(false);
      if (restoreFocus) toggle.focus();
    });
  }
  // Hien/An mat khau cho cac form. Chi doi input type, KHONG doc/ghi
  // gia tri mat khau ra console, DOM khac, localStorage hoac server.
  document.querySelectorAll('input[type="password"]').forEach(input => {
    const wrapper = document.createElement('span');
    wrapper.className = 'password-field';
    input.parentNode.insertBefore(wrapper, input);
    wrapper.appendChild(input);
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'password-toggle';
    button.textContent = 'Hiện';
    button.setAttribute('aria-label', 'Hiện mật khẩu');
    button.setAttribute('aria-pressed', 'false');
    wrapper.appendChild(button);
    button.addEventListener('click', () => {
      const isVisible = input.type === 'password';
      input.type = isVisible ? 'text' : 'password';
      button.textContent = isVisible ? 'Ẩn' : 'Hiện';
      button.setAttribute('aria-label', isVisible ? 'Ẩn mật khẩu' : 'Hiện mật khẩu');
      button.setAttribute('aria-pressed', String(isVisible));
    });
  });
  // Match the DTO rules; keep the typed value editable and validate on submit.
  const nameRule = /^\p{L}[\p{L}\p{M}]*(?:[ '\u2019-]+\p{L}[\p{L}\p{M}]*)*$/u;
  const emailRule = /^[^\s@\x00-\x1f\x7f]+@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\.)+[A-Za-z]{2,63}$/;
  const phoneRule = /^(?:0|\+84)[35789][0-9]{8}$/;
  document.querySelectorAll('input[name="fullname"],input[name="fullName"],input[name="email"],input[name="phone"]').forEach(input => {
    const rule = input.name === 'email' ? emailRule : input.name === 'phone' ? phoneRule : nameRule;
    const message = input.name === 'email' ? 'Email không hợp lệ.' : input.name === 'phone' ? 'Nhập số di động Việt Nam hợp lệ (0 hoặc +84).' : 'Họ tên chỉ được chứa chữ và dấu phân cách hợp lệ, không chứa số.';
    const validate = () => {
      const value = input.value.trim();
      input.setCustomValidity(value && !rule.test(value) ? message : '');
    };
    input.addEventListener('input', validate);
    input.addEventListener('blur', validate);
    validate();
  });
  document.querySelectorAll('form[data-confirm]').forEach(form => {
    form.addEventListener('submit', event => {
      if (!window.confirm(form.dataset.confirm || 'Bạn có chắc chắn?')) event.preventDefault();
    });
  });
  document.querySelectorAll('form').forEach(form => {
    form.addEventListener('submit', event => {
      if (event.defaultPrevented || !form.checkValidity()) return;
      const button = form.querySelector('button[type="submit"]');
      if (button) {
        button.classList.add('is-loading');
        button.setAttribute('aria-busy', 'true');
        // Do not disable submit: disabled controls are omitted from form submission.
      }
    });
  });
  document.querySelectorAll('input[type="date"][name="preferredDate"]').forEach(input => {
    const today = new Date();
    const local = new Date(today.getTime() - today.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
    input.min = local;
  });
  if ('IntersectionObserver' in window) {
    const obs = new IntersectionObserver(entries => {
      entries.forEach(entry => {
        if (entry.isIntersecting) { entry.target.classList.add('visible'); obs.unobserve(entry.target); }
      });
    }, {threshold: .07});
    document.querySelectorAll('.reveal').forEach(node => obs.observe(node));
  } else document.querySelectorAll('.reveal').forEach(node => node.classList.add('visible'));
  document.querySelectorAll('.alert').forEach(node => {
    const close = document.createElement('button');
    close.type = 'button'; close.textContent = '✕'; close.setAttribute('aria-label', 'Đóng thông báo');
    close.style.cssText = 'float:right;background:none;border:0;cursor:pointer;font:inherit;color:inherit';
    close.addEventListener('click', () => node.remove()); node.prepend(close);
  });
  const canvas = document.querySelector('#revenueChart');
  const rows = [...document.querySelectorAll('#revenueTable tbody tr')].filter(r => r.cells.length > 1 && r.cells[1].textContent.trim());
  if (canvas && rows.length) {
    const data = rows.map(row => ({name: row.cells[0].textContent.trim(), value: Number(row.cells[1].textContent.replace(/[^\d.-]/g, '')) || 0}));
    const max = Math.max(...data.map(x => x.value), 1);
    const ctx = canvas.getContext('2d'); const w = canvas.width; const h = canvas.height;
    ctx.clearRect(0, 0, w, h);
    const left = 55, bottom = h - 38, top = 22, area = bottom - top;
    ctx.lineWidth = 1; ctx.strokeStyle = '#dae5f3'; ctx.fillStyle = '#657c99'; ctx.font = '12px Arial';
    for (let i = 0; i <= 4; i++) {
      const y = bottom - area * i / 4;
      ctx.beginPath(); ctx.moveTo(left, y); ctx.lineTo(w - 18, y); ctx.stroke();
      const v = max * i / 4; ctx.fillText(v >= 1e6 ? (v / 1e6).toFixed(1) + 'm' : Math.round(v / 1e3) + 'k', 4, y + 4);
    }
    const barArea = w - left - 24, gap = barArea / data.length, bar = Math.min(60, gap * .55);
    data.forEach((d, i) => {
      const x = left + gap * i + (gap - bar) / 2;
      const bh = area * d.value / max;
      const grd = ctx.createLinearGradient(x, bottom - bh, x, bottom);
      grd.addColorStop(0, '#ff9c36'); grd.addColorStop(1, '#ff5a00');
      ctx.fillStyle = grd; ctx.fillRect(x, bottom - bh, bar, bh);
      ctx.fillStyle = '#536b8b'; ctx.textAlign = 'center';
      ctx.fillText(d.name.length > 12 ? d.name.slice(0, 11) + '…' : d.name, x + bar / 2, h - 16);
    });
  }
})();
