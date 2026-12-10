const {test, expect} = require('@playwright/test');

const base = (process.env.CP_TEST_URL || 'http://localhost:8081').replace(/\/$/, '');
const root = page => page.locator('#cp-music');
const action = (page, name) => root(page).locator('[data-action="' + name + '"]:visible').first();
const field = (page, name) => root(page).locator('[data-' + name + ']');
const miniTrack = page => root(page).locator('#cp-music-mini [data-title="track"]');
const panelTrack = page => root(page).locator('#cp-music-panel [data-title="track"]');
const status = page => field(page, 'status');
const current = page => root(page).locator('[aria-current="true"]');
const countPlaying = page => page.evaluate(() => window.testMusic.decks.filter(audio => !audio.paused && !audio.ended && audio.hasAttribute('src')).length);
const mediaTime = page => page.evaluate(() => window.testMusic.decks.find(audio => !audio.paused)?.currentTime || 0);
const masterLevel = page => page.evaluate(() => window.testMusic.gains[0]?.gain.value || 0);
const stored = page => page.evaluate(() => JSON.parse(localStorage.getItem('careerpath.music.v1')));
const applyTheme = (page, name) => page.evaluate(theme => window.CareerPathTheme.apply(theme), name);
const expand = page => action(page, 'expand').click();
const settings = page => root(page).locator('summary').click();

test.use({
  viewport: {width: 1366, height: 768},
  launchOptions: {
    ...(process.env.CP_CHROMIUM ? {executablePath: process.env.CP_CHROMIUM} : {}),
    args: ['--mute-audio']
  }
});

async function instrument(page) {
  await page.addInitScript(() => {
    window.testMusic = {decks: [], gains: [], analysers: []};
    window.Audio = class extends Audio {
      constructor() { super(); window.testMusic.decks.push(this); }
    };
    if (window.AudioContext) {
      window.AudioContext = class extends AudioContext {
        createGain() {
          const gain = super.createGain();
          window.testMusic.gains.push(gain);
          return gain;
        }
        createAnalyser() {
          const analyser = super.createAnalyser();
          window.testMusic.analysers.push(analyser);
          return analyser;
        }
      };
    }
  });
}

async function open(page, path = '/home/index') {
  await page.goto(base + path, {waitUntil: 'domcontentloaded'});
  await expect(root(page)).toBeVisible();
  await expect(root(page).locator('[data-title="track"]').first()).not.toHaveText('—');
}

async function play(page) {
  await action(page, 'play').click();
  await expect.poll(() => mediaTime(page)).toBeGreaterThan(.06);
}
async function pause(page) {
  await action(page, 'play').click();
  await expect.poll(() => countPlaying(page)).toBe(0);
}

test.beforeEach(async ({page}) => { await instrument(page); });

