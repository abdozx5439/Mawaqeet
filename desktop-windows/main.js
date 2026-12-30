const { app, BrowserWindow, Tray, Menu, ipcMain, dialog, Notification, screen } = require('electron');
const path = require('path');
const fs = require('fs');
const { execFile } = require('child_process');
const Engine = require('./src/core/engine.js');

const SINGLE_LOCK = app.requestSingleInstanceLock();
if (!SINGLE_LOCK) {
  app.quit();
  process.exit(0);
}

let mainWindow = null;
let smallWidgetWin = null;
let largeWidgetWin = null;
let alarmWindow = null;
let tray = null;
let isQuitting = false;
let isMutedByApp = false;
let snoozedAlarms = [];
const firedAlarmKeys = new Set();
const firedMuteKeys = new Set();

let store = {
  settings: Engine.defaultSettings(),
  alarms: Engine.defaultAlarms()
};

function dataFilePath() {
  return path.join(app.getPath('userData'), 'mawaqeet-data.json');
}

function loadStore() {
  try {
    const file = dataFilePath();
    if (fs.existsSync(file)) {
      const parsed = JSON.parse(fs.readFileSync(file, 'utf8'));
      const def = Engine.defaultSettings();
      store.settings = {
        ...def,
        ...(parsed.settings || {}),
        manualOffsets: { ...def.manualOffsets, ...((parsed.settings && parsed.settings.manualOffsets) || {}) },
        autoMute: { ...def.autoMute, ...((parsed.settings && parsed.settings.autoMute) || {}) },
        widget: { ...def.widget, ...((parsed.settings && parsed.settings.widget) || {}) }
      };
      store.alarms = Array.isArray(parsed.alarms) ? parsed.alarms : Engine.defaultAlarms();
    }
  } catch (err) {
    console.error('Failed to load store:', err);
  }
}

function saveStore() {
  try {
    fs.writeFileSync(dataFilePath(), JSON.stringify(store, null, 2), 'utf8');
  } catch (err) {
    console.error('Failed to save store:', err);
  }
}

function broadcastState() {
  const payload = { settings: store.settings, alarms: store.alarms };
  [mainWindow, smallWidgetWin, largeWidgetWin].forEach(win => {
    if (win && !win.isDestroyed()) {
      win.webContents.send('state-updated', payload);
    }
  });
  updateTrayMenu();
}

function applyAutoStart() {
  try {
    if (process.platform === 'win32' || process.platform === 'darwin') {
      app.setLoginItemSettings({ openAtLogin: Boolean(store.settings.autoStart) });
    }
  } catch (err) {
    console.warn('AutoStart unavailable:', err.message);
  }
}

/**
 * Mutes or unmutes Windows master audio cleanly via PowerShell Win32 IAudioEndpointVolume
 * (no native C++ addons required). Falls back silently on non-Windows OSes.
 */
function setWindowsMute(muteBool) {
  if (process.platform !== 'win32') return;
  const target = muteBool ? '$true' : '$false';
  const psScript = `
Add-Type -TypeDefinition @"
using System;
using System.Runtime.InteropServices;
[Guid("5CDF2C82-841E-4546-9722-0CF74078229A"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IAudioEndpointVolume {
    int f1(); int f2(); int f3(); int f4(); int f5(); int f6(); int f7(); int f8(); int f9(); int f10(); int f11();
    int SetMute([MarshalAs(UnmanagedType.Bool)] bool bMute, ref Guid pguidEventContext);
}
[Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IMMDevice {
    int Activate(ref Guid id, int clsCtx, int activationParams, out IAudioEndpointVolume aev);
}
[Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IMMDeviceEnumerator {
    int f1();
    int GetDefaultAudioEndpoint(int dataFlow, int role, out IMMDevice endpoint);
}
[ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")]
class MMDeviceEnumeratorComObject {}
public static class AudioHelper {
    public static void SetMute(bool m) {
        var enumerator = (IMMDeviceEnumerator)(new MMDeviceEnumeratorComObject());
        IMMDevice dev;
        enumerator.GetDefaultAudioEndpoint(0, 1, out dev);
        var iid = typeof(IAudioEndpointVolume).GUID;
        IAudioEndpointVolume vol;
        dev.Activate(ref iid, 23, 0, out vol);
        Guid empty = Guid.Empty;
        vol.SetMute(m, ref empty);
    }
}
"@
[AudioHelper]::SetMute(${target})
`;
  execFile('powershell.exe', ['-NoProfile', '-WindowStyle', 'Hidden', '-Command', psScript], err => {
    if (err) console.warn('Audio mute helper error:', err.message);
  });
}

