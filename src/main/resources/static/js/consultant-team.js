'use strict';
(() => {
  const section = document.getElementById('consultant-team');
  if (!section || section.dataset.teamReady === 'true') return;
  section.dataset.teamReady = 'true';
  const motion = matchMedia('(prefers-reduced-motion: reduce)');
  const fine = matchMedia('(hover:hover) and (pointer:fine)');
  const cards = [...section.querySelectorAll('.cp-team-card')];
  cards.forEach(card => {
    const image = card.querySelector('img[data-fallback]');
    if (image) {
      const fallback = () => {
        if (image.dataset.fallbackUsed === 'true') return;
        image.dataset.fallbackUsed = 'true';
        if (image.src !== new URL(image.dataset.fallback, document.baseURI).href) image.src = image.dataset.fallback;
      };
      image.addEventListener('error', fallback, {once:true});
      if (image.complete && image.naturalWidth === 0) fallback();
    }
    let frame = 0, x = 0, y = 0;
    const reset = () => {
      if (frame) cancelAnimationFrame(frame);
      frame = 0;
      ['--team-x','--team-y','--team-rx','--team-ry'].forEach(k => card.style.removeProperty(k));
    };
    card.addEventListener('pointermove', e => {
      if (motion.matches || !fine.matches || e.pointerType === 'touch' || card.querySelector('details[open]')) {reset();return;}
      x = e.clientX; y = e.clientY;
      if (!frame) frame = requestAnimationFrame(() => {
        frame = 0;
        const rect = card.getBoundingClientRect();
        if (!rect.width || !rect.height || motion.matches || !fine.matches) return;
        const nx = Math.max(0, Math.min(1,(x-rect.left)/rect.width));
        const ny = Math.max(0, Math.min(1,(y-rect.top)/rect.height));
        card.style.setProperty('--team-x', `${nx*100}%`);
        card.style.setProperty('--team-y', `${ny*100}%`);
        card.style.setProperty('--team-rx', `${(0.5-ny)*6}deg`);
        card.style.setProperty('--team-ry', `${(nx-0.5)*6}deg`);
      });
    }, {passive:true});
    card.addEventListener('pointerleave', reset, {passive:true});
    card.addEventListener('pointercancel', reset, {passive:true});
    card.addEventListener('focusin', reset);
    card.querySelector('details')?.addEventListener('toggle', reset);
    motion.addEventListener?.('change', reset);
    fine.addEventListener?.('change', reset);
  });

  // One reusable, accessible dialog. Native details remain the no-JS fallback.
  if (typeof HTMLDialogElement === 'undefined' || typeof HTMLDialogElement.prototype.showModal !== 'function') return;
  const make = (tag, cls, text) => {
    const el = document.createElement(tag);
    if (cls) el.className = cls;
    if (text !== undefined) el.textContent = text;
    return el;
  };
  const dialog = make('dialog','cp-team-dialog cp-professional-dialog');
  dialog.setAttribute('aria-labelledby','cp-team-profile-title');
  const header = make('div','cp-profile-header');
  const heading = make('div','cp-profile-header-title');
  heading.append(make('span','cp-profile-kicker','CAREERPATH · ELITE SIX'));
  const title = make('h2','', ''); title.id = 'cp-team-profile-title'; heading.append(title);
  const close = make('button','cp-team-dialog-close','×'); close.type='button';
  header.append(heading,close);
  const body = make('div','cp-team-dialog-body cp-profile-body');
  dialog.append(header,body); section.append(dialog);
  let opener=null, scrollState=null;
  const lock = () => {
    const b=document.body, y=window.scrollY, x=window.scrollX;
    const props=['position','top','left','right','width','overflow','paddingRight'];
    scrollState={x,y,values:props.map(p=>[p,b.style[p]])};
    const gutter=window.innerWidth-document.documentElement.clientWidth;
    const padding=parseFloat(getComputedStyle(b).paddingRight)||0;
    Object.assign(b.style,{position:'fixed',top:`-${y}px`,left:`-${x}px`,right:'0',width:'100%',overflow:'hidden',paddingRight:`${padding+gutter}px`});
  };
  const unlock = () => {
    if(!scrollState) return;
    const {x,y,values}=scrollState; scrollState=null;
    values.forEach(([p,v])=>document.body.style[p]=v);
    window.scrollTo({left:x,top:y,behavior:'instant'});
  };
  close.addEventListener('click',()=>dialog.close());
  dialog.addEventListener('close',()=>{
    unlock(); opener?.focus({preventScroll:true}); opener=null; body.replaceChildren();
  });
  let backdropDown=false;
  dialog.addEventListener('pointerdown',e=>{backdropDown=e.target===dialog;});
  dialog.addEventListener('click',e=>{
    if(!backdropDown || e.target!==dialog) return;
    const r=dialog.getBoundingClientRect();
    if(e.clientX<r.left || e.clientX>r.right || e.clientY<r.top || e.clientY>r.bottom) dialog.close();
  });
  const setupTabs=layout=>{
    const content=layout.querySelector('.cp-profile-content');
    const panels=[...content.querySelectorAll('[data-profile-panel]')];
    const list=make('div','cp-profile-tabs');list.setAttribute('role','tablist');list.setAttribute('aria-label',layout.dataset.tabs);
    const tabs=panels.map((panel,i)=>{
      const tab=make('button','cp-profile-tab',panel.dataset.label); tab.type='button';tab.id=`cp-profile-tab-${i}`;tab.setAttribute('role','tab');
      panel.id=`cp-profile-panel-${i}`;panel.setAttribute('role','tabpanel');panel.setAttribute('aria-labelledby',tab.id);panel.tabIndex=0;
      tab.setAttribute('aria-controls',panel.id);list.append(tab);return tab;
    });
    const select=(i,focus=false)=>{
      tabs.forEach((tab,j)=>{const on=i===j;tab.setAttribute('aria-selected',String(on));tab.tabIndex=on?0:-1;panels[j].hidden=!on;});
      if(focus)tabs[i].focus();
    };
    tabs.forEach((tab,i)=>{
      tab.addEventListener('click',()=>select(i));
      tab.addEventListener('keydown',e=>{
        let j; if(e.key==='ArrowRight')j=(i+1)%tabs.length;else if(e.key==='ArrowLeft')j=(i+tabs.length-1)%tabs.length;else if(e.key==='Home')j=0;else if(e.key==='End')j=tabs.length-1;else return;
        e.preventDefault();select(j,true);
      });
    });
    content.prepend(list);select(0);
  };
  cards.forEach(card=>{
    const details=card.querySelector('.cp-team-details');const summary=details?.querySelector('summary');const profile=details?.querySelector('.cp-profile-layout');
    if(!summary||!profile)return;
    const button=make('button','cp-team-profile-button',summary.textContent.trim()+' ↗');button.type='button';button.setAttribute('aria-haspopup','dialog');
    const name=card.querySelector('.cp-team-info h3')?.textContent.trim()||'';
    button.setAttribute('aria-label',summary.textContent.trim()+': '+name);
    button.addEventListener('click',()=>{
      if(dialog.open||scrollState)return;
      const layout=profile.cloneNode(true);
      layout.style.setProperty('--profile-glow',getComputedStyle(card).getPropertyValue('--member-glow').trim()||'20,125,255');
      const photo=layout.querySelector('img[data-fallback]');
      if(photo){const fallback=()=>{if(photo.dataset.fallbackUsed==='true')return;photo.dataset.fallbackUsed='true';photo.src=photo.dataset.fallback;};photo.addEventListener('error',fallback,{once:true});if(photo.complete&&!photo.naturalWidth)fallback();photo.loading='eager';}
      title.textContent=name;close.setAttribute('aria-label',layout.dataset.close);
      setupTabs(layout);body.replaceChildren(layout);opener=button;lock();
      try {dialog.showModal();dialog.scrollTop=0;body.scrollTop=0;close.focus({preventScroll:true});}
      catch(e){unlock();opener=null;body.replaceChildren();throw e;}
    });
    details.replaceWith(button);
  });
})();
