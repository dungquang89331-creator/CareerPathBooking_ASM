'use strict';
(() => {
  const base = (document.querySelector('meta[name=cp-context]')?.content || '/')
    .replace(/;jsessionid=[^/;]+/gi, '');
  const urlFor = path => base.replace(/\/$/, '') + path;
  function mount() {
    if (document.querySelector('#cp-chat')) return;
    const wrap = document.createElement('section');wrap.id = 'cp-chat';wrap.className = 'cp-chat';
    const launch = document.createElement('button');launch.type = 'button';launch.className = 'cp-chat-launch';
    launch.setAttribute('aria-label','Hỗ trợ - Mở trợ lý CareerPath');launch.setAttribute('aria-controls','cp-chat-panel');launch.setAttribute('aria-expanded','false');
    // Uiverse orb by andrew-manzyk, adapted for Thymeleaf (no React required).
    // Important: animate visible SVG polygons directly. SVG masks referenced from
    // HTML CSS can become static or invisible in some browsers.
    launch.innerHTML = `
      <span class="cp-chat-launch-label" aria-hidden="true">HỖ TRỢ</span>
      <span class="cp-chat-uiverse-loader" aria-hidden="true">
        <span class="box"></span>
        <svg class="cp-chat-orb-svg" width="100" height="100" viewBox="0 0 100 100"
             focusable="false" aria-hidden="true">
          <defs>
            <linearGradient id="cp-chat-gold" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0%" stop-color="#fff5af"/>
              <stop offset="42%" stop-color="#ffbf48"/>
              <stop offset="100%" stop-color="#c04a16"/>
            </linearGradient>
            <linearGradient id="cp-chat-copper" x1="0" y1="1" x2="1" y2="0">
              <stop offset="0%" stop-color="#ffbf48"/>
              <stop offset="65%" stop-color="#b84d1b"/>
              <stop offset="100%" stop-color="#ffe6a4"/>
            </linearGradient>
          </defs>
          <g class="cp-chat-orb-triangle cp-chat-orb-a">
            <polygon points="25,25 75,25 50,75" fill="url(#cp-chat-gold)"/>
          </g>
          <g class="cp-chat-orb-triangle cp-chat-orb-b">
            <polygon points="50,25 75,75 25,75" fill="url(#cp-chat-copper)"/>
          </g>
          <g class="cp-chat-orb-triangle cp-chat-orb-c">
            <polygon points="35,35 65,35 50,65" fill="url(#cp-chat-gold)"/>
          </g>
          <g class="cp-chat-orb-triangle cp-chat-orb-d">
            <polygon points="35,35 65,35 50,65" fill="url(#cp-chat-copper)"/>
          </g>
        </svg>
        <span class="cp-chat-orb-core"></span>
      </span>`;
    const panel = document.createElement('div');panel.className = 'cp-chat-panel';panel.id = 'cp-chat-panel';panel.hidden = true;
    panel.setAttribute('role','dialog');panel.setAttribute('aria-label','Trợ lý CareerPath');
    const head = document.createElement('div');head.className = 'cp-chat-head';
    const heading = document.createElement('div');heading.innerHTML = '<strong>✦ CareerPath Assistant</strong><small>Tra cứu thông tin và hướng nghiệp</small>';
    const close = document.createElement('button');close.type = 'button';close.textContent='✕';close.setAttribute('aria-label','Đóng trợ lý');
    head.append(heading,close);
    const log = document.createElement('div');log.className = 'cp-chat-log';log.setAttribute('role','log');log.setAttribute('aria-relevant','additions');
    const suggestions = document.createElement('div');suggestions.className = 'cp-chat-quick';
    const form = document.createElement('form');form.className = 'cp-chat-form';form.autocomplete = 'off';
    const input = document.createElement('input');input.type = 'search';input.name = 'q';input.maxLength = 500;input.required = true;
    input.placeholder = 'Bạn muốn được tư vấn gì?';input.setAttribute('aria-label','Câu hỏi cho trợ lý');
    const send = document.createElement('button');send.type = 'submit';send.textContent = 'Gửi';send.className = 'btn btn-primary';
    form.append(input,send);
    const note = document.createElement('small');note.className = 'cp-chat-note';note.textContent = 'Dữ liệu từ CareerPath; không xác nhận lịch trống hoặc giao dịch.';
    panel.append(head,log,suggestions,form,note);wrap.append(launch,panel);document.body.append(wrap);
    const add = (text,who='bot') => {
      const node = document.createElement('div');node.className = `cp-chat-msg cp-chat-${who}`;
      node.textContent = text;log.append(node);while (log.children.length > 22) log.firstChild.remove();
      log.scrollTop = log.scrollHeight;return node;
    };
    const internalLink = path => {
      if (!/^\/(consultation\/|booking\/|home\/|account\/|auth\/)[a-zA-Z0-9_/?=&-]*$/.test(path)) return null;
      const a = document.createElement('a');a.href = urlFor(path);a.className = 'cp-chat-card-link';a.textContent = 'Xem chi tiết ↗';return a;
    };
    const csrfHeaders = () => ({
      'X-CSRF-TOKEN': document.querySelector('meta[name=csrf-token]')?.content || ''
    });
    const reset = document.createElement('button');
    reset.type = 'button';
    reset.textContent = 'Chat mới';
    reset.addEventListener('click', async () => {
      if (pending) return;
      setPending(true);
      try {
        const response = await fetch(urlFor('/api/assistant/reset'), {
          method:'POST', headers:csrfHeaders(), signal:AbortSignal.timeout(10000)
        });
        if (!response.ok) throw new Error('Reset failed');
        log.replaceChildren();
        add('Bạn muốn hỏi gì?');
      } catch (_) {
        add('Chưa thể đặt lại cuộc trò chuyện. Vui lòng thử lại.');
      } finally {
        setPending(false);
      }
    });
    suggestions.append(reset);
    const Speech = window.SpeechRecognition || window.webkitSpeechRecognition;
    const synth = window.speechSynthesis;
    let recognition, utterance, speechStartTimeout;
    const voiceEvent = (kind, active) => {
      document.dispatchEvent(new CustomEvent('careerpath:assistant-voice', {detail: {kind, active}}));
    };
    function endSpeech(current) {
      if (!current || utterance !== current) return;
      clearTimeout(speechStartTimeout);
      utterance = null;
      voiceEvent('speech', false);
    }
    function cancelSpeech() {
      const current = utterance;
      if (!current) return;
      try { synth.cancel(); } finally { endSpeech(current); }
    }
    function finishMic(current) {
      if (!current || recognition !== current) return;
      recognition = null;
      mic?.setAttribute('aria-pressed', 'false');
      voiceEvent('mic', false);
    }
    function cancelMic() {
      const current = recognition;
      if (!current) return;
      try { current.abort(); } finally { finishMic(current); }
    }
    function read(text) {
      if (!text) return;
      if (utterance?.text === text) {
        cancelSpeech();
        return;
      }
      const current = new SpeechSynthesisUtterance(text);
      current.lang = 'vi-VN';
      clearTimeout(speechStartTimeout);
      // Transfer voice ownership before canceling the previous utterance.
      utterance = current;
      voiceEvent('speech', true);
      cancelMic();
      current.onstart = () => {
        if (utterance === current) clearTimeout(speechStartTimeout);
      };
      current.onend = current.onerror = () => endSpeech(current);
      try {
        synth.cancel();
        speechStartTimeout = setTimeout(() => {
          if (utterance === current) cancelSpeech();
        }, 8000);
        synth.speak(current);
      } catch {
        endSpeech(current);
      }
    }
    let mic;
    if (Speech) {
      mic = document.createElement('button');
      mic.type = 'button';
      mic.textContent = '🎙';
      mic.setAttribute('aria-label', 'Nhập bằng giọng nói');
      mic.setAttribute('aria-pressed', 'false');
      mic.onclick = () => {
        if (recognition) { cancelMic(); return; }
        let current;
        try {
          current = new Speech();
          current.lang = 'vi-VN';
          current.onresult = event => {
            if (recognition === current) input.value = event.results[0][0].transcript.slice(0, 500);
          };
          current.onend = () => finishMic(current);
          current.onerror = () => {
            if (recognition !== current) return;
            add('Không nhận diện được giọng nói.');
            finishMic(current);
          };
          recognition = current;
          mic.setAttribute('aria-pressed', 'true');
          voiceEvent('mic', true);
          cancelSpeech();
          current.start();
        } catch {
          add('Không thể bật microphone.');
          finishMic(current);
        }
      };
      suggestions.append(mic);
    }
    const quickTopics = ['Tìm gói tư vấn','Gói dưới 500k','Cách đặt lịch','Cách hủy lịch'];
    quickTopics.forEach(topic => {
      const button = document.createElement('button');button.type='button';button.textContent=topic;
      button.addEventListener('click',()=>ask(topic));suggestions.append(button);
    });
    let pending = false;
    function setPending(value) {
      pending = value;
      send.disabled = value;
      input.disabled = value;
      reset.disabled = value;
    }
    async function ask(question) {
      if (pending || !question.trim()) return;
      setPending(true);
      add(question,'user');input.value = '';
      const typing = add('Đang tìm trong dữ liệu CareerPath…');
      const controller = new AbortController();
      const timeout = setTimeout(() => controller.abort(), 22000);
      try {
        const response = await fetch(urlFor('/api/assistant/chat'), {method:'POST',headers:{Accept:'application/json','Content-Type':'application/x-www-form-urlencoded',...csrfHeaders()},body:new URLSearchParams({q:question}),signal:controller.signal});
        if (!response.ok) throw new Error('HTTP ' + response.status);
        const data = await response.json();typing.remove();
        const answer = add(typeof data.reply === 'string' ? data.reply : 'Không có câu trả lời phù hợp.');
        answer.style.whiteSpace='pre-wrap';
        if(data.mode){const source=document.createElement('small');source.textContent=data.mode==='gemini-rag'?'Gemini + RAG':data.mode==='local-rag'?'Kho kiến thức (chế độ dự phòng)':'Dữ liệu CareerPath';log.append(source);}
        if (Array.isArray(data.sources) && data.sources.length) {
          const sources = document.createElement('details');
          sources.className = 'cp-chat-sources';
          const label = document.createElement('summary');
          label.textContent = 'Nguồn tham khảo (' + data.sources.length + ')';
          const list = document.createElement('ul');
          for (const item of data.sources) {
            const line = document.createElement('li');
            line.textContent = item;
            list.append(line);
          }
          sources.append(label,list);
          log.append(sources);
        }
        const copy=document.createElement('button');copy.type='button';copy.textContent='Sao chép';copy.className='btn btn-small btn-outline';copy.onclick=()=>navigator.clipboard?.writeText(answer.textContent).catch(()=>{});log.append(copy);
        if (synth && window.SpeechSynthesisUtterance) {
          const speak = document.createElement('button');
          speak.type = 'button';
          speak.textContent = 'Đọc';
          speak.className = 'btn btn-small btn-outline';
          speak.onclick = () => read(answer.textContent);
          log.append(speak);
        }
        if (Array.isArray(data.suggestions)) data.suggestions.slice(0,4).forEach(item => {
          const card = document.createElement('div');card.className='cp-chat-suggestion';
          const name = document.createElement('strong');name.textContent = String(item.name || 'Gói tư vấn');
          const price = document.createElement('span');
          price.textContent = Number.isFinite(item.price) ? new Intl.NumberFormat('vi-VN').format(item.price) + ' ₫ · ' + item.duration + ' phút' : 'Xem giá tại trang gói';
          card.append(name,price);
          const link = internalLink(item.url);
          if (link) card.append(link);
          log.append(card);
        });
        const extra = internalLink(data.actionUrl);
        if (extra) {extra.classList.add('cp-chat-more');extra.textContent='Mở trang liên quan ↗';log.append(extra);}
        log.scrollTop += answer.getBoundingClientRect().top - log.getBoundingClientRect().top - 10;
      } catch (error) {
        input.value = question;
        typing.textContent = error.name === 'AbortError' ? 'Yêu cầu quá thời gian. Vui lòng thử lại.' : 'Không kết nối được dữ liệu tư vấn. Hãy thử lại hoặc mở danh sách gói.';
      } finally {
        clearTimeout(timeout);
        setPending(false);
        if (!panel.hidden) input.focus();
      }
    }
    function show(value) {
      panel.hidden = !value;launch.setAttribute('aria-expanded',String(value));
      if (value) input.focus();
      else {
        cancelSpeech();
        cancelMic();
        launch.focus();
      }
      document.dispatchEvent(new CustomEvent('careerpath:assistant-panel', {detail: {open: value}}));
    }
    launch.addEventListener('click',()=>show(panel.hidden));close.addEventListener('click',()=>show(false));
    document.addEventListener('careerpath:assistant-close', () => { if (!panel.hidden) show(false); });
    window.addEventListener('pagehide', () => { cancelSpeech(); cancelMic(); });
    wrap.addEventListener('keydown',event => {if (event.key === 'Escape' && !panel.hidden) show(false);});
    form.addEventListener('submit',event => {event.preventDefault();ask(input.value.trim());});
    add('Xin chào! Bạn có thể hỏi về gói tư vấn, chuyên viên, đặt lịch hoặc lộ trình nghề nghiệp. Không nhập thông tin riêng tư.');
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded',mount,{once:true});
  else mount();
})();
