'use strict';
(() => {
  const template = document.querySelector('#cp-music-template');
  if (!template || document.querySelector('#cp-music')) return;

  const STORAGE = 'careerpath.music.v1';
  const THEMES = ['default', 'elegant', 'premium'];
  const MODES = ['theme', 'bars', 'wave', 'aurora', 'gold', 'circle', 'off'];
  const TIMER_MINUTES = [15, 30, 60];
  const CROSSFADE = 1.5;
  const clamp = (value, low, high) => Math.min(high, Math.max(low, value));
  const isTheme = value => THEMES.includes(value);
  const theme = () => {
    const value = document.documentElement.dataset.theme;
    return isTheme(value) ? value : 'default';
  };
  const format = seconds => {
    const total = Math.floor(seconds || 0);
    return Math.floor(total / 60) + ':' + String(total % 60).padStart(2, '0');
  };

  function restore() {
    let saved = {};
    try { saved = JSON.parse(localStorage.getItem(STORAGE)) || {}; } catch { /* Storage is optional. */ }
    const remaining = saved.until - Date.now();
    return {
      volume: Number.isFinite(saved.volume) ? clamp(saved.volume, 0, 1) : .15,
      muted: saved.muted === true,
      playlist: isTheme(saved.playlist) ? saved.playlist : theme(),
      track: typeof saved.track === 'string' ? saved.track : '',
      position: Number.isFinite(saved.position) ? Math.max(0, saved.position) : 0,
      shuffle: saved.shuffle === true,
      repeat: saved.repeat === true,
      closed: saved.closed === true,
      follow: saved.follow !== false,
      focus: saved.focus === true,
      voice: saved.voice === 'pause' ? 'pause' : 'duck',
      visualizer: MODES.includes(saved.visualizer) ? saved.visualizer : 'theme',
      minutes: TIMER_MINUTES.includes(saved.minutes) && remaining > 0 && remaining <= saved.minutes * 60000 + 1000 ? saved.minutes : 0,
      until: saved.until
    };
  }

  class AudioMix {
    current = null;
    incoming = null;
    tail = null;
    tailWaiters = [];
    serial = 0;
    masterLevel = .15;

    constructor(onMedia) { this.onMedia = onMedia; }

    activate() {
      if (this.context === undefined) {
        const Context = window.AudioContext || window.webkitAudioContext;
        this.context = null;
        if (Context) {
          let context;
          try {
            context = new Context();
            this.analyser = context.createAnalyser();
            this.analyser.fftSize = 512;
            this.analyser.smoothingTimeConstant = .78;
            this.master = context.createGain();
            this.master.gain.value = this.masterLevel;
            this.analyser.connect(this.master);
            this.master.connect(context.destination);
            this.context = context;
          } catch {
            this.analyser = null;
            this.master = null;
            context?.close().catch(() => {});
          }
        }
      }
      this.context?.resume().catch(() => {});
    }

    make(track, url) {
      const audio = new Audio();
      audio.preload = 'none';
      const deck = {audio, track, from: 0, to: 0, ms: 0, start: 0};
      if (this.context) {
        // Keep the native element audible if this browser rejects Web Audio nodes.
        try {
          deck.node = this.context.createGain();
          deck.node.gain.value = 0;
          deck.node.connect(this.analyser);
          deck.source = this.context.createMediaElementSource(audio);
          deck.source.connect(deck.node);
        } catch {
          deck.node?.disconnect();
          deck.node = null;
        }
      }
      this.applyNative(deck, 0);
      audio.src = url;
      deck.listeners = new AbortController();
      for (const event of ['loadedmetadata', 'durationchange', 'timeupdate', 'ended', 'error']) {
        audio.addEventListener(event, () => {
          if (this.current === deck) this.onMedia(event);
        }, {signal: deck.listeners.signal});
      }
      return deck;
    }

    clock(deck) {
      return deck.node ? this.context.currentTime * 1000 : performance.now();
    }

    level(deck) {
      const elapsed = deck.ms ? clamp((this.clock(deck) - deck.start) / deck.ms, 0, 1) : 1;
      return deck.from + (deck.to - deck.from) * elapsed;
    }

    applyNative(deck, level) {
      if (deck.node) return;
      const volume = clamp(this.masterLevel * level, 0, 1);
      deck.audio.volume = volume;
      deck.audio.muted = volume === 0;
      if (!this.nativeVolumeTested && volume > 0 && volume < 1) {
        this.nativeVolumeTested = true;
        this.nativeVolumeUnsupported = Math.abs(deck.audio.volume - volume) > .01;
      }
      if (this.nativeVolumeUnsupported) deck.audio.muted = volume < .045;
    }

    fade(deck, target, seconds, complete) {
      if (!deck) return;
      clearTimeout(deck.timer);
      const from = this.level(deck);
      const start = this.clock(deck);
      if (deck.node && this.context.state !== 'running') seconds = 0;
      Object.assign(deck, {from, to: target, ms: seconds * 1000, start});
      const gain = deck.node?.gain;
      if (gain) {
        gain.cancelScheduledValues(start / 1000);
        gain.setValueAtTime(seconds ? from : target, start / 1000);
        if (seconds) gain.linearRampToValueAtTime(target, start / 1000 + seconds);
      }
      const step = () => {
        const remaining = deck.start + deck.ms - this.clock(deck);
        if (remaining > .5 && (!gain || this.context.state === 'running')) {
          this.applyNative(deck, this.level(deck));
          // The audio clock can lag the UI clock. Keep the old deck connected
          // until the actual ramp reaches zero.
          deck.timer = setTimeout(step, gain ? Math.max(8, remaining) : Math.min(remaining, 30));
          return;
        }
        deck.ms = 0;
        if (gain && remaining > 0) {
          const now = this.context.currentTime;
          gain.cancelScheduledValues(now);
          gain.setValueAtTime(target, now);
        }
        this.applyNative(deck, target);
        complete?.();
      };
      step();
    }

    setVolume(value, immediate = false) {
      this.masterLevel = value;
      if (this.master) {
        const gain = this.master.gain;
        const now = this.context.currentTime;
        if (gain.cancelAndHoldAtTime) gain.cancelAndHoldAtTime(now);
        else gain.cancelScheduledValues(now);
        if (immediate) gain.setValueAtTime(value, now);
        else gain.setTargetAtTime(value, now, .045);
      }
      for (const deck of [this.current, this.incoming, this.tail]) {
        if (deck) this.applyNative(deck, this.level(deck));
      }
    }

    dispose(deck) {
      if (!deck) return;
      clearTimeout(deck.timer);
      deck.listeners.abort();
      deck.audio.pause();
      deck.source?.disconnect();
      deck.node?.disconnect();
      deck.audio.removeAttribute('src');
      deck.audio.load();
    }

    dropTail() {
      this.dispose(this.tail);
      this.tail = null;
      for (const resolve of this.tailWaiters.splice(0)) resolve();
    }

    fadeTail(seconds) {
      if (this.tail) this.fade(this.tail, 0, seconds, () => this.dropTail());
    }

    cancelIncoming() {
      this.dispose(this.incoming);
      this.incoming = null;
    }

    halt(seconds = .38) {
      this.serial++;
      this.cancelIncoming();
      this.fadeTail(seconds);
      const deck = this.current;
      if (deck) this.fade(deck, 0, deck.audio.paused ? 0 : seconds, () => deck.audio.pause());
    }

    async play(track, url, position, loop) {
      const request = ++this.serial;
      this.cancelIncoming();
      this.activate();
      if (this.tail) {
        const released = new Promise(resolve => this.tailWaiters.push(resolve));
        this.fadeTail(.11);
        this.fade(this.current, 1, .11);
        await released;
        if (request !== this.serial) return false;
      }
      const previous = this.current;
      const same = previous?.track === track && !previous.audio.error;
      const deck = same ? previous : this.make(track, url);
      if (!same) this.incoming = deck;
      clearTimeout(deck.timer);
      deck.audio.loop = loop;
      let deadline;
      try {
        if (!same || deck.audio.paused || Math.abs(deck.audio.currentTime - position) > 1) {
          deck.audio.currentTime = position;
        }
        const waiting = new Promise((_, reject) => {
          deadline = setTimeout(() => reject(new DOMException('Media load timed out', 'TimeoutError')), 15000);
        });
        await Promise.race([deck.audio.play(), waiting]);
      } catch (error) {
        if (request !== this.serial) return false;
        this.cancelIncoming();
        this.halt(.18);
        throw error;
      } finally {
        clearTimeout(deadline);
      }
      if (request !== this.serial) return false;
      if (!same) {
        this.incoming = null;
        this.current = deck;
        if (previous && !previous.audio.paused && !previous.audio.ended && !this.nativeVolumeUnsupported) {
          this.tail = previous;
          this.fadeTail(CROSSFADE);
        } else this.dispose(previous);
      }
      this.fade(deck, 1, this.tail ? CROSSFADE : .5);
      return true;
    }
  }

  const catalogURL = new URL(template.dataset.catalog, location.href);
  const assetBase = new URL('../', catalogURL);
  const assetURL = path => new URL(path, assetBase).href;

  function validateCatalog(raw) {
    const library = {};
    for (const key of THEMES) {
      const item = raw?.[key];
      if (!Array.isArray(item?.tracks)) continue;
      const tracks = item.tracks.filter(track =>
        typeof track?.id === 'string' && /^[a-z0-9-]+$/.test(track.id) &&
        track.src === 'audio/' + key + '/' + track.id + '.mp3').map(track => ({
          id: track.id,
          src: track.src,
          title: typeof track.title === 'string' && track.title ? track.title : track.id,
          artist: typeof track.artist === 'string' ? track.artist : '',
          duration: Number.isFinite(track.duration) && track.duration > 0 ? track.duration : null
        }));
      if (!tracks.length) continue;
      library[key] = {
        title: typeof item.title === 'string' && item.title ? item.title : 'CareerPath Soundscape',
        art: typeof item.art === 'string' && /^images\/music\/[a-z0-9-]+\.svg$/.test(item.art) ? item.art : '',
        visualizer: MODES.includes(item.visualizer) ? item.visualizer : 'wave',
        focusTrack: item.focusTrack,
        tracks
      };
    }
    return library;
  }

  document.body.append(template.content.cloneNode(true));
  const root = document.querySelector('#cp-music');
  const q = selector => root.querySelector(selector);
  const all = selector => Array.from(root.querySelectorAll(selector));
  const control = name => q('[data-action="' + name + '"]');
  const panel = q('#cp-music-panel');
  const mini = q('#cp-music-mini');
  const cover = q('[data-art]');
  const seek = q('[data-seek]');
  const volume = q('[data-volume]');
  const playlistPicker = q('[data-playlist]');
  const tracksList = q('[data-tracks]');
  const statusBox = q('[data-status]');
  const timer = q('[data-timer]');
  const countdown = q('[data-countdown]');
  const visual = window.CareerPathVisualizer?.(q('.cp-music-mini-wave'), q('.cp-music-wave'));
  const state = restore();
  const mix = new AudioMix(onMedia);
  const small = matchMedia('(max-width: 810px)');
  let expanded = false, chatOpen = false, wanted = false, playing = false;
  let voiceMic = false, voiceSpeaking = false, library = {}, track = null;
  let loadingCatalog, sleepHandle, clockHandle, message, saveAt = 0, operation = 0, listKey;
  let channel;
  try { channel = new BroadcastChannel('careerpath.soundscape.transport'); } catch { /* Independent playback in older browsers. */ }

  function save() {
    saveAt = Date.now();
    try { localStorage.setItem(STORAGE, JSON.stringify(state)); } catch { /* Storage is optional. */ }
  }

  function duration() {
    const real = mix.current?.track === track ? mix.current.audio.duration : NaN;
    return Number.isFinite(real) && real > 0 ? real : track?.duration || 0;
  }

  function repeatTrack() { return state.repeat || state.focus; }
  function isHeld() { return voiceMic || (voiceSpeaking && state.voice === 'pause'); }

  function visualUpdate() {
    const mode = state.visualizer === 'theme' ? library[theme()]?.visualizer || 'wave' : state.visualizer;
    visual?.update({
      analyser: mix.analyser, mode, theme: theme(), expanded: expanded && !state.closed,
      active: playing && !state.closed && !state.focus && !state.muted && state.volume > 0 && !isHeld() && mode !== 'off'
    });
  }

  function changeIcon(button, icon, label) {
    button.querySelector('use').setAttribute('href', '#cpm-' + icon);
    if (label) {
      button.setAttribute('aria-label', label);
      button.title = label;
    }
  }

  function renderTime() {
    const total = duration();
    seek.disabled = !track || !total;
    seek.max = total || 100;
    seek.value = Math.min(state.position, total);
    seek.setAttribute('aria-valuetext', format(state.position) + (total ? ' / ' + format(total) : ''));
    q('[data-elapsed]').textContent = format(state.position);
    q('[data-duration]').textContent = total ? format(total) : '—';
  }

  function renderTracks() {
    if (listKey === state.playlist) {
      tracksList.querySelectorAll('button').forEach(button =>
        button.setAttribute('aria-current', String(button.dataset.track === track?.id)));
      return;
    }
    listKey = state.playlist;
    const entries = (library[state.playlist]?.tracks ?? []).map(entry => {
      const li = document.createElement('li');
      const button = document.createElement('button');
      button.type = 'button';
      button.dataset.track = entry.id;
      button.setAttribute('aria-current', String(entry === track));
      const icon = q('.cp-music-mark svg').cloneNode(true);
      icon.setAttribute('aria-hidden', 'true');
      const title = document.createElement('span');
      title.textContent = entry.title || entry.id;
      const length = document.createElement('small');
      length.textContent = Number.isFinite(entry.duration) ? format(entry.duration) : '—';
      button.append(icon, title, length);
      li.append(button);
      return li;
    });
    tracksList.replaceChildren(...entries);
  }

  function render() {
    mini.hidden = state.closed || expanded;
    control('reopen').hidden = !state.closed;
    control('reopen').setAttribute('aria-expanded', String(!state.closed));
    panel.hidden = state.closed || !expanded;
    control('expand').setAttribute('aria-expanded', String(!panel.hidden));
    const collection = library[state.playlist];
    all('[data-title="playlist"]').forEach(node => {
      node.textContent = node.title = collection?.title || 'CareerPath Soundscape';
    });
    all('[data-title="track"]').forEach(node => {
      node.textContent = node.title = track?.title || track?.id || '—';
    });
    q('[data-artist]').textContent = track ? track.artist || root.dataset.unknown : '';
    if (expanded && collection?.art) {
      const src = assetURL(collection.art);
      if (cover.src !== src) cover.src = src;
      cover.hidden = false;
    } else cover.hidden = true;
    for (const button of all('[data-action="play"]')) {
      changeIcon(button, wanted ? 'pause' : 'play', wanted ? root.dataset.pause : root.dataset.play);
    }
    changeIcon(control('mute'), state.muted ? 'muted' : 'volume', state.muted ? root.dataset.unmute : root.dataset.mute);
    control('mute').setAttribute('aria-pressed', String(state.muted));
    control('shuffle').setAttribute('aria-pressed', String(state.shuffle && !state.focus));
    control('shuffle').disabled = state.focus || !track || collection.tracks.length < 2;
    control('repeat').setAttribute('aria-pressed', String(repeatTrack()));
    control('repeat').disabled = state.focus || !track;
    control('previous').disabled = control('next').disabled = !track;
    volume.value = Math.round(state.volume * 100);
    q('[data-volume-text]').textContent = volume.value + '%';
    q('[data-follow]').checked = state.follow;
    q('[data-focus]').checked = state.focus;
    q('[data-voice]').value = state.voice;
    q('[data-visualizer]').value = state.visualizer;
    playlistPicker.value = state.playlist;
    playlistPicker.disabled = playlistPicker.options.length < 2;
    if (expanded && statusBox.parentNode !== panel) panel.insertBefore(statusBox, cover.parentNode);
    if (!expanded && statusBox.parentNode !== root) root.append(statusBox);
    statusBox.hidden = !message || state.closed;
    statusBox.textContent = message || '';
    renderTracks();
    renderTime();
    visualUpdate();
  }

  function applyVolume(immediate = false) {
    const level = state.focus ? Math.min(state.volume, .18) : state.volume;
    mix.setVolume(state.muted || isHeld() ? 0 : voiceSpeaking ? level * .15 : level, immediate);
  }

  function syncPosition() {
    if (mix.current?.track === track) state.position = mix.current.audio.currentTime || 0;
  }

  function stop(seconds = .38, persist = true) {
    if (wanted) syncPosition();
    operation++;
    wanted = playing = false;
    mix.halt(seconds);
    if (persist) save();
  }

  async function begin(announce = false) {
    if (!track || isHeld() || !wanted) return;
    if (announce) channel?.postMessage('play');
    applyVolume();
    const request = ++operation;
    const selected = track;
    message = root.dataset.loading;
    render();
    try {
      const started = await mix.play(selected, assetURL(selected.src), state.position, repeatTrack());
      if (!started || operation !== request) return;
      playing = true;
      message = '';
      render();
    } catch (error) {
      if (operation !== request) return;
      stop(.15);
      message = error?.name === 'NotAllowedError' ? root.dataset.blocked : root.dataset.error;
      render();
    }
  }

  function select(playlist, id, resumePosition = 0, persist = true) {
    if (!library[playlist]) return;
    const next = library[playlist].tracks.find(entry => entry.id === id) || library[playlist].tracks[0];
    if (next === track) return;
    track = next;
    Object.assign(state, {playlist, track: track.id, position: resumePosition});
    state.position = clamp(resumePosition, 0, Math.max(0, duration() - .1));
    message = '';
    if (persist) save();
    render();
    if (wanted && !isHeld()) void begin();
  }

  let catalogReady = false;
  async function loadCatalog() {
    if (catalogReady) return;
    if (loadingCatalog) return loadingCatalog;
    loadingCatalog = (async () => {
      try {
        const response = await fetch(catalogURL);
        if (!response.ok) throw new Error('Catalog unavailable');
        library = validateCatalog(await response.json());
        const first = THEMES.find(key => library[key]);
        if (!first) throw new Error('No playable tracks');
        playlistPicker.replaceChildren(...THEMES.filter(key => library[key]).map(key => new Option(library[key].title, key)));
        const preferred = state.follow ? theme() : state.playlist;
        const target = library[preferred] ? preferred : first;
        const savedMatch = library[target].tracks.some(entry => entry.id === state.track);
        listKey = undefined;
        select(target, savedMatch ? state.track : state.focus ? library[target].focusTrack : null, savedMatch ? state.position : 0, false);
        catalogReady = true;
        render();
      } catch {
        message = root.dataset.unavailable;
        render();
      }
    })();
    try { await loadingCatalog; } finally { loadingCatalog = null; }
  }

  function navigate(direction) {
    if (!track) return;
    const tracks = library[state.playlist].tracks;
    const index = tracks.indexOf(track);
    const choices = tracks.filter(entry => entry !== track);
    const next = state.shuffle && !state.focus && choices.length
      ? choices[Math.floor(Math.random() * choices.length)]
      : tracks[(index + direction + tracks.length) % tracks.length];
    if (next === track) {
      state.position = 0;
      if (mix.current?.track === track) mix.current.audio.currentTime = 0;
      if (wanted && !isHeld()) void begin();
      renderTime();
    } else select(state.playlist, next.id);
  }

  function onMedia(event) {
    const deck = mix.current;
    if (!deck || deck.track !== track) return;
    if (event === 'error') {
      stop(.12);
      message = root.dataset.error;
      render();
      return;
    }
    if (event === 'ended') {
      if (wanted && !isHeld()) navigate(1);
      return;
    }
    if (wanted && !isHeld()) syncPosition();
    renderTime();
    if (wanted && Date.now() - saveAt > 2500) save();
    if (event === 'timeupdate' && playing && wanted && !isHeld() && !repeatTrack() &&
        library[state.playlist].tracks.length > 1 && !deck.audio.seeking &&
        deck.audio.duration - deck.audio.currentTime <= CROSSFADE && deck.audio.currentTime > 2) {
      navigate(1);
    }
  }

  function voiceChange(wasHeld) {
    applyVolume(isHeld());
    if (isHeld() && !wasHeld) {
      if (wanted) syncPosition();
      operation++;
      mix.halt(0);
      playing = false;
      message = '';
    } else if (!isHeld() && wasHeld && wanted) {
      void begin();
    }
    render();
  }

  function updateTimer() {
    clearTimeout(sleepHandle);
    clearInterval(clockHandle);
    countdown.hidden = !state.minutes;
    timer.value = String(state.minutes);
    if (!state.minutes) return;
    const display = () => { countdown.textContent = format(Math.max(0, Math.ceil((state.until - Date.now()) / 1000))); };
    display();
    clockHandle = setInterval(display, 1000);
    sleepHandle = setTimeout(() => {
      state.minutes = 0;
      stop(1.5);
      message = root.dataset.asleep;
      updateTimer();
      render();
    }, Math.max(0, state.until - Date.now()));
  }

  async function toggle() {
    if (wanted) {
      stop();
      message = '';
      render();
    } else {
      // Resume the single AudioContext directly from a user gesture.
      mix.activate();
      if (!catalogReady) await loadCatalog();
      if (!track || state.closed || wanted) return;
      if (duration() && state.position >= duration() - .1) state.position = 0;
      wanted = true;
      if (!isHeld()) void begin(true);
      else render();
    }
  }

  function collapse(focus = true) {
    expanded = false;
    render();
    if (focus) control('expand').focus();
  }

  root.addEventListener('click', event => {
    const button = event.target.closest('button');
    if (!button) return;
    if (button.dataset.track) {
      select(state.playlist, button.dataset.track);
      if (!wanted) void toggle();
      return;
    }
    switch (button.dataset.action) {
      case 'play': void toggle(); break;
      case 'expand':
        if (expanded) collapse();
        else {
          if (small.matches && chatOpen) document.dispatchEvent(new Event('careerpath:assistant-close'));
          expanded = true;
          render();
          control('collapse').focus();
        }
        break;
      case 'collapse': collapse(); break;
      case 'close':
        state.closed = true;
        expanded = false;
        stop();
        message = '';
        render();
        control('reopen').focus();
        break;
      case 'reopen':
        state.closed = false;
        save();
        render();
        control('expand').focus();
        break;
      case 'previous': navigate(-1); break;
      case 'next': navigate(1); break;
      case 'mute':
        state.muted = !state.muted;
        applyVolume();
        save();
        render();
        break;
      case 'shuffle': state.shuffle = !state.shuffle; save(); render(); break;
      case 'repeat':
        state.repeat = !state.repeat;
        if (mix.current) mix.current.audio.loop = repeatTrack();
        if (mix.incoming) mix.incoming.audio.loop = repeatTrack();
        save();
        render();
        break;
    }
  });

  volume.addEventListener('input', () => {
    state.volume = Number(volume.value) / 100;
    applyVolume();
    q('[data-volume-text]').textContent = volume.value + '%';
    visualUpdate();
    save();
  });
  seek.addEventListener('input', () => {
    state.position = Number(seek.value);
    if (mix.current?.track === track) mix.current.audio.currentTime = state.position;
    if (mix.incoming?.track === track) mix.incoming.audio.currentTime = state.position;
    renderTime();
    save();
  });
  playlistPicker.addEventListener('change', () => {
    state.follow = false;
    select(playlistPicker.value, state.focus ? library[playlistPicker.value]?.focusTrack : null);
  });
  q('[data-follow]').addEventListener('change', event => {
    state.follow = event.target.checked;
    if (state.follow) select(theme(), state.focus ? library[theme()]?.focusTrack : null);
    save();
  });
  q('[data-focus]').addEventListener('change', event => {
    state.focus = event.target.checked;
    if (mix.current) mix.current.audio.loop = repeatTrack();
    if (mix.incoming) mix.incoming.audio.loop = repeatTrack();
    applyVolume();
    if (state.focus) select(state.playlist, library[state.playlist]?.focusTrack);
    save();
    render();
  });
  q('[data-voice]').addEventListener('change', event => {
    const wasHeld = isHeld();
    state.voice = event.target.value;
    voiceChange(wasHeld);
    save();
  });
  q('[data-visualizer]').addEventListener('change', event => {
    state.visualizer = event.target.value;
    save();
    visualUpdate();
  });
  timer.addEventListener('change', () => {
    state.minutes = Number(timer.value);
    state.until = state.minutes ? Date.now() + state.minutes * 60000 : 0;
    updateTimer();
    save();
  });
  root.addEventListener('keydown', event => {
    if (event.key === 'Escape' && expanded) { collapse(); event.stopPropagation(); }
  });
  document.addEventListener('careerpath:themechange', () => {
    if (state.follow) select(theme(), state.focus ? library[theme()]?.focusTrack : null);
    visualUpdate();
  });
  document.addEventListener('careerpath:assistant-voice', event => {
    const wasHeld = isHeld();
    const {kind, active} = event.detail;
    if (kind === 'mic') voiceMic = active;
    if (kind === 'speech') voiceSpeaking = active;
    voiceChange(wasHeld);
  });
  document.addEventListener('careerpath:assistant-panel', event => {
    chatOpen = event.detail.open;
    if (chatOpen && small.matches && expanded) collapse(false);
  });
  small.addEventListener?.('change', () => {
    if (chatOpen && small.matches && expanded) collapse(root.contains(document.activeElement));
  });
  channel?.addEventListener('message', event => {
    if (event.data !== 'play' || !wanted) return;
    stop(.12, false);
    message = '';
    render();
  });
  window.addEventListener('pagehide', () => {
    if (wanted) stop(0);
    else mix.halt(0);
    mix.context?.suspend().catch(() => {});
    visualUpdate();
  }, {capture: true});
  window.addEventListener('pageshow', () => { updateTimer(); render(); });
  render();
  updateTimer();
  void loadCatalog();
})();