test('01 · first visit shows mini player without requesting MP3s', async ({page}) => {
  const requests = [];
  page.on('request', request => { if (request.url().endsWith('.mp3')) requests.push(request.url()); });
  await open(page);
  await expect(miniTrack(page)).toHaveText('Future Horizon');
  expect(requests).toEqual([]);
  expect(await page.evaluate(() => window.testMusic.analysers.length)).toBe(0);
});
test('02 · Play starts a real MP3', async ({page}) => {
  await open(page); await play(page);
  await expect(action(page, 'play')).toHaveAccessibleName('Tạm dừng nhạc');
});
test('03 · Pause fades to a stopped media element', async ({page}) => {
  await open(page); await play(page); await pause(page);
  await expect(action(page, 'play')).toHaveAccessibleName('Phát nhạc');
});
test('04 · Resume keeps the previous position', async ({page}) => {
  await open(page); await play(page); await expand(page);
  await field(page, 'seek').fill('12');
  await pause(page); await play(page);
  await expect.poll(() => mediaTime(page)).toBeGreaterThan(11.9);
});
test('05 · Expand reveals collection art and the real track list', async ({page}) => {
  await open(page); await expand(page);
  await expect(field(page, 'art')).toHaveAttribute('src', /future-pulse\.svg$/);
  await expect(field(page, 'tracks').getByRole('button')).toHaveCount(3);
  await expect(field(page, 'artist')).toHaveText('CareerPath Soundscape');
});
test('06 · Collapse restores keyboard focus to the mini player', async ({page}) => {
  await open(page); await expand(page); await action(page, 'collapse').click();
  await expect(action(page, 'expand')).toBeFocused();
});
test('07 · Escape collapses the player', async ({page}) => {
  await open(page); await expand(page); await page.keyboard.press('Escape');
  await expect(action(page, 'expand')).toBeFocused();
});
test('08 · Close stops audio and reopen remains paused', async ({page}) => {
  await open(page); await play(page); await expand(page); await action(page, 'close').click();
  await expect.poll(() => countPlaying(page)).toBe(0);
  await action(page, 'reopen').click();
  await expect(action(page, 'play')).toHaveAccessibleName('Phát nhạc');
});
test('09 · Closed state is restored on refresh', async ({page}) => {
  await open(page); await expand(page); await action(page, 'close').click(); await page.reload();
  await expect(action(page, 'reopen')).toBeVisible();
});
test('10 · Next while paused changes selection without audio', async ({page}) => {
  await open(page); await expand(page); await action(page, 'next').click();
  await expect(panelTrack(page)).toHaveText('Neon Journey');
  expect(await countPlaying(page)).toBe(0);
});
test('11 · Previous wraps from the first to the last track', async ({page}) => {
  await open(page); await expand(page); await action(page, 'previous').click();
  await expect(panelTrack(page)).toHaveText('Digital Awakening');
});
test('12 · Next wraps from the last to the first track', async ({page}) => {
  await open(page); await expand(page); await action(page, 'previous').click(); await action(page, 'next').click();
  await expect(panelTrack(page)).toHaveText('Future Horizon');
});
test('13 · Selecting a row starts that track', async ({page}) => {
  await open(page); await expand(page); await field(page, 'tracks').getByRole('button', {name: /Neon Journey/}).click();
  await expect(current(page)).toContainText('Neon Journey');
  await expect.poll(() => mediaTime(page)).toBeGreaterThan(.05);
});
test('14 · Shuffle selects a different track', async ({page}) => {
  await open(page); await expand(page); await action(page, 'shuffle').click(); await action(page, 'next').click();
  await expect(panelTrack(page)).not.toHaveText('Future Horizon');
  await expect(action(page, 'shuffle')).toHaveAttribute('aria-pressed', 'true');
});
test('15 · Repeat sets native single-track looping', async ({page}) => {
  await open(page); await expand(page); await action(page, 'repeat').click(); await play(page);
  expect(await page.evaluate(() => window.testMusic.decks.at(-1).loop)).toBe(true);
});
test('16 · Seek before playing opens the track at the chosen position', async ({page}) => {
  await open(page); await expand(page); await field(page, 'seek').fill('22'); await play(page);
  await expect.poll(() => mediaTime(page)).toBeGreaterThan(21.8);
});
test('17 · Seek while playing changes real media time', async ({page}) => {
  await open(page); await expand(page); await play(page); await field(page, 'seek').fill('30');
  await expect.poll(() => mediaTime(page)).toBeGreaterThan(29.8);
  await expect(field(page, 'elapsed')).toHaveText(/0:30/);
});
test('18 · Volume starts at 15 percent', async ({page}) => {
  await open(page); await expand(page); await expect(field(page, 'volume')).toHaveValue('15');
});
test('19 · Volume adjusts the Web Audio gain and persists', async ({page}) => {
  await open(page); await expand(page); await play(page); await field(page, 'volume').fill('37');
  await expect.poll(() => masterLevel(page)).toBeCloseTo(.37, 2);
  await page.reload(); await expand(page); await expect(field(page, 'volume')).toHaveValue('37');
});
test('20 · Mute and unmute preserve the volume slider', async ({page}) => {
  await open(page); await expand(page); await play(page); await action(page, 'mute').click();
  await expect.poll(() => masterLevel(page)).toBeLessThan(.002);
  await expect(field(page, 'volume')).toHaveValue('15');
  await action(page, 'mute').click();
  await expect.poll(() => masterLevel(page)).toBeCloseTo(.15, 2);
});
test('21 · Refresh restores muted, shuffle and repeat settings', async ({page}) => {
  await open(page); await expand(page);
  for (const name of ['mute', 'shuffle', 'repeat']) await action(page, name).click();
  await page.reload(); await expand(page);
  for (const name of ['mute', 'shuffle', 'repeat']) await expect(action(page, name)).toHaveAttribute('aria-pressed', 'true');
});
test('22 · Refresh restores track and time without autoplay', async ({page}) => {
  await open(page); await expand(page); await action(page, 'next').click(); await field(page, 'seek').fill('17');
  await page.reload(); await expand(page);
  await expect(panelTrack(page)).toHaveText('Neon Journey');
  await expect(field(page, 'seek')).toHaveValue('17');
  expect(await countPlaying(page)).toBe(0);
});
test('23 · Full Spring MVC navigation restores state as paused', async ({page}) => {
  await open(page); await expand(page); await play(page); await field(page, 'seek').fill('15');
  await open(page, '/consultation/list'); await expand(page);
  expect(Number(await field(page, 'seek').inputValue())).toBeGreaterThanOrEqual(15);
  expect(await countPlaying(page)).toBe(0);
});
test('24 · Default → Elegant from the existing theme button', async ({page}) => {
  await page.setViewportSize({width: 1920, height: 1080});
  await open(page);
  await page.locator('[data-theme-option="elegant"]').click();
  await expect(miniTrack(page)).toHaveText('Morning Clouds');
  expect(await countPlaying(page)).toBe(0);
});
test('25 · Elegant → Premium updates art and keeps pause', async ({page}) => {
  await open(page); await expand(page); await applyTheme(page, 'elegant'); await applyTheme(page, 'premium');
  await expect(panelTrack(page)).toHaveText('Golden Ambition');
  await expect(field(page, 'art')).toHaveAttribute('src', /golden-horizon\.svg$/);
  expect(await countPlaying(page)).toBe(0);
});
test('26 · Premium → Default preserves volume and mute', async ({page}) => {
  await open(page); await expand(page); await applyTheme(page, 'premium');
  await field(page, 'volume').fill('42'); await action(page, 'mute').click(); await applyTheme(page, 'default');
  await expect(panelTrack(page)).toHaveText('Future Horizon');
  await expect(field(page, 'volume')).toHaveValue('42');
  await expect(action(page, 'mute')).toHaveAttribute('aria-pressed', 'true');
});
test('27 · Theme change crossfades without boosting the mix', async ({page}) => {
  await open(page); await play(page); await applyTheme(page, 'premium');
  await expect(miniTrack(page)).toHaveText('Golden Ambition');
  await expect.poll(() => countPlaying(page), {intervals: [20, 50, 100]}).toBe(2);
  const levels = await page.evaluate(async () => {
    const {decks, gains} = window.testMusic;
    const deadline = performance.now() + 4500;
    let peak = 0;
    while (decks.filter(deck => !deck.paused).length === 2 && performance.now() < deadline) {
      peak = Math.max(peak, gains[1].gain.value + gains[2].gain.value);
      await new Promise(resolve => setTimeout(resolve, 30));
    }
    return {peak, outgoing: gains[1].gain.value};
  });
  expect(levels.peak).toBeLessThanOrEqual(1.03);
  expect(levels.outgoing).toBeLessThan(.015);
  await expect.poll(() => countPlaying(page)).toBe(1);
  expect(await page.evaluate(() => window.testMusic.analysers.length)).toBe(1);
});
test('28 · Manual playlist selection disables automatic theme matching', async ({page}) => {
  await open(page); await expand(page); await field(page, 'playlist').selectOption('elegant'); await settings(page);
  await expect(field(page, 'follow')).not.toBeChecked();
  await applyTheme(page, 'premium'); await expect(panelTrack(page)).toHaveText('Morning Clouds');
});
test('29 · Re-enabling theme matching selects the active theme', async ({page}) => {
  await open(page); await expand(page); await settings(page);
  await field(page, 'follow').uncheck(); await applyTheme(page, 'premium');
  await expect(panelTrack(page)).toHaveText('Future Horizon');
  await field(page, 'follow').check(); await expect(panelTrack(page)).toHaveText('Golden Ambition');
});
test('30 · Rapid themes settle on the last playlist', async ({page}) => {
  await open(page); await play(page);
  for (const name of ['elegant', 'premium', 'default', 'elegant']) await applyTheme(page, name);
  await expect(miniTrack(page)).toHaveText('Morning Clouds');
  await expect.poll(() => countPlaying(page)).toBe(1);
  await expect.poll(() => page.evaluate(() => window.testMusic.decks.some(deck => !deck.paused && deck.src.endsWith('morning-clouds.mp3')))).toBe(true);
});
test('31 · Rapid Next keeps playback on the final selected track', async ({page}) => {
  await open(page); await expand(page); await play(page);
  await action(page, 'next').evaluate(button => { button.click(); button.click(); });
  await expect(panelTrack(page)).toHaveText('Digital Awakening');
  await expect.poll(() => page.evaluate(() => window.testMusic.decks.some(deck => !deck.paused && deck.src.endsWith('digital-awakening.mp3')))).toBe(true);
  await expect.poll(() => countPlaying(page)).toBe(1);
});
test('32 · Pause cancels in-flight crossfade and stops all decks', async ({page}) => {
  await open(page); await expand(page); await play(page);
  await action(page, 'next').click();
  await expect.poll(() => countPlaying(page), {intervals: [20, 50]}).toBe(2);
  await pause(page);
  await expect.poll(() => countPlaying(page)).toBe(0);
});
test('33 · Rapid Play/Pause toggles produce no stray playback', async ({page}) => {
  await open(page);
  await action(page, 'play').evaluate(button => { for (let i = 0; i < 6; i++) button.click(); });
  await expect(action(page, 'play')).toHaveAccessibleName('Phát nhạc');
  await expect.poll(() => countPlaying(page)).toBe(0);
});
test('34 · A second tab requires Play and then takes playback', async ({page, context}) => {
  await open(page); await play(page);
  const next = await context.newPage(); await instrument(next); await open(next);
  expect(await countPlaying(next)).toBe(0); await play(next);
  await expect.poll(() => countPlaying(page)).toBe(0);
  expect(await countPlaying(next)).toBe(1);
});
test('35 · Focus chooses a softer track, loops and disables shuffle', async ({page}) => {
  await open(page); await applyTheme(page, 'elegant'); await expand(page); await settings(page);
  await field(page, 'focus').check(); await expect(panelTrack(page)).toHaveText('Ocean Dreams');
  await expect(action(page, 'shuffle')).toBeDisabled();
  await expect(action(page, 'repeat')).toHaveAttribute('aria-pressed', 'true');
});
test('36 · Sleep timer fades and stops at the chosen deadline', async ({page}) => {
  await page.clock.install(); await open(page); await expand(page); await play(page); await settings(page);
  await expect(field(page, 'timer')).toHaveValue('0');
  await field(page, 'timer').selectOption('15'); await page.clock.fastForward(15 * 60000 + 1000);
  await page.clock.runFor(1600); await expect.poll(() => countPlaying(page)).toBe(0);
  await expect(field(page, 'timer')).toHaveValue('0');
});
test('37 · Sleep timer can be replaced and canceled', async ({page}) => {
  await open(page); await expand(page); await settings(page); await field(page, 'timer').selectOption('30');
  await field(page, 'timer').selectOption('60'); expect((await stored(page)).minutes).toBe(60);
  await field(page, 'timer').selectOption('0'); await expect(field(page, 'countdown')).toBeHidden();
});
test('38 · Visualizer has live analyser samples', async ({page}) => {
  await open(page); await expand(page); await play(page);
  await expect.poll(() => page.evaluate(() => {
    const analyser = window.testMusic.analysers[0];
    const bins = new Uint8Array(analyser.frequencyBinCount);
    analyser.getByteFrequencyData(bins);
    return Math.max(...bins);
  })).toBeGreaterThan(0);
});
test('39 · Reduced motion suppresses visualization during playback', async ({page}) => {
  await page.emulateMedia({reducedMotion: 'reduce'}); await open(page); await expand(page); await play(page);
  expect(await fieldPixels(page)).toBe(0);
});
test('40 · Disabled visualizer clears the canvas', async ({page}) => {
  await open(page); await expand(page); await play(page);
  await expect.poll(() => fieldPixels(page)).toBeGreaterThan(0);
  await settings(page); await field(page, 'visualizer').selectOption('off');
  await expect.poll(() => fieldPixels(page)).toBe(0);
});

