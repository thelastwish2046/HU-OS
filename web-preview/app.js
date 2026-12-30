(() => {
  const IRAQI_CITIES = [
    { id: 'Baghdad', en: 'Baghdad', ar: 'بغداد', lat: 33.3152, lon: 44.3661 },
    { id: 'Basra', en: 'Basra', ar: 'البصرة', lat: 30.5085, lon: 47.7804 },
    { id: 'Mosul', en: 'Mosul', ar: 'الموصل', lat: 36.3489, lon: 43.1577 },
    { id: 'Erbil', en: 'Erbil', ar: 'أربيل', lat: 36.1911, lon: 44.0092 },
    { id: 'Kirkuk', en: 'Kirkuk', ar: 'كركوك', lat: 35.4681, lon: 44.3922 },
    { id: 'Sulaymaniyah', en: 'Sulaymaniyah', ar: 'السليمانية', lat: 35.565, lon: 45.4329 },
    { id: 'Najaf', en: 'Najaf', ar: 'النجف', lat: 32.0, lon: 44.336 },
    { id: 'Karbala', en: 'Karbala', ar: 'كربلاء', lat: 32.616, lon: 44.0249 },
    { id: 'Ramadi', en: 'Ramadi', ar: 'الرمادي', lat: 33.4258, lon: 43.2992 },
    { id: 'Fallujah', en: 'Fallujah', ar: 'الفلوجة', lat: 33.3491, lon: 43.7859 },
    { id: 'Tikrit', en: 'Tikrit', ar: 'تكريت', lat: 34.6158, lon: 43.6786 },
    { id: 'Hillah', en: 'Hillah', ar: 'الحلة', lat: 32.4723, lon: 44.4211 },
    { id: 'Baqubah', en: 'Baqubah', ar: 'بعقوبة', lat: 33.7481, lon: 44.6436 },
    { id: 'Nasiriyah', en: 'Nasiriyah', ar: 'الناصرية', lat: 31.0439, lon: 46.2573 },
    { id: 'Amarah', en: 'Amarah', ar: 'العمارة', lat: 31.8359, lon: 47.1448 },
    { id: 'Kut', en: 'Kut', ar: 'الكوت', lat: 32.5128, lon: 45.8182 },
    { id: 'Samawah', en: 'Samawah', ar: 'السماوة', lat: 31.3189, lon: 45.2806 },
    { id: 'Duhok', en: 'Duhok', ar: 'دهوك', lat: 36.8669, lon: 42.9503 },
  ];

  const state = {
    clock24Hour: true,
    wirelessMode: 'Native Wi-Fi',
    usbAutoConnect: true,
    videoCodec: 'H.264',
    ambientDimmer: false,
    athanCityId: localStorage.getItem('hl_athan_city') || 'Baghdad',
    athanOffset: Number(localStorage.getItem('hl_athan_offset') || 0),
    athanChime: true,
    athanSchedule: null,
    showingCityPicker: false,
    usbConnected: false,
    wifiEnabled: true,
    btEnabled: true,
    connectingProtocol: null,
    activeSession: null,
    viewingProjection: false,
    connectTimers: [],
    playing: true,
    trackIndex: 0,
    progressPct: 36,
    isDefaultOs: false,
    loggedOutOs: false,
    lastMinuteKey: -1,
    mapRafId: null,
    activeWifiSsid: 'Car Hotspot 5G',
    tvQuality: 'SD',
    tvPlaying: false,
    tvChannelIdx: 0,
    btNearbyFound: false,
  };

  const wifiNetworks = [
    { ssid: 'Car Hotspot 5G', band: '5 GHz', secure: true },
    { ssid: 'iPhone Hotspot', band: '5 GHz', secure: true },
    { ssid: 'Home_Fiber_5G', band: '5 GHz', secure: true },
  ];

  const tvChannels = [
    { name: 'Al-Iraqiya', ar: 'العراقية', show: 'Baghdad Evening News & Sports' },
    { name: 'Al-Sharqiya', ar: 'الشرقية', show: 'Live Cultural & News Desk' },
    { name: 'Dijlah TV', ar: 'دجلة', show: 'Iraq Today Live' },
    { name: 'Al-Sumaria', ar: 'السومرية', show: 'Prime Time Iraq' },
    { name: 'MBC Iraq', ar: 'MBC العراق', show: 'Evening Variety Show' },
  ];

  const tracks = [
    { title: 'Midnight Drive', artist: 'Synthwave Horizon' },
    { title: 'Nightfall Cruiser', artist: 'Pacific Coast FM' },
    { title: 'Neon Expressway', artist: 'Analog Pulse' },
  ];

  const pairedPhones = [
    { name: 'Pixel 9 Pro', mac: 'A4:5E:60:C1:88:12', connected: true },
    { name: 'Galaxy S25 Ultra', mac: 'D8:3B:BF:90:41:09', connected: false },
  ];

  const el = {
    bezel: document.getElementById('headunitBezel'),
    simUsbBtn: document.getElementById('simUsbBtn'),
    chipUsb: document.getElementById('chipUsb'),
    chipWifi: document.getElementById('chipWifi'),
    chipBt: document.getElementById('chipBt'),
    btnSettings: document.getElementById('btnSettings'),
    btnRailWifi: document.getElementById('btnRailWifi'),
    btnRailBt: document.getElementById('btnRailBt'),
    btnRailTv: document.getElementById('btnRailTv'),
    wifiOverlay: document.getElementById('wifiOverlay'),
    wifiSheetStatus: document.getElementById('wifiSheetStatus'),
    wifiNetworkList: document.getElementById('wifiNetworkList'),
    btnCloseWifi: document.getElementById('btnCloseWifi'),
    btnWifiToggle: document.getElementById('btnWifiToggle'),
    btnWifiScan: document.getElementById('btnWifiScan'),
    btOverlay: document.getElementById('btOverlay'),
    btSheetStatus: document.getElementById('btSheetStatus'),
    btDeviceList: document.getElementById('btDeviceList'),
    btnCloseBt: document.getElementById('btnCloseBt'),
    btnBtScan: document.getElementById('btnBtScan'),
    btnBtToggle: document.getElementById('btnBtToggle'),
    tvOverlay: document.getElementById('tvOverlay'),
    btnCloseTv: document.getElementById('btnCloseTv'),
    btnTvCloseCancel: document.getElementById('btnTvCloseCancel'),
    btnTvSd: document.getElementById('btnTvSd'),
    btnTvHd: document.getElementById('btnTvHd'),
    btnTvPlay: document.getElementById('btnTvPlay'),
    tvPlayerView: document.getElementById('tvPlayerView'),
    tvActiveChannel: document.getElementById('tvActiveChannel'),
    tvLiveQualityBadge: document.getElementById('tvLiveQualityBadge'),
    tvChannelLogo: document.getElementById('tvChannelLogo'),
    tvProgramTitle: document.getElementById('tvProgramTitle'),
    tvProgramMeta: document.getElementById('tvProgramMeta'),
    tvChannelStrip: document.getElementById('tvChannelStrip'),
    tvReturnClockBtn: document.getElementById('tvReturnClockBtn'),
    tvSwitchSd: document.getElementById('tvSwitchSd'),
    tvSwitchHd: document.getElementById('tvSwitchHd'),
    tvDataEst: document.getElementById('tvDataEst'),
    tvStopBtn: document.getElementById('tvStopBtn'),
    clockTapArea: document.getElementById('clockTapArea'),
    clockHours: document.getElementById('clockHours'),
    clockMinutes: document.getElementById('clockMinutes'),
    clockAmPm: document.getElementById('clockAmPm'),
    clockDate: document.getElementById('clockDate'),
    btnAthanCard: document.getElementById('btnAthanCard'),
    athanPrayerName: document.getElementById('athanPrayerName'),
    athanPrayerTime: document.getElementById('athanPrayerTime'),
    athanCountdown: document.getElementById('athanCountdown'),
    athanCityMeta: document.getElementById('athanCityMeta'),
    athanOverlay: document.getElementById('athanOverlay'),
    athanSheetTitle: document.getElementById('athanSheetTitle'),
    athanSheetSource: document.getElementById('athanSheetSource'),
    athanListContainer: document.getElementById('athanListContainer'),
    btnCloseAthan: document.getElementById('btnCloseAthan'),
    btnAthanChangeCity: document.getElementById('btnAthanChangeCity'),
    btnAthanRefresh: document.getElementById('btnAthanRefresh'),
    statusDot: document.getElementById('statusDot'),
    statusSpinner: document.getElementById('statusSpinner'),
    statusText: document.getElementById('statusText'),
    statusCancel: document.getElementById('statusCancel'),
    statusDisconnect: document.getElementById('statusDisconnect'),
    btnAndroidAuto: document.getElementById('btnAndroidAuto'),
    btnCarPlay: document.getElementById('btnCarPlay'),
    btnAaInfo: document.getElementById('btnAaInfo'),
    btnCpInfo: document.getElementById('btnCpInfo'),
    aaSubtitle: document.getElementById('aaSubtitle'),
    aaBadge: document.getElementById('aaBadge'),
    cpSubtitle: document.getElementById('cpSubtitle'),
    cpBadge: document.getElementById('cpBadge'),
    aaProjectionView: document.getElementById('aaProjectionView'),
    cpProjectionView: document.getElementById('cpProjectionView'),
    aaTaskbarClock: document.getElementById('aaTaskbarClock'),
    cpSidebarClock: document.getElementById('cpSidebarClock'),
    stockOsClock: document.getElementById('stockOsClock'),
    aaStreamSpecs: document.getElementById('aaStreamSpecs'),
    cpStreamSpecs: document.getElementById('cpStreamSpecs'),
    aaReturnClockBtn: document.getElementById('aaReturnClockBtn'),
    cpReturnClockBtn: document.getElementById('cpReturnClockBtn'),
    aaDisconnectBtn: document.getElementById('aaDisconnectBtn'),
    cpDisconnectBtn: document.getElementById('cpDisconnectBtn'),
    guideOverlay: document.getElementById('guideOverlay'),
    guideTitle: document.getElementById('guideTitle'),
    guideBody: document.getElementById('guideBody'),
    btnCloseGuide: document.getElementById('btnCloseGuide'),
    btnGuidePrimary: document.getElementById('btnGuidePrimary'),
    btnGuideSecondary: document.getElementById('btnGuideSecondary'),
    pickerOverlay: document.getElementById('pickerOverlay'),
    pickerDeviceList: document.getElementById('pickerDeviceList'),
    btnClosePicker: document.getElementById('btnClosePicker'),
    btnPickerGuide: document.getElementById('btnPickerGuide'),
    btnPickerUseServer: document.getElementById('btnPickerUseServer'),
    settingsOverlay: document.getElementById('settingsOverlay'),
    btnCloseSettings: document.getElementById('btnCloseSettings'),
    dimmerScrim: document.getElementById('dimmerScrim'),
    rowClockFormat: document.getElementById('rowClockFormat'),
    rowDimmer: document.getElementById('rowDimmer'),
    rowAthanCity: document.getElementById('rowAthanCity'),
    rowAthanOffset: document.getElementById('rowAthanOffset'),
    rowAthanChime: document.getElementById('rowAthanChime'),
    rowWirelessMode: document.getElementById('rowWirelessMode'),
    rowUsbAuto: document.getElementById('rowUsbAuto'),
    rowVideoCodec: document.getElementById('rowVideoCodec'),
    valClockFormat: document.getElementById('valClockFormat'),
    valDimmer: document.getElementById('valDimmer'),
    valAthanCity: document.getElementById('valAthanCity'),
    valAthanOffset: document.getElementById('valAthanOffset'),
    valAthanChime: document.getElementById('valAthanChime'),
    valWirelessMode: document.getElementById('valWirelessMode'),
    valUsbAuto: document.getElementById('valUsbAuto'),
    valVideoCodec: document.getElementById('valVideoCodec'),
    btnSetDefaultOs: document.getElementById('btnSetDefaultOs'),
    btnLogoutOs: document.getElementById('btnLogoutOs'),
    stockOsView: document.getElementById('stockOsView'),
    relaunchHeadunitBtn: document.getElementById('relaunchHeadunitBtn'),
    openSpecsBtn: document.getElementById('openSpecsBtn'),
    specsModal: document.getElementById('specsModal'),
    closeSpecsBtn: document.getElementById('closeSpecsBtn'),
    aaTrackTitle: document.getElementById('aaTrackTitle'),
    aaTrackArtist: document.getElementById('aaTrackArtist'),
    cpTrackTitle: document.getElementById('cpTrackTitle'),
    cpTrackArtist: document.getElementById('cpTrackArtist'),
    aaProgress: document.getElementById('aaProgress'),
    cpProgress: document.getElementById('cpProgress'),
    aaPlayBtn: document.getElementById('aaPlayBtn'),
    cpPlayBtn: document.getElementById('cpPlayBtn'),
  };

  // ==============================================================
  // IRAQI SUNNI ENDOWMENT (الوقف السني العراقي) ATHAN ENGINE
  // Monthly AlAdhan (method=3, Fajr 18°/Isha 17°) + offline fallback
  // ==============================================================
  const d2r = Math.PI / 180;
  const r2d = 180 / Math.PI;
  const fixAngle = (a) => a - 360 * Math.floor(a / 360);
  const fixHour = (h) => h - 24 * Math.floor(h / 24);
  const getCity = (id) => IRAQI_CITIES.find((c) => c.id === id) || IRAQI_CITIES[0];

  function sunAngleTime(angleDeg, lat, decl) {
    const num = -Math.sin(angleDeg * d2r) - Math.sin(lat * d2r) * Math.sin(decl * d2r);
    const den = Math.cos(lat * d2r) * Math.cos(decl * d2r);
    const ratio = Math.max(-1, Math.min(1, num / den));
    return (Math.acos(ratio) * r2d) / 15;
  }

  function computeOfflineSchedule(city, dateObj, offsetMin) {
    let y = dateObj.getFullYear();
    let m = dateObj.getMonth() + 1;
    const day = dateObj.getDate();
    if (m <= 2) { y -= 1; m += 12; }
    const a = Math.floor(y / 100);
    const b = 2 - a + Math.floor(a / 4);
    const jd = Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524.5;
    const d = jd - 2451545.0;
    const g = fixAngle(357.529 + 0.98560028 * d);
    const q = fixAngle(280.459 + 0.98564736 * d);
    const l = fixAngle(q + 1.915 * Math.sin(g * d2r) + 0.02 * Math.sin(2 * g * d2r));
    const e = 23.439 - 0.00000036 * d;
    const ra = (Math.atan2(Math.cos(e * d2r) * Math.sin(l * d2r), Math.cos(l * d2r)) * r2d) / 15;
    const decl = Math.asin(Math.sin(e * d2r) * Math.sin(l * d2r)) * r2d;
    const eqTime = q / 15 - fixHour(ra);

    const dhuhr = fixHour(12 + 3 - city.lon / 15 - eqTime);
    const sunrise = dhuhr - sunAngleTime(0.833, city.lat, decl);
    const maghrib = dhuhr + sunAngleTime(0.833, city.lat, decl);
    const fajr = dhuhr - sunAngleTime(18.0, city.lat, decl);
    const isha = dhuhr + sunAngleTime(17.0, city.lat, decl);
    const asrAngle = -Math.atan(1 / (1 + Math.tan(Math.abs(city.lat - decl) * d2r))) * r2d;
    const asr = dhuhr + sunAngleTime(asrAngle, city.lat, decl);

    const toMin = (h) => (((Math.floor(h * 60) + offsetMin) % 1440) + 1440) % 1440;
    return {
      city,
      fromOnline: false,
      entries: [
        { key: 'Fajr', en: 'Fajr', ar: 'الفجر', min: toMin(fajr), isAthan: true },
        { key: 'Sunrise', en: 'Sunrise', ar: 'الشروق', min: toMin(sunrise), isAthan: false },
        { key: 'Dhuhr', en: 'Dhuhr', ar: 'الظهر', min: toMin(dhuhr), isAthan: true },
        { key: 'Asr', en: 'Asr', ar: 'العصر', min: toMin(asr), isAthan: true },
        { key: 'Maghrib', en: 'Maghrib', ar: 'المغرب', min: toMin(maghrib), isAthan: true },
        { key: 'Isha', en: 'Isha', ar: 'العشاء', min: toMin(isha), isAthan: true },
      ],
    };
  }

  function parseHm(raw, offsetMin) {
    const clean = String(raw || '00:00').split(' ')[0];
    const [h, m] = clean.split(':').map(Number);
    return ((((h || 0) * 60 + (m || 0) + offsetMin) % 1440) + 1440) % 1440;
  }

  function readCachedSchedule(city, dateObj, offsetMin) {
    const key = `hl_athan_${city.id}_${dateObj.getFullYear()}_${dateObj.getMonth() + 1}`;
    try {
      const raw = localStorage.getItem(key);
      if (!raw) return null;
      const map = JSON.parse(raw);
      const packed = map[String(dateObj.getDate())];
      if (!packed) return null;
      const p = packed.split(',');
      return {
        city,
        fromOnline: true,
        entries: [
          { key: 'Fajr', en: 'Fajr', ar: 'الفجر', min: parseHm(p[0], offsetMin), isAthan: true },
          { key: 'Sunrise', en: 'Sunrise', ar: 'الشروق', min: parseHm(p[1], offsetMin), isAthan: false },
          { key: 'Dhuhr', en: 'Dhuhr', ar: 'الظهر', min: parseHm(p[2], offsetMin), isAthan: true },
          { key: 'Asr', en: 'Asr', ar: 'العصر', min: parseHm(p[3], offsetMin), isAthan: true },
          { key: 'Maghrib', en: 'Maghrib', ar: 'المغرب', min: parseHm(p[4], offsetMin), isAthan: true },
          { key: 'Isha', en: 'Isha', ar: 'العشاء', min: parseHm(p[5], offsetMin), isAthan: true },
        ],
      };
    } catch {
      return null;
    }
  }

  async function loadAthanSchedule(forceNetwork = false) {
    const city = getCity(state.athanCityId);
    const now = new Date();
    state.athanSchedule = readCachedSchedule(city, now, state.athanOffset)
      || computeOfflineSchedule(city, now, state.athanOffset);
    updateAthanDisplay();
    if (!el.athanOverlay.classList.contains('hidden')) renderAthanSheet();

    const cacheKey = `hl_athan_${city.id}_${now.getFullYear()}_${now.getMonth() + 1}`;
    if (!forceNetwork && localStorage.getItem(cacheKey)) return;

    try {
      const y = now.getFullYear();
      const m = now.getMonth() + 1;
      const url = `https://api.aladhan.com/v1/calendarByCity/${y}/${m}?city=${encodeURIComponent(city.en)}&country=Iraq&method=3&school=0`;
      const res = await fetch(url);
      if (!res.ok) return;
      const json = await res.json();
      if (json.code !== 200 || !Array.isArray(json.data)) return;
      const compact = {};
      json.data.forEach((item, idx) => {
        const t = item.timings || {};
        const dNum = Number(item.date?.gregorian?.day) || (idx + 1);
        compact[String(dNum)] = ['Fajr', 'Sunrise', 'Dhuhr', 'Asr', 'Maghrib', 'Isha']
          .map((k) => String(t[k] || '00:00').split(' ')[0])
          .join(',');
      });
      localStorage.setItem(cacheKey, JSON.stringify(compact));
      state.athanSchedule = readCachedSchedule(city, now, state.athanOffset) || state.athanSchedule;
      updateAthanDisplay();
      if (!el.athanOverlay.classList.contains('hidden')) renderAthanSheet();
    } catch {
      // Seamlessly stay on built-in offline Iraqi Sunni Endowment calculation
    }
  }

  function formatMinutes(minOfDay, use24) {
    const norm = ((minOfDay % 1440) + 1440) % 1440;
    const h24 = Math.floor(norm / 60);
    const m = String(norm % 60).padStart(2, '0');
    if (use24) return `${String(h24).padStart(2, '0')}:${m}`;
    const suffix = h24 >= 12 ? 'PM' : 'AM';
    const h12 = h24 % 12 || 12;
    return `${h12}:${m} ${suffix}`;
  }

  function formatCountdown(rem) {
    if (rem <= 0) return 'Now';
    const h = Math.floor(rem / 60);
    const m = rem % 60;
    if (h > 0 && m > 0) return `in ${h}h ${m}m`;
    if (h > 0) return `in ${h}h`;
    return `in ${m}m`;
  }

  function findNextPrayer(schedule) {
    const now = new Date();
    const nowMin = now.getHours() * 60 + now.getMinutes();
    const athans = schedule.entries.filter((e) => e.isAthan);
    for (const e of athans) {
      if (e.min > nowMin) return { entry: e, rem: e.min - nowMin };
    }
    return { entry: athans[0], rem: (1440 - nowMin) + athans[0].min };
  }

  function updateAthanDisplay() {
    if (!state.athanSchedule) return;
    const { entry, rem } = findNextPrayer(state.athanSchedule);
    el.athanPrayerName.textContent = `${entry.ar} · ${entry.en}`;
    el.athanPrayerTime.textContent = formatMinutes(entry.min, state.clock24Hour);
    el.athanCountdown.textContent = formatCountdown(rem);
    el.athanCityMeta.textContent = `${state.athanSchedule.city.en} · ${state.athanSchedule.city.ar}`;
  }

  function renderAthanSheet() {
    const sched = state.athanSchedule;
    if (!sched) return;
    el.athanListContainer.innerHTML = '';

    if (state.showingCityPicker) {
      el.athanSheetTitle.textContent = 'Select Iraqi City';
      el.athanSheetSource.textContent = 'الوقف السني العراقي · Fajr 18° · Isha 17°';
      el.btnAthanChangeCity.textContent = 'View Prayer Times';
      IRAQI_CITIES.forEach((c) => {
        const btn = document.createElement('button');
        const active = c.id === state.athanCityId;
        btn.className = `athan-row athan-city-row${active ? ' is-next' : ''}`;
        btn.innerHTML = `<strong>${c.en} · ${c.ar}</strong><span class="athan-row-time">${active ? 'ACTIVE' : ''}</span>`;
        btn.addEventListener('click', () => {
          state.athanCityId = c.id;
          localStorage.setItem('hl_athan_city', c.id);
          state.showingCityPicker = false;
          render();
          loadAthanSchedule(false);
        });
        el.athanListContainer.appendChild(btn);
      });
      return;
    }

    el.athanSheetTitle.textContent = `${sched.city.en} · ${sched.city.ar}`;
    const tag = sched.fromOnline ? 'Online Cached' : 'Offline Precision';
    const offTag = state.athanOffset === 0 ? '' : ` · ${state.athanOffset > 0 ? '+' : ''}${state.athanOffset}m`;
    el.athanSheetSource.textContent = `الوقف السني العراقي · ${tag}${offTag}`;
    el.btnAthanChangeCity.textContent = 'Change City';

    const nextKey = findNextPrayer(sched).entry.key;
    sched.entries.forEach((e) => {
      const row = document.createElement('div');
      row.className = `athan-row${e.key === nextKey ? ' is-next' : ''}`;
      row.innerHTML = `<strong>${e.ar} · ${e.en}</strong><span class="athan-row-time">${formatMinutes(e.min, state.clock24Hour)}</span>`;
      el.athanListContainer.appendChild(row);
    });
  }

  // ==============================================================
  // DIFF-GUARDED MINUTE CLOCK (0 DOM THRASHING)
  // ==============================================================
  function updateClock(force = false) {
    const now = new Date();
    const minuteKey = Math.floor(now.getTime() / 60000) * 2 + (state.clock24Hour ? 1 : 0);
    if (!force && minuteKey === state.lastMinuteKey) return;
    state.lastMinuteKey = minuteKey;

    let hours = now.getHours();
    const minutes = String(now.getMinutes()).padStart(2, '0');
    let ampm = '';
    if (!state.clock24Hour) {
      ampm = hours >= 12 ? 'PM' : 'AM';
      hours = hours % 12 || 12;
    }
    const hh = String(hours).padStart(2, '0');

    el.clockHours.textContent = hh;
    el.clockMinutes.textContent = minutes;
    el.clockAmPm.textContent = ampm;
    el.clockAmPm.style.display = state.clock24Hour ? 'none' : 'inline';
    el.clockDate.textContent = now.toLocaleDateString(undefined, { weekday: 'long', month: 'long', day: 'numeric' });

    const compact = `${hh}:${minutes}`;
    el.aaTaskbarClock.textContent = compact;
    el.cpSidebarClock.textContent = compact;
    el.stockOsClock.textContent = compact;
    updateAthanDisplay();
  }

  // ==============================================================
  // CONNECTION STATE MACHINE
  // ==============================================================
  function clearConnectTimers() {
    state.connectTimers.forEach((id) => clearTimeout(id));
    state.connectTimers = [];
  }

  function startConnection(protocol) {
    if (state.activeSession === protocol) {
      state.viewingProjection = true;
      render();
      return;
    }
    clearConnectTimers();
    state.activeSession = null;
    state.viewingProjection = false;
    state.connectingProtocol = protocol;

    const isAA = protocol === 'aa';
    const transport = state.usbConnected ? 'USB' : state.wirelessMode;
    const steps = isAA
      ? [
          `Scanning ${transport} for Android Auto…`,
          state.usbConnected ? 'Switching phone to AOAP Accessory Mode…' : 'Establishing 5 GHz Wi-Fi Direct tunnel…',
          `TLS 1.2 Handshake · Starting ${state.videoCodec} Hardware Codec…`,
        ]
      : [
          state.usbConnected ? 'Detecting iPhone / CarPlay USB link…' : 'Starting Wireless Apple CarPlay listener…',
          'iAP2 Identification & AirPlay Pair-Verify…',
          `Opening 60 FPS ${state.videoCodec} CarPlay Stream…`,
        ];

    el.statusText.textContent = steps[0];
    render();

    state.connectTimers.push(
      setTimeout(() => { el.statusText.textContent = steps[1]; }, 650),
      setTimeout(() => { el.statusText.textContent = steps[2]; }, 1300),
      setTimeout(() => {
        state.connectingProtocol = null;
        state.activeSession = protocol;
        state.viewingProjection = true;
        render();
      }, 1950)
    );
  }

  function cancelConnection() {
    clearConnectTimers();
    state.connectingProtocol = null;
    render();
  }

  function disconnectSession() {
    clearConnectTimers();
    state.connectingProtocol = null;
    state.activeSession = null;
    state.viewingProjection = false;
    render();
  }

  function toggleUsbSimulation() {
    state.usbConnected = !state.usbConnected;
    render();
    if (state.usbConnected && state.usbAutoConnect && !state.activeSession && !state.connectingProtocol) {
      startConnection('aa');
    }
  }

  // ==============================================================
  // RENDER UI + ON-DEMAND PROJECTION MAP LOOP (0% IDLE CPU!)
  // ==============================================================
  let roadOffset = 0;
  function drawMap(canvasId, routeColor) {
    const canvas = document.getElementById(canvasId);
    if (!canvas || canvas.offsetParent === null) return;
    const rect = canvas.getBoundingClientRect();
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const w = Math.max(1, Math.floor(rect.width * dpr));
    const h = Math.max(1, Math.floor(rect.height * dpr));
    if (canvas.width !== w || canvas.height !== h) { canvas.width = w; canvas.height = h; }
    const ctx = canvas.getContext('2d');
    ctx.save();
    ctx.scale(dpr, dpr);
    const cw = rect.width;
    const ch = rect.height;

    ctx.fillStyle = '#0d1523';
    ctx.fillRect(0, 0, cw, ch);

    ctx.strokeStyle = 'rgba(148, 163, 184, 0.08)';
    ctx.lineWidth = 1;
    const spacing = 46;
    const offset = roadOffset % spacing;
    for (let x = -spacing; x < cw + spacing; x += spacing) { ctx.beginPath(); ctx.moveTo(x, 0); ctx.lineTo(x, ch); ctx.stroke(); }
    for (let y = offset - spacing; y < ch + spacing; y += spacing) { ctx.beginPath(); ctx.moveTo(0, y); ctx.lineTo(cw, y); ctx.stroke(); }

    const cx = cw * 0.52;
    ctx.strokeStyle = routeColor;
    ctx.lineWidth = 10;
    ctx.lineCap = 'round';
    ctx.shadowColor = routeColor;
    ctx.shadowBlur = 16;
    ctx.beginPath();
    ctx.moveTo(cx, ch + 10);
    ctx.quadraticCurveTo(cx - 10, ch * 0.58, cx + 26, ch * 0.34);
    ctx.lineTo(cx + 88, -10);
    ctx.stroke();
    ctx.shadowBlur = 0;

    const py = ch * 0.68;
    ctx.fillStyle = '#fff';
    ctx.beginPath();
    ctx.moveTo(cx, py - 15);
    ctx.lineTo(cx + 12, py + 12);
    ctx.lineTo(cx, py + 6);
    ctx.lineTo(cx - 12, py + 12);
    ctx.closePath();
    ctx.fill();
    ctx.restore();
  }

  function mapFrameLoop() {
    if (!state.viewingProjection) {
      state.mapRafId = null;
      return;
    }
    roadOffset += 0.85;
    if (state.activeSession === 'aa') drawMap('aaMapCanvas', '#34d399');
    if (state.activeSession === 'cp') drawMap('cpMapCanvas', '#38bdf8');
    state.mapRafId = requestAnimationFrame(mapFrameLoop);
  }

  function syncMapAnimationLoop() {
    if (state.viewingProjection && !state.mapRafId) {
      state.mapRafId = requestAnimationFrame(mapFrameLoop);
    } else if (!state.viewingProjection && state.mapRafId) {
      cancelAnimationFrame(state.mapRafId);
      state.mapRafId = null;
    }
  }

  function render() {
    const city = getCity(state.athanCityId);
    el.simUsbBtn.classList.toggle('active', state.usbConnected);
    el.chipUsb.classList.toggle('active-usb', state.usbConnected);
    el.chipWifi.classList.toggle('active-wifi', state.wifiEnabled);
    el.chipBt.classList.toggle('active-bt', state.btEnabled);
    el.btnRailWifi.classList.toggle('is-off', !state.wifiEnabled);
    el.btnRailBt.classList.toggle('is-off', !state.btEnabled);
    el.tvPlayerView.classList.toggle('hidden', !state.tvPlaying);
    el.btnTvSd.classList.toggle('active', state.tvQuality === 'SD');
    el.btnTvHd.classList.toggle('active', state.tvQuality === 'HD');
    el.btnTvPlay.textContent = `PLAY (${state.tvQuality})`;
    el.btnTvPlay.className = `guide-btn ${state.tvQuality === 'HD' ? 'guide-btn-cp' : 'guide-btn-aa'}`;
    renderTvPlayerUi();

    el.valClockFormat.textContent = state.clock24Hour ? '24-Hour' : '12-Hour';
    el.valDimmer.textContent = state.ambientDimmer ? 'On' : 'Off';
    el.valAthanCity.textContent = `${city.en} · ${city.ar}`;
    el.valAthanOffset.textContent = state.athanOffset === 0 ? '0 min' : `${state.athanOffset > 0 ? '+' : ''}${state.athanOffset} min`;
    el.valAthanChime.textContent = state.athanChime ? 'On' : 'Off';
    el.valWirelessMode.textContent = state.wirelessMode;
    el.valUsbAuto.textContent = state.usbAutoConnect ? 'Enabled' : 'Manual';
    el.valVideoCodec.textContent = state.videoCodec === 'H.265' ? 'H.265 (HEVC)' : 'H.264 (Fastest)';
    el.dimmerScrim.classList.toggle('hidden', !state.ambientDimmer);

    el.aaStreamSpecs.textContent = `1280×720 · 60 fps · ${state.videoCodec} · ${state.usbConnected ? 'USB' : state.wirelessMode}`;
    el.cpStreamSpecs.textContent = `Native AirPlay CarPlay · 60 FPS ${state.videoCodec} · ${state.usbConnected ? 'USB' : '5 GHz Wi-Fi'}`;

    if (state.activeSession === 'aa') { el.aaSubtitle.textContent = 'Session Active · Tap to Resume'; el.aaBadge.textContent = 'RESUME'; }
    else if (state.connectingProtocol === 'aa') { el.aaSubtitle.textContent = 'Connecting…'; el.aaBadge.textContent = 'PAIRING'; }
    else if (state.usbConnected) { el.aaSubtitle.textContent = 'USB Device Ready'; el.aaBadge.textContent = 'LAUNCH'; }
    else { el.aaSubtitle.textContent = `USB · ${state.wirelessMode}`; el.aaBadge.textContent = 'CONNECT'; }

    if (state.activeSession === 'cp') { el.cpSubtitle.textContent = 'Session Active · Tap to Resume'; el.cpBadge.textContent = 'RESUME'; }
    else if (state.connectingProtocol === 'cp') { el.cpSubtitle.textContent = 'Connecting…'; el.cpBadge.textContent = 'PAIRING'; }
    else if (state.usbConnected) { el.cpSubtitle.textContent = 'USB Ready · Wireless Standby'; el.cpBadge.textContent = 'LAUNCH'; }
    else { el.cpSubtitle.textContent = 'USB · Wireless'; el.cpBadge.textContent = 'CONNECT'; }

    const connecting = state.connectingProtocol !== null;
    el.statusSpinner.classList.toggle('hidden', !connecting);
    el.statusCancel.classList.toggle('hidden', !connecting);
    el.statusDisconnect.classList.toggle('hidden', !state.activeSession || connecting);

    if (state.activeSession === 'aa') { el.statusText.textContent = 'Android Auto Connected'; el.statusText.style.color = '#34d399'; el.statusDot.style.background = '#34d399'; }
    else if (state.activeSession === 'cp') { el.statusText.textContent = 'Apple CarPlay Connected'; el.statusText.style.color = '#38bdf8'; el.statusDot.style.background = '#38bdf8'; }
    else if (connecting) { el.statusText.style.color = '#e2e8f0'; el.statusDot.style.background = state.connectingProtocol === 'aa' ? '#34d399' : '#38bdf8'; }
    else { el.statusText.textContent = state.usbConnected ? 'USB device detected — tap to connect' : 'Ready · Tap (!) on either card for setup steps'; el.statusText.style.color = '#94a3b8'; el.statusDot.style.background = '#34d399'; }

    el.aaProjectionView.classList.toggle('hidden', !(state.viewingProjection && state.activeSession === 'aa'));
    el.cpProjectionView.classList.toggle('hidden', !(state.viewingProjection && state.activeSession === 'cp'));
    syncMapAnimationLoop();

    el.btnSetDefaultOs.textContent = state.isDefaultOs ? 'DEFAULT OS ✓' : 'SET DEFAULT OS';
    el.btnSetDefaultOs.classList.toggle('is-default', state.isDefaultOs);
    el.stockOsView.classList.toggle('hidden', !state.loggedOutOs);

    const track = tracks[state.trackIndex];
    el.aaTrackTitle.textContent = track.title;
    el.aaTrackArtist.textContent = track.artist;
    el.cpTrackTitle.textContent = track.title;
    el.cpTrackArtist.textContent = track.artist;
    el.aaPlayBtn.textContent = state.playing ? '⏸' : '▶';
    el.cpPlayBtn.textContent = state.playing ? '⏸' : '▶';
  }

  // ==============================================================
  // (!) GUIDE & PHONE PICKER
  // ==============================================================
  let currentGuide = 'aa';
  function openGuide(protocol) {
    currentGuide = protocol;
    if (protocol === 'aa') {
      el.guideTitle.textContent = 'How to Link Android Auto';
      el.guideBody.innerHTML = `
        <p class="guide-note">Only install HU OS on this screen device — your phone just uses its built-in Android Auto.</p>
        <div class="guide-step"><strong>1. Wired USB (Fastest &amp; Most Reliable)</strong>Plug your Android phone into the headunit with a USB data cable, tap <b>Allow</b>, and tap <b>Android Auto</b>.</div>
        <div class="guide-step"><strong>2. Wireless — Native Wi-Fi (Car Headunit)</strong>Pair your phone to this unit in Bluetooth Settings, enable Wireless Android Auto on your phone, and pick your phone when tapping Android Auto.</div>
        <div class="guide-step"><strong>3. Wireless — Headunit Server (Phone / Tablet Testing)</strong>Join the same Wi-Fi/hotspot → on phone open <b>Android Auto → tap Version 10× → ⋮ → Start head unit server</b> → switch mode to <b>Headunit Server</b> below.</div>
      `;
      el.btnGuidePrimary.textContent = 'Open Phone Picker';
      el.btnGuideSecondary.textContent = state.wirelessMode === 'Headunit Server' ? 'Switch to Native Wi-Fi' : 'Use Headunit Server';
    } else {
      el.guideTitle.textContent = 'How to Link Apple CarPlay';
      el.guideBody.innerHTML = `
        <p class="guide-note">No app is needed on your iPhone — CarPlay connects directly to HU OS.</p>
        <div class="guide-step"><strong>1. Wired USB (Direct iPhone or Carlinkit Dongle)</strong>Unlock your iPhone and plug it in with a short USB data cable (or Carlinkit/CCPA dongle). Tap <b>Trust</b> and <b>Allow</b>, then tap <b>Apple CarPlay</b>.</div>
        <div class="guide-step"><strong>2. Wireless Apple CarPlay (5 GHz Wi-Fi)</strong>Turn ON Bluetooth &amp; 5 GHz Wi-Fi on both devices, pair your iPhone in Bluetooth Settings, and tap <b>Apple CarPlay</b> to start listening.</div>
      `;
      el.btnGuidePrimary.textContent = 'Test CarPlay Link';
      el.btnGuideSecondary.textContent = 'Open Settings';
    }
    el.guideOverlay.classList.remove('hidden');
  }

  function openPhonePicker() {
    el.pickerDeviceList.innerHTML = '';
    pairedPhones.forEach((p) => {
      const btn = document.createElement('button');
      btn.className = 'picker-row';
      btn.innerHTML = `<div><strong>${p.name}</strong><small class="${p.connected ? 'online' : ''}">${p.connected ? 'Bluetooth Connected' : 'Paired'} · ${p.mac}</small></div><span class="picker-wake">WAKE</span>`;
      btn.addEventListener('click', () => { el.pickerOverlay.classList.add('hidden'); startConnection('aa'); });
      el.pickerDeviceList.appendChild(btn);
    });
    el.pickerOverlay.classList.remove('hidden');
  }

  // ==============================================================
  // EVENT WIRING
  // ==============================================================
  el.btnAndroidAuto.addEventListener('click', () => {
    if (!state.usbConnected && !state.activeSession && state.wirelessMode === 'Native Wi-Fi') openPhonePicker();
    else startConnection('aa');
  });
  el.btnCarPlay.addEventListener('click', () => startConnection('cp'));
  el.btnAaInfo.addEventListener('click', (e) => { e.stopPropagation(); openGuide('aa'); });
  el.btnCpInfo.addEventListener('click', (e) => { e.stopPropagation(); openGuide('cp'); });

  // Athan card & modal
  el.btnAthanCard.addEventListener('click', () => {
    state.showingCityPicker = false;
    renderAthanSheet();
    el.athanOverlay.classList.remove('hidden');
  });
  el.btnCloseAthan.addEventListener('click', () => el.athanOverlay.classList.add('hidden'));
  el.athanOverlay.addEventListener('click', (e) => { if (e.target === el.athanOverlay) el.athanOverlay.classList.add('hidden'); });
  el.btnAthanChangeCity.addEventListener('click', () => { state.showingCityPicker = !state.showingCityPicker; renderAthanSheet(); });
  el.btnAthanRefresh.addEventListener('click', () => loadAthanSchedule(true));

  // ==============================================================
  // RIGHT RAIL: WI-FI PANEL, BLUETOOTH SCANNER & IRAQTV (SD / HD)
  // ==============================================================
  function renderWifiSheet() {
    el.wifiSheetStatus.textContent = state.wifiEnabled
      ? (state.activeWifiSsid ? `Connected to ${state.activeWifiSsid}` : 'Wi-Fi On · Tap a network to connect')
      : 'Wi-Fi is Off';
    el.btnWifiToggle.textContent = state.wifiEnabled ? 'Turn Wi-Fi Off' : 'Turn Wi-Fi On';
    el.wifiNetworkList.innerHTML = '';
    if (!state.wifiEnabled) {
      el.wifiNetworkList.innerHTML = '<p class="guide-note">Turn Wi-Fi On to see and connect to nearby networks.</p>';
      return;
    }
    wifiNetworks.forEach((net) => {
      const connected = state.activeWifiSsid === net.ssid;
      const btn = document.createElement('button');
      btn.className = 'picker-row';
      btn.innerHTML = `<div><strong>${net.ssid}</strong><small class="${connected ? 'online' : ''}">${connected ? 'Connected' : 'Available'} · ${net.band}</small></div><span class="picker-wake">${connected ? 'CONNECTED' : 'CONNECT'}</span>`;
      btn.addEventListener('click', () => {
        state.activeWifiSsid = net.ssid;
        renderWifiSheet();
        render();
      });
      el.wifiNetworkList.appendChild(btn);
    });
  }

  function renderBtSheet() {
    el.btSheetStatus.textContent = state.btEnabled ? 'Paired & nearby Bluetooth devices' : 'Bluetooth is Off';
    el.btnBtToggle.textContent = state.btEnabled ? 'Turn BT Off' : 'Turn BT On';
    el.btDeviceList.innerHTML = '';
    if (!state.btEnabled) {
      el.btDeviceList.innerHTML = '<p class="guide-note">Turn Bluetooth On to see paired and nearby devices.</p>';
      return;
    }
    const list = state.btNearbyFound
      ? [...pairedPhones, { name: 'iPhone 16 Pro', mac: '7C:D1:C3:42:9E:11', connected: false, nearby: true }]
      : pairedPhones;
    list.forEach((d) => {
      const btn = document.createElement('button');
      btn.className = 'picker-row';
      const label = d.nearby ? 'Nearby · Tap to Pair' : (d.connected ? 'Connected' : 'Paired');
      btn.innerHTML = `<div><strong>${d.name}</strong><small class="${d.connected ? 'online' : ''}">${label} · ${d.mac}</small></div><span class="picker-wake">${d.nearby ? 'PAIR' : 'CONNECT'}</span>`;
      btn.addEventListener('click', () => {
        if (d.nearby) {
          pairedPhones.push({ name: d.name, mac: d.mac, connected: true });
          state.btNearbyFound = false;
          renderBtSheet();
        } else {
          el.btOverlay.classList.add('hidden');
          startConnection('aa');
        }
      });
      el.btDeviceList.appendChild(btn);
    });
  }

  function renderTvPlayerUi() {
    const ch = tvChannels[state.tvChannelIdx];
    const isHd = state.tvQuality === 'HD';
    el.tvActiveChannel.textContent = `${ch.name} (${state.tvQuality})`;
    el.tvLiveQualityBadge.textContent = isHd ? 'HD · 1080p · ~2.0 GB/hr' : 'SD · 480p · ~500 MB/hr';
    el.tvChannelLogo.textContent = ch.ar;
    el.tvProgramTitle.textContent = ch.show;
    el.tvProgramMeta.textContent = `IraqTV · ${isHd ? 'Full HD Stream' : 'Data-Saver SD Stream'} · Parked Mode`;
    el.tvDataEst.textContent = isHd ? 'Est. Data: ~2.0 GB/hr' : 'Est. Data: ~500 MB/hr';
    el.tvSwitchSd.classList.toggle('active', !isHd);
    el.tvSwitchHd.classList.toggle('active', isHd);

    el.tvChannelStrip.innerHTML = '';
    tvChannels.forEach((c, idx) => {
      const b = document.createElement('button');
      b.className = `tv-ch-btn${idx === state.tvChannelIdx ? ' active' : ''}`;
      b.textContent = `${c.ar} · ${c.name}`;
      b.addEventListener('click', () => { state.tvChannelIdx = idx; renderTvPlayerUi(); });
      el.tvChannelStrip.appendChild(b);
    });
  }

  el.btnRailWifi.addEventListener('click', () => { renderWifiSheet(); el.wifiOverlay.classList.remove('hidden'); });
  el.btnCloseWifi.addEventListener('click', () => el.wifiOverlay.classList.add('hidden'));
  el.wifiOverlay.addEventListener('click', (e) => { if (e.target === el.wifiOverlay) el.wifiOverlay.classList.add('hidden'); });
  el.btnWifiToggle.addEventListener('click', () => { state.wifiEnabled = !state.wifiEnabled; renderWifiSheet(); render(); });
  el.btnWifiScan.addEventListener('click', () => { el.wifiSheetStatus.textContent = 'Scanning 5 GHz & 2.4 GHz networks…'; setTimeout(renderWifiSheet, 500); });

  el.btnRailBt.addEventListener('click', () => { renderBtSheet(); el.btOverlay.classList.remove('hidden'); });
  el.btnCloseBt.addEventListener('click', () => el.btOverlay.classList.add('hidden'));
  el.btOverlay.addEventListener('click', (e) => { if (e.target === el.btOverlay) el.btOverlay.classList.add('hidden'); });
  el.btnBtToggle.addEventListener('click', () => { state.btEnabled = !state.btEnabled; renderBtSheet(); render(); });
  el.btnBtScan.addEventListener('click', () => {
    el.btSheetStatus.textContent = 'Scanning for nearby Bluetooth devices…';
    setTimeout(() => { state.btNearbyFound = true; renderBtSheet(); }, 700);
  });

  el.btnRailTv.addEventListener('click', () => { render(); el.tvOverlay.classList.remove('hidden'); });
  el.btnCloseTv.addEventListener('click', () => el.tvOverlay.classList.add('hidden'));
  el.btnTvCloseCancel.addEventListener('click', () => el.tvOverlay.classList.add('hidden'));
  el.tvOverlay.addEventListener('click', (e) => { if (e.target === el.tvOverlay) el.tvOverlay.classList.add('hidden'); });
  el.btnTvSd.addEventListener('click', () => { state.tvQuality = 'SD'; render(); });
  el.btnTvHd.addEventListener('click', () => { state.tvQuality = 'HD'; render(); });
  el.btnTvPlay.addEventListener('click', () => { el.tvOverlay.classList.add('hidden'); state.tvPlaying = true; render(); });
  el.tvSwitchSd.addEventListener('click', () => { state.tvQuality = 'SD'; render(); });
  el.tvSwitchHd.addEventListener('click', () => { state.tvQuality = 'HD'; render(); });
  el.tvReturnClockBtn.addEventListener('click', () => { state.tvPlaying = false; render(); });
  el.tvStopBtn.addEventListener('click', () => { state.tvPlaying = false; render(); });

  // Unified Settings modal
  el.btnSettings.addEventListener('click', () => el.settingsOverlay.classList.remove('hidden'));
  el.btnCloseSettings.addEventListener('click', () => el.settingsOverlay.classList.add('hidden'));
  el.settingsOverlay.addEventListener('click', (e) => { if (e.target === el.settingsOverlay) el.settingsOverlay.classList.add('hidden'); });

  const toggleClockFmt = () => { state.clock24Hour = !state.clock24Hour; updateClock(true); render(); };
  el.clockTapArea.addEventListener('click', toggleClockFmt);
  el.rowClockFormat.addEventListener('click', toggleClockFmt);
  el.rowDimmer.addEventListener('click', () => { state.ambientDimmer = !state.ambientDimmer; render(); });
  el.rowAthanCity.addEventListener('click', () => {
    el.settingsOverlay.classList.add('hidden');
    state.showingCityPicker = true;
    renderAthanSheet();
    el.athanOverlay.classList.remove('hidden');
  });
  el.rowAthanOffset.addEventListener('click', () => {
    state.athanOffset = state.athanOffset >= 5 ? -5 : state.athanOffset + 1;
    localStorage.setItem('hl_athan_offset', String(state.athanOffset));
    render();
    loadAthanSchedule(false);
  });
  el.rowAthanChime.addEventListener('click', () => { state.athanChime = !state.athanChime; render(); });
  el.rowWirelessMode.addEventListener('click', () => {
    state.wirelessMode = state.wirelessMode === 'Native Wi-Fi' ? 'Headunit Server' : 'Native Wi-Fi';
    render();
  });
  el.rowUsbAuto.addEventListener('click', () => { state.usbAutoConnect = !state.usbAutoConnect; render(); });
  el.rowVideoCodec.addEventListener('click', () => { state.videoCodec = state.videoCodec === 'H.264' ? 'H.265' : 'H.264'; render(); });

  el.btnSetDefaultOs.addEventListener('click', () => {
    state.isDefaultOs = true;
    el.settingsOverlay.classList.add('hidden');
    render();
    el.statusText.textContent = 'HU OS is now set as your Default OS';
    el.statusText.style.color = '#34d399';
  });
  el.btnLogoutOs.addEventListener('click', () => {
    el.settingsOverlay.classList.add('hidden');
    disconnectSession();
    state.isDefaultOs = false;
    state.loggedOutOs = true;
    render();
  });
  el.relaunchHeadunitBtn.addEventListener('click', () => { state.loggedOutOs = false; render(); });

  el.simUsbBtn.addEventListener('click', toggleUsbSimulation);
  el.chipUsb.addEventListener('click', toggleUsbSimulation);
  el.chipWifi.addEventListener('click', () => { state.wifiEnabled = !state.wifiEnabled; render(); });
  el.chipBt.addEventListener('click', () => { state.btEnabled = !state.btEnabled; render(); });

  el.statusCancel.addEventListener('click', cancelConnection);
  el.statusDisconnect.addEventListener('click', disconnectSession);
  el.aaDisconnectBtn.addEventListener('click', disconnectSession);
  el.cpDisconnectBtn.addEventListener('click', disconnectSession);
  el.aaReturnClockBtn.addEventListener('click', () => { state.viewingProjection = false; render(); });
  el.cpReturnClockBtn.addEventListener('click', () => { state.viewingProjection = false; render(); });

  el.btnCloseGuide.addEventListener('click', () => el.guideOverlay.classList.add('hidden'));
  el.guideOverlay.addEventListener('click', (e) => { if (e.target === el.guideOverlay) el.guideOverlay.classList.add('hidden'); });
  el.btnGuidePrimary.addEventListener('click', () => { el.guideOverlay.classList.add('hidden'); if (currentGuide === 'aa') openPhonePicker(); else startConnection('cp'); });
  el.btnGuideSecondary.addEventListener('click', () => {
    el.guideOverlay.classList.add('hidden');
    if (currentGuide === 'aa') { state.wirelessMode = state.wirelessMode === 'Headunit Server' ? 'Native Wi-Fi' : 'Headunit Server'; render(); startConnection('aa'); }
    else el.settingsOverlay.classList.remove('hidden');
  });

  el.btnClosePicker.addEventListener('click', () => el.pickerOverlay.classList.add('hidden'));
  el.pickerOverlay.addEventListener('click', (e) => { if (e.target === el.pickerOverlay) el.pickerOverlay.classList.add('hidden'); });
  el.btnPickerGuide.addEventListener('click', () => { el.pickerOverlay.classList.add('hidden'); openGuide('aa'); });
  el.btnPickerUseServer.addEventListener('click', () => { el.pickerOverlay.classList.add('hidden'); state.wirelessMode = 'Headunit Server'; render(); startConnection('aa'); });

  document.querySelectorAll('.seg-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      document.querySelectorAll('.seg-btn').forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      el.bezel.classList.remove('aspect-standard', 'aspect-ultrawide', 'aspect-fullscreen');
      el.bezel.classList.add(`aspect-${btn.dataset.aspect}`);
    });
  });

  el.openSpecsBtn.addEventListener('click', () => el.specsModal.classList.remove('hidden'));
  el.closeSpecsBtn.addEventListener('click', () => el.specsModal.classList.add('hidden'));
  el.specsModal.addEventListener('click', (e) => { if (e.target === el.specsModal) el.specsModal.classList.add('hidden'); });

  document.querySelectorAll('[data-media]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const a = btn.dataset.media;
      if (a === 'toggle') state.playing = !state.playing;
      if (a === 'next') { state.trackIndex = (state.trackIndex + 1) % tracks.length; state.progressPct = 5; }
      if (a === 'prev') { state.trackIndex = (state.trackIndex - 1 + tracks.length) % tracks.length; state.progressPct = 5; }
      render();
    });
  });

  window.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      el.settingsOverlay.classList.add('hidden');
      el.athanOverlay.classList.add('hidden');
      el.wifiOverlay.classList.add('hidden');
      el.btOverlay.classList.add('hidden');
      el.tvOverlay.classList.add('hidden');
      el.specsModal.classList.add('hidden');
      el.guideOverlay.classList.add('hidden');
      el.pickerOverlay.classList.add('hidden');
    }
  });

  setInterval(() => {
    if (state.activeSession && state.playing) {
      state.progressPct = (state.progressPct + 0.5) % 100;
      el.aaProgress.style.width = `${state.progressPct}%`;
      el.cpProgress.style.width = `${state.progressPct}%`;
    }
  }, 500);

  updateClock(true);
  render();
  loadAthanSchedule(false);
  // Check clock boundary every 5s (zero DOM mutation until minute changes)
  setInterval(() => updateClock(false), 5000);
})();
