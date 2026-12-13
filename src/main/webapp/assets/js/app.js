/* SheshBazar client script: progressive enhancement only, every page works without it. */
(function () {
  'use strict';

  var body = document.body;
  // The server may run a fast-forwarded demo clock; align countdowns with server time.
  var serverNow = Number(body.getAttribute('data-server-now')) || Date.now();
  var clockSkew = serverNow - Date.now();
  // Translated short labels come from data-t-* attributes on <body> (no inline scripts under our CSP).
  var d = body.dataset;
  var t = { d: d.tD, h: d.tH, m: d.tM, s: d.tS, ended: d.tEnded, locating: d.tLocating, located: d.tLocated, gpsDenied: d.tGps };

  function appNow() { return Date.now() + clockSkew; }

  /* ---------- Countdowns ---------- */
  function formatRemaining(ms) {
    var totalMin = Math.floor(ms / 60000);
    var days = Math.floor(totalMin / 1440);
    var hours = Math.floor((totalMin % 1440) / 60);
    var minutes = totalMin % 60;
    if (days > 0) { return days + (t.d || 'd') + ' ' + hours + (t.h || 'h'); }
    if (hours > 0) { return hours + (t.h || 'h') + ' ' + (minutes < 10 ? '0' : '') + minutes + (t.m || 'm'); }
    if (totalMin >= 1) { return totalMin + (t.m || 'm'); }
    var seconds = Math.max(0, Math.floor(ms / 1000));
    return seconds + (t.s || 's');
  }

  function toneFor(ms) {
    if (ms <= 0) { return 'ended'; }
    if (ms > 24 * 3600000) { return 'success'; }
    return ms > 6 * 3600000 ? 'warning' : 'danger';
  }

  function tick() {
    var nodes = document.querySelectorAll('[data-countdown-end]');
    var now = appNow();
    nodes.forEach(function (el) {
      var end = Number(el.getAttribute('data-countdown-end'));
      var left = end - now;
      var label = el.querySelector('.countdown-text') || el;
      if (left <= 0) {
        label.textContent = el.getAttribute('data-ended-label') || t.ended || 'Ended';
        var targetId = el.getAttribute('data-disables');
        if (targetId) {
          var btn = document.getElementById(targetId);
          if (btn) { btn.disabled = true; btn.setAttribute('aria-disabled', 'true'); }
        }
      } else {
        label.textContent = formatRemaining(left);
      }
      if (!el.hasAttribute('data-no-tone')) {
        el.classList.remove('tone-success', 'tone-warning', 'tone-danger', 'tone-ended');
        el.classList.add('tone-' + toneFor(left));
      }
    });
  }
  if (document.querySelector('[data-countdown-end]')) {
    tick();
    setInterval(tick, 1000);
  }

  /* ---------- Low-data mode ---------- */
  document.querySelectorAll('[data-toggle-lowdata]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      var on = document.documentElement.classList.contains('low-data');
      document.cookie = 'lowData=' + (on ? '0' : '1') + '; path=/; max-age=31536000; SameSite=Lax';
      window.location.reload();
    });
  });

  /* ---------- Browser GPS (optional) ---------- */
  document.querySelectorAll('[data-use-gps]').forEach(function (btn) {
    if (!('geolocation' in navigator)) { btn.hidden = true; return; }
    btn.addEventListener('click', function () {
      var form = btn.closest('form');
      var status = document.getElementById(btn.getAttribute('data-status'));
      btn.disabled = true;
      if (status) { status.textContent = t.locating || 'Locating...'; }
      navigator.geolocation.getCurrentPosition(function (pos) {
        ['lat', 'lon'].forEach(function (n) {
          var f = form.querySelector('[name=' + n + ']');
          f.value = (n === 'lat' ? pos.coords.latitude : pos.coords.longitude).toFixed(6);
          f.dispatchEvent(new Event('change', { bubbles: true }));  // lets the shop map move its pin
        });
        if (btn.hasAttribute('data-submit')) { form.submit(); }
        else { btn.disabled = false; if (status) { status.textContent = t.located || 'Location added'; } }
      }, function () {
        btn.disabled = false;
        if (status) { status.textContent = t.gpsDenied || 'Location unavailable. Choose a zone instead.'; }
      }, { timeout: 10000, maximumAge: 300000 });
    });
  });

  /* ---------- Loading states and double-submit protection ---------- */
  document.querySelectorAll('form').forEach(function (form) {
    form.addEventListener('submit', function (e) {
      var msg = form.getAttribute('data-confirm');
      if (msg && !window.confirm(msg)) { e.preventDefault(); return; }
      if (form.method.toLowerCase() === 'post') {
        var btn = e.submitter || form.querySelector('[type=submit]');
        if (btn) {
          // Keep the clicked button's value: copy it to a hidden field before disabling.
          if (btn.name) {
            var hidden = document.createElement('input');
            hidden.type = 'hidden'; hidden.name = btn.name; hidden.value = btn.value;
            form.appendChild(hidden);
          }
          setTimeout(function () { btn.disabled = true; btn.classList.add('is-loading'); }, 0);
        }
      }
      var target = form.getAttribute('data-skeleton-target');
      var area = target && document.querySelector(target);
      if (area) {
        area.setAttribute('aria-busy', 'true');
        var html = '';
        for (var i = 0; i < 4; i++) {
          html += '<div class="col"><div class="skeleton skeleton-card" aria-hidden="true"></div></div>';
        }
        area.innerHTML = '<div class="row row-cols-1 row-cols-sm-2 row-cols-lg-4 g-3">' + html + '</div>';
      }
    });
  });

  /* Auto-submit selects (filters, language) */
  document.querySelectorAll('[data-autosubmit]').forEach(function (el) {
    el.addEventListener('change', function () { el.form.requestSubmit ? el.form.requestSubmit() : el.form.submit(); });
  });

  /* ---------- Live search suggestions (Home and All Deals) ---------- */
  document.querySelectorAll('input[data-suggest]').forEach(function (input) {
    var list = document.getElementById(input.getAttribute('aria-controls'));
    if (!list) { return; }
    var t = list.dataset, timer = null, controller = null, items = [], active = -1;

    function close() {
      list.hidden = true; list.replaceChildren(); items = []; active = -1;
      input.setAttribute('aria-expanded', 'false'); input.removeAttribute('aria-activedescendant');
    }
    function setActive(i) {
      items.forEach(function (li, n) { li.setAttribute('aria-selected', n === i ? 'true' : 'false'); li.classList.toggle('active', n === i); });
      active = i;
      if (i >= 0) { input.setAttribute('aria-activedescendant', items[i].id); items[i].scrollIntoView({ block: 'nearest' }); }
      else { input.removeAttribute('aria-activedescendant'); }
    }
    function option(kind, title, meta, url) {
      var li = document.createElement('li');
      li.id = list.id + '-' + items.length;
      li.setAttribute('role', 'option');
      li.setAttribute('aria-selected', 'false');
      li.dataset.url = url;
      var badge = document.createElement('span');
      badge.className = 'suggest-kind suggest-' + kind;
      badge.textContent = kind === 'shop' ? t.tShop : t.tDeal;
      var text = document.createElement('span');
      text.className = 'suggest-text';
      var strong = document.createElement('strong');
      strong.textContent = title;
      var small = document.createElement('small');
      small.textContent = meta;
      text.appendChild(strong); text.appendChild(small);
      li.appendChild(badge); li.appendChild(text);
      // mousedown fires before the input loses focus, so the click is not lost.
      li.addEventListener('mousedown', function (e) { e.preventDefault(); window.location.href = url; });
      list.appendChild(li); items.push(li);
    }
    function render(data) {
      list.replaceChildren(); items = []; active = -1;
      data.deals.forEach(function (d) {
        var meta = [d.shop, d.price + (d.discount > 0 ? ' · ' + d.discount + t.tOff : ''), d.distance].filter(Boolean).join(' · ');
        option('deal', d.title, meta, d.url);
      });
      data.shops.forEach(function (s) { option('shop', s.name, s.zone, s.url); });
      if (!items.length) {
        var none = document.createElement('li');
        none.className = 'suggest-empty';
        none.textContent = t.tNone;
        list.appendChild(none);
      }
      list.hidden = false;
      input.setAttribute('aria-expanded', 'true');
    }
    input.addEventListener('input', function () {
      clearTimeout(timer);
      var q = input.value.trim();
      if (q.length < 2) { close(); return; }
      timer = setTimeout(function () {
        if (controller) { controller.abort(); }
        controller = new AbortController();
        fetch(input.dataset.suggest + '?q=' + encodeURIComponent(q), { signal: controller.signal, credentials: 'same-origin' })
          .then(function (r) { return r.ok ? r.json() : null; })
          .then(function (data) { if (data && input.value.trim() === q) { render(data); } })
          .catch(function () { /* aborted or offline: keep the normal search working */ });
      }, 200);
    });
    input.addEventListener('keydown', function (e) {
      if (list.hidden) { return; }
      if (e.key === 'ArrowDown') { e.preventDefault(); if (items.length) { setActive((active + 1) % items.length); } }
      else if (e.key === 'ArrowUp') { e.preventDefault(); if (items.length) { setActive(active <= 0 ? items.length - 1 : active - 1); } }
      else if (e.key === 'Enter' && active >= 0) { e.preventDefault(); window.location.href = items[active].dataset.url; }
      // First Escape only closes the list (the browser would otherwise also clear the search text).
      else if (e.key === 'Escape') { e.preventDefault(); close(); }
    });
    input.addEventListener('blur', function () { setTimeout(close, 150); });
  });

  /* ---------- Installable app (service worker) and push notifications ---------- */
  if ('serviceWorker' in navigator && window.isSecureContext) {
    navigator.serviceWorker.register('/sw.js').catch(function () { /* the site works without it */ });
  }
  var installPrompt = null;
  var appCard = document.querySelector('[data-app-card]');
  window.addEventListener('beforeinstallprompt', function (e) {
    e.preventDefault();
    installPrompt = e;
    document.querySelectorAll('[data-install]').forEach(function (b) { b.hidden = false; });
    if (appCard) { appCard.hidden = false; }
  });
  document.querySelectorAll('[data-install]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      if (!installPrompt) { return; }
      installPrompt.prompt();
      installPrompt.userChoice.then(function () { installPrompt = null; btn.hidden = true; });
    });
  });
  if (appCard) {
    var standalone = window.matchMedia('(display-mode: standalone)').matches || navigator.standalone === true;
    var ios = /iphone|ipad|ipod/i.test(navigator.userAgent);
    var canPush = 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window
        && window.isSecureContext && appCard.getAttribute('data-push-key');
    var onBtn = appCard.querySelector('[data-push-enable]');
    var offBtn = appCard.querySelector('[data-push-disable]');
    var status = appCard.querySelector('[data-push-status]');
    if (ios && !standalone) { appCard.hidden = false; appCard.querySelector('[data-ios-hint]').hidden = false; }
    var keyBytes = function (s) {
      // base64url without padding -> base64 (pad to a multiple of 4; an 87-character VAPID key needs one '=').
      var b64 = (s + '='.repeat((4 - s.length % 4) % 4)).replace(/-/g, '+').replace(/_/g, '/');
      var raw = atob(b64), out = new Uint8Array(raw.length);
      for (var i = 0; i < raw.length; i++) { out[i] = raw.charCodeAt(i); }
      return out;
    };
    var post = function (fields) {
      var body = new URLSearchParams(fields);
      body.append('_csrf', appCard.getAttribute('data-csrf'));
      return fetch(appCard.getAttribute('data-push-url'), { method: 'POST', body: body, credentials: 'same-origin' })
          .then(function (r) { if (!r.ok) { throw new Error('HTTP ' + r.status); } });
    };
    var show = function (subscribed) {
      onBtn.hidden = subscribed;
      offBtn.hidden = !subscribed;
      status.textContent = appCard.getAttribute(subscribed ? 'data-t-on' : 'data-t-off');
      if (Notification.permission === 'denied') { onBtn.hidden = true; status.textContent = appCard.getAttribute('data-t-denied'); }
    };
    if (canPush) {
      appCard.hidden = false;
      navigator.serviceWorker.ready.then(function (reg) {
        reg.pushManager.getSubscription().then(function (sub) {
          // Re-send an existing subscription so the server knows this device belongs to the current user.
          if (sub) { var j = sub.toJSON(); post({ action: 'subscribe', endpoint: j.endpoint, p256dh: j.keys.p256dh, auth: j.keys.auth }).catch(function () {}); }
          show(!!sub);
        });
        onBtn.addEventListener('click', function () {
          onBtn.disabled = true;
          Notification.requestPermission().then(function (perm) {
            if (perm !== 'granted') { show(false); return null; }
            return reg.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: keyBytes(appCard.getAttribute('data-push-key')) })
                .then(function (sub) {
                  var j = sub.toJSON();
                  return post({ action: 'subscribe', endpoint: j.endpoint, p256dh: j.keys.p256dh, auth: j.keys.auth });
                }).then(function () { show(true); });
          }).catch(function () { status.textContent = appCard.getAttribute('data-t-failed'); })
            .then(function () { onBtn.disabled = false; });
        });
        offBtn.addEventListener('click', function () {
          offBtn.disabled = true;
          reg.pushManager.getSubscription().then(function (sub) {
            if (!sub) { return null; }
            var endpoint = sub.endpoint;
            return sub.unsubscribe().then(function () { return post({ action: 'unsubscribe', endpoint: endpoint }); });
          }).then(function () { show(false); }, function () { status.textContent = appCard.getAttribute('data-t-failed'); })
            .then(function () { offBtn.disabled = false; });
        });
      });
    }
  }

  /* ---------- Print button (shop poster) and native share sheet (deal and shop pages) ---------- */
  document.querySelectorAll('[data-print]').forEach(function (btn) {
    btn.addEventListener('click', function () { window.print(); });
  });
  document.querySelectorAll('[data-share]').forEach(function (btn) {
    if (!navigator.share) { return; }   // stays hidden where the phone or browser has no share sheet
    btn.hidden = false;
    btn.addEventListener('click', function () {
      navigator.share({ title: btn.getAttribute('data-share-title') || document.title,
                        text: btn.getAttribute('data-share-text') || '', url: btn.getAttribute('data-share') })
        .catch(function () { /* the user closed the share sheet */ });
    });
  });

  /* ---------- Copy a read-only field (invite link): clipboard API, falling back to selecting the text ---------- */
  document.querySelectorAll('[data-copy]').forEach(function (btn) {
    var id = btn.getAttribute('data-copy');
    var input = document.getElementById(id);
    var status = document.querySelector('[data-copy-status="' + id + '"]');
    if (!input) { return; }
    btn.addEventListener('click', function () {
      function done() { if (status) { status.textContent = btn.getAttribute('data-t-copied'); } }
      if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard.writeText(input.value).then(done, function () { input.select(); });
      } else {
        input.select();
        try { if (document.execCommand('copy')) { done(); } } catch (e) { /* the text stays selected */ }
      }
    });
  });

  /* ---------- Donation form: the line above the button names the chosen organisation ---------- */
  document.querySelectorAll('[data-donate-to]').forEach(function (out) {
    var form = out.closest('form');
    function show() {
      var chosen = form.querySelector('input[name="ngoId"]:checked');
      out.textContent = chosen ? chosen.getAttribute('data-name') : '';
      out.parentNode.hidden = !chosen;
    }
    form.addEventListener('change', show);
    show();
  });

  /* ---------- Diet picker: typed "Contains" entries become ticked boxes (without JS the text itself is saved) ---------- */
  document.querySelectorAll('[data-diet-own]').forEach(function (box) {
    var input = box.querySelector('input');
    var btn = box.querySelector('button');
    var list = box.previousElementSibling;
    var count = 0;
    btn.hidden = false;
    function add() {
      input.value.split(/[,;\u060C]/).forEach(function (part) {
        var text = part.replace(/\+/g, ' ').replace(/\s+/g, ' ').trim();
        if (!text) { return; }
        text = text.charAt(0).toUpperCase() + text.slice(1);
        var same = Array.prototype.find.call(list.querySelectorAll('.form-check'), function (row) {
          return row.textContent.trim().toLowerCase() === text.toLowerCase();
        });
        if (same) { same.querySelector('input').checked = true; return; }
        var row = document.createElement('div');
        row.className = 'form-check';
        var check = document.createElement('input');
        check.className = 'form-check-input';
        check.type = 'checkbox';
        check.name = 'diet';
        check.value = '+' + text;
        check.checked = true;
        check.id = input.id + '-new-' + (count += 1);
        var label = document.createElement('label');
        label.className = 'form-check-label';
        label.htmlFor = check.id;
        label.textContent = text;
        row.appendChild(check);
        row.appendChild(label);
        list.appendChild(row);
      });
      input.value = '';
      input.focus();
    }
    btn.addEventListener('click', add);
    input.addEventListener('keydown', function (e) {
      if (e.key === 'Enter' && !e.isComposing) { e.preventDefault(); if (input.value.trim()) { add(); } }
    });
  });

  /* ---------- Show / hide password (every password field rendered by t:field) ---------- */
  document.querySelectorAll('[data-pw-toggle]').forEach(function (btn) {
    var input = document.getElementById(btn.getAttribute('data-pw-toggle'));
    if (!input) { return; }
    var icon = btn.querySelector('i');
    function set(show) {
      input.type = show ? 'text' : 'password';
      // Fixed accessible name ("Show password") + aria-pressed carries the state; the tooltip says what a click does.
      btn.setAttribute('aria-pressed', show ? 'true' : 'false');
      btn.title = btn.getAttribute(show ? 'data-t-hide' : 'data-t-show');
      if (icon) { icon.className = 'bi ' + (show ? 'bi-eye-slash' : 'bi-eye'); }
    }
    btn.addEventListener('click', function () {
      set(input.type === 'password');
      input.focus({ preventScroll: true });
    });
    // Always submit as a password field so browsers do not keep the value in plain-text form history.
    if (input.form) { input.form.addEventListener('submit', function () { set(false); }); }
    window.addEventListener('pageshow', function () { set(false); });
  });

  /* ---------- After a failed form on a long page, bring its first error into view ---------- */
  var focusMark = document.querySelector('[data-focus-section]');
  if (focusMark) {
    var heading = document.getElementById(focusMark.getAttribute('data-focus-section'));
    var section = heading && heading.closest('section');
    var bad = section && section.querySelector('.is-invalid');
    if (bad) { bad.focus({ preventScroll: true }); }
    if (section) { section.scrollIntoView({ block: 'start' }); }
  }

  /* ---------- Shop / product photo preview (server validates, resizes and re-encodes on upload) ---------- */
  document.querySelectorAll('input[type=file][data-image-preview]').forEach(function (input) {
    var img = document.getElementById(input.getAttribute('data-image-preview'));
    var msg = document.getElementById(input.getAttribute('data-image-status'));
    // An optional photo (new product form) must never block the form's own submit button.
    var optional = input.hasAttribute('data-image-optional');
    var submit = optional ? null : input.form.querySelector('[type=submit]');
    var clear = document.querySelector('[data-image-clear="' + input.id + '"]');
    var maxBytes = Number(input.getAttribute('data-max-bytes')) || 0;
    var original = img ? img.getAttribute('src') : null;
    function fail(text) {
      if (msg) { msg.textContent = text; msg.classList.add('text-danger'); }
      input.value = '';
      input.classList.add('is-invalid');
      if (submit) { submit.disabled = true; }
      restore();
    }
    function restore() {
      if (img) { if (original) { img.src = original; } else { img.hidden = true; } img.classList.remove('is-preview'); }
      if (clear) { clear.hidden = true; }
    }
    if (clear) {
      clear.addEventListener('click', function () {
        input.value = '';
        input.classList.remove('is-invalid');
        if (msg) { msg.textContent = ''; msg.classList.remove('text-danger'); }
        restore();
        input.focus();
      });
    }
    if (submit) { submit.disabled = true; }
    input.addEventListener('change', function () {
      var file = input.files && input.files[0];
      input.classList.remove('is-invalid');
      if (msg) { msg.textContent = ''; msg.classList.remove('text-danger'); }
      if (!file) { if (submit) { submit.disabled = true; } restore(); return; }
      if (['image/jpeg', 'image/png'].indexOf(file.type) < 0) { fail(input.getAttribute('data-t-type')); return; }
      if (maxBytes && file.size > maxBytes) { fail(input.getAttribute('data-t-size')); return; }
      var reader = new FileReader();
      reader.onload = function () {
        // data: URLs are allowed by the page's Content-Security-Policy (blob: is not).
        if (img) { img.src = reader.result; img.hidden = false; img.classList.add('is-preview'); }
        if (msg) { msg.textContent = input.getAttribute('data-t-ready'); }
        if (submit) { submit.disabled = false; }
        if (clear) { clear.hidden = false; }
      };
      reader.onerror = function () { fail(input.getAttribute('data-t-type')); };
      reader.readAsDataURL(file);
    });
  });

  /* ---------- Seller discount preview (server recomputes on save) ---------- */
  var preview = document.getElementById('discount-form');
  if (preview) {
    var original = Number(preview.getAttribute('data-original'));
    var floor = Number(preview.getAttribute('data-floor'));
    var stock = Number(preview.getAttribute('data-stock'));
    var out = {
      price: document.getElementById('pv-price'),
      unit: document.getElementById('pv-unit'),
      total: document.getElementById('pv-total'),
      pct: document.getElementById('pv-pct'),
      floor: document.getElementById('pv-floor')
    };
    var fmt = function (n) { return '৳' + (Math.round(n * 100) / 100).toLocaleString('en-IN'); };
    var update = function () {
      var mode = (preview.querySelector('[name=mode]:checked') || {}).value;
      var price = original;
      if (mode === 'ACCEPT') {
        price = Math.round(original * (100 - Number(preview.getAttribute('data-suggested'))) / 100);
      } else if (mode === 'PERCENT') {
        var p = Number(preview.querySelector('[name=percent]').value) || 0;
        price = Math.round(original * (100 - Math.min(Math.max(p, 0), 90)) / 100);
      } else if (mode === 'FIXED') {
        var a = Number(preview.querySelector('[name=amount]').value) || 0;
        price = Math.max(0, original - a);
      }
      var clamped = price < floor;
      if (clamped) { price = floor; }
      out.price.textContent = fmt(price);
      out.unit.textContent = fmt(price);
      out.total.textContent = fmt(price * stock);
      out.pct.textContent = Math.floor((original - price) * 100 / original) + '%';
      out.floor.hidden = !clamped;
    };
    preview.addEventListener('input', update);
    preview.addEventListener('change', update);
    update();
  }
})();