function fieldPixels(page) {
  return root(page).locator('.cp-music-wave').evaluate(canvas =>
    canvas.getContext('2d').getImageData(0, 0, canvas.width, canvas.height).data.reduce((sum, byte) => sum + byte, 0));
}

async function mockVoice(page) {
  await page.addInitScript(() => {
    window.SpeechRecognition = class {
      start() { window.testRecognition = this; }
      abort() { this.onend?.(); }
    };
    window.SpeechSynthesisUtterance = class { constructor(text) { this.text = text; } };
    Object.defineProperty(window, 'speechSynthesis', {value: {
      speak(value) { window.testUtterance = value; value.onstart?.(); },
      cancel() { const old = window.testUtterance; window.testUtterance = null; old?.onerror?.(); }
    }});
  });
  await page.route('**/api/assistant/chat', route => route.fulfill({json: {reply: 'Kế hoạch học tập phù hợp.', mode: 'local-rag'}}));
}

async function openChat(page) { await page.locator('.cp-chat-launch').click(); }
async function speak(page) {
  await page.locator('.cp-chat-quick').getByRole('button', {name: 'Tìm gói tư vấn'}).click();
  await page.locator('.cp-chat-log').getByRole('button', {name: 'Đọc'}).click();
}
const mic = page => page.getByRole('button', {name: 'Nhập bằng giọng nói'});
const closeChat = page => page.getByRole('button', {name: 'Đóng trợ lý'});

