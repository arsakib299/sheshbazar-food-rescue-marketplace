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
        form.querySelector('[name=lat]').value = pos.coords.latitude.toFixed(6);
        form.querySelector('[name=lon]').value = pos.coords.longitude.toFixed(6);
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
