(function () {
  const E = window.MawaqeetEngine;
  const API = window.mawaqeetAPI;

  const VERSES = [
    { ayah: '﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا﴾', surah: 'سورة النساء • 103' },
    { ayah: '﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾', surah: 'سورة الرعد • 28' },
    { ayah: '﴿وَأَقِمِ الصَّلَاةَ لِذِكْرِي﴾', surah: 'سورة طه • 14' },
    { ayah: '﴿حَافِظُوا عَلَى الصَّلَوَاتِ وَالصَّلَاةِ الْوُسْطَىٰ﴾', surah: 'سورة البقرة • 238' }
  ];

  let state = { settings: E.defaultSettings(), alarms: E.defaultAlarms() };
  let activeTab = 'home';
  let qiblaSubTab = 0;
  let adhkarProgress = {};
  let tasbeehCount = 0;
  let tasbeehIndex = 0;
  let editingAlarm = null;
  let toastTimer = null;

  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('show'), 2600);
  }

  function saveSettings(mutator) {
    mutator(state.settings);
    if (API) API.saveSettings(state.settings);
    renderAll();
  }

  function saveAlarms(list) {
    state.alarms = list;
    if (API) API.saveAlarms(state.alarms);
    renderAll();
  }

  function switchTab(tab) {
    activeTab = tab;
    document.querySelectorAll('.nav-btn').forEach(b => b.classList.toggle('active', b.dataset.tab === tab));
    document.querySelectorAll('.tab-panel').forEach(p => p.classList.toggle('active', p.id === `tab-${tab}`));
    renderAll();
  }

  document.querySelectorAll('.nav-btn').forEach(btn => {
    btn.addEventListener('click', () => switchTab(btn.dataset.tab));
  });

  function renderHome() {
    const el = document.getElementById('tab-home');
    const now = Date.now();
    const s = state.settings;
    const next = E.findNextPrayer(now, s);
    const hijri = E.getHijriDate(new Date(now), s.hijriOffset);
    const greg = E.formatGregorianAr(new Date(now));
    const remMs = Math.max(0, next.timeMs - now);
    const span = Math.max(1, next.timeMs - next.prevMs);
    const pct = Math.max(0, Math.min(100, ((now - next.prevMs) / span) * 100));
    const isDay = now >= next.today.times.sunrise && now <= next.today.times.maghrib;
    const heroImg = isDay ? '../assets/hero_mosque_dawn.jpg' : '../assets/hero_mosque_night.jpg';
    const verse = VERSES[new Date(now).getDate() % VERSES.length];
    const activeCount = state.alarms.filter(a => a.enabled).length;

    document.getElementById('sidebarNext').textContent = `القادمة: ${next.nameAr} بعد ${E.formatCountdown(remMs)}`;

    el.innerHTML = `
      <div class="top-row">
        <div>
          <div class="page-title">${hijri.formatted}</div>
          <div class="page-sub">${greg}</div>
        </div>
        <button class="pill-btn" id="homeCityBtn">📍 ${s.cityName}</button>
      </div>

      <div class="hero-card">
        <img class="hero-bg" src="${heroImg}" alt="صورة المسجد" />
        <div class="hero-scrim"></div>
        <div class="hero-badges">
          <span class="badge-glass">${next.isTomorrow ? 'الصلاة القادمة (غداً)' : 'الصلاة القادمة'}</span>
          <span class="badge-gold">${E.METHODS[s.method].shortAr}</span>
        </div>
        <div class="hero-main">
          <div>
            <div class="hero-prayer-name">${next.nameAr}</div>
            <div class="hero-prayer-time">${E.formatClock(next.timeMs, s.use24h)}</div>
          </div>
          <div style="text-align:left">
            <div style="font-size:12px;color:#DDEEE7">متبقي على الأذان</div>
            <div class="hero-countdown">${E.formatCountdown(remMs)}</div>
          </div>
        </div>
        <div>
          <div class="progress-track"><div class="progress-fill" style="width:${pct.toFixed(1)}%"></div></div>
          <div class="hero-foot">
            <span>⏰ ${activeCount} منبه مفعّل</span>
            <span>${s.autoMute.enabled ? '🔇 كتم الصوت التلقائي مفعّل' : (isDay ? '☀️ نهار مبارك' : '🌙 ليلة طيبة')}</span>
          </div>
        </div>
      </div>

      <div class="visual-grid">
        <div class="visual-card" id="homeQiblaCard">
          <img src="../assets/banner_qibla.jpg" alt="القبلة" />
          <div class="scrim"></div>
          <span class="badge-glass" style="align-self:flex-start">🧭</span>
          <div>
            <h3>اتجاه القبلة</h3>
            <p>${Math.round(E.qiblaInfo(s.lat, s.lng).bearing)}° • ${E.qiblaInfo(s.lat, s.lng).cardinalAr}</p>
          </div>
        </div>
        <div class="visual-card" id="homeAdhkarCard">
          <img src="../assets/banner_adhkar.jpg" alt="الأذكار" />
          <div class="scrim"></div>
          <span class="badge-glass" style="align-self:flex-start">📿</span>
          <div>
            <h3>أذكار اليوم والسبحة</h3>
            <p>الصباح والمساء والتسبيح</p>
          </div>
        </div>
      </div>

      <div class="verse-card">
        <div class="label">آية اليوم</div>
        <div class="ayah">${verse.ayah}</div>
        <div class="surah">${verse.surah}</div>
      </div>

      <div class="top-row">
        <h3 style="font-size:17px">مواقيت اليوم</h3>
        <span class="page-sub">اضغط على أي صلاة لإضافة منبه قبلها أو بعدها</span>
      </div>
      <div class="prayer-list">
        ${E.PRAYERS.map(p => {
          const t = next.today.times[p.key];
          const isNext = !next.isTomorrow && next.key === p.key;
          const passed = t < now && !isNext;
          const cnt = state.alarms.filter(a => a.prayer === p.key && a.enabled).length;
          return `
            <div class="prayer-row ${isNext ? 'next' : ''} ${passed ? 'passed' : ''}" data-prayer="${p.key}">
              <div>
                <div class="name">${p.nameAr} ${isNext ? '<span class="alarm-badge">القادمة</span>' : ''}</div>
                <div class="sub">${cnt ? cnt + ' منبه مفعّل' : 'اضغط لإضافة منبه'}</div>
              </div>
              <div class="time">${E.formatClock(t, s.use24h)}</div>
            </div>
          `;
        }).join('')}
      </div>
    `;

    el.querySelector('#homeCityBtn').onclick = () => switchTab('settings');
    el.querySelector('#homeQiblaCard').onclick = () => { qiblaSubTab = 0; switchTab('qibla'); };
    el.querySelector('#homeAdhkarCard').onclick = () => { qiblaSubTab = 1; switchTab('qibla'); };
    el.querySelectorAll('.prayer-row').forEach(row => {
      row.onclick = () => openAlarmEditor({
        id: 'a_' + Date.now(),
        label: `منبه ${E.prayerName(row.dataset.prayer)}`,
        prayer: row.dataset.prayer,
        timingMode: 'BEFORE',
        minutesOffset: 15,
        enabled: true,
        repeatDays: [0, 1, 2, 3, 4, 5, 6],
        snoozeMinutes: 10,
        tone: 'SOFT_BELL',
        customAudioPath: ''
      });
    });
  }

  function renderAlarms() {
    const el = document.getElementById('tab-alarms');
    const now = Date.now();
    el.innerHTML = `
      <div class="top-row">
        <div>
          <div class="page-title">المنبهات والأذان</div>
          <div class="page-sub">اضبط منبهات قبل أو عند أو بعد أي صلاة بصوت مخصص وغفوة</div>
        </div>
        <div style="display:flex;gap:8px">
          <button class="btn-secondary" id="testAlarmBtn">🔊 تجربة منبه</button>
          <button class="btn-primary" id="addAlarmBtn">+ إضافة منبه</button>
        </div>
      </div>

      <div style="display:flex;flex-direction:column;gap:10px">
        ${state.alarms.map(a => {
          const nextMs = E.computeNextAlarmTrigger(a, state.settings, now);
          const modeLabel = a.timingMode === 'BEFORE' ? 'قبل الصلاة' : a.timingMode === 'AFTER' ? 'بعد الصلاة' : 'وقت الصلاة';
          return `
            <div class="alarm-card">
              <div class="alarm-head">
                <div>
                  <div style="display:flex;align-items:center;gap:8px">
                    <strong style="font-size:16px">${a.label}</strong>
                    <span class="alarm-badge">${modeLabel}</span>
                  </div>
                  <div class="page-sub">${E.alarmTimingDesc(a)}</div>
                </div>
                <label class="switch">
                  <input type="checkbox" data-toggle="${a.id}" ${a.enabled ? 'checked' : ''} />
                  <span class="slider-sw"></span>
                </label>
              </div>
              <div class="alarm-meta">
                ${nextMs ? `<span style="color:var(--primary);font-weight:700">القادم: ${E.formatClock(nextMs, state.settings.use24h)}</span>` : ''}
                <span>🎵 ${(E.TONES[a.tone] || {}).nameAr || a.tone}</span>
                <span>💤 غفوة ${a.snoozeMinutes} د</span>
              </div>
              <div class="top-row">
                <div class="days-row">
                  ${E.DAYS_ORDER.map(d => `<span class="day-dot ${a.repeatDays.includes(d) ? 'on' : ''}">${E.DAYS_SHORT[d]}</span>`).join('')}
                </div>
                <div style="display:flex;gap:8px">
                  <button class="btn-secondary" data-edit="${a.id}" style="padding:6px 12px;font-size:12px">تعديل</button>
                  <button class="btn-danger" data-del="${a.id}">حذف</button>
                </div>
              </div>
            </div>
          `;
        }).join('')}
      </div>
    `;

    el.querySelector('#testAlarmBtn').onclick = () => {
      if (API) API.testAlarm({ label: 'تجربة منبه مواقيت', tone: 'ADHAN_MELODY', snoozeMinutes: 5 });
      else showToast('التجربة الكاملة متاحة داخل تطبيق Electron');
    };
    el.querySelector('#addAlarmBtn').onclick = () => openAlarmEditor({
      id: 'a_' + Date.now(),
      label: 'منبه قبل الصلاة',
      prayer: E.findNextPrayer(Date.now(), state.settings).key,
      timingMode: 'BEFORE',
      minutesOffset: 15,
      enabled: true,
      repeatDays: [0, 1, 2, 3, 4, 5, 6],
      snoozeMinutes: 10,
      tone: 'SOFT_BELL',
      customAudioPath: ''
    });
    el.querySelectorAll('[data-toggle]').forEach(cb => {
      cb.onchange = () => saveAlarms(state.alarms.map(a => a.id === cb.dataset.toggle ? { ...a, enabled: cb.checked } : a));
    });
    el.querySelectorAll('[data-edit]').forEach(btn => {
      btn.onclick = () => {
        const found = state.alarms.find(a => a.id === btn.dataset.edit);
        if (found) openAlarmEditor(JSON.parse(JSON.stringify(found)));
      };
    });
    el.querySelectorAll('[data-del]').forEach(btn => {
      btn.onclick = () => {
        saveAlarms(state.alarms.filter(a => a.id !== btn.dataset.del));
        showToast('تم حذف المنبه');
      };
    });
  }

  function openAlarmEditor(alarm) {
    editingAlarm = alarm;
    const modal = document.getElementById('alarmModal');
    const body = document.getElementById('alarmModalBody');
    modal.classList.add('open');

    const draw = () => {
      body.innerHTML = `
        <h3 style="font-size:19px;color:var(--primary)">ضبط منبه الصلاة</h3>
        <label style="font-size:12px;color:var(--muted)">اسم المنبه
          <input id="edLabel" type="text" value="${editingAlarm.label}" />
        </label>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px">
          <label style="font-size:12px;color:var(--muted)">الصلاة
            <select id="edPrayer">
              ${E.PRAYERS.map(p => `<option value="${p.key}" ${editingAlarm.prayer === p.key ? 'selected' : ''}>${p.nameAr}</option>`).join('')}
            </select>
          </label>
          <label style="font-size:12px;color:var(--muted)">التوقيت
            <select id="edMode">
              <option value="BEFORE" ${editingAlarm.timingMode === 'BEFORE' ? 'selected' : ''}>قبل الصلاة</option>
              <option value="AT" ${editingAlarm.timingMode === 'AT' ? 'selected' : ''}>وقت الصلاة بالضبط</option>
              <option value="AFTER" ${editingAlarm.timingMode === 'AFTER' ? 'selected' : ''}>بعد الصلاة</option>
            </select>
          </label>
        </div>
        ${editingAlarm.timingMode !== 'AT' ? `
          <label style="font-size:12px;color:var(--muted)">عدد الدقائق (${editingAlarm.minutesOffset} دقيقة)
            <input id="edOffset" type="number" min="1" max="180" value="${editingAlarm.minutesOffset || 15}" />
          </label>
        ` : ''}
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px">
          <label style="font-size:12px;color:var(--muted)">مدة الغفوة (دقائق)
            <select id="edSnooze">
              ${[5, 10, 15, 20].map(m => `<option value="${m}" ${editingAlarm.snoozeMinutes === m ? 'selected' : ''}>${m} دقائق</option>`).join('')}
            </select>
          </label>
          <label style="font-size:12px;color:var(--muted)">النغمة / الأذان
            <select id="edTone">
              ${Object.values(E.TONES).map(t => `<option value="${t.key}" ${editingAlarm.tone === t.key ? 'selected' : ''}>${t.nameAr}</option>`).join('')}
            </select>
          </label>
        </div>
        <div style="display:flex;gap:8px;align-items:center">
          <button class="btn-secondary" id="edPreviewBtn" type="button">▶ معاينة الصوت</button>
          <button class="btn-secondary" id="edPickFileBtn" type="button">📂 اختيار ملف MP3</button>
          <span style="font-size:11px;color:var(--muted)">${editingAlarm.customAudioPath ? editingAlarm.customAudioPath.split(/[\\/]/).pop() : ''}</span>
        </div>
        <div>
          <div style="font-size:12px;color:var(--muted);margin-bottom:6px">أيام التكرار</div>
          <div class="days-row">
            ${E.DAYS_ORDER.map(d => `<span class="day-dot ${editingAlarm.repeatDays.includes(d) ? 'on' : ''}" data-day="${d}" style="cursor:pointer">${E.DAYS_SHORT[d]}</span>`).join('')}
          </div>
        </div>
        <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:6px">
          <button class="btn-secondary" id="edCancelBtn">إلغاء</button>
          <button class="btn-primary" id="edSaveBtn">حفظ المنبه</button>
        </div>
      `;

      body.querySelector('#edLabel').oninput = e => editingAlarm.label = e.target.value;
      body.querySelector('#edPrayer').onchange = e => editingAlarm.prayer = e.target.value;
      body.querySelector('#edMode').onchange = e => {
        editingAlarm.timingMode = e.target.value;
        if (e.target.value === 'AT') editingAlarm.minutesOffset = 0;
        else if (!editingAlarm.minutesOffset) editingAlarm.minutesOffset = 15;
        draw();
      };
      const off = body.querySelector('#edOffset');
      if (off) off.oninput = e => editingAlarm.minutesOffset = Math.max(1, Math.min(180, Number(e.target.value) || 1));
      body.querySelector('#edSnooze').onchange = e => editingAlarm.snoozeMinutes = Number(e.target.value);
      body.querySelector('#edTone').onchange = e => editingAlarm.tone = e.target.value;
      body.querySelectorAll('[data-day]').forEach(dot => {
        dot.onclick = () => {
          const d = Number(dot.dataset.day);
          if (editingAlarm.repeatDays.includes(d) && editingAlarm.repeatDays.length > 1) {
            editingAlarm.repeatDays = editingAlarm.repeatDays.filter(x => x !== d);
          } else if (!editingAlarm.repeatDays.includes(d)) {
            editingAlarm.repeatDays.push(d);
          }
          draw();
        };
      });
      body.querySelector('#edPreviewBtn').onclick = () => window.MawaqeetAudio.play(editingAlarm.tone, editingAlarm.customAudioPath, false);
      body.querySelector('#edPickFileBtn').onclick = async () => {
        if (!API) return;
        const picked = await API.pickAudioFile();
        if (picked) {
          editingAlarm.customAudioPath = picked.path;
          editingAlarm.tone = 'CUSTOM_AUDIO';
          draw();
        }
      };
      body.querySelector('#edCancelBtn').onclick = () => { window.MawaqeetAudio.stop(); modal.classList.remove('open'); };
      body.querySelector('#edSaveBtn').onclick = () => {
        window.MawaqeetAudio.stop();
        editingAlarm.label = (editingAlarm.label || '').trim() || `منبه ${E.prayerName(editingAlarm.prayer)}`;
        const exists = state.alarms.some(a => a.id === editingAlarm.id);
        const list = exists
          ? state.alarms.map(a => a.id === editingAlarm.id ? editingAlarm : a)
          : [editingAlarm, ...state.alarms];
        saveAlarms(list);
        modal.classList.remove('open');
        showToast('تم حفظ المنبه بنجاح');
      };
    };
    draw();
  }

  function renderWidget() {
    const el = document.getElementById('tab-widget');
    const ws = state.settings.widget;
    const now = Date.now();
    const next = E.findNextPrayer(now, state.settings);
    const hijri = E.getHijriDate(new Date(now), state.settings.hijriOffset);
    const bgColor = ws.theme === 'LIGHT' ? `rgba(250,248,242,${ws.opacity})`
      : ws.theme === 'DARK' ? `rgba(18,23,26,${ws.opacity})`
      : ws.theme === 'TRANSPARENT' ? `rgba(7,29,23,${Math.min(0.45, ws.opacity)})`
      : `rgba(13,74,57,${ws.opacity})`;
    const pInk = ws.theme === 'LIGHT' ? '#10382C' : '#FFFFFF';
    const sInk = ws.theme === 'LIGHT' ? '#4A6359' : '#CBE0D8';
    const aInk = ws.theme === 'LIGHT' ? '#0E5C45' : ws.accentHex;

    el.innerHTML = `
      <div class="top-row">
        <div>
          <div class="page-title">ودجت سطح المكتب (Windows Widget)</div>
          <div class="page-sub">اسحب الودجت لأي مكان على الشاشة • اضغط مرتين لفتح التطبيق</div>
        </div>
        <button class="btn-secondary" id="resetPosBtn">إعادة ضبط الموقع</button>
      </div>

      <div class="preview-wall">
        <div class="preview-widget" style="background:${bgColor};color:${pInk}">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <div>
              ${ws.showCity ? `<div style="font-size:11px;color:${sInk}">${state.settings.cityName}</div>` : ''}
              <div style="font-size:22px;font-weight:800">${next.nameAr}</div>
              ${ws.showHijri ? `<div style="font-size:11px;color:${sInk}">${hijri.formatted}</div>` : ''}
            </div>
            <div style="text-align:left">
              <div style="font-size:20px;font-weight:800;color:${aInk}">${E.formatClock(next.timeMs, ws.use24h)}</div>
              <div style="font-size:12px">متبقي ${E.formatCountdown(next.timeMs - now)}</div>
            </div>
          </div>
        </div>
        <div class="preview-widget" style="background:${bgColor};color:${pInk}">
          <div style="display:flex;justify-content:space-between;margin-bottom:8px">
            <div>
              ${ws.showCity ? `<div style="font-size:13px;font-weight:800;color:${aInk}">${state.settings.cityName}</div>` : ''}
              ${ws.showHijri ? `<div style="font-size:11px;color:${sInk}">${hijri.formatted}</div>` : ''}
            </div>
            <div style="text-align:left">
              <div style="font-size:12px;font-weight:700">القادمة: ${next.nameAr}</div>
              <div style="font-size:13px;font-weight:800;color:${aInk}">${E.formatCountdown(next.timeMs - now)}</div>
            </div>
          </div>
          <div style="display:grid;grid-template-columns:repeat(${ws.showSunrise ? 6 : 5},1fr);gap:6px">
            ${(ws.showSunrise ? E.PRAYERS : E.PRAYERS.filter(p => p.obligatory)).map(p => {
              const active = !next.isTomorrow && next.key === p.key;
              return `<div style="text-align:center;padding:6px 2px;border-radius:10px;background:${active ? 'rgba(240,201,109,0.22)' : 'transparent'}">
                <div style="font-size:10px;color:${active ? aInk : sInk}">${p.nameAr}</div>
                <div style="font-size:12px;font-weight:800">${E.formatClockShort(next.today.times[p.key], ws.use24h)}</div>
              </div>`;
            }).join('')}
          </div>
        </div>
      </div>

      <div class="card">
        <h3>التحكم في نوافذ سطح المكتب</h3>
        <div class="setting-row"><span>إظهار الودجت الصغير</span><label class="switch"><input id="wShowSmall" type="checkbox" ${ws.showSmall ? 'checked' : ''}/><span class="slider-sw"></span></label></div>
        <div class="setting-row"><span>إظهار الودجت الكبير (جدول الصلوات)</span><label class="switch"><input id="wShowLarge" type="checkbox" ${ws.showLarge ? 'checked' : ''}/><span class="slider-sw"></span></label></div>
        <div class="setting-row"><span>تثبيت فوق كل البرامج (Always on Top)</span><label class="switch"><input id="wTop" type="checkbox" ${ws.alwaysOnTop ? 'checked' : ''}/><span class="slider-sw"></span></label></div>
        <div class="setting-row"><span>قفل مكان الودجت (منع السحب بالخطأ)</span><label class="switch"><input id="wLock" type="checkbox" ${ws.locked ? 'checked' : ''}/><span class="slider-sw"></span></label></div>
        <div class="setting-row"><span>درجة الشفافية (${Math.round(ws.opacity * 100)}%)</span><input id="wOpacity" type="range" min="0.1" max="1" step="0.02" value="${ws.opacity}" /></div>
        <div class="setting-row"><span>حجم الودجت (${Math.round(ws.scale * 100)}%)</span><input id="wScale" type="range" min="0.8" max="1.4" step="0.05" value="${ws.scale}" /></div>
        <div class="chip-row">
          ${[['EMERALD','زمردي'],['DARK','داكن'],['LIGHT','فاتح'],['TRANSPARENT','شفاف']].map(([k,n]) => `<button class="chip ${ws.theme === k ? 'active' : ''}" data-theme="${k}">${n}</button>`).join('')}
        </div>
        <div style="display:flex;gap:10px;align-items:center">
          <span style="font-size:13px;color:var(--muted)">اللون المميز:</span>
          ${['#F0C96D','#6ED9B6','#7CC7F8','#F4A261','#FFFFFF'].map(hex => `<span class="swatch ${ws.accentHex === hex ? 'active' : ''}" data-hex="${hex}" style="background:${hex}"></span>`).join('')}
        </div>
        <div class="setting-row"><span>عرض التاريخ الهجري</span><label class="switch"><input id="wHijri" type="checkbox" ${ws.showHijri ? 'checked' : ''}/><span class="slider-sw"></span></label></div>
        <div class="setting-row"><span>عرض اسم المدينة</span><label class="switch"><input id="wCity" type="checkbox" ${ws.showCity ? 'checked' : ''}/><span class="slider-sw"></span></label></div>
        <div class="setting-row"><span>عرض الشروق في الودجت الكبير</span><label class="switch"><input id="wSunrise" type="checkbox" ${ws.showSunrise ? 'checked' : ''}/><span class="slider-sw"></span></label></div>
      </div>
    `;

    el.querySelector('#resetPosBtn').onclick = () => { if (API) API.resetWidgetPositions(); showToast('تمت إعادة ضبط موقع الودجت'); };
    el.querySelector('#wShowSmall').onchange = e => saveSettings(s => s.widget.showSmall = e.target.checked);
    el.querySelector('#wShowLarge').onchange = e => saveSettings(s => s.widget.showLarge = e.target.checked);
    el.querySelector('#wTop').onchange = e => saveSettings(s => s.widget.alwaysOnTop = e.target.checked);
    el.querySelector('#wLock').onchange = e => saveSettings(s => s.widget.locked = e.target.checked);
    el.querySelector('#wOpacity').oninput = e => saveSettings(s => s.widget.opacity = Number(e.target.value));
    el.querySelector('#wScale').oninput = e => saveSettings(s => s.widget.scale = Number(e.target.value));
    el.querySelector('#wHijri').onchange = e => saveSettings(s => s.widget.showHijri = e.target.checked);
    el.querySelector('#wCity').onchange = e => saveSettings(s => s.widget.showCity = e.target.checked);
    el.querySelector('#wSunrise').onchange = e => saveSettings(s => s.widget.showSunrise = e.target.checked);
    el.querySelectorAll('[data-theme]').forEach(b => b.onclick = () => saveSettings(s => s.widget.theme = b.dataset.theme));
    el.querySelectorAll('[data-hex]').forEach(sw => sw.onclick = () => saveSettings(s => s.widget.accentHex = sw.dataset.hex));
  }

  function renderQibla() {
    const el = document.getElementById('tab-qibla');
    const q = E.qiblaInfo(state.settings.lat, state.settings.lng);
    let bodyHtml = '';
    if (qiblaSubTab === 0) {
      bodyHtml = `
        <div class="card" style="align-items:center;padding:28px">
          <svg width="240" height="240" viewBox="0 0 240 240">
            <circle cx="120" cy="120" r="106" fill="rgba(22,43,36,0.9)" stroke="#D9B25F" stroke-width="3"/>
            <text x="120" y="34" text-anchor="middle" fill="#F0C96D" font-size="14" font-weight="bold">شمال (0°)</text>
            <text x="120" y="218" text-anchor="middle" fill="#9CB4AA" font-size="12">جنوب</text>
            <text x="210" y="124" text-anchor="middle" fill="#9CB4AA" font-size="12">شرق</text>
            <text x="30" y="124" text-anchor="middle" fill="#9CB4AA" font-size="12">غرب</text>
            <g transform="rotate(${q.bearing.toFixed(1)} 120 120)">
              <polygon points="120,38 106,132 120,116 134,132" fill="#F0C96D"/>
              <rect x="112" y="26" width="16" height="16" fill="#1A1A1A" stroke="#F0C96D" stroke-width="2"/>
            </g>
            <circle cx="120" cy="120" r="7" fill="#176B53"/>
          </svg>
          <div style="display:flex;gap:32px;text-align:center;margin-top:8px">
            <div><div class="page-sub">الزاوية</div><strong style="font-size:20px;color:var(--primary)">${Math.round(q.bearing)}°</strong></div>
            <div><div class="page-sub">الاتجاه</div><strong style="font-size:18px">${q.cardinalAr}</strong></div>
            <div><div class="page-sub">المسافة لمكة</div><strong style="font-size:18px">${Math.round(q.distanceKm)} كم</strong></div>
          </div>
          <div class="page-sub">الموقع الحالي: ${state.settings.cityName}</div>
        </div>
      `;
    } else if (qiblaSubTab === 1 || qiblaSubTab === 2) {
      const list = qiblaSubTab === 1 ? E.ADHKAR_MORNING : E.ADHKAR_EVENING;
      bodyHtml = `
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span class="page-sub">اضغط على أي ذكر للعدّ</span>
          <button class="btn-secondary" id="resetAdhkarBtn">إعادة التعيين</button>
        </div>
        ${list.map(item => {
          const cur = adhkarProgress[item.id] || 0;
          const done = cur >= item.count;
          return `
            <div class="dhikr-card ${done ? 'done' : ''}" data-dhikr="${item.id}" data-max="${item.count}">
              <div class="dhikr-text">${item.text}</div>
              <div class="dhikr-foot">
                <span>${item.note}</span>
                <span class="count-pill">${done ? '✓ ' : ''}${cur} / ${item.count}</span>
              </div>
            </div>
          `;
        }).join('')}
      `;
    } else {
      const phrase = E.TASBEEH_PHRASES[tasbeehIndex];
      bodyHtml = `
        <div class="chip-row">
          ${E.TASBEEH_PHRASES.map((p, i) => `<button class="chip ${i === tasbeehIndex ? 'active' : ''}" data-tp="${i}">${p}</button>`).join('')}
        </div>
        <div class="card" style="text-align:center">
          <h2 style="font-size:24px;margin-top:8px">${phrase}</h2>
          <div class="tasbeeh-orb" id="tasbeehOrb">
            <div class="num">${tasbeehCount}</div>
            <div style="font-size:13px;font-weight:700">اضغط للتسبيح</div>
          </div>
          <button class="btn-secondary" id="tasbeehResetBtn" style="align-self:center">تصفير العداد</button>
        </div>
      `;
    }

    el.innerHTML = `
      <div class="page-title">القبلة والأذكار</div>
      <div class="sub-tabs">
        ${['القبلة','أذكار الصباح','أذكار المساء','السبحة'].map((t, i) => `<button class="sub-tab ${qiblaSubTab === i ? 'active' : ''}" data-sub="${i}">${t}</button>`).join('')}
      </div>
      ${bodyHtml}
    `;

    el.querySelectorAll('[data-sub]').forEach(b => b.onclick = () => { qiblaSubTab = Number(b.dataset.sub); renderQibla(); });
    el.querySelectorAll('[data-dhikr]').forEach(card => {
      card.onclick = () => {
        const id = card.dataset.dhikr, max = Number(card.dataset.max);
        adhkarProgress[id] = Math.min(max, (adhkarProgress[id] || 0) + 1);
        renderQibla();
      };
    });
    const rst = el.querySelector('#resetAdhkarBtn');
    if (rst) rst.onclick = () => {
      const list = qiblaSubTab === 1 ? E.ADHKAR_MORNING : E.ADHKAR_EVENING;
      list.forEach(i => delete adhkarProgress[i.id]);
      renderQibla();
    };
    const orb = el.querySelector('#tasbeehOrb');
    if (orb) orb.onclick = () => { tasbeehCount++; renderQibla(); };
    const trst = el.querySelector('#tasbeehResetBtn');
    if (trst) trst.onclick = () => { tasbeehCount = 0; renderQibla(); };
    el.querySelectorAll('[data-tp]').forEach(b => b.onclick = () => { tasbeehIndex = Number(b.dataset.tp); tasbeehCount = 0; renderQibla(); });
  }

  function renderSettings() {
    const el = document.getElementById('tab-settings');
    const s = state.settings;
    el.innerHTML = `
      <div class="page-title">الإعدادات</div>

      <div class="card">
        <h3>الموقع والمدينة</h3>
        <select id="citySelect">
          ${E.CITIES.map((c, idx) => `<option value="${idx}" ${c.nameAr === s.cityName ? 'selected' : ''}>${c.nameAr} — ${c.countryAr}</option>`).join('')}
        </select>
        <div class="page-sub">الإحداثيات: ${s.lat.toFixed(4)}, ${s.lng.toFixed(4)}</div>
      </div>

      <div class="card">
        <h3>طريقة الحساب والمذهب</h3>
        <select id="methodSelect">
          ${Object.values(E.METHODS).map(m => `<option value="${m.key}" ${s.method === m.key ? 'selected' : ''}>${m.nameAr}</option>`).join('')}
        </select>
        <div class="chip-row">
          <button class="chip ${s.madhhab === 'SHAFI' ? 'active' : ''}" data-madhhab="SHAFI">الشافعي / المالكي / الحنبلي</button>
          <button class="chip ${s.madhhab === 'HANAFI' ? 'active' : ''}" data-madhhab="HANAFI">الحنفي</button>
        </div>
      </div>

      <div class="card">
        <h3>كتم صوت ويندوز تلقائياً وقت الصلاة</h3>
        <div class="setting-row"><span>تفعيل الكتم التلقائي</span><label class="switch"><input id="amEnabled" type="checkbox" ${s.autoMute.enabled ? 'checked' : ''}/><span class="slider-sw"></span></label></div>
        <div class="setting-row"><span>يبدأ بعد الأذان بـ (${s.autoMute.delayMinutes} د)</span><input id="amDelay" type="range" min="0" max="10" value="${s.autoMute.delayMinutes}"/></div>
        <div class="setting-row"><span>المدة (${s.autoMute.durationMinutes} د)</span><input id="amDur" type="range" min="5" max="45" value="${s.autoMute.durationMinutes}"/></div>
        <div style="display:flex;gap:8px">
          <button class="btn-secondary" id="muteNowBtn">🔇 كتم الآن</button>
          <button class="btn-secondary" id="unmuteNowBtn">🔊 تشغيل الصوت</button>
        </div>
      </div>

      <div class="card">
        <h3>تفضيلات عامة وتعديل الدقائق</h3>
        <div class="setting-row"><span>تشغيل تلقائي مع فتح ويندوز</span><label class="switch"><input id="stAutoStart" type="checkbox" ${s.autoStart ? 'checked' : ''}/><span class="slider-sw"></span></label></div>
        <div class="setting-row"><span>تنسيق 24 ساعة</span><label class="switch"><input id="st24h" type="checkbox" ${s.use24h ? 'checked' : ''}/><span class="slider-sw"></span></label></div>
        <div class="setting-row"><span>تعديل التاريخ الهجري (${s.hijriOffset} يوم)</span><input id="stHijri" type="number" min="-2" max="2" value="${s.hijriOffset}" style="width:90px"/></div>
        ${E.PRAYERS.map(p => `
          <div class="setting-row">
            <span>تعديل يدوي — ${p.nameAr}</span>
            <input type="number" min="-30" max="30" value="${s.manualOffsets[p.key] || 0}" data-off="${p.key}" style="width:90px"/>
          </div>
        `).join('')}
      </div>
    `;

    el.querySelector('#citySelect').onchange = e => {
      const c = E.CITIES[Number(e.target.value)];
      saveSettings(st => { st.cityName = c.nameAr; st.countryName = c.countryAr; st.lat = c.lat; st.lng = c.lng; });
      showToast(`تم اختيار ${c.nameAr}`);
    };
    el.querySelector('#methodSelect').onchange = e => saveSettings(st => st.method = e.target.value);
    el.querySelectorAll('[data-madhhab]').forEach(b => b.onclick = () => saveSettings(st => st.madhhab = b.dataset.madhhab));
    el.querySelector('#amEnabled').onchange = e => saveSettings(st => st.autoMute.enabled = e.target.checked);
    el.querySelector('#amDelay').oninput = e => saveSettings(st => st.autoMute.delayMinutes = Number(e.target.value));
    el.querySelector('#amDur').oninput = e => saveSettings(st => st.autoMute.durationMinutes = Number(e.target.value));
    el.querySelector('#muteNowBtn').onclick = () => { if (API) API.toggleSystemMute(true); showToast('تم كتم الصوت'); };
    el.querySelector('#unmuteNowBtn').onclick = () => { if (API) API.toggleSystemMute(false); showToast('تم إعادة الصوت'); };
    el.querySelector('#stAutoStart').onchange = e => saveSettings(st => st.autoStart = e.target.checked);
    el.querySelector('#st24h').onchange = e => saveSettings(st => st.use24h = e.target.checked);
    el.querySelector('#stHijri').onchange = e => saveSettings(st => st.hijriOffset = Math.max(-2, Math.min(2, Number(e.target.value) || 0)));
    el.querySelectorAll('[data-off]').forEach(inp => {
      inp.onchange = () => saveSettings(st => st.manualOffsets[inp.dataset.off] = Math.max(-30, Math.min(30, Number(inp.value) || 0)));
    });
  }

  function renderAll() {
    if (activeTab === 'home') renderHome();
    else if (activeTab === 'alarms') renderAlarms();
    else if (activeTab === 'widget') renderWidget();
    else if (activeTab === 'qibla') renderQibla();
    else if (activeTab === 'settings') renderSettings();
  }

  if (API) {
    API.getState().then(data => { state = data; renderAll(); });
    API.onStateUpdated(data => { state = data; renderAll(); });
  } else {
    renderAll();
  }

  setInterval(() => {
    const now = Date.now();
    const next = E.findNextPrayer(now, state.settings);
    document.getElementById('sidebarNext').textContent = `القادمة: ${next.nameAr} بعد ${E.formatCountdown(next.timeMs - now)}`;
    if (activeTab === 'home' || activeTab === 'widget') renderAll();
  }, 1000);
})();