test('41 · Microphone pauses before recognition starts and restores on end', async ({page}) => {
  await mockVoice(page); await open(page); await play(page); await openChat(page); await mic(page).click();
  await expect.poll(() => countPlaying(page)).toBe(0);
  await expect.poll(() => masterLevel(page)).toBe(0);
  await page.evaluate(() => window.testRecognition.onend());
  await expect.poll(() => countPlaying(page)).toBe(1);
});
test('42 · Microphone permission denial restores playback', async ({page}) => {
  await mockVoice(page); await open(page); await play(page); await openChat(page); await mic(page).click();
  await page.evaluate(() => window.testRecognition.onerror({error: 'not-allowed'}));
  await expect(page.getByText('Không nhận diện được giọng nói.')).toBeVisible();
  await expect.poll(() => countPlaying(page)).toBe(1);
});
test('43 · An explicit Pause during microphone use prevents resume', async ({page}) => {
  await mockVoice(page); await open(page); await play(page); await openChat(page); await mic(page).click();
  await pause(page);
  await page.evaluate(() => window.testRecognition.onend());
  await expect(action(page, 'play')).toHaveAccessibleName('Phát nhạc');
  expect(await countPlaying(page)).toBe(0);
});
test('44 · Assistant speech ducks actual Web Audio gain', async ({page}) => {
  await mockVoice(page); await open(page); await play(page); await openChat(page); await speak(page);
  await expect.poll(() => masterLevel(page)).toBeCloseTo(.0225, 2);
  expect(await countPlaying(page)).toBe(1);
});
test('45 · Speech end restores the prior gain', async ({page}) => {
  await mockVoice(page); await open(page); await play(page); await openChat(page); await speak(page);
  await expect.poll(() => masterLevel(page)).toBeLessThan(.04);
  await page.evaluate(() => window.testUtterance.onend());
  await expect.poll(() => masterLevel(page)).toBeCloseTo(.15, 2);
});
test('46 · Speech error restores the prior gain', async ({page}) => {
  await mockVoice(page); await open(page); await play(page); await openChat(page); await speak(page);
  await page.evaluate(() => window.testUtterance.onerror());
  await expect.poll(() => masterLevel(page)).toBeCloseTo(.15, 2);
});
test('47 · Closing chatbot cancels speech and restores gain', async ({page}) => {
  await mockVoice(page); await open(page); await play(page); await openChat(page); await speak(page);
  await closeChat(page).click();
  await expect.poll(() => masterLevel(page)).toBeCloseTo(.15, 2);
  expect(await page.evaluate(() => window.testUtterance)).toBeNull();
});
test('48 · Changing theme while AI speaks keeps volume ducked', async ({page}) => {
  await mockVoice(page); await open(page); await play(page); await openChat(page); await speak(page);
  await applyTheme(page, 'premium');
  await expect(miniTrack(page)).toHaveText('Golden Ambition');
  await expect.poll(() => masterLevel(page)).toBeCloseTo(.0225, 2);
});
test('49 · AI speech pause policy suspends playback and respects manual Pause', async ({page}) => {
  await mockVoice(page); await open(page); await expand(page); await settings(page);
  await field(page, 'voice').selectOption('pause'); await action(page, 'collapse').click();
  await play(page); await openChat(page); await speak(page);
  await expect.poll(() => countPlaying(page)).toBe(0);
  await pause(page);
  await page.evaluate(() => window.testUtterance.onend());
  await expect(action(page, 'play')).toHaveAccessibleName('Phát nhạc');
  expect(await countPlaying(page)).toBe(0);
});
test('50 · Pause policy resumes the new theme after speech ends', async ({page}) => {
  await mockVoice(page); await open(page); await expand(page); await settings(page); await field(page, 'voice').selectOption('pause');
  await action(page, 'collapse').click(); await play(page); await openChat(page); await speak(page);
  await applyTheme(page, 'elegant'); await expect(miniTrack(page)).toHaveText('Morning Clouds');
  await expect.poll(() => countPlaying(page)).toBe(0);
  await page.evaluate(() => window.testUtterance.onend());
  await expect.poll(() => page.evaluate(() => window.testMusic.decks.some(audio => !audio.paused && audio.src.endsWith('morning-clouds.mp3')))).toBe(true);
});
test('51 · Canceling speech with the same Read button releases the duck', async ({page}) => {
  await mockVoice(page); await open(page); await play(page); await openChat(page); await speak(page);
  await page.locator('.cp-chat-log').getByRole('button', {name: 'Đọc'}).click();
  await expect.poll(() => masterLevel(page)).toBeCloseTo(.15, 2);
});

