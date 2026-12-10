// Uses a fresh guest session for each test. No booking is submitted.
const { test, expect } = require('@playwright/test');
const base = (process.env.CP_TEST_URL || 'http://localhost:8081').replace(/\/$/, '');
const widths = [320, 375, 390, 460, 461, 600, 768, 900, 901, 1024, 1239, 1240, 1280, 1366, 1440, 1920];
const longLabel = 'Nguyễn Tuấn Nghĩa · Phát triển bản thân, kỹ năng mềm và định hướng nghề nghiệp cho sinh viên năm cuối';
test.use({
  reducedMotion: 'reduce',
  launchOptions: process.env.CP_CHROMIUM ? {executablePath: process.env.CP_CHROMIUM} : {}
});

async function addSession(page) {
  const id = process.env.CP_PACKAGE_ID;
  if (id) {
    await page.goto(base + '/consultation/detail/' + encodeURIComponent(id));
  } else {
    await page.goto(base + '/consultation/list');
    await page.locator('a[href*="/consultation/detail/"]').first().click();
  }
  const add = page.locator('form[action*="/cart/add/"] button[type=submit]').first();
  await expect(add, 'Choose a package with an assigned consultant using CP_PACKAGE_ID').toBeVisible();
  await add.click();
  await expect(page.locator('.cart-card')).toHaveCount(1);
  const select = page.locator('[name=consultantId]');
  // Stress the rendered text without modifying the database or the option value.
  await select.locator('option').nth(1).evaluate((o, label) => {o.textContent = label;}, longLabel);
  await select.selectOption({index:1});
  await page.evaluate(() => document.fonts.ready);
  return select;
}

for (const theme of ['default','elegant','premium']) {
  test('Cart alignment and readable fields / ' + theme, async ({page}) => {
    const errors = [];
    page.on('pageerror', error => errors.push(error.message));
    const select = await addSession(page);
    await page.evaluate(t => window.CareerPathTheme.apply(t), theme);
    for (const width of widths) {
      await page.setViewportSize({width,height:width < 900 ? 800 : 648});
      const issues = await page.evaluate(() => {
        const bad = [];
        const rect = selector => document.querySelector(selector).getBoundingClientRect();
        const same = (a,b,label) => {if (Math.abs(a-b)>1) bad.push(label);};
        if (document.documentElement.scrollWidth > innerWidth) bad.push('page overflow');
        const head = rect('.booking-head'), card = rect('.cart-card'), total = rect('.order-summary');
        same(head.left,card.left,'left edge');
        same(head.right,total.right,'right edge');
        if (innerWidth > 900) {
          same(card.top,total.top,'card tops');
          same(card.bottom,total.bottom,'card bottoms');
        } else if (total.top <= card.bottom) bad.push('summary overlaps');
        const save = rect('.save-session'), remove = rect('.remove-session button');
        if (innerWidth >= 375) {
          same(save.top,remove.top,'button tops');
          same(save.width,remove.width,'button widths');
        }
        for (const e of document.querySelectorAll('main :is(.btn,h1,h2,.price,.total strong,.select-value,select),#siteNav .nav-items>a')) {
          if (!e.clientWidth) continue;
          if (e.scrollWidth > e.clientWidth + 1 || e.scrollHeight > e.clientHeight + 1) bad.push(e.outerHTML.slice(0,100));
        }
        for (const widget of document.querySelectorAll('.cp-music-mini,.cp-chat-launch')) {
          const r = widget.getBoundingClientRect();
          if (r.left < card.right && r.right > card.left && r.top < card.bottom && r.bottom > card.top) bad.push('widget covers form');
        }
        return bad;
      });
      expect(issues, theme + ' / ' + width).toEqual([]);
      if (width === 320) {
        expect((await select.boundingBox()).height).toBeGreaterThan(60);
        await page.locator('.nav-toggle').click();
        await expect(page.locator('#mainMenu a').last()).toBeVisible();
        await page.keyboard.press('Escape');
        await expect(page.locator('#mainMenu')).toBeHidden();
      }
    }
    expect(errors).toEqual([]);
  });
}

test('Native control fallback follows selection, including keyboard changes', async ({page}) => {
  await page.addInitScript(() => {
    const supports = CSS.supports.bind(CSS);
    CSS.supports = (...args) => args.join(' ').includes('base-select') ? false : supports(...args);
  });
  await page.setViewportSize({width:320,height:740});
  const select = await addSession(page);
  const value = page.locator('.expert-field .select-value');
  await expect(value).toHaveText(longLabel);
  await select.focus();
  await select.press('Home');
  await expect(value).toHaveText('Chọn chuyên viên');
  await select.selectOption({index:1});
  await expect(value).toHaveText(longLabel);
  await expect(page.locator('.schedule-note')).toBeVisible();
});

test('Empty cart leads back to the catalog', async ({page}) => {
  await page.goto(base + '/cart/index');
  await page.locator('.empty-state a').click();
  await expect(page.locator('.catalog-layout')).toBeVisible();
});