function createMainWindow() {
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.show();
    mainWindow.focus();
    return;
  }
  mainWindow = new BrowserWindow({
    width: 1080,
    height: 740,
    minWidth: 820,
    minHeight: 600,
    title: 'مواقيت — أوقات الصلاة لسطح المكتب',
    icon: path.join(__dirname, 'assets', 'app-icon.png'),
    backgroundColor: '#0A1411',
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false
    }
  });
  mainWindow.loadFile(path.join(__dirname, 'src', 'index.html'));
  mainWindow.on('close', (e) => {
    if (!isQuitting) {
      e.preventDefault();
      mainWindow.hide();
    }
  });
}

function syncWidgets() {
  const ws = store.settings.widget;
  const primary = screen.getPrimaryDisplay().workArea;

  // Small floating desktop widget
  if (ws.showSmall) {
    const scale = Math.max(0.75, Math.min(1.5, ws.scale || 1));
    const width = Math.round(290 * scale);
    const height = Math.round(112 * scale);
    if (!smallWidgetWin || smallWidgetWin.isDestroyed()) {
      const x = ws.smallPos ? ws.smallPos.x : primary.x + primary.width - width - 24;
      const y = ws.smallPos ? ws.smallPos.y : primary.y + 24;
      smallWidgetWin = new BrowserWindow({
        width,
        height,
        x,
        y,
        frame: false,
        transparent: true,
        resizable: false,
        skipTaskbar: true,
        hasShadow: false,
        alwaysOnTop: Boolean(ws.alwaysOnTop),
        icon: path.join(__dirname, 'assets', 'app-icon.png'),
        webPreferences: {
          preload: path.join(__dirname, 'preload.js'),
          contextIsolation: true,
          nodeIntegration: false
        }
      });
      smallWidgetWin.loadFile(path.join(__dirname, 'src', 'widget.html'), { query: { kind: 'small' } });
      smallWidgetWin.setAlwaysOnTop(Boolean(ws.alwaysOnTop), ws.alwaysOnTop ? 'floating' : 'normal');
      smallWidgetWin.on('moved', () => {
        if (!smallWidgetWin || smallWidgetWin.isDestroyed()) return;
        const [nx, ny] = smallWidgetWin.getPosition();
        store.settings.widget.smallPos = { x: nx, y: ny };
        saveStore();
      });
    } else {
      smallWidgetWin.setSize(width, height);
      smallWidgetWin.setAlwaysOnTop(Boolean(ws.alwaysOnTop), ws.alwaysOnTop ? 'floating' : 'normal');
      smallWidgetWin.setIgnoreMouseEvents(false);
    }
  } else if (smallWidgetWin && !smallWidgetWin.isDestroyed()) {
    smallWidgetWin.close();
    smallWidgetWin = null;
  }

  // Large floating desktop widget
  if (ws.showLarge) {
    const scale = Math.max(0.75, Math.min(1.5, ws.scale || 1));
    const width = Math.round(430 * scale);
    const height = Math.round(172 * scale);
    if (!largeWidgetWin || largeWidgetWin.isDestroyed()) {
      const x = ws.largePos ? ws.largePos.x : primary.x + primary.width - width - 24;
      const y = ws.largePos ? ws.largePos.y : primary.y + 150;
      largeWidgetWin = new BrowserWindow({
        width,
        height,
        x,
        y,
        frame: false,
        transparent: true,
        resizable: false,
        skipTaskbar: true,
        hasShadow: false,
        alwaysOnTop: Boolean(ws.alwaysOnTop),
        icon: path.join(__dirname, 'assets', 'app-icon.png'),
        webPreferences: {
          preload: path.join(__dirname, 'preload.js'),
          contextIsolation: true,
          nodeIntegration: false
        }
      });
      largeWidgetWin.loadFile(path.join(__dirname, 'src', 'widget.html'), { query: { kind: 'large' } });
      largeWidgetWin.setAlwaysOnTop(Boolean(ws.alwaysOnTop), ws.alwaysOnTop ? 'floating' : 'normal');
      largeWidgetWin.on('moved', () => {
        if (!largeWidgetWin || largeWidgetWin.isDestroyed()) return;
        const [nx, ny] = largeWidgetWin.getPosition();
        store.settings.widget.largePos = { x: nx, y: ny };
        saveStore();
      });
    } else {
      largeWidgetWin.setSize(width, height);
      largeWidgetWin.setAlwaysOnTop(Boolean(ws.alwaysOnTop), ws.alwaysOnTop ? 'floating' : 'normal');
      largeWidgetWin.setIgnoreMouseEvents(false);
    }
  } else if (largeWidgetWin && !largeWidgetWin.isDestroyed()) {
    largeWidgetWin.close();
    largeWidgetWin = null;
  }
}