test('52 · Missing audio reports an error and another track can play', async ({page}) => {
  await page.route('**/future-horizon.mp3', route => route.fulfill({status: 404}));
  await open(page); await action(page, 'play').click();
  await expect(status(page)).toContainText('Không thể phát bài này');
  await expand(page); await action(page, 'next').click(); await play(page);
});
test('53 · Corrupt audio fails cleanly', async ({page}) => {
  await page.route('**/future-horizon.mp3', route => route.fulfill({contentType: 'audio/mpeg', body: 'invalid audio'}));
  await open(page); await action(page, 'play').click();
  await expect(status(page)).toContainText('Không thể phát bài này');
  await expect.poll(() => countPlaying(page)).toBe(0);
});
test('54 · Empty catalog exposes retry and recovers', async ({page}) => {
  await page.route('**/data/music-playlists.json', route => route.fulfill({json: {default: {tracks: []}}}));
  await page.goto(base + '/auth/login'); await expect(status(page)).toContainText('Chưa tải được thư viện');
  await page.unroute('**/data/music-playlists.json'); await play(page);
});
test('55 · Missing display metadata falls back safely', async ({page}) => {
  await page.route('**/data/music-playlists.json', route => route.fulfill({json: {
    default: {tracks: [{
      id: 'future-horizon', src: 'audio/default/future-horizon.mp3', title: {toString: 0}
    }]}
  }}));
  await open(page); await expand(page);
  await expect(panelTrack(page)).toHaveText('future-horizon');
  await expect(field(page, 'artist')).toHaveText('Chưa rõ tác giả');
  await play(page); await expect(field(page, 'seek')).toBeEnabled();
});
test('56 · Malformed LocalStorage is ignored', async ({page}) => {
  await page.addInitScript(() => localStorage.setItem('careerpath.music.v1', '{malformed'));
  await open(page); await expect(miniTrack(page)).toHaveText('Future Horizon'); await play(page);
});
test('57 · Blocked LocalStorage still allows playback', async ({page}) => {
  await page.addInitScript(() => Object.defineProperty(window, 'localStorage', {
    get() { throw new DOMException('disabled', 'SecurityError'); }
  }));
  await open(page); await play(page);
});
test('58 · Autoplay rejection shows a manual retry', async ({page}) => {
  await page.addInitScript(() => {
    const play = HTMLMediaElement.prototype.play;
    let reject = true;
    HTMLMediaElement.prototype.play = function () {
      if (reject) { reject = false; return Promise.reject(new DOMException('blocked', 'NotAllowedError')); }
      return play.call(this);
    };
  });
  await open(page); await action(page, 'play').click();
  await expect(status(page)).toContainText('Trình duyệt đã chặn phát nhạc');
  await play(page);
});
test('59 · Playback works without Web Audio', async ({page}) => {
  await page.addInitScript(() => { window.AudioContext = undefined; window.webkitAudioContext = undefined; });
  await open(page); await play(page); await expand(page);
  expect(await fieldPixels(page)).toBe(0);
  await field(page, 'volume').fill('42');
  await expect.poll(() => page.evaluate(() => window.testMusic.decks[0].volume)).toBeCloseTo(.42, 2);
});
test('60 · Local music works with all external network requests blocked', async ({page}) => {
  const origin = new URL(base).origin;
  await page.route('**/*', route => new URL(route.request().url()).origin === origin ? route.continue() : route.abort());
  await open(page); await play(page);
});
test('61 · MP3 and artwork URLs respond with byte ranges and correct media types', async ({request}) => {
  const catalog = await (await request.get(base + '/data/music-playlists.json')).json();
  for (const playlist of Object.values(catalog)) {
    const art = await request.get(base + '/' + playlist.art);
    expect(art.ok()).toBe(true);
    expect(art.headers()['content-type']).toContain('image/svg+xml');
    for (const track of playlist.tracks) {
      const response = await request.get(base + '/' + track.src, {headers: {Range: 'bytes=0-1023'}});
      expect(response.status()).toBe(206);
      expect(response.headers()['content-type']).toContain('audio/mpeg');
      expect(response.headers()['content-range']).toMatch(/^bytes 0-1023\//);
      expect((await response.body()).length).toBe(1024);
    }
  }
});
test('62 · English Music Player messages have accessible labels', async ({page}) => {
  await open(page, '/home/index?lang=en'); await expand(page); await settings(page);
  await expect(action(page, 'play')).toHaveAccessibleName('Play music');
  await expect(page.getByRole('slider', {name: 'Volume'})).toBeVisible();
  await expect(page.getByText('Focus Mode', {exact: true})).toBeVisible();
});
test('63 · Mobile opening the assistant minimizes the player', async ({page}) => {
  await page.setViewportSize({width: 390, height: 844});
  await open(page); await expand(page); await openChat(page);
  await expect(root(page).locator('#cp-music-panel')).toBeHidden();
  await expect(page.locator('#cp-chat-panel')).toBeVisible();
  await expand(page);
  await expect(page.locator('#cp-chat-panel')).toBeHidden();
});
test('64 · Protected booking redirects to login without activating audio', async ({page}) => {
  await open(page, '/booking/checkout');
  await expect(page).toHaveURL(/\/auth\/login$/);
  await expect(page.locator('input[name="username"]')).toBeEditable();
  expect(await countPlaying(page)).toBe(0);
});
async function login(page, username = 'student') {
  await open(page, '/auth/login');
  await page.locator('input[name="username"]').fill(username);
  await page.locator('input[name="password"]').fill('123456');
  await page.locator('form.auth-form button[type="submit"]').click();
  await expect(page).not.toHaveURL(/\/auth\/login$/);
  await expect(root(page)).toBeVisible();
}
test('65 · Student login and logout keep the player available', async ({page}) => {
  await page.setViewportSize({width: 1920, height: 1080}); await login(page);
  await play(page);
  await page.locator('form[action$="/auth/logout"] button').click();
  await expect(page).toHaveURL(/\/auth\/login$/);
  await expect(action(page, 'play')).toHaveAccessibleName('Phát nhạc');
});
test('66 · Session expiry brings the paused player back on login', async ({page, context}) => {
  await login(page); await play(page); await context.clearCookies(); await open(page, '/booking/list');
  await expect(page).toHaveURL(/\/auth\/login$/);
  expect(await countPlaying(page)).toBe(0);
});
test('67 · Student confirms and cancels a booking with Soundscape mounted', async ({page}) => {
  await login(page);
  await open(page, '/consultation/list');
  const link = page.locator('a[href*="/consultation/detail/"]').first();
  await page.goto(await link.evaluate(element => element.href));
  await page.locator('form[action*="/cart/add/"] button').click();
  await expect(page).toHaveURL(/\/cart\/index$/);
  const cart = page.locator('form[action$="/cart/update"]');
  await expect(cart).toBeVisible();
  const date = new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10);
  await cart.locator('select[name="consultantId"]').selectOption({index: 1});
  await cart.locator('input[name="preferredDate"]').fill(date);
  await cart.locator('select[name="preferredTime"]').selectOption('09:00');
  await cart.getByRole('button', {name: /Cập nhật lịch/}).click();
  await expect(page.locator('.alert.success')).toBeVisible();
  await open(page, '/booking/checkout');
  await expect(page.locator('input[name="fullName"]')).toBeVisible();
  await page.locator('input[name="phone"]').fill('0900000123');
  await page.getByRole('button', {name: /Xác nhận đặt lịch/}).click();
  await expect(page).toHaveURL(/\/booking\/detail\/\d+$/);
  await expect(root(page)).toBeVisible();
  expect(await countPlaying(page)).toBe(0);
  page.once('dialog', dialog => dialog.accept());
  await page.getByRole('button', {name: 'Hủy lịch tư vấn'}).click();
  await expect(page.locator('.alert.success')).toContainText('Đã hủy lịch.');
});
test('68 · Real assistant answers using the packaged knowledge base', async ({page}) => {
  await open(page); await openChat(page);
  await page.locator('.cp-chat-form input').fill('CareerPath hỗ trợ sinh viên chọn nghề như thế nào?');
  const response = page.waitForResponse(result => result.url().endsWith('/api/assistant/chat'));
  await page.locator('.cp-chat-form button').click();
  const data = await (await response).json();
  expect(data.reply.length).toBeGreaterThan(10);
  await expect(page.locator('.cp-chat-bot').last()).toBeVisible();
});
test('69 · Admin shared layout mounts Soundscape', async ({page}) => {
  await login(page, 'admin'); await open(page, '/admin/ai'); await expand(page);
  await expect(panelTrack(page)).toHaveText('Future Horizon');
});
test('70 · Main flows have no Soundscape console errors or resource 404s', async ({page}) => {
  const errors = [];
  const missing = [];
  page.on('pageerror', error => errors.push(error.message));
  page.on('response', response => {
    if (response.status() >= 400 && /music-player|audio-visualizer|music-playlists|\/(audio|images\/music)\//.test(response.url())) {
      missing.push(response.url());
    }
  });
  await open(page); await expand(page); await play(page);
  for (const name of ['elegant', 'premium', 'default']) await applyTheme(page, name);
  await pause(page);
  expect(errors).toEqual([]);
  expect(missing).toEqual([]);
});

