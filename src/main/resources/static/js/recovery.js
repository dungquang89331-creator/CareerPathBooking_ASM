(() => {
  'use strict';
  const code = document.getElementById('recovery-code'), boxes = document.getElementById('recovery-code-boxes');
  if (code && boxes) {
    const fields = Array.from({length:6},(_,i)=>{const el=document.createElement('input');el.type='text';el.inputMode='numeric';el.maxLength=1;el.required=true;el.pattern='[0-9]';el.autocomplete=i===0?'one-time-code':'off';el.setAttribute('aria-label',`Chữ số ${i+1}`);el.style.cssText='width:100%;min-width:0;padding:10px 0;text-align:center;font-size:1.4rem';boxes.append(el);return el;});
    const sync=()=>{code.value=fields.map(el=>el.value).join('');};
    fields.forEach((el,i)=>{el.addEventListener('input',()=>{el.value=el.value.replace(/[^0-9]/g,'').slice(0,1);sync();if(el.value&&i<5)fields[i+1].focus();});el.addEventListener('keydown',e=>{if(e.key==='Backspace'&&!el.value&&i>0)fields[i-1].focus();});el.addEventListener('paste',e=>{const digits=e.clipboardData?.getData('text').replace(/[^0-9]/g,'').slice(0,6);if(digits){e.preventDefault();const start=digits.length===6?0:i;for(let j=0;j<digits.length&&start+j<6;j++)fields[start+j].value=digits[j];sync();fields[Math.min(start+digits.length,5)].focus();}});});
    code.type='hidden';code.required=false;code.closest('label').style.display='none';boxes.style.display='grid';
  }
  const resend = document.getElementById('recovery-resend');
  const countdown = document.getElementById('recovery-countdown');
  if (resend && countdown) {
    const until = Date.now() + 60000;
    const tick = () => { const left = Math.max(0, Math.ceil((until-Date.now())/1000)); resend.disabled = left > 0; countdown.textContent = left ? `Có thể gửi lại sau ${left} giây.` : 'Có thể yêu cầu mã mới.'; if(left) setTimeout(tick, 250); }; tick();
  }
  const p = document.getElementById('recovery-password'), c = document.getElementById('recovery-confirm'), show = document.getElementById('recovery-show');
  if (p && c) {
    const update = () => {const value=p.value; const bytes=new TextEncoder().encode(value).length; p.setCustomValidity(bytes>72?'Mật khẩu vượt quá 72 byte UTF-8.':''); c.setCustomValidity(c.value && c.value!==value?'Mật khẩu xác nhận không khớp.':'');const score=(value.length>=8?1:0)+(value.length>=12?1:0)+(/[0-9]/.test(value)&&/[\p{L}]/u.test(value)?1:0)+(/[^\p{L}\p{N}]/u.test(value)?1:0); document.getElementById('recovery-strength').value=score;};
    p.addEventListener('input',update);c.addEventListener('input',update);show?.addEventListener('change',()=>{p.type=c.type=show.checked?'text':'password';});
  }
  document.querySelectorAll('[data-recovery-form]').forEach(form=>form.addEventListener('submit',()=>{const button=form.querySelector('button[type=submit]');if(button){button.disabled=true;button.textContent='Đang xử lý…';}}));
})();