function showAlarmPopup(alarmData) {
  if (alarmWindow && !alarmWindow.isDestroyed()) {
    alarmWindow.close();
  }
  const primary = screen.getPrimaryDisplay().workArea;
  const width = 410, height = 390;
  alarmWindow = new BrowserWindow({
    width,
    height,
    x: Math.round(primary.x + (primary.width - width) / 2),
    y: Math.round(primary.y + (primary.height - height) / 2),
    frame: false,
    transparent: true,
    alwaysOnTop: true,
    resizable: false,
    skipTaskbar: false,
    icon: path.join(__dirname, 'assets', 'app-icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false
    }
  });
  alarmWindow.setAlwaysOnTop(true, 'screen-saver');
  alarmWindow.loadFile(path.join(__dirname, 'src', 'alarm.html'));
  alarmWindow.webContents.once('did-finish-load', () => {
    alarmWindow.webContents.send('alarm-data', alarmData);
  });

  if (Notification.isSupported()) {
    new Notification({
      title: alarmData.label || 'منبه مواقيت',
      body: alarmData.timingDesc || 'حان الآن وقت التنبيه',
      icon: path.join(__dirname, 'assets', 'app-icon.png')
    }).show();
  }
}

function createTray() {
  tray = new Tray(path.join(__dirname, 'assets', 'tray-icon.png'));
  tray.setToolTip('مواقيت — أوقات الصلاة');
  tray.on('double-click', () => createMainWindow());
  updateTrayMenu();
}

function updateTrayMenu() {
  if (!tray) return;
  const ws = store.settings.widget;
  const menu = Menu.buildFromTemplate([
    { label: 'فتح تطبيق مواقيت', click: () => createMainWindow() },
    { type: 'separator' },
    {
      label: 'الودجت الصغير على سطح المكتب',
      type: 'checkbox',
      checked: Boolean(ws.showSmall),
      click: (item) => {
        store.settings.widget.showSmall = item.checked;
        saveStore();
        syncWidgets();
        broadcastState();
      }
    },
    {
      label: 'الودجت الكبير (جدول الصلوات)',
      type: 'checkbox',
      checked: Boolean(ws.showLarge),
      click: (item) => {
        store.settings.widget.showLarge = item.checked;
        saveStore();
        syncWidgets();
        broadcastState();
      }
    },
    {
      label: 'تثبيت الودجت فوق البرامج (Always on Top)',
      type: 'checkbox',
      checked: Boolean(ws.alwaysOnTop),
      click: (item) => {
        store.settings.widget.alwaysOnTop = item.checked;
        saveStore();
        syncWidgets();
        broadcastState();
      }
    },
    { type: 'separator' },
    {
      label: 'كتم صوت اللاب الآن',
      click: () => setWindowsMute(true)
    },
    {
      label: 'إعادة تشغيل صوت اللاب',
      click: () => { isMutedByApp = false; setWindowsMute(false); }
    },
    {
      label: 'تجربة منبه الآن',
      click: () => {
        const next = Engine.findNextPrayer(Date.now(), store.settings);
        showAlarmPopup({
          id: 'test',
          label: 'تجربة منبه مواقيت',
          prayer: next.key,
          prayerNameAr: next.nameAr,
          timingDesc: 'اختبار الصوت والغفوة وشاشة التنبيه',
          snoozeMinutes: 5,
          tone: 'ADHAN_MELODY',
          customAudioPath: '',
          triggerMs: Date.now()
        });
      }
    },
    { type: 'separator' },
    {
      label: 'إغلاق نهائي',
      click: () => {
        isQuitting = true;
        app.quit();
      }
    }
  ]);
  tray.setContextMenu(menu);
}