test('71 · A stalled play request times out and allows manual retry', async ({page}) => {
  await page.clock.install();
  await page.addInitScript(() => {
    const play = HTMLMediaElement.prototype.play;
    let stall = true;
    HTMLMediaElement.prototype.play = function () {
      if (stall) { stall = false; return new Promise(() => {}); }
      return play.call(this);
    };
  });
  await open(page); await action(page, 'play').click();
  await page.clock.fastForward(15100);
  await expect(status(page)).toContainText('Không thể phát bài này');
  await play(page);
});

for (const [width, height] of [[1920, 1080], [1366, 768], [1280, 720], [768, 1024], [430, 932], [390, 844], [320, 700]]) {
  test('Responsive · ' + width + ' × ' + height, async ({page}) => {
    await page.setViewportSize({width, height});
    await open(page, '/auth/login');
    const bounds = await root(page).boundingBox();
    const chat = await page.locator('.cp-chat-launch').boundingBox();
    expect(bounds.x + bounds.width).toBeLessThanOrEqual(chat.x);
    await expect(page.locator('input[name="username"]')).toBeEditable();
    await expand(page);
    const panel = await page.locator('#cp-music-panel').boundingBox();
    expect(panel.x + panel.width).toBeLessThanOrEqual(width);
    expect(panel.y).toBeGreaterThanOrEqual(0);
    expect(panel.x + panel.width <= chat.x || panel.y + panel.height <= chat.y).toBe(true);
    await expect(action(page, 'collapse')).toBeVisible();
  });
}
