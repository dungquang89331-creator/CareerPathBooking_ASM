"""Browser fixture (not a live Spring/SQL Server integration test). pip install playwright."""
from pathlib import Path
import os, re, base64, mimetypes
from playwright.sync_api import sync_playwright
root=Path(__file__).resolve().parents[1]/'src/main/resources/static'
css=''.join((root/'css'/n).read_text(encoding='utf-8') for n in ['app.css','themes.css','theme-buttons.css','chatbot.css','galaxy-glass.css'])
match=re.search(r"--gg-photo:\s*url\(['\"]?([^'\")]+)",css)
assert match, 'Shared background variable missing'
photo_path=(root/'css'/match.group(1)).resolve();assert photo_path.is_file(),photo_path
mime=mimetypes.guess_type(photo_path.name)[0] or 'image/webp'
photo_uri='data:'+mime+';base64,'+base64.b64encode(photo_path.read_bytes()).decode()
css=css.replace(match.group(1),photo_uri)
js=''.join('<script>'+ (root/'js'/n).read_text(encoding='utf-8')+'</script>' for n in ['app.js','galaxy-glass.js'])
fixture='<!doctype html><html data-theme="default"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>'+css+'</style></head><body><main class="container main-view"><form class="form-card" method="post"><label>Name<input name="fullname" required></label><label>Email<input name="email" type="email" required></label><label>Phone<input name="phone" type="tel" required></label><label>Password<input name="password" type="password" required></label><button type="submit" class="btn btn-primary">Login</button></form></main>'+js+'</body></html>'
try:
 with sync_playwright() as pw:
  browser=pw.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH') or None,args=['--no-sandbox']); page=browser.new_page(); errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  page.set_content(fixture);page.wait_for_load_state('load')
  photo=[]
  for theme in ['default','elegant','premium']:
   page.evaluate('(t)=>document.documentElement.dataset.theme=t',theme)
   photo.append(page.evaluate("getComputedStyle(document.documentElement).getPropertyValue('--gg-photo').trim()"))
   for width in [3840,2560,1920,1440,1366,1024,768,430,390,360]:
    page.set_viewport_size({'width':width,'height':900})
    assert page.locator('button[type=submit]').is_visible(),(theme,width)
    assert page.evaluate('document.documentElement.scrollWidth <= innerWidth+1'),(theme,width)
   page.locator('input[name=fullname]').fill('Nguyễn An123');assert not page.locator('input[name=fullname]').evaluate('e=>e.checkValidity()')
   page.locator('input[name=fullname]').fill('Nguyễn Văn An');assert page.locator('input[name=fullname]').evaluate('e=>e.checkValidity()')
   page.locator('input[name=email]').fill('abc');assert not page.locator('input[name=email]').evaluate('e=>e.checkValidity()')
   page.locator('input[name=email]').fill('user@example.com');assert page.locator('input[name=email]').evaluate('e=>e.checkValidity()')
   page.locator('input[name=phone]').fill('123');assert not page.locator('input[name=phone]').evaluate('e=>e.checkValidity()')
   page.locator('input[name=phone]').fill('+84912345678');assert page.locator('input[name=phone]').evaluate('e=>e.checkValidity()')
   page.locator('input[name=password]').fill('test1234')
   page.evaluate("document.querySelector('form').addEventListener('submit', e=>{e.preventDefault();window.didSubmit=true},{once:true});window.didSubmit=false;")
   page.locator('button[type=submit]').click();assert page.evaluate('window.didSubmit'),theme
  assert len(set(photo))==1,photo
  assert page.evaluate("uri=>new Promise(resolve=>{const img=new Image();img.onload=()=>resolve(img.naturalWidth>0);img.onerror=()=>resolve(false);img.src=uri;})",photo_uri)
  assert not errors,errors
  print('Chromium fixture: one shared local image, 3 themes x 10 widths, validation and clickable submit, no JS page errors.')
  browser.close()
finally:
 pass
