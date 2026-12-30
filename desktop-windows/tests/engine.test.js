const test = require('node:test');
const assert = require('node:assert/strict');
const E = require('../src/core/engine.js');

test('Cairo winter prayer times are ordered and accurate', () => {
  const s = E.defaultSettings();
  const res = E.calculateForDate(2026, 12, 28, s, 2);
  const { fajr, sunrise, dhuhr, asr, maghrib, isha } = res.times;
  assert.ok(fajr < sunrise && sunrise < dhuhr && dhuhr < asr && asr < maghrib && maghrib < isha);
  const cairoHour = ms => new Date(ms + 2 * 3600000).getUTCHours();
  assert.equal(cairoHour(fajr), 5);
  assert.equal(cairoHour(sunrise), 6);
  assert.equal(cairoHour(dhuhr), 11);
  assert.equal(cairoHour(asr), 14);
  assert.equal(cairoHour(maghrib), 17);
  assert.equal(cairoHour(isha), 18);
});

test('Manual offsets shift times by exact minutes', () => {
  const base = E.calculateForDate(2026, 12, 28, E.defaultSettings(), 2);
  const s2 = E.defaultSettings();
  s2.manualOffsets.fajr = 5;
  s2.manualOffsets.maghrib = -3;
  const shifted = E.calculateForDate(2026, 12, 28, s2, 2);
  assert.equal(shifted.times.fajr - base.times.fajr, 5 * 60000);
  assert.equal(shifted.times.maghrib - base.times.maghrib, -3 * 60000);
});

test('Qibla bearing from Cairo points Southeast (~136°)', () => {
  const q = E.qiblaInfo(30.0444, 31.2357);
  assert.ok(q.bearing > 134 && q.bearing < 138, `Unexpected bearing ${q.bearing}`);
  assert.ok(q.distanceKm > 1250 && q.distanceKm < 1320, `Unexpected distance ${q.distanceKm}`);
  assert.equal(q.cardinalAr, 'الجنوب الشرقي');
});

test('Flexible before and after alarm offsets are signed correctly', () => {
  assert.equal(E.signedOffsetMinutes({ timingMode: 'BEFORE', minutesOffset: 20 }), -20);
  assert.equal(E.signedOffsetMinutes({ timingMode: 'AT', minutesOffset: 10 }), 0);
  assert.equal(E.signedOffsetMinutes({ timingMode: 'AFTER', minutesOffset: 12 }), 12);
});