function tickScheduler() {
  const nowMs = Date.now();
  const nowDate = new Date(nowMs);
  const next = Engine.findNextPrayer(nowMs, store.settings);
  if (tray) {
    const rem = Engine.formatCountdown(next.timeMs - nowMs);
    tray.setToolTip(`مواقيت • ${next.nameAr} بعد ${rem}`);
  }

  // Check regular flexible alarms (before / at / after)
  const dayStamp = `${nowDate.getFullYear()}-${nowDate.getMonth() + 1}-${nowDate.getDate()}`;
  const today = Engine.calculateForDate(nowDate.getFullYear(), nowDate.getMonth() + 1, nowDate.getDate(), store.settings);

  for (const alarm of store.alarms) {
    if (!alarm.enabled) continue;
    if (!alarm.repeatDays || !alarm.repeatDays.includes(nowDate.getDay())) continue;
    const baseMs = today.times[alarm.prayer];
    if (!baseMs) continue;
    const triggerMs = baseMs + Engine.signedOffsetMinutes(alarm) * 60000;
    const key = `${dayStamp}_${alarm.id}_${triggerMs}`;
    if (!firedAlarmKeys.has(key) && nowMs >= triggerMs && nowMs - triggerMs < 45000) {
      firedAlarmKeys.add(key);
      showAlarmPopup({
        ...alarm,
        prayerNameAr: Engine.prayerName(alarm.prayer),
        timingDesc: Engine.alarmTimingDesc(alarm),
        triggerMs
      });
    }
  }

  // Check snoozed alarms
  const remainingSnoozes = [];
  for (const s of snoozedAlarms) {
    if (nowMs >= s.triggerMs) {
      showAlarmPopup(s);
    } else {
      remainingSnoozes.push(s);
    }
  }
  snoozedAlarms = remainingSnoozes;

  // Check Windows Auto-Mute windows
  const am = store.settings.autoMute;
  if (am && am.enabled && Array.isArray(am.prayers)) {
    for (const pKey of am.prayers) {
      const startMs = today.times[pKey] + (am.delayMinutes || 0) * 60000;
      const endMs = startMs + (am.durationMinutes || 15) * 60000;
      const startKey = `${dayStamp}_mute_start_${pKey}`;
      const endKey = `${dayStamp}_mute_end_${pKey}`;

      if (!firedMuteKeys.has(startKey) && nowMs >= startMs && nowMs < endMs) {
        firedMuteKeys.add(startKey);
        isMutedByApp = true;
        setWindowsMute(true);
        if (Notification.isSupported()) {
          new Notification({
            title: `تم كتم الصوت لصلاة ${Engine.prayerName(pKey)}`,
            body: `سيعود الصوت تلقائياً بعد ${am.durationMinutes} دقيقة`,
            icon: path.join(__dirname, 'assets', 'app-icon.png')
          }).show();
        }
      }
      if (!firedMuteKeys.has(endKey) && isMutedByApp && nowMs >= endMs && nowMs - endMs < 60000) {
        firedMuteKeys.add(endKey);
        isMutedByApp = false;
        setWindowsMute(false);
        if (Notification.isSupported()) {
          new Notification({
            title: 'تم إعادة صوت اللاب',
            body: `بعد انتهاء وقت صلاة ${Engine.prayerName(pKey)}`,
            icon: path.join(__dirname, 'assets', 'app-icon.png')
          }).show();
        }
      }
    }
  }
}

// IPC Handlers
ipcMain.handle('get-state', () => ({ settings: store.settings, alarms: store.alarms }));

