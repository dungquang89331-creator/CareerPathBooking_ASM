(() => {
  const profile=document.querySelector('.cp-profile');
  if(profile){
    const summary=profile.querySelector('summary');
    let pinned=false;
    profile.addEventListener('pointerenter',e=>{if(e.pointerType==='mouse')profile.open=true});
    profile.addEventListener('pointerleave',()=>{if(!pinned&&!profile.contains(document.activeElement))profile.open=false});
    summary.addEventListener('click',e=>{e.preventDefault();pinned=!pinned;profile.open=pinned});
    function close(){pinned=false;profile.open=false}
    document.addEventListener('click',e=>{if(!profile.contains(e.target))close()});
    profile.addEventListener('focusout',e=>{if(!profile.contains(e.relatedTarget))close()});
    document.addEventListener('keydown',e=>{if(e.key==='Escape'&&profile.open){close();summary.focus();e.stopPropagation()}},true);
  }
  const path=location.pathname.replace(/\/$/,'');
  const links=document.querySelectorAll('#mainMenu a,.admin-sidebar>a,#siteNav .nav-actions a:not(.lang-switch)');
  let best=null,score=0;
  for(const link of links){
    const url=new URL(link.href,location.href);
    if(url.search||link.closest('.admin-sidebar')&&url.pathname.endsWith('/home/index'))continue;
    const p=url.pathname;
    const base=p.replace(/\/(index|list)$/,'');
    let n=path===p?1000:0;
    if(p.endsWith('/home/index')&&(path===base||path===base.slice(0,-5)))n=50;
    if(!p.endsWith('/home/index')&&(path===base||path.startsWith(base+'/')))n=base.length;
    if(p.endsWith('/booking/list')&&path.startsWith(base+'/checkout'))n=0;
    if(p.endsWith('/cart/index')&&path.endsWith('/booking/checkout'))n=60;
    if(p.endsWith('/account/profile')&&path.includes('/account/')&&!path.includes('/admin/'))n=45;
    if(n>score){best=link;score=n}
  }
  if(best){best.setAttribute('aria-current','page');best.closest('.cp-profile')?.classList.add('active')}
  document.querySelectorAll('[data-sale]').forEach(node=>{
    const label=node.textContent;
    const tick=()=>{
      const s=Math.ceil((Number(node.dataset.sale)-Date.now())/1000);
      if(s<=0){node.textContent='Đã chuyển khung ưu đãi. Tải lại trang để xem giá mới.';return}
      node.textContent=label+' '+[Math.floor(s/3600),Math.floor(s/60)%60,s%60].map(x=>String(x).padStart(2,'0')).join(':');
      setTimeout(tick,1000);
    };
    tick();
  });
})();
