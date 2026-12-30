(function (root, factory) {
  if (typeof module === 'object' && module.exports) {
    module.exports = factory();
  } else {
    root.MawaqeetEngine = factory();
  }
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';

  const PRAYERS = [
    { key: 'fajr', nameAr: 'الفجر', obligatory: true },
    { key: 'sunrise', nameAr: 'الشروق', obligatory: false },
    { key: 'dhuhr', nameAr: 'الظهر', obligatory: true },
    { key: 'asr', nameAr: 'العصر', obligatory: true },
    { key: 'maghrib', nameAr: 'المغرب', obligatory: true },
    { key: 'isha', nameAr: 'العشاء', obligatory: true }
  ];

  const OBLIGATORY_KEYS = PRAYERS.filter(p => p.obligatory).map(p => p.key);

  const METHODS = {
    EGYPT: { key: 'EGYPT', nameAr: 'الهيئة المصرية العامة للمساحة', shortAr: 'المساحة المصرية', fajr: 19.5, isha: 17.5, ishaInterval: null },
    UMM_AL_QURA: { key: 'UMM_AL_QURA', nameAr: 'أم القرى (مكة المكرمة)', shortAr: 'أم القرى', fajr: 18.5, isha: 0, ishaInterval: 90 },
    MWL: { key: 'MWL', nameAr: 'رابطة العالم الإسلامي', shortAr: 'الرابطة العالمية', fajr: 18.0, isha: 17.0, ishaInterval: null },
    ISNA: { key: 'ISNA', nameAr: 'الجمعية الإسلامية بأمريكا الشمالية', shortAr: 'ISNA', fajr: 15.0, isha: 15.0, ishaInterval: null },
    KARACHI: { key: 'KARACHI', nameAr: 'جامعة العلوم الإسلامية بكراتشي', shortAr: 'كراتشي', fajr: 18.0, isha: 18.0, ishaInterval: null }
  };

  const TONES = {
    ADHAN_MELODY: { key: 'ADHAN_MELODY', nameAr: 'أذان / نداء هادئ', desc: 'نغمة روحانية مدمجة تشبه نداء الأذان' },
    TAKBEER_CHIME: { key: 'TAKBEER_CHIME', nameAr: 'تكبيرة قصيرة', desc: 'تنبيه قصير وهادئ بلمسة روحانية' },
    SOFT_BELL: { key: 'SOFT_BELL', nameAr: 'رنين ناعم', desc: 'نغمة لطيفة متدرجة للتذكير' },
    CLASSIC_ALARM: { key: 'CLASSIC_ALARM', nameAr: 'منبه قوي', desc: 'صوت منبه واضح للفجر والمواعيد المهمة' },
    CUSTOM_AUDIO: { key: 'CUSTOM_AUDIO', nameAr: 'ملف أذان MP3 من الجهاز', desc: 'اختر أي ملف صوتي من اللابتوب' }
  };

  const HIJRI_MONTHS = [
    'محرم', 'صفر', 'ربيع الأول', 'ربيع الآخر',
    'جمادى الأولى', 'جمادى الآخرة', 'رجب', 'شعبان',
    'رمضان', 'شوال', 'ذو القعدة', 'ذو الحجة'
  ];

  const GREG_MONTHS = [
    'يناير', 'فبراير', 'مارس', 'أبريل', 'مايو', 'يونيو',
    'يوليو', 'أغسطس', 'سبتمبر', 'أكتوبر', 'نوفمبر', 'ديسمبر'
  ];

  const DAYS_FULL = ['الأحد', 'الإثنين', 'الثلاثاء', 'الأربعاء', 'الخميس', 'الجمعة', 'السبت'];
  const DAYS_SHORT = ['ح', 'ن', 'ث', 'ر', 'خ', 'ج', 'س'];
  const DAYS_ORDER = [6, 0, 1, 2, 3, 4, 5]; // Sat..Fri

  const CITIES = [
    { nameAr: 'القاهرة', countryAr: 'مصر', lat: 30.0444, lng: 31.2357 },
    { nameAr: 'الجيزة', countryAr: 'مصر', lat: 30.0131, lng: 31.2089 },
    { nameAr: 'الإسكندرية', countryAr: 'مصر', lat: 31.2001, lng: 29.9187 },
    { nameAr: 'المنصورة', countryAr: 'مصر', lat: 31.0409, lng: 31.3785 },
    { nameAr: 'طنطا', countryAr: 'مصر', lat: 30.7865, lng: 31.0004 },
    { nameAr: 'الزقازيق', countryAr: 'مصر', lat: 30.5877, lng: 31.5020 },
    { nameAr: 'الإسماعيلية', countryAr: 'مصر', lat: 30.5965, lng: 32.2715 },
    { nameAr: 'السويس', countryAr: 'مصر', lat: 29.9668, lng: 32.5498 },
    { nameAr: 'بورسعيد', countryAr: 'مصر', lat: 31.2653, lng: 32.3019 },
    { nameAr: 'دمياط', countryAr: 'مصر', lat: 31.4175, lng: 31.8144 },
    { nameAr: 'كفر الشيخ', countryAr: 'مصر', lat: 31.1107, lng: 30.9388 },
    { nameAr: 'دمنهور', countryAr: 'مصر', lat: 31.0341, lng: 30.4682 },
    { nameAr: 'بنها', countryAr: 'مصر', lat: 30.4660, lng: 31.1848 },
    { nameAr: 'شبين الكوم', countryAr: 'مصر', lat: 30.5586, lng: 31.0118 },
    { nameAr: 'الفيوم', countryAr: 'مصر', lat: 29.3084, lng: 30.8428 },
    { nameAr: 'بني سويف', countryAr: 'مصر', lat: 29.0661, lng: 31.0994 },
    { nameAr: 'المنيا', countryAr: 'مصر', lat: 28.0871, lng: 30.7618 },
    { nameAr: 'أسيوط', countryAr: 'مصر', lat: 27.1809, lng: 31.1837 },
    { nameAr: 'سوهاج', countryAr: 'مصر', lat: 26.5569, lng: 31.6948 },
    { nameAr: 'قنا', countryAr: 'مصر', lat: 26.1551, lng: 32.7160 },
    { nameAr: 'الأقصر', countryAr: 'مصر', lat: 25.6872, lng: 32.6396 },
    { nameAr: 'أسوان', countryAr: 'مصر', lat: 24.0889, lng: 32.8998 },
    { nameAr: 'مرسى مطروح', countryAr: 'مصر', lat: 31.3543, lng: 27.2373 },
    { nameAr: 'الغردقة', countryAr: 'مصر', lat: 27.2579, lng: 33.8116 },
    { nameAr: 'شرم الشيخ', countryAr: 'مصر', lat: 27.9158, lng: 34.3300 },
    { nameAr: 'العريش', countryAr: 'مصر', lat: 31.1321, lng: 33.8033 },
    { nameAr: 'السادس من أكتوبر', countryAr: 'مصر', lat: 29.9737, lng: 30.9510 },
    { nameAr: 'مكة المكرمة', countryAr: 'السعودية', lat: 21.3891, lng: 39.8579 },
    { nameAr: 'المدينة المنورة', countryAr: 'السعودية', lat: 24.5247, lng: 39.5692 },
    { nameAr: 'الرياض', countryAr: 'السعودية', lat: 24.7136, lng: 46.6753 },
    { nameAr: 'جدة', countryAr: 'السعودية', lat: 21.4858, lng: 39.1925 },
    { nameAr: 'دبي', countryAr: 'الإمارات', lat: 25.2048, lng: 55.2708 },
    { nameAr: 'الكويت', countryAr: 'الكويت', lat: 29.3759, lng: 47.9774 },
    { nameAr: 'الدوحة', countryAr: 'قطر', lat: 25.2854, lng: 51.5310 },
    { nameAr: 'عمان', countryAr: 'الأردن', lat: 31.9454, lng: 35.9284 },
    { nameAr: 'القدس', countryAr: 'فلسطين', lat: 31.7683, lng: 35.2137 },
    { nameAr: 'بيروت', countryAr: 'لبنان', lat: 33.8938, lng: 35.5018 },
    { nameAr: 'بغداد', countryAr: 'العراق', lat: 33.3152, lng: 44.3661 },
    { nameAr: 'الخرطوم', countryAr: 'السودان', lat: 15.5007, lng: 32.5599 },
    { nameAr: 'تونس', countryAr: 'تونس', lat: 36.8065, lng: 10.1815 },
    { nameAr: 'الجزائر', countryAr: 'الجزائر', lat: 36.7538, lng: 3.0588 },
    { nameAr: 'الرباط', countryAr: 'المغرب', lat: 34.0209, lng: -6.8416 }
  ];

  const ADHKAR_MORNING = [
    { id: 'm_kursi', count: 1, text: 'اللّهُ لاَ إِلَـهَ إِلاَّ هُوَ الْحَيُّ الْقَيُّومُ لاَ تَأْخُذُهُ سِنَةٌ وَلاَ نَوْمٌ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الأَرْضِ مَن ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلاَّ بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلاَ يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلاَّ بِمَا شَاء وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالأَرْضَ وَلاَ يَؤُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ.', note: 'آية الكرسي' },
    { id: 'm_ikhlas', count: 3, text: '﴿قُلْ هُوَ اللَّهُ أَحَدٌ * اللَّهُ الصَّمَدُ * لَمْ يَلِدْ وَلَمْ يُولَدْ * وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ﴾', note: 'سورة الإخلاص' },
    { id: 'm_falaq', count: 3, text: '﴿قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ * مِن شَرِّ مَا خَلَقَ * وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ * وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ * وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ﴾', note: 'سورة الفلق' },
    { id: 'm_nas', count: 3, text: '﴿قُلْ أَعُوذُ بِرَبِّ النَّاسِ * مَلِكِ النَّاسِ * إِلَٰهِ النَّاسِ * مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ * الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ * مِنَ الْجِنَّةِ وَالنَّاسِ﴾', note: 'سورة الناس' },
    { id: 'm_asbahna', count: 1, text: 'أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.', note: 'ذكر الصباح' },
    { id: 'm_sayyid', count: 1, text: 'اللَّهُمَّ أَنْتَ رَبِّي لاَ إِلَهَ إِلاَّ أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لاَ يَغْفِرُ الذُّنُوبَ إِلاَّ أَنْتَ.', note: 'سيد الاستغفار' },
    { id: 'm_bismillah', count: 3, text: 'بِسْمِ اللَّهِ الَّذِي لاَ يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الأَرْضِ وَلاَ فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.', note: 'تحصين الصباح' },
    { id: 'm_hasbi', count: 7, text: 'حَسْبِيَ اللَّهُ لاَ إِلَهَ إِلاَّ هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.', note: 'كفاه الله ما أهمه' },
    { id: 'm_subhan', count: 100, text: 'سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.', note: 'التسبيح' }
  ];

  const ADHKAR_EVENING = [
    { id: 'e_kursi', count: 1, text: 'اللّهُ لاَ إِلَـهَ إِلاَّ هُوَ الْحَيُّ الْقَيُّومُ لاَ تَأْخُذُهُ سِنَةٌ وَلاَ نَوْمٌ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الأَرْضِ مَن ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلاَّ بِإِذْنِهِ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ وَلاَ يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلاَّ بِمَا شَاء وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالأَرْضَ وَلاَ يَؤُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ.', note: 'آية الكرسي' },
    { id: 'e_ikhlas', count: 3, text: '﴿قُلْ هُوَ اللَّهُ أَحَدٌ * اللَّهُ الصَّمَدُ * لَمْ يَلِدْ وَلَمْ يُولَدْ * وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ﴾', note: 'سورة الإخلاص' },
    { id: 'e_falaq', count: 3, text: '﴿قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ * مِن شَرِّ مَا خَلَقَ * وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ * وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ * وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ﴾', note: 'سورة الفلق' },
    { id: 'e_nas', count: 3, text: '﴿قُلْ أَعُوذُ بِرَبِّ النَّاسِ * مَلِكِ النَّاسِ * إِلَٰهِ النَّاسِ * مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ * الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ * مِنَ الْجِنَّةِ وَالنَّاسِ﴾', note: 'سورة الناس' },
    { id: 'e_amsayna', count: 1, text: 'أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.', note: 'ذكر المساء' },
    { id: 'e_kalimat', count: 3, text: 'أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.', note: 'تحصين المساء' },
    { id: 'e_bismillah', count: 3, text: 'بِسْمِ اللَّهِ الَّذِي لاَ يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الأَرْضِ وَلاَ فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.', note: 'لم يضره شيء' },
    { id: 'e_subhan', count: 100, text: 'سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.', note: 'التسبيح' }
  ];

  const TASBEEH_PHRASES = [
    'سُبْحَانَ اللَّهِ',
    'الْحَمْدُ لِلَّهِ',
    'اللَّهُ أَكْبَرُ',
    'لَا إِلَهَ إِلَّا اللَّهُ',
    'أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ',
    'اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ'
  ];

  const dtr = d => (d * Math.PI) / 180;
  const rtd = r => (r * 180) / Math.PI;
  const dsin = d => Math.sin(dtr(d));
  const dcos = d => Math.cos(dtr(d));
  const dtan = d => Math.tan(dtr(d));
  const darcsin = x => rtd(Math.asin(x));
  const darccos = x => rtd(Math.acos(Math.max(-1, Math.min(1, x))));
  const darctan2 = (y, x) => rtd(Math.atan2(y, x));
  const darccot = x => rtd(Math.atan(1 / x));

  function fix(v, base) {
    let r = v - base * Math.floor(v / base);
    return r < 0 ? r + base : r;
  }

  function julianDate(year, month, day) {
    let y = year, m = month;
    if (m <= 2) { y -= 1; m += 12; }
    const a = Math.floor(y / 100);
    const b = 2 - a + Math.floor(a / 4);
    return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524.5;
  }

  function sunPosition(jd) {
    const d = jd - 2451545.0;
    const g = fix(357.529 + 0.98560028 * d, 360);
    const q = fix(280.459 + 0.98564736 * d, 360);
    const l = fix(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g), 360);
    const e = 23.439 - 0.00000036 * d;
    const ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15;
    return {
      decl: darcsin(dsin(e) * dsin(l)),
      eqt: q / 15 - fix(ra, 24)
    };
  }

  function computeMidDay(jd) {
    return fix(12 - sunPosition(jd).eqt, 24);
  }

  function computeSunAngleTime(jd, angle, lat, isMorning) {
    const decl = sunPosition(jd).decl;
    const noon = computeMidDay(jd);
    const cosVal = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat));
    const t = darccos(cosVal) / 15;
    return noon + (isMorning ? -t : t);
  }

  function computeAsrTime(jd, shadowFactor, lat) {
    const decl = sunPosition(jd).decl;
    const angle = -darccot(shadowFactor + dtan(Math.abs(lat - decl)));
    return computeSunAngleTime(jd, angle, lat, false);
  }

  /**
   * Calculates daily prayer times (timestamps in ms) for a local calendar date.
   * tzOffsetHours is east-of-UTC (e.g. +2 for Cairo winter, +3 for Cairo DST).
   */
  function calculateForDate(year, month, day, settings, tzOffsetHours) {
    const method = METHODS[settings.method] || METHODS.EGYPT;
    const shadow = settings.madhhab === 'HANAFI' ? 2 : 1;
    const lat = Number(settings.lat);
    const lng = Number(settings.lng);
    const tz = typeof tzOffsetHours === 'number'
      ? tzOffsetHours
      : -(new Date(year, month - 1, day, 12, 0, 0).getTimezoneOffset()) / 60;

    const jDate = julianDate(year, month, day) - lng / (15 * 24);
    let tFajr = 5 / 24, tSunrise = 6 / 24, tDhuhr = 12 / 24, tAsr = 13 / 24, tSunset = 18 / 24, tIsha = 18 / 24;

    for (let i = 0; i < 2; i++) {
      tDhuhr = computeMidDay(jDate + tDhuhr) / 24;
      tSunrise = computeSunAngleTime(jDate + tSunrise, 0.833, lat, true) / 24;
      tSunset = computeSunAngleTime(jDate + tSunset, 0.833, lat, false) / 24;
      tFajr = computeSunAngleTime(jDate + tFajr, method.fajr, lat, true) / 24;
      tAsr = computeAsrTime(jDate + tAsr, shadow, lat) / 24;
      tIsha = method.ishaInterval != null
        ? tSunset + method.ishaInterval / (60 * 24)
        : computeSunAngleTime(jDate + tIsha, method.isha, lat, false) / 24;
    }

    const toLocal = h => fix(h + tz - lng / 15, 24);
    const sunsetH = toLocal(tSunset * 24);
    const rawHours = {
      fajr: toLocal(tFajr * 24),
      sunrise: toLocal(tSunrise * 24),
      dhuhr: toLocal(tDhuhr * 24),
      asr: toLocal(tAsr * 24),
      maghrib: sunsetH,
      isha: method.ishaInterval != null ? sunsetH + method.ishaInterval / 60 : toLocal(tIsha * 24)
    };

    const offsets = settings.manualOffsets || {};
    const midnightMs = Date.UTC(year, month - 1, day, 0, 0, 0) - tz * 3600000;
    const times = {};
    for (const p of PRAYERS) {
      const totalMinutes = Math.round(rawHours[p.key] * 60) + (offsets[p.key] || 0);
      times[p.key] = midnightMs + totalMinutes * 60000;
    }
    return { year, month, day, tz, times };
  }

  function findNextPrayer(nowMs, settings) {
    const now = new Date(nowMs);
    const today = calculateForDate(now.getFullYear(), now.getMonth() + 1, now.getDate(), settings);
    for (const key of OBLIGATORY_KEYS) {
      if (today.times[key] > nowMs) {
        const prevKeys = OBLIGATORY_KEYS.filter(k => today.times[k] <= nowMs);
        let prevMs;
        if (prevKeys.length) {
          prevMs = today.times[prevKeys[prevKeys.length - 1]];
        } else {
          const y = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1);
          prevMs = calculateForDate(y.getFullYear(), y.getMonth() + 1, y.getDate(), settings).times.isha;
        }
        return { key, nameAr: prayerName(key), timeMs: today.times[key], prevMs, isTomorrow: false, today };
      }
    }
    const tom = new Date(now.getFullYear(), now.getMonth(), now.getDate() + 1);
    const tomTimes = calculateForDate(tom.getFullYear(), tom.getMonth() + 1, tom.getDate(), settings);
    return { key: 'fajr', nameAr: prayerName('fajr'), timeMs: tomTimes.times.fajr, prevMs: today.times.isha, isTomorrow: true, today };
  }

  function prayerName(key) {
    return (PRAYERS.find(p => p.key === key) || {}).nameAr || key;
  }

  function getHijriDate(dateObj, offsetDays) {
    const d = new Date(dateObj.getTime());
    d.setDate(d.getDate() + (offsetDays || 0));
    let day = d.getDate(), m = d.getMonth() + 1, y = d.getFullYear();
    if (m < 3) { y -= 1; m += 12; }
    const a = Math.floor(y / 100);
    let b = 2 - a + Math.floor(a / 4);
    if (y < 1583) b = 0;
    const jd = Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524;
    const z = jd + 1 - 1948084;
    const iyear = 10631 / 30;
    const shift1 = 8.01 / 60;
    const cyc = Math.floor(z / 10631);
    let rem = z - 10631 * cyc;
    const j = Math.floor((rem - shift1) / iyear);
    const iy = 30 * cyc + j;
    rem -= Math.floor(j * iyear + shift1);
    let im = Math.floor((rem + 28.5001) / 29.5);
    if (im === 13) im = 12;
    const id = rem - Math.floor(29.5001 * im - 29);
    const hDay = Math.max(1, Math.min(30, Math.floor(id)));
    const hMonth = Math.max(1, Math.min(12, Math.floor(im)));
    const hYear = Math.floor(iy);
    return {
      day: hDay,
      month: hMonth,
      year: hYear,
      monthNameAr: HIJRI_MONTHS[hMonth - 1],
      formatted: `${hDay} ${HIJRI_MONTHS[hMonth - 1]} ${hYear} هـ`
    };
  }

  function formatGregorianAr(dateObj) {
    return `${DAYS_FULL[dateObj.getDay()]}، ${dateObj.getDate()} ${GREG_MONTHS[dateObj.getMonth()]} ${dateObj.getFullYear()}`;
  }

  function formatClock(ms, use24h) {
    const d = new Date(ms);
    let h = d.getHours();
    const m = String(d.getMinutes()).padStart(2, '0');
    if (use24h) return `${String(h).padStart(2, '0')}:${m}`;
    const period = h < 12 ? 'ص' : 'م';
    h = h % 12 || 12;
    return `${String(h).padStart(2, '0')}:${m} ${period}`;
  }

  function formatClockShort(ms, use24h) {
    return formatClock(ms, use24h).replace(' ص', '').replace(' م', '');
  }

  function formatCountdown(ms) {
    const total = Math.max(0, Math.floor(ms / 1000));
    const h = String(Math.floor(total / 3600)).padStart(2, '0');
    const m = String(Math.floor((total % 3600) / 60)).padStart(2, '0');
    const s = String(total % 60).padStart(2, '0');
    return `${h}:${m}:${s}`;
  }

  function formatMinutesAr(min) {
    if (min === 1) return 'دقيقة';
    if (min === 2) return 'دقيقتين';
    if (min >= 3 && min <= 10) return `${min} دقائق`;
    return `${min} دقيقة`;
  }

  function alarmTimingDesc(alarm) {
    const pName = prayerName(alarm.prayer);
    if (alarm.timingMode === 'AT' || !alarm.minutesOffset) return `عند أذان ${pName}`;
    if (alarm.timingMode === 'BEFORE') return `قبل ${pName} بـ ${formatMinutesAr(alarm.minutesOffset)}`;
    return `بعد ${pName} بـ ${formatMinutesAr(alarm.minutesOffset)}`;
  }

  function signedOffsetMinutes(alarm) {
    if (alarm.timingMode === 'BEFORE') return -(alarm.minutesOffset || 0);
    if (alarm.timingMode === 'AFTER') return alarm.minutesOffset || 0;
    return 0;
  }

  function computeNextAlarmTrigger(alarm, settings, nowMs) {
    if (!alarm.enabled || !alarm.repeatDays || !alarm.repeatDays.length) return null;
    const offsetMs = signedOffsetMinutes(alarm) * 60000;
    const base = new Date(nowMs);
    for (let shift = 0; shift <= 8; shift++) {
      const d = new Date(base.getFullYear(), base.getMonth(), base.getDate() + shift);
      if (!alarm.repeatDays.includes(d.getDay())) continue;
      const daily = calculateForDate(d.getFullYear(), d.getMonth() + 1, d.getDate(), settings);
      const trigger = daily.times[alarm.prayer] + offsetMs;
      if (trigger > nowMs + 3000) return trigger;
    }
    return null;
  }

  function qiblaInfo(lat, lng) {
    const KAABA_LAT = 21.422487, KAABA_LNG = 39.826206;
    const lat1 = dtr(lat), lat2 = dtr(KAABA_LAT), dLon = dtr(KAABA_LNG - lng);
    const bearing = (rtd(Math.atan2(Math.sin(dLon), Math.cos(lat1) * Math.tan(lat2) - Math.sin(lat1) * Math.cos(dLon))) + 360) % 360;
    const dLat = dtr(KAABA_LAT - lat);
    const a = Math.sin(dLat / 2) ** 2 + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) ** 2;
    const distanceKm = 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    let dir = 'الشمال';
    if (bearing >= 22.5 && bearing < 67.5) dir = 'الشمال الشرقي';
    else if (bearing >= 67.5 && bearing < 112.5) dir = 'الشرق';
    else if (bearing >= 112.5 && bearing < 157.5) dir = 'الجنوب الشرقي';
    else if (bearing >= 157.5 && bearing < 202.5) dir = 'الجنوب';
    else if (bearing >= 202.5 && bearing < 247.5) dir = 'الجنوب الغربي';
    else if (bearing >= 247.5 && bearing < 292.5) dir = 'الغرب';
    else if (bearing >= 292.5 && bearing < 337.5) dir = 'الشمال الغربي';
    return { bearing, distanceKm, cardinalAr: dir };
  }

  function defaultSettings() {
    return {
      cityName: 'القاهرة',
      countryName: 'مصر',
      lat: 30.0444,
      lng: 31.2357,
      method: 'EGYPT',
      madhhab: 'SHAFI',
      use24h: false,
      hijriOffset: 0,
      manualOffsets: { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
      autoStart: false,
      autoMute: {
        enabled: false,
        delayMinutes: 2,
        durationMinutes: 15,
        prayers: ['fajr', 'dhuhr', 'asr', 'maghrib', 'isha']
      },
      widget: {
        showSmall: true,
        showLarge: false,
        theme: 'EMERALD',
        opacity: 0.9,
        scale: 1.0,
        accentHex: '#F0C96D',
        alwaysOnTop: true,
        locked: false,
        showHijri: true,
        showCity: true,
        showSunrise: true,
        use24h: false,
        smallPos: null,
        largePos: null
      }
    };
  }

  function defaultAlarms() {
    const allDays = [0, 1, 2, 3, 4, 5, 6];
    return [
      { id: 'adhan_fajr', label: 'أذان الفجر', prayer: 'fajr', timingMode: 'AT', minutesOffset: 0, enabled: true, repeatDays: allDays, snoozeMinutes: 10, tone: 'ADHAN_MELODY', customAudioPath: '' },
      { id: 'pre_fajr', label: 'الاستيقاظ قبل الفجر', prayer: 'fajr', timingMode: 'BEFORE', minutesOffset: 20, enabled: true, repeatDays: allDays, snoozeMinutes: 5, tone: 'SOFT_BELL', customAudioPath: '' },
      { id: 'adhan_dhuhr', label: 'أذان الظهر', prayer: 'dhuhr', timingMode: 'AT', minutesOffset: 0, enabled: true, repeatDays: allDays, snoozeMinutes: 10, tone: 'ADHAN_MELODY', customAudioPath: '' },
      { id: 'post_dhuhr', label: 'أذكار بعد الظهر', prayer: 'dhuhr', timingMode: 'AFTER', minutesOffset: 10, enabled: false, repeatDays: allDays, snoozeMinutes: 5, tone: 'TAKBEER_CHIME', customAudioPath: '' },
      { id: 'adhan_asr', label: 'أذان العصر', prayer: 'asr', timingMode: 'AT', minutesOffset: 0, enabled: true, repeatDays: allDays, snoozeMinutes: 10, tone: 'ADHAN_MELODY', customAudioPath: '' },
      { id: 'adhan_maghrib', label: 'أذان المغرب', prayer: 'maghrib', timingMode: 'AT', minutesOffset: 0, enabled: true, repeatDays: allDays, snoozeMinutes: 10, tone: 'ADHAN_MELODY', customAudioPath: '' },
      { id: 'adhan_isha', label: 'أذان العشاء', prayer: 'isha', timingMode: 'AT', minutesOffset: 0, enabled: true, repeatDays: allDays, snoozeMinutes: 10, tone: 'ADHAN_MELODY', customAudioPath: '' }
    ];
  }

  return {
    PRAYERS, OBLIGATORY_KEYS, METHODS, TONES, CITIES,
    DAYS_FULL, DAYS_SHORT, DAYS_ORDER,
    ADHKAR_MORNING, ADHKAR_EVENING, TASBEEH_PHRASES,
    calculateForDate, findNextPrayer, prayerName,
    getHijriDate, formatGregorianAr, formatClock, formatClockShort,
    formatCountdown, formatMinutesAr, alarmTimingDesc, signedOffsetMinutes,
    computeNextAlarmTrigger, qiblaInfo, defaultSettings, defaultAlarms
  };
});