ipcMain.handle('save-settings', (_e, newSettings) => {
  store.settings = {
    ...store.settings,
    ...newSettings,
    widget: { ...store.settings.widget, ...(newSettings.widget || {}) },
    autoMute: { ...store.settings.autoMute, ...(newSettings.autoMute || {}) }
  };
  saveStore();
  applyAutoStart();
  syncWidgets();
  broadcastState();
  return { ok: true };
});

ipcMain.handle('save-alarms', (_e, newAlarms) => {
  store.alarms = Array.isArray(newAlarms) ? newAlarms : store.alarms;
  saveStore();
  broadcastState();
  return { ok: true };
});

ipcMain.handle('pick-audio-file', async () => {
  const res = await dialog.showOpenDialog(mainWindow || undefined, {
    title: 'اختر ملف الأذان أو نغمة المنبه',
    filters: [{ name: 'Audio Files', extensions: ['mp3', 'wav', 'ogg', 'm4a'] }],
    properties: ['openFile']
  });
  if (res.canceled || !res.filePaths.length) return null;
  const fullPath = res.filePaths[0];
  return { path: fullPath, name: path.basename(fullPath) };
});

ipcMain.handle('test-alarm', (_e, alarm) => {
  const next = Engine.findNextPrayer(Date.now(), store.settings);
  showAlarmPopup({
    ...(alarm || {}),
    label: (alarm && alarm.label) || 'تجربة منبه مواقيت',
    prayerNameAr: Engine.prayerName((alarm && alarm.prayer) || next.key),
    timingDesc: (alarm && alarm.timingMode) ? Engine.alarmTimingDesc(alarm) : 'اختبار الصوت والغفوة وشاشة التنبيه',
    snoozeMinutes: (alarm && alarm.snoozeMinutes) || 5,
    tone: (alarm && alarm.tone) || 'ADHAN_MELODY',
    customAudioPath: (alarm && alarm.customAudioPath) || '',
    triggerMs: Date.now()
  });
  return { ok: true };
});

ipcMain.handle('alarm-dismiss', () => {
  if (alarmWindow && !alarmWindow.isDestroyed()) alarmWindow.close();
  alarmWindow = null;
});

ipcMain.handle('alarm-snooze', (_e, payload) => {
  const mins = Math.max(1, Number((payload && payload.snoozeMinutes) || 5));
  snoozedAlarms.push({
    ...(payload || {}),
    timingDesc: `غفوة • ${(payload && payload.timingDesc) || ''}`,
    triggerMs: Date.now() + mins * 60000
  });
  if (alarmWindow && !alarmWindow.isDestroyed()) alarmWindow.close();
  alarmWindow = null;
});

ipcMain.handle('toggle-system-mute', (_e, mute) => {
  isMutedByApp = Boolean(mute);
  setWindowsMute(Boolean(mute));
  return { ok: true };
});

ipcMain.handle('reset-widget-positions', () => {
  store.settings.widget.smallPos = null;
  store.settings.widget.largePos = null;
  saveStore();
  if (smallWidgetWin && !smallWidgetWin.isDestroyed()) { smallWidgetWin.close(); smallWidgetWin = null; }
  if (largeWidgetWin && !largeWidgetWin.isDestroyed()) { largeWidgetWin.close(); largeWidgetWin = null; }
  syncWidgets();
  broadcastState();
  return { ok: true };
});

ipcMain.on('widget-move-by', (_e, { kind, dx, dy }) => {
  const win = kind === 'large' ? largeWidgetWin : smallWidgetWin;
  if (!win || win.isDestroyed() || store.settings.widget.locked) return;
  const [x, y] = win.getPosition();
  win.setPosition(Math.round(x + dx), Math.round(y + dy));
});

ipcMain.on('open-main-app', () => createMainWindow());

app.on('second-instance', () => createMainWindow());

app.whenReady().then(() => {
  loadStore();
  applyAutoStart();
  createTray();
  createMainWindow();
  syncWidgets();
  setInterval(tickScheduler, 1000);
});

app.on('window-all-closed', (e) => {
  if (!isQuitting) e.preventDefault();
});

app.on('before-quit', () => {
  isQuitting = true;
});
