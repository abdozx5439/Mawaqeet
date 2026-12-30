const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('mawaqeetAPI', {
  getState: () => ipcRenderer.invoke('get-state'),
  saveSettings: (settings) => ipcRenderer.invoke('save-settings', settings),
  saveAlarms: (alarms) => ipcRenderer.invoke('save-alarms', alarms),
  pickAudioFile: () => ipcRenderer.invoke('pick-audio-file'),
  testAlarm: (alarm) => ipcRenderer.invoke('test-alarm', alarm),
  dismissAlarm: () => ipcRenderer.invoke('alarm-dismiss'),
  snoozeAlarm: (payload) => ipcRenderer.invoke('alarm-snooze', payload),
  toggleSystemMute: (mute) => ipcRenderer.invoke('toggle-system-mute', mute),
  resetWidgetPositions: () => ipcRenderer.invoke('reset-widget-positions'),
  moveWidgetBy: (kind, dx, dy) => ipcRenderer.send('widget-move-by', { kind, dx, dy }),
  openMainApp: () => ipcRenderer.send('open-main-app'),
  onStateUpdated: (cb) => ipcRenderer.on('state-updated', (_e, data) => cb(data)),
  onAlarmData: (cb) => ipcRenderer.on('alarm-data', (_e, data) => cb(data)),
  onSystemMessage: (cb) => ipcRenderer.on('system-message', (_e, msg) => cb(msg))
});
