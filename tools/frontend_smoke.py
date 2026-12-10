from pathlib import Path
import re
from playwright.sync_api import sync_playwright
root=Path(__file__).resolve().parents[1]/'src/main/resources'; static=root/'static'; layout=(root/'templates/fragments/layout.html').read_text()
head=layout[layout.index('<head'):layout.index('</head>')+7]; boot=re.search(r'<script>(.*?)</script>',head,re.S)[1]
nav=layout[layout.index('<nav'):layout.index('</nav>')+6]
styles=''.join('<style>'+p.read_text()+'</style>' for p in [static/'vendor/bootstrap/bootstrap.min.css',*(static/'css'/n for n in ['app.css','themes.css','theme-buttons.css','chatbot.css'])]); scripts=''.join('<script>'+ (static/'js'/n).read_text()+'</script>' for n in ['theme-manager.js','app.js','interaction-effects.js','loader.js','chatbot.js'])
def fixture(default='default',stored=None,blocked=False):
 storage="Object.defineProperty(window,'localStorage',{get(){throw new Error('blocked')}});" if blocked else "const memory=new Map();"+(f"memory.set('careerpath.theme.v1','{stored}');" if stored else '')+"Object.defineProperty(window,'localStorage',{value:{getItem:k=>memory.get(k)??null,setItem:(k,v)=>memory.set(k,v)}});"
 return '<!doctype html><html><head><meta name="cp-default-theme" content="'+default+'"><script>'+storage+boot+";window.fetch=async()=>({ok:true,json:async()=>({reply:'Mock API response',suggestions:[]})});</script>"+styles+'</head><body>'+nav+'<main><div class="package-card reveal">Example card</div><button class="btn btn-primary" id="sample">Example</button><input type="password"></main>'+scripts+'</body></html>'
with sync_playwright() as pw:
 browser=pw.chromium.launch(**({'executable_path': __import__('os').environ['CHROMIUM_PATH']} if __import__('os').environ.get('CHROMIUM_PATH') else {}),args=['--no-sandbox']); page=browser.new_page(); errors=[]; page.on('pageerror',lambda e:errors.append(str(e)))
 page.set_content(fixture()); assert page.locator('html').get_attribute('data-theme')=='default'
 for name in ['elegant','premium','default']:
  page.locator(f'[data-theme-option={name}]').click(); assert page.locator('html').get_attribute('data-theme')==name; assert page.locator(f'[data-theme-option={name}]').get_attribute('aria-pressed')=='true'
 page.locator('[data-theme-option=premium]').click(); assert page.evaluate("localStorage.getItem('careerpath.theme.v1')")=='premium'
 page.locator('.password-toggle').click(); assert page.locator('.password-field input').get_attribute('type')=='text'
 page.locator('#sample').click(); assert page.locator('.cp-ripple').count()==1
 page.evaluate("CareerPathLoader.show('test')"); assert page.locator('.cp-loader').is_visible(); page.evaluate('CareerPathLoader.hide()'); assert not page.locator('.cp-loader').is_visible()
 page.locator('.cp-chat-launch').click(); page.get_by_role('button',name='Cách đặt lịch',exact=True).click(); page.get_by_text('Mock API response',exact=True).wait_for(timeout=3000)
 page.set_viewport_size({'width':390,'height':844}); page.locator('[data-mobile-toggle]').click(); assert page.locator('#siteNav').evaluate("e=>e.classList.contains('nav-open')")
 for default,stored,blocked,expected in [('premium',None,False,'premium'),('default','elegant',False,'elegant'),('premium','bad',False,'premium'),('premium',None,True,'premium')]:
  p=browser.new_page(); p.set_content(fixture(default,stored,blocked)); assert p.locator('html').get_attribute('data-theme')==expected; p.locator('[data-theme-option=default]').click(); assert p.locator('html').get_attribute('data-theme')=='default'; p.close()
 assert not errors,errors
 print('PASS: Chromium inline fixture; 3 themes, configured default, mocked stored/invalid/blocked localStorage, password toggle, ripple, loader, chatbot mock, mobile menu; no JS page errors in main fixture.')
 browser.close()
