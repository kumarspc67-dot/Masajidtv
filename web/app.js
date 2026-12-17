"use strict";

/* Masajidun Web — Main Application Controller (Original, zero innerHTML, TV & Phone ready) */

(function () {
  const DATA = window.MASAJIDUN_DATA;
  const R = window.MASAJIDUN_RENDER;
  const { el, makeIcon, clamp } = R;

  const STORAGE_KEYS = {
    settings: "masajidun_web_settings_v1",
    tickers: "masajidun_web_tickers_v1",
    announcements: "masajidun_web_announcements_v1",
    scheduleCache: "masajidun_web_schedule_cache_v1"
  };

  /* ---------- Persistence Helpers ---------- */
  function safeReadJson(key, fallback) {
    try {
      const raw = window.localStorage.getItem(key);
      if (!raw) return fallback;
      const parsed = JSON.parse(raw);
      return parsed !== null && typeof parsed === "object" ? parsed : fallback;
    } catch (_) {
      return fallback;
    }
  }

  function safeWriteJson(key, value) {
    try {
      window.localStorage.setItem(key, JSON.stringify(value));
      return true;
    } catch (_) {
      return false;
    }
  }

  function sanitizeSettings(raw) {
    const out = Object.assign({}, DATA.DEFAULT_SETTINGS);
    if (!raw || typeof raw !== "object") return out;
    const hexKeys = [
      "customBgTopHex", "customBgBottomHex", "customOrnamentHex", "customAccentHex",
      "runningTextBgHex", "runningTextColorHex", "runningTextBadgeHex", "runningTextBorderHex"
    ];
    Object.keys(DATA.DEFAULT_SETTINGS).forEach((k) => {
      if (!(k in raw)) return;
      const def = DATA.DEFAULT_SETTINGS[k];
      const val = raw[k];
      if (typeof def === "boolean") {
        out[k] = Boolean(val);
      } else if (typeof def === "number") {
        const n = Number(val);
        if (Number.isFinite(n)) out[k] = n;
      } else if (typeof def === "string") {
        const s = typeof val === "string" ? val : "";
        if (hexKeys.includes(k)) {
          out[k] = R.normalizeHexOrNull(s) || "";
        } else if (k === "logoUri" || k === "backgroundImageUri") {
          out[k] = R.sanitizeImageSrc(s);
        } else {
          out[k] = s.slice(0, 500);
        }
      }
    });
    if (!DATA.THEMES[out.theme]) out.theme = "EMERALD_GOLD";
    if (!DATA.TIMEZONES.some((t) => t.id === out.timezone)) out.timezone = "WIB";
    out.patternOpacity = clamp(out.patternOpacity, 0, 0.85);
    out.backgroundImageDim = clamp(out.backgroundImageDim, 0.25, 0.90);
    out.runningTextSpeed = clamp(out.runningTextSpeed, 0.4, 2.5);
    out.runningTextFontSizeSp = clamp(Math.round(out.runningTextFontSizeSp), 12, 26);
    out.azanDurationSeconds = clamp(Math.round(out.azanDurationSeconds), 0, 600);
    out.sholatDurationMinutes = clamp(Math.round(out.sholatDurationMinutes), 1, 60);
    out.iqamahWarningSeconds = clamp(Math.round(out.iqamahWarningSeconds), 3, 60);
    out.hijriAdjustmentDays = clamp(Math.round(out.hijriAdjustmentDays), -3, 3);
    ["iqamahSubuhMinutes", "iqamahDzuhurMinutes", "iqamahAsharMinutes", "iqamahMaghribMinutes", "iqamahIsyaMinutes"].forEach((k) => {
      out[k] = clamp(Math.round(out[k]), 1, 60);
    });
    ["ihtiyatSubuh", "ihtiyatDzuhur", "ihtiyatAshar", "ihtiyatMaghrib", "ihtiyatIsya"].forEach((k) => {
      out[k] = clamp(Math.round(out[k]), -30, 30);
    });
    return out;
  }

  function sanitizeTickers(raw) {
    if (!Array.isArray(raw)) return DATA.DEFAULT_RUNNING_TEXTS.map((x) => Object.assign({}, x));
    return raw
      .filter((x) => x && typeof x.content === "string" && x.content.trim())
      .map((x, i) => ({
        id: Number(x.id) || (i + 1),
        content: x.content.trim().slice(0, 400),
        isEnabled: x.isEnabled !== false,
        sortOrder: Number(x.sortOrder) || (i + 1)
      }))
      .sort((a, b) => a.sortOrder - b.sortOrder);
  }

  function sanitizeAnnouncements(raw) {
    if (!Array.isArray(raw)) return DATA.DEFAULT_ANNOUNCEMENTS.map((x) => Object.assign({}, x));
    return raw
      .filter((x) => x && typeof x.title === "string" && x.title.trim())
      .map((x, i) => ({
        id: Number(x.id) || (i + 1),
        title: x.title.trim().slice(0, 200),
        description: String(x.description || "").trim().slice(0, 600),
        category: ["KAJIAN", "PENGUMUMAN", "INFAQ"].includes(x.category) ? x.category : "PENGUMUMAN",
        speakerOrOrganizer: String(x.speakerOrOrganizer || "").trim().slice(0, 140),
        scheduleText: String(x.scheduleText || "").trim().slice(0, 140),
        isActive: x.isActive !== false
      }));
  }

  /* ---------- App State ---------- */
  const params = new URLSearchParams(window.location.search);
  const startInTvKiosk = params.get("tv") === "1" || params.get("fullscreen") === "1";

  const state = {
    settings: sanitizeSettings(safeReadJson(STORAGE_KEYS.settings, null)),
    tickers: sanitizeTickers(safeReadJson(STORAGE_KEYS.tickers, null)),
    announcements: sanitizeAnnouncements(safeReadJson(STORAGE_KEYS.announcements, null)),
    scheduleCache: safeReadJson(STORAGE_KEYS.scheduleCache, {}),
    listVersion: 1,
    isOnline: navigator.onLine !== false,
    isSyncing: false,
    syncError: null,
    lastSyncedMonthKey: "",
    isFullscreen: startInTvKiosk,
    hudVisible: false,
    hudTimer: null,
    isAlertMuted: false,
    simulation: null,
    manual: null,
    autoAzanSkip: null,
    nextRunId: 1,
    lastModeEventKey: null,
    lastTickEventKey: null,
    manualSlideOffset: 0,
    lastBaseSlideTick: -1,
    activeSheet: false,
    activeOverlay: null, // "islamic" | "tv" | "admin" | null
    islamicTab: 0,
    asmaQuery: "",
    adminPage: "hub", // "hub" | "ticker" | "mosque" | "prayer" | "iqamah" | "theme"
    adminTickerTab: 0,
    adminThemeTab: 0,
    cityQuery: "",
    cityResults: [],
    isSearchingCities: false,
    rotationDeg: 0,
    lastBackdropKey: "",
    lastTvBackdropKey: "",
    wakeLock: null,
    apkSync: {
      active: false,
      disabledByUser: false,
      snapshot: null,
      failCount: 0,
      pollTimer: null
    }
  };
  if (state.settings.fullscreenByDefault) state.isFullscreen = true;

  /* ---------- DOM References ---------- */
  const dom = {
    app: document.getElementById("app"),
    mainBackdrop: document.getElementById("mainBackdrop"),
    mainCanvas: document.getElementById("mainCanvas"),
    alertBlinkOverlay: document.getElementById("alertBlinkOverlay"),
    apkSyncBadge: document.getElementById("apkSyncBadge"),
    simulationPill: document.getElementById("simulationPill"),
    simulationPillIcon: document.getElementById("simulationPillIcon"),
    fullscreenHud: document.getElementById("fullscreenHud"),
    bottomControlBar: document.getElementById("bottomControlBar"),
    modeSheetBackdrop: document.getElementById("modeSheetBackdrop"),
    islamicOverlay: document.getElementById("islamicOverlay"),
    tvPreviewOverlay: document.getElementById("tvPreviewOverlay"),
    adminOverlay: document.getElementById("adminOverlay"),
    modalBackdrop: document.getElementById("modalBackdrop"),
    toast: document.getElementById("toast")
  };

  let toastTimer = null;
  function showToast(msg) {
    if (!dom.toast || !msg) return;
    dom.toast.textContent = String(msg);
    dom.toast.classList.remove("hidden");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => dom.toast.classList.add("hidden"), 2800);
  }

  let modalPrevFocus = null;
  function isModalOpen() {
    return Boolean(dom.modalBackdrop && !dom.modalBackdrop.classList.contains("hidden"));
  }

  function closeModal() {
    if (!dom.modalBackdrop) return;
    dom.modalBackdrop.classList.add("hidden");
    dom.modalBackdrop.replaceChildren();
    dom.modalBackdrop.onclick = null;
    if (modalPrevFocus && typeof modalPrevFocus.focus === "function") {
      try { modalPrevFocus.focus(); } catch (_) {}
    }
    modalPrevFocus = null;
  }

  function showModal(opts) {
    if (!dom.modalBackdrop) return;
    modalPrevFocus = document.activeElement;
    const hasInput = opts && typeof opts.inputValue === "string";
    const inputEl = hasInput ? el("textarea", {
      className: "field-textarea",
      placeholder: opts.inputPlaceholder || "",
      value: opts.inputValue,
      maxLength: String(opts.maxLength || 400)
    }) : null;
    const confirmBtn = el("button", {
      type: "button",
      className: opts && opts.danger ? "btn-outlined danger" : "btn-primary",
      onClick: () => {
        const val = inputEl ? inputEl.value : undefined;
        closeModal();
        if (opts && typeof opts.onConfirm === "function") opts.onConfirm(val);
      }
    }, (opts && opts.confirmLabel) || "Ya, Lanjutkan");
    const cancelBtn = el("button", {
      type: "button",
      className: "btn-outlined",
      onClick: closeModal
    }, (opts && opts.cancelLabel) || "Batal");
    const box = el("div", {
      className: "modal-box",
      onClick: (ev) => ev.stopPropagation()
    },
      el("div", { className: "section-title", text: (opts && opts.title) || "Konfirmasi" }),
      opts && opts.message ? el("div", { className: "section-desc", text: opts.message }) : null,
      inputEl,
      el("div", { style: { display: "flex", justifyContent: "flex-end", gap: "8px", marginTop: "4px" } }, cancelBtn, confirmBtn)
    );
    if (inputEl) {
      inputEl.addEventListener("keydown", (ev) => {
        if (ev.key === "Enter" && (ev.ctrlKey || ev.metaKey)) {
          ev.preventDefault();
          confirmBtn.click();
        }
      });
    }
    dom.modalBackdrop.setAttribute("aria-label", (opts && opts.title) || "Konfirmasi");
    dom.modalBackdrop.replaceChildren(box);
    dom.modalBackdrop.onclick = closeModal;
    dom.modalBackdrop.classList.remove("hidden");
    requestAnimationFrame(() => {
      if (inputEl) {
        inputEl.focus();
        inputEl.setSelectionRange(inputEl.value.length, inputEl.value.length);
      } else {
        confirmBtn.focus();
      }
    });
  }

  function refreshAdminPreservingScroll() {
    if (state.activeOverlay !== "admin" || !dom.adminOverlay) return;
    const sc = dom.adminOverlay.querySelector(".overlay-scroll");
    const top = sc ? sc.scrollTop : 0;
    renderAdminOverlay();
    const sc2 = dom.adminOverlay.querySelector(".overlay-scroll");
    if (sc2) sc2.scrollTop = top;
  }

  function iqamahMinutesFor(settings, prayerId) {
    const p = DATA.PRAYERS.find((x) => x.id === prayerId);
    return p ? (Number(settings[p.iqamahKey]) || 10) : 10;
  }

  /* ---------- Wake Lock & Fullscreen ---------- */
  async function requestWakeLock() {
    if (!("wakeLock" in navigator) || document.visibilityState !== "visible") return;
    try {
      if (!state.wakeLock) {
        state.wakeLock = await navigator.wakeLock.request("screen");
        state.wakeLock.addEventListener("release", () => { state.wakeLock = null; });
      }
    } catch (_) {
      // Ignore if unsupported or denied
    }
  }

  function tryBrowserFullscreen(enter) {
    try {
      if (enter && !document.fullscreenElement && document.documentElement.requestFullscreen) {
        document.documentElement.requestFullscreen().catch(() => {});
      } else if (!enter && document.fullscreenElement && document.exitFullscreen) {
        document.exitFullscreen().catch(() => {});
      }
    } catch (_) {
      // Ignore on restricted TV browsers
    }
  }

  function setFullscreen(flag, alsoBrowser) {
    state.isFullscreen = Boolean(flag);
    if (alsoBrowser) tryBrowserFullscreen(state.isFullscreen);
    if (state.isFullscreen) {
      showHudTemporarily();
    } else {
      hideHud();
    }
    renderAll(false);
  }

  function showHudTemporarily() {
    if (!state.isFullscreen) return;
    state.hudVisible = true;
    renderFullscreenHud();
    clearTimeout(state.hudTimer);
    state.hudTimer = setTimeout(() => {
      state.hudVisible = false;
      renderFullscreenHud();
    }, 4800);
  }

  function hideHud() {
    clearTimeout(state.hudTimer);
    state.hudVisible = false;
    renderFullscreenHud();
  }

  /* ---------- Settings & Data Mutators ---------- */
  function updateSettings(patchOrFn, opts) {
    if (state.apkSync.active) {
      showToast("Mode sinkron APK aktif (baca-saja). Putuskan sinkron di Admin untuk edit lokal.");
      return false;
    }
    const prevSettings = state.settings;
    const prevKey = R.scheduleLocationKey(state.settings);
    const next = typeof patchOrFn === "function"
      ? patchOrFn(Object.assign({}, state.settings))
      : Object.assign({}, state.settings, patchOrFn);
    state.settings = sanitizeSettings(next);
    if (!safeWriteJson(STORAGE_KEYS.settings, state.settings)) {
      if (opts && opts.revertOnQuota) {
        state.settings = prevSettings;
        showToast("Gambar terlalu besar untuk penyimpanan browser. Gunakan file lebih kecil.");
        return false;
      }
      showToast("Penyimpanan browser penuh — sebagian perubahan mungkin tidak tersimpan.");
    }
    const newKey = R.scheduleLocationKey(state.settings);
    if ((opts && opts.forceSync) || newKey !== prevKey) {
      syncPrayerTimes(true);
    }
    renderAll(false);
    if (state.activeOverlay === "admin" && !(opts && opts.skipAdminRerender)) {
      refreshAdminPreservingScroll();
    }
    return true;
  }

  function saveTickers(nextList) {
    state.tickers = sanitizeTickers(nextList).map((x, i) => Object.assign({}, x, { sortOrder: i + 1 }));
    state.listVersion++;
    safeWriteJson(STORAGE_KEYS.tickers, state.tickers);
    renderAll(false);
    if (state.activeOverlay === "admin") refreshAdminPreservingScroll();
  }

  function saveAnnouncements(nextList) {
    state.announcements = sanitizeAnnouncements(nextList);
    state.listVersion++;
    safeWriteJson(STORAGE_KEYS.announcements, state.announcements);
    renderAll(false);
    if (state.activeOverlay === "admin") refreshAdminPreservingScroll();
  }

  /* ---------- Mode & Simulation Controls ---------- */
  function selectDisplayMode(modeId) {
    state.simulation = null;
    if (modeId === null || modeId === "AUTO") {
      state.manual = null;
    } else {
      const s = getEffectiveSettings();
      const vs = computeViewState(false);
      const prayer = vs.nextPrayer || "DZUHUR";
      const iqTot = Math.max(60, iqamahMinutesFor(s, prayer) * 60);
      state.manual = {
        mode: modeId,
        runId: state.nextRunId++,
        activePrayer: prayer,
        azanRemainingSec: Math.max(10, s.azanDurationSeconds || 90),
        azanTotalSec: Math.max(10, s.azanDurationSeconds || 90),
        iqamahRemainingSec: iqTot,
        iqamahTotalSec: iqTot,
        isIqamahBannerActive: false,
        bannerRemainingSec: 0,
        sholatRemainingSec: Math.max(60, (s.sholatDurationMinutes || 12) * 60)
      };
    }
    renderAll(false);
  }

  function cycleDisplayMode(delta) {
    const ids = DATA.DISPLAY_MODES.map((m) => m.id);
    const current = computeViewState(false).effectiveMode;
    const idx = Math.max(0, ids.indexOf(current));
    const nextIdx = (idx + delta + ids.length) % ids.length;
    selectDisplayMode(ids[nextIdx]);
    if (state.isFullscreen) showHudTemporarily();
  }

  function startSimulation() {
    R.AlertAudio.unlock();
    const vs = computeViewState(false);
    state.manual = null;
    state.simulation = {
      runId: state.nextRunId++,
      prayer: vs.nextPrayer || "MAGHRIB",
      elapsedSec: 0,
      azanSec: DATA.SIMULATION_CONFIG.azanSec,
      iqamahSec: DATA.SIMULATION_CONFIG.iqamahSec,
      bannerSec: DATA.SIMULATION_CONFIG.bannerSec,
      sholatSec: DATA.SIMULATION_CONFIG.sholatSec
    };
    state.activeSheet = false;
    closeOverlay();
    renderAll(false);
    showToast("Simulasi cepat Azan → Iqamah → Sholat dimulai.");
  }

  function stopSimulation() {
    state.simulation = null;
    state.manual = null;
    renderAll(false);
    showToast("Kembali ke mode otomatis.");
  }

  function skipAzanToIqamah() {
    if (state.apkSync.active) return;
    if (state.simulation) {
      if (state.simulation.elapsedSec < state.simulation.azanSec) {
        state.simulation.elapsedSec = state.simulation.azanSec;
      }
    } else if (state.manual && state.manual.mode === "AZAN") {
      const iqTot = Math.max(60, iqamahMinutesFor(state.settings, state.manual.activePrayer) * 60);
      state.manual.mode = "IQAMAH";
      state.manual.azanRemainingSec = 0;
      state.manual.iqamahRemainingSec = iqTot;
      state.manual.iqamahTotalSec = iqTot;
    } else {
      const vs = computeViewState(false);
      state.autoAzanSkip = {
        slotKey: `${vs.nowParts.isoDate}|${vs.activePrayer}`,
        iqamahStartEpochSec: vs.nowParts.epochSec
      };
    }
    renderAll(false);
  }

  /* ---------- Mode Evaluator (PrayerCountdownEvaluator.kt port) ---------- */
  function evaluateMode(settings, nowParts, slots, isClockTick) {
    if (state.simulation) {
      const sim = state.simulation;
      const total = sim.azanSec + sim.iqamahSec + sim.bannerSec + sim.sholatSec;
      const e = isClockTick ? sim.elapsedSec + 1 : sim.elapsedSec;
      if (e < total) {
        sim.elapsedSec = e;
        const scope = `sim:${sim.runId}`;
        if (e < sim.azanSec) {
          return { mode: "AZAN", activePrayer: sim.prayer, azanRemainingSec: sim.azanSec - e, azanTotalSec: Math.max(1, sim.azanSec), iqamahRemainingSec: sim.iqamahSec, iqamahTotalSec: sim.iqamahSec, isIqamahBannerActive: false, sholatRemainingSec: sim.sholatSec, isSimulationRunning: true, scope, eventKey: `${scope}:AZAN`, eventType: "AZAN_ARRIVED" };
        }
        if (e < sim.azanSec + sim.iqamahSec) {
          return { mode: "IQAMAH", activePrayer: sim.prayer, azanRemainingSec: 0, azanTotalSec: Math.max(1, sim.azanSec), iqamahRemainingSec: sim.azanSec + sim.iqamahSec - e, iqamahTotalSec: sim.iqamahSec, isIqamahBannerActive: false, sholatRemainingSec: sim.sholatSec, isSimulationRunning: true, scope, eventKey: `${scope}:IQAMAH`, eventType: "IQAMAH_STARTED" };
        }
        if (e < sim.azanSec + sim.iqamahSec + sim.bannerSec) {
          return { mode: "IQAMAH", activePrayer: sim.prayer, azanRemainingSec: 0, azanTotalSec: Math.max(1, sim.azanSec), iqamahRemainingSec: 0, iqamahTotalSec: sim.iqamahSec, isIqamahBannerActive: true, sholatRemainingSec: sim.sholatSec, isSimulationRunning: true, scope, eventKey: `${scope}:IQAMAH_REACHED`, eventType: "IQAMAH_REACHED" };
        }
        return { mode: "SHOLAT", activePrayer: sim.prayer, azanRemainingSec: 0, azanTotalSec: Math.max(1, sim.azanSec), iqamahRemainingSec: 0, iqamahTotalSec: sim.iqamahSec, isIqamahBannerActive: false, sholatRemainingSec: Math.max(1, total - e), isSimulationRunning: true, scope, eventKey: `${scope}:SHOLAT`, eventType: null };
      } else {
        state.simulation = null;
      }
    }

    if (state.manual) {
      const m = state.manual;
      if (isClockTick) {
        if (m.mode === "AZAN") {
          if (m.azanRemainingSec > 1) m.azanRemainingSec--;
          else {
            const iqTot = Math.max(60, iqamahMinutesFor(settings, m.activePrayer) * 60);
            m.mode = "IQAMAH"; m.azanRemainingSec = 0; m.iqamahRemainingSec = iqTot; m.iqamahTotalSec = iqTot; m.isIqamahBannerActive = false;
          }
        } else if (m.mode === "IQAMAH") {
          if (!m.isIqamahBannerActive) {
            if (m.iqamahRemainingSec > 1) m.iqamahRemainingSec--;
            else { m.iqamahRemainingSec = 0; m.isIqamahBannerActive = true; m.bannerRemainingSec = DATA.IQAMAH_BANNER_DURATION_SEC; }
          } else if (m.bannerRemainingSec > 1) {
            m.bannerRemainingSec--;
          } else {
            m.mode = "SHOLAT"; m.isIqamahBannerActive = false; m.sholatRemainingSec = Math.max(60, (settings.sholatDurationMinutes || 12) * 60);
          }
        } else if (m.mode === "SHOLAT") {
          if (m.sholatRemainingSec > 1) m.sholatRemainingSec--;
          else { state.manual = null; }
        }
      }
      if (state.manual) {
        const scope = `manual:${m.runId}`;
        const eventType = m.mode === "AZAN" ? "AZAN_ARRIVED" : (m.mode === "IQAMAH" && m.isIqamahBannerActive ? "IQAMAH_REACHED" : (m.mode === "IQAMAH" ? "IQAMAH_STARTED" : null));
        return { mode: m.mode, activePrayer: m.activePrayer, azanRemainingSec: m.azanRemainingSec, azanTotalSec: Math.max(1, m.azanTotalSec), iqamahRemainingSec: m.iqamahRemainingSec, iqamahTotalSec: Math.max(1, m.iqamahTotalSec), isIqamahBannerActive: m.isIqamahBannerActive, sholatRemainingSec: m.sholatRemainingSec, isSimulationRunning: false, scope, eventKey: `${scope}:${m.mode}:${m.isIqamahBannerActive}`, eventType };
      }
    }

    if (settings.autoPrayerModeEnabled && slots.length > 0) {
      const nowSecOfDay = nowParts.hour * 3600 + nowParts.minute * 60 + nowParts.second;
      for (let i = 0; i < slots.length; i++) {
        const slot = slots[i];
        const prayerSec = slot.hour * 3600 + slot.minute * 60;
        const elapsed = nowSecOfDay - prayerSec;
        if (elapsed < 0) continue;

        const slotKey = `${nowParts.isoDate}|${slot.prayer}`;
        const rawAzan = Math.max(0, settings.azanDurationSeconds || 0);
        const skipped = state.autoAzanSkip && state.autoAzanSkip.slotKey === slotKey;
        const postAzan = skipped ? Math.max(0, nowParts.epochSec - state.autoAzanSkip.iqamahStartEpochSec) : elapsed - rawAzan;
        const iqDur = Math.max(60, iqamahMinutesFor(settings, slot.prayer) * 60);
        const bnDur = DATA.IQAMAH_BANNER_DURATION_SEC;
        const shDur = Math.max(60, (settings.sholatDurationMinutes || 12) * 60);

        if (settings.autoJumatModeEnabled && nowParts.dayOfWeek === 5 && slot.prayer === "DZUHUR") {
          if (!skipped && elapsed < rawAzan) {
            return { mode: "AZAN", activePrayer: "DZUHUR", azanRemainingSec: rawAzan - elapsed, azanTotalSec: Math.max(1, rawAzan), iqamahRemainingSec: 0, iqamahTotalSec: iqDur, isIqamahBannerActive: false, sholatRemainingSec: 0, isSimulationRunning: false, scope: slotKey, eventKey: `${slotKey}:AZAN`, eventType: "AZAN_ARRIVED", phaseElapsed: elapsed };
          }
          if (elapsed < DATA.JUMAT_WINDOW_DURATION_SEC) {
            return { mode: "JUMAT", activePrayer: "DZUHUR", azanRemainingSec: 0, azanTotalSec: Math.max(1, rawAzan), iqamahRemainingSec: 0, iqamahTotalSec: iqDur, isIqamahBannerActive: false, sholatRemainingSec: DATA.JUMAT_WINDOW_DURATION_SEC - elapsed, isSimulationRunning: false, scope: slotKey, eventKey: `${slotKey}:JUMAT`, eventType: null };
          }
        }

        if (!skipped && elapsed < rawAzan) {
          return { mode: "AZAN", activePrayer: slot.prayer, azanRemainingSec: rawAzan - elapsed, azanTotalSec: Math.max(1, rawAzan), iqamahRemainingSec: iqDur, iqamahTotalSec: iqDur, isIqamahBannerActive: false, sholatRemainingSec: shDur, isSimulationRunning: false, scope: slotKey, eventKey: `${slotKey}:AZAN`, eventType: "AZAN_ARRIVED", phaseElapsed: elapsed };
        }
        if (postAzan >= 0 && postAzan < iqDur) {
          return { mode: "IQAMAH", activePrayer: slot.prayer, azanRemainingSec: 0, azanTotalSec: Math.max(1, rawAzan), iqamahRemainingSec: iqDur - postAzan, iqamahTotalSec: iqDur, isIqamahBannerActive: false, sholatRemainingSec: shDur, isSimulationRunning: false, scope: slotKey, eventKey: `${slotKey}:IQAMAH`, eventType: rawAzan === 0 && !skipped ? "AZAN_ARRIVED" : "IQAMAH_STARTED", phaseElapsed: postAzan };
        }
        if (postAzan >= iqDur && postAzan < iqDur + bnDur) {
          return { mode: "IQAMAH", activePrayer: slot.prayer, azanRemainingSec: 0, azanTotalSec: Math.max(1, rawAzan), iqamahRemainingSec: 0, iqamahTotalSec: iqDur, isIqamahBannerActive: true, sholatRemainingSec: shDur, isSimulationRunning: false, scope: slotKey, eventKey: `${slotKey}:IQAMAH_REACHED`, eventType: "IQAMAH_REACHED", phaseElapsed: postAzan - iqDur };
        }
        if (postAzan >= iqDur + bnDur && postAzan < iqDur + bnDur + shDur) {
          return { mode: "SHOLAT", activePrayer: slot.prayer, azanRemainingSec: 0, azanTotalSec: Math.max(1, rawAzan), iqamahRemainingSec: 0, iqamahTotalSec: iqDur, isIqamahBannerActive: false, sholatRemainingSec: iqDur + bnDur + shDur - postAzan, isSimulationRunning: false, scope: slotKey, eventKey: `${slotKey}:SHOLAT`, eventType: null };
        }
      }
    }

    state.autoAzanSkip = null;
    const fallback = (slots.find((s) => s.isNext) || {}).prayer || "DZUHUR";
    const iqTot = Math.max(60, iqamahMinutesFor(settings, fallback) * 60);
    return { mode: "NORMAL", activePrayer: fallback, azanRemainingSec: settings.azanDurationSeconds, azanTotalSec: Math.max(1, settings.azanDurationSeconds), iqamahRemainingSec: iqTot, iqamahTotalSec: iqTot, isIqamahBannerActive: false, sholatRemainingSec: settings.sholatDurationMinutes * 60, isSimulationRunning: false, scope: null, eventKey: null, eventType: null };
  }

  /* ---------- APK Live-Sync Polling ---------- */
  function getEffectiveSettings() {
    if (state.apkSync.active && state.apkSync.snapshot && state.apkSync.snapshot.settings) {
      const snap = state.apkSync.snapshot;
      const merged = sanitizeSettings(Object.assign({}, DATA.DEFAULT_SETTINGS, snap.settings));
      merged.logoUri = snap.settings.hasCustomLogo ? `./assets/custom_logo?v=${encodeURIComponent(snap.settings.logoVersion || "1")}` : "";
      merged.backgroundImageUri = snap.settings.hasCustomBg ? `./assets/custom_bg?v=${encodeURIComponent(snap.settings.bgVersion || "1")}` : "";
      return merged;
    }
    return state.settings;
  }

  function getEffectiveTickers() {
    if (state.apkSync.active && state.apkSync.snapshot && Array.isArray(state.apkSync.snapshot.runningTexts)) {
      return state.apkSync.snapshot.runningTexts;
    }
    return state.tickers;
  }

  function getEffectiveAnnouncements() {
    if (state.apkSync.active && state.apkSync.snapshot && Array.isArray(state.apkSync.snapshot.announcements)) {
      return state.apkSync.snapshot.announcements;
    }
    return state.announcements;
  }

  async function probeOrPollApk(isInitial) {
    if (state.apkSync.disabledByUser) return;
    if (window.location.protocol !== "http:" && window.location.protocol !== "https:") return;
    try {
      const resp = await fetch("./api/state", { cache: "no-store" });
      if (!resp.ok) {
        if (!isInitial) handleApkPollFailure();
        return;
      }
      const ct = resp.headers.get("content-type") || "";
      if (!ct.includes("application/json")) return;
      const json = await resp.json();
      if (!json || json.schema !== "masajidun_tv_state_v1") return;
      const wasActive = state.apkSync.active;
      state.apkSync.active = true;
      state.apkSync.failCount = 0;
      state.apkSync.snapshot = json;
      state.listVersion++;
      if (!wasActive) {
        showToast("Terhubung langsung ke aplikasi Masajidun di Wi-Fi lokal.");
        scheduleNextApkPoll();
      } else {
        scheduleNextApkPoll();
      }
      renderAll(false);
    } catch (_) {
      if (!isInitial) handleApkPollFailure();
    }
  }

  function handleApkPollFailure() {
    if (!state.apkSync.active) return;
    state.apkSync.failCount++;
    if (state.apkSync.failCount === 4) {
      showToast("Koneksi ke APK terputus sementara — mencoba menyambung ulang...");
    }
    scheduleNextApkPoll();
  }

  function scheduleNextApkPoll() {
    clearTimeout(state.apkSync.pollTimer);
    if (!state.apkSync.active || state.apkSync.disabledByUser) return;
    state.apkSync.pollTimer = setTimeout(() => probeOrPollApk(false), 2500);
  }

  function disconnectApkSync() {
    state.apkSync.disabledByUser = true;
    state.apkSync.active = false;
    clearTimeout(state.apkSync.pollTimer);
    renderAll(false);
    if (state.activeOverlay === "admin") refreshAdminPreservingScroll();
    syncPrayerTimes(false);
    showToast("Beralih ke mode web mandiri (penyimpanan lokal browser).");
  }

  /* ---------- Prayer Schedule Sync (Standalone Mode) ---------- */
  async function syncPrayerTimes(forceRefresh) {
    if (state.apkSync.active || state.isSyncing) return;
    const s = state.settings;
    const tz = R.getTimezoneInfo(s.timezone);
    const nowParts = R.getZonedParts(new Date(), tz.zoneId);
    const locKey = R.scheduleLocationKey(s);
    const monthKey = `${locKey}|${nowParts.year}-${nowParts.month}`;
    const cached = state.scheduleCache[locKey];
    const hasToday = cached && cached.days && cached.days[nowParts.isoDate];

    if (!forceRefresh && hasToday && state.lastSyncedMonthKey === monthKey) return;
    if (!state.isOnline) {
      state.syncError = hasToday ? null : "Perangkat sedang offline. Sambungkan internet untuk sinkronisasi jadwal salat.";
      renderAll(false);
      return;
    }

    state.isSyncing = true;
    state.syncError = null;
    renderAll(false);
    try {
      const days = await R.fetchAladhanMonth(s, nowParts.year, nowParts.month);
      if (Object.keys(days).length === 0) throw new Error("Jadwal kosong dari server Aladhan.");
      const existingDays = (state.scheduleCache[locKey] && state.scheduleCache[locKey].days) || {};
      const mergedDays = Object.assign({}, existingDays, days);
      // Keep only current location key + prune old entries to keep localStorage tiny
      const nextCache = {};
      nextCache[locKey] = { days: mergedDays, savedAt: Date.now() };
      state.scheduleCache = nextCache;
      state.lastSyncedMonthKey = monthKey;
      safeWriteJson(STORAGE_KEYS.scheduleCache, nextCache);
      state.syncError = null;
    } catch (err) {
      state.syncError = hasToday
        ? null
        : `Gagal menyinkronkan jadwal salat (${err && err.message ? err.message : "gangguan jaringan"}).`;
    } finally {
      state.isSyncing = false;
      renderAll(false);
    }
  }

  /* ---------- Compute Live View State ---------- */
  function computeViewState(isClockTick) {
    const settings = getEffectiveSettings();
    const tickers = getEffectiveTickers();
    const announcements = getEffectiveAnnouncements();
    const tz = R.getTimezoneInfo(settings.timezone);
    const nowParts = R.getZonedParts(new Date(), tz.zoneId);
    const palette = R.resolveMasajidunPalette(settings);
    const baseTick = nowParts.minute * 4 + Math.floor(nowParts.second / 15);
    if (baseTick !== state.lastBaseSlideTick) {
      state.lastBaseSlideTick = baseTick;
    }

    if (state.apkSync.active && state.apkSync.snapshot) {
      const snap = state.apkSync.snapshot;
      const slots = Array.isArray(snap.prayerSlots) ? snap.prayerSlots : [];
      const cd = R.computeNextCountdown(slots, nowParts);
      const effectiveMode = state.simulation || state.manual
        ? evaluateMode(settings, nowParts, slots, isClockTick).mode
        : (snap.effectiveMode || "NORMAL");
      const modeEval = (state.simulation || state.manual)
        ? evaluateMode(settings, nowParts, slots, isClockTick)
        : {
            mode: snap.effectiveMode || "NORMAL",
            activePrayer: snap.activePrayerEvent || cd.nextPrayer || "DZUHUR",
            azanRemainingSec: Number(snap.azanRemainingSeconds) || 0,
            azanTotalSec: Math.max(1, Number(snap.azanTotalSeconds) || 90),
            iqamahRemainingSec: Number(snap.iqamahRemainingSeconds) || 0,
            iqamahTotalSec: Math.max(1, Number(snap.iqamahTotalSeconds) || 600),
            isIqamahBannerActive: Boolean(snap.isIqamahBannerActive),
            sholatRemainingSec: Number(snap.sholatRemainingSeconds) || 0,
            isSimulationRunning: Boolean(snap.isSimulationRunning)
          };
      const isUrgent = modeEval.mode === "IQAMAH" && !modeEval.isIqamahBannerActive && modeEval.iqamahRemainingSec > 0 && modeEval.iqamahRemainingSec <= settings.iqamahWarningSeconds;
      const isPreAzan = modeEval.mode === "NORMAL" && settings.preAzanAlertEnabled && cd.secondsRemaining !== null && cd.secondsRemaining > 0 && cd.secondsRemaining <= DATA.PRE_AZAN_WARNING_SEC;
      const isBlinking = settings.alertBlinkEnabled && (modeEval.mode === "AZAN" || (modeEval.mode === "IQAMAH" && (isUrgent || modeEval.isIqamahBannerActive)) || isPreAzan);
      const sched = snap.schedule || null;
      return {
        settings, tickers, announcements, tz, nowParts, palette,
        gregorianText: snap.formattedGregorianDate ? `${snap.formattedDayName || ""}, ${snap.formattedGregorianDate}`.replace(/^,\s*/, "") : R.formatGregorianId(nowParts),
        hijriText: snap.formattedHijriDate || "",
        hijriAr: snap.formattedHijriArabic || "",
        schedule: sched,
        slots,
        terbitTime: sched ? (sched.terbitTime || "") : "",
        sourceCaption: sched ? `${sched.sourceLabel} • ${sched.methodLabel}` : "",
        nextPrayer: cd.nextPrayer || snap.nextPrayerName || null,
        countdownText: cd.formatted,
        secondsUntilNext: cd.secondsRemaining,
        prayerProgress: R.computePrayerWindowProgress(slots, nowParts),
        effectiveMode,
        manualModeOverride: state.manual ? state.manual.mode : null,
        activePrayer: modeEval.activePrayer,
        azanRemainingSec: modeEval.azanRemainingSec,
        azanTotalSec: modeEval.azanTotalSec,
        iqamahRemainingSec: modeEval.iqamahRemainingSec,
        iqamahTotalSec: modeEval.iqamahTotalSec,
        isIqamahBannerActive: modeEval.isIqamahBannerActive,
        sholatRemainingSec: modeEval.sholatRemainingSec,
        isSimulationRunning: modeEval.isSimulationRunning,
        isPreAzan,
        isUrgentBlink: isUrgent,
        isVisualAlertBlinking: isBlinking,
        isOnline: snap.isOnline !== false,
        isSyncing: Boolean(snap.isSyncingPrayer),
        syncError: snap.prayerSyncError || null,
        isAlertMuted: state.isAlertMuted,
        insightTick: baseTick + state.manualSlideOffset,
        apkSynced: true
      };
    }

    const locKey = R.scheduleLocationKey(settings);
    const cached = state.scheduleCache[locKey];
    const todayRaw = cached && cached.days ? cached.days[nowParts.isoDate] : null;
    const slots = todayRaw ? R.buildPrayerSlots(todayRaw, settings, nowParts) : [];
    const cd = R.computeNextCountdown(slots, nowParts);
    const modeEval = evaluateMode(settings, nowParts, slots, isClockTick);

    if (isClockTick && settings.alertSoundEnabled && !state.isAlertMuted) {
      if (modeEval.eventType && modeEval.eventKey !== state.lastModeEventKey && (modeEval.phaseElapsed === undefined || modeEval.phaseElapsed <= 2)) {
        state.lastModeEventKey = modeEval.eventKey;
        R.AlertAudio.play(modeEval.eventType, settings.alertToneType, false);
      }
      if (modeEval.mode === "IQAMAH" && !modeEval.isIqamahBannerActive && settings.iqamahFinalBeepEnabled && modeEval.iqamahRemainingSec > 0 && modeEval.iqamahRemainingSec <= Math.min(5, settings.iqamahWarningSeconds)) {
        const tk = `${modeEval.scope}:${modeEval.iqamahRemainingSec}`;
        if (tk !== state.lastTickEventKey) {
          state.lastTickEventKey = tk;
          R.AlertAudio.playTick(false);
        }
      }
    }

    const isUrgent = modeEval.mode === "IQAMAH" && !modeEval.isIqamahBannerActive && modeEval.iqamahRemainingSec > 0 && modeEval.iqamahRemainingSec <= settings.iqamahWarningSeconds;
    const isPreAzan = modeEval.mode === "NORMAL" && settings.preAzanAlertEnabled && cd.secondsRemaining !== null && cd.secondsRemaining > 0 && cd.secondsRemaining <= DATA.PRE_AZAN_WARNING_SEC;
    const isBlinking = settings.alertBlinkEnabled && (modeEval.mode === "AZAN" || (modeEval.mode === "IQAMAH" && (isUrgent || modeEval.isIqamahBannerActive)) || isPreAzan);

    const hijriText = settings.manualHijriOverride && settings.manualHijriOverride.trim()
      ? settings.manualHijriOverride.trim()
      : (todayRaw && todayRaw.hijriDay ? `${todayRaw.hijriDay} ${todayRaw.hijriMonthEn} ${todayRaw.hijriYear} H` : (state.isSyncing ? "Sinkronisasi Kalender Hijriah..." : ""));
    const hijriAr = (todayRaw && todayRaw.hijriMonthAr && !settings.manualHijriOverride)
      ? `${todayRaw.hijriDay} ${todayRaw.hijriMonthAr} ${todayRaw.hijriYear}`
      : "";

    return {
      settings, tickers, announcements, tz, nowParts, palette,
      gregorianText: R.formatGregorianId(nowParts),
      hijriText,
      hijriAr,
      schedule: todayRaw,
      slots,
      terbitTime: todayRaw ? todayRaw.terbit : "",
      sourceCaption: todayRaw ? `${todayRaw.sourceLabel} • ${todayRaw.methodLabel}` : "",
      nextPrayer: cd.nextPrayer,
      countdownText: cd.formatted,
      secondsUntilNext: cd.secondsRemaining,
      prayerProgress: R.computePrayerWindowProgress(slots, nowParts),
      effectiveMode: modeEval.mode,
      manualModeOverride: state.manual ? state.manual.mode : null,
      activePrayer: modeEval.activePrayer,
      azanRemainingSec: modeEval.azanRemainingSec,
      azanTotalSec: modeEval.azanTotalSec,
      iqamahRemainingSec: modeEval.iqamahRemainingSec,
      iqamahTotalSec: modeEval.iqamahTotalSec,
      isIqamahBannerActive: modeEval.isIqamahBannerActive,
      sholatRemainingSec: modeEval.sholatRemainingSec,
      isSimulationRunning: modeEval.isSimulationRunning,
      isPreAzan,
      isUrgentBlink: isUrgent,
      isVisualAlertBlinking: isBlinking,
      isOnline: state.isOnline,
      isSyncing: state.isSyncing,
      syncError: state.syncError,
      isAlertMuted: state.isAlertMuted,
      insightTick: baseTick + state.manualSlideOffset,
      apkSynced: false
    };
  }

  /* ---------- Persistent Marquee Controller ---------- */
  function createMarqueeController(onOpenTickerAdmin) {
    const badgeText = el("span");
    const badge = el("span", { className: "ticker-badge" }, makeIcon("campaign", 13), badgeText);
    const copy1 = el("span", { className: "marquee-copy" });
    const copy2 = el("span", { className: "marquee-copy", "aria-hidden": "true" });
    const track = el("div", { className: "marquee-track" }, copy1, copy2);
    const viewport = el("div", { className: "marquee-viewport" }, track);
    const editIcon = makeIcon("edit", 16);
    editIcon.classList.add("ticker-edit-icon");
    const bar = el("div", { className: "ticker-bar", role: "region", "aria-label": "Informasi berjalan masjid" }, badge, viewport, editIcon);

    bar.addEventListener("click", () => {
      if (bar.classList.contains("clickable") && onOpenTickerAdmin) {
        onOpenTickerAdmin();
      }
    });

    let lastSig = "";
    function update(vs, showEditHint) {
      const s = vs.settings;
      const enabled = vs.tickers.filter((t) => t.isEnabled && t.content && t.content.trim());
      if (!s.runningTextEnabled || enabled.length === 0) {
        bar.classList.add("hidden");
        lastSig = "HIDDEN";
        return;
      }
      bar.classList.remove("hidden");
      const sep = `   ${(s.runningTextSeparator || "✦").trim() || "✦"}   `;
      const combined = enabled.map((t) => t.content.trim()).join(sep) + sep;
      const colors = R.resolveRunningTextColors(s, vs.palette);
      const badgeLabel = (s.runningTextBadgeLabel || "INFO MASJID").trim().toUpperCase() || "INFO MASJID";
      const speed = clamp(Number(s.runningTextSpeed) || 1.0, 0.4, 2.5);
      const fontSize = clamp(Number(s.runningTextFontSizeSp) || 15, 12, 26);
      const bold = Boolean(s.runningTextBold);
      const sig = JSON.stringify([combined, badgeLabel, speed, fontSize, bold, colors.backgroundStart, colors.backgroundCenterCss, colors.text, colors.badgeStart, colors.badgeEnd, colors.onBadge, colors.border, showEditHint]);
      if (sig === lastSig) return;
      lastSig = sig;

      bar.style.background = `linear-gradient(90deg, ${colors.backgroundStart}, ${colors.backgroundCenterCss}, ${colors.backgroundStart})`;
      bar.style.borderColor = colors.border;
      badge.style.background = `linear-gradient(90deg, ${colors.badgeStart}, ${colors.badgeEnd})`;
      badge.style.color = colors.onBadge;
      badgeText.textContent = badgeLabel;
      copy1.textContent = combined;
      copy2.textContent = combined;
      copy1.style.color = colors.text;
      copy2.style.color = colors.text;
      copy1.style.fontSize = fontSize + "px";
      copy2.style.fontSize = fontSize + "px";
      copy1.style.fontWeight = bold ? "700" : "500";
      copy2.style.fontWeight = bold ? "700" : "500";
      bar.classList.toggle("clickable", Boolean(showEditHint));
      editIcon.classList.toggle("hidden", !showEditHint);

      requestAnimationFrame(() => {
        const width = copy1.scrollWidth || combined.length * (fontSize * 0.54);
        const dur = clamp(width / (52 * speed), 10, 180);
        track.style.setProperty("--marquee-dur", dur.toFixed(2) + "s");
      });
    }

    return { el: bar, update };
  }

  /* ---------- Display Canvas Builder ---------- */
  function createDisplaySurface(rootEl, isPreview) {
    return {
      rootEl,
      isPreview,
      lastSig: "",
      refs: {},
      marquee: createMarqueeController(isPreview ? null : () => {
        if (!state.apkSync.active) openAdmin("ticker");
      })
    };
  }

  const mainSurface = createDisplaySurface(dom.mainCanvas, false);
  let tvSurface = null;
  let tvResizeObserver = null;

  function buildLogo(settings, sizeClass) {
    const customLogo = R.sanitizeImageSrc(settings.logoUri);
    const img = el("img", {
      src: customLogo || "./assets/ic_masajidun_logo.jpg",
      alt: "Logo Masjid",
      decoding: "async"
    });
    return el("div", {
      className: `mosque-logo ${sizeClass || ""} ${customLogo ? "has-custom" : ""}`.trim()
    }, img);
  }

  function buildTopHeader(vs, isPortrait, isPreview) {
    const s = vs.settings;
    const clickable = !isPreview && !state.isFullscreen && !vs.apkSynced;
    const locRow = el("div", { className: "mosque-location-row" },
      el("span", { className: "loc-icon" }, makeIcon("location", isPortrait ? 12 : 14)),
      el("span", { className: "mosque-location ellipsis", text: s.mosqueLocationLabel || s.mosqueAddress })
    );
    if (!vs.isOnline) {
      locRow.appendChild(el("span", { className: "connectivity-pill offline" }, makeIcon("cloudOff", 11), "Offline"));
    } else if (vs.isSyncing) {
      locRow.appendChild(el("span", { className: "connectivity-pill syncing" }, makeIcon("sync", 11), "Sinkron"));
    }

    const identity = el("button", {
      type: "button",
      className: `mosque-identity ${clickable ? "clickable" : ""}`,
      disabled: !clickable,
      onClick: clickable ? () => openAdmin("prayer") : null
    },
      buildLogo(s, isPortrait ? "xs" : ""),
      el("div", { className: "mosque-text" },
        el("div", { className: "mosque-name ellipsis", text: s.mosqueName }),
        locRow
      )
    );

    if (isPortrait) {
      return el("header", { className: "top-header" },
        identity,
        el("span", { className: "tz-pill" },
          el("span", { className: "status-dot", style: { background: vs.isOnline ? "var(--status-online)" : "var(--status-offline)" } }),
          vs.tz.code
        )
      );
    }

    const hijriRow = el("div", { className: "date-hijri-row" });
    if (vs.hijriText) hijriRow.appendChild(el("span", { className: "date-hijri ellipsis", text: vs.hijriText }));
    if (vs.hijriText && vs.hijriAr) hijriRow.appendChild(el("span", { className: "date-sep", text: "•" }));
    if (vs.hijriAr) hijriRow.appendChild(el("span", { className: "date-hijri-ar arabic ellipsis", text: vs.hijriAr }));

    return el("header", { className: "top-header" },
      identity,
      el("div", { className: "header-dates" },
        el("div", { className: "date-gregorian ellipsis", text: vs.gregorianText }),
        hijriRow
      )
    );
  }

  function buildDigitalClock(vs, clockSizeCss, refs) {
    const hh = el("span", { className: "clock-digit tnum", text: vs.nowParts.hh });
    const colon = el("span", { className: "clock-colon", text: ":" });
    const mm = el("span", { className: "clock-digit tnum", text: vs.nowParts.mm });
    const ss = el("span", { className: "clock-seconds tnum", text: vs.nowParts.ss });
    const wrap = el("div", {
      className: "digital-clock",
      style: { "--clock-size": clockSizeCss }
    }, hh, colon, mm);
    if (vs.settings.showSeconds) {
      wrap.appendChild(el("div", { className: "clock-side" },
        ss,
        el("span", { className: "clock-tz", text: vs.tz.code })
      ));
    }
    refs.hh = hh; refs.colon = colon; refs.mm = mm; refs.ss = ss;
    return wrap;
  }

  function buildCountdownPill(vs, refs) {
    const label = el("span", { className: "countdown-label ellipsis" });
    const time = el("span", { className: "countdown-time tnum" });
    const pill = el("div", { className: "countdown-pill" },
      el("span", { className: "countdown-dot" }),
      label,
      el("span", { className: "countdown-divider" }),
      time
    );
    refs.countdownPill = pill;
    refs.countdownLabel = label;
    refs.countdownTime = time;
    return pill;
  }

  function buildSlides(vs) {
    const slides = [];
    vs.announcements.filter((a) => a.isActive).forEach((a) => slides.push({ type: "ann", data: a }));
    DATA.QURAN_VERSES.forEach((v) => slides.push({ type: "verse", data: v }));
    DATA.SHORT_HADITHS.forEach((h) => slides.push({ type: "hadith", data: h }));
    const asma = DATA.ASMAUL_HUSNA[Math.abs(vs.nowParts.day + vs.nowParts.month) % DATA.ASMAUL_HUSNA.length];
    slides.push({ type: "asma", data: asma });
    return slides;
  }

  function buildMihrabBox(contentNode, highlightGold, frameStyle, refs) {
    const canvas = el("canvas", { className: "mihrab-canvas", "aria-hidden": "true" });
    refs.mihrabCanvases.push({ canvas, frameStyle });
    return el("div", { className: `mihrab-frame ${highlightGold ? "highlight-gold" : ""}` }, canvas, contentNode);
  }

  function buildInfoSlideStage(vs, refs, isPreview) {
    const slides = buildSlides(vs);
    const total = slides.length;
    const idx = ((vs.insightTick % total) + total) % total;
    const item = slides[idx];
    let body;

    if (item.type === "ann") {
      const a = item.data;
      const top = el("div", { className: "slide-ann-top" },
        el("span", { className: "slide-eyebrow" }, makeIcon("campaign", 12), a.category === "KAJIAN" ? "AGENDA KAJIAN" : a.category === "INFAQ" ? "PROGRAM INFAQ" : "AGENDA MASJID")
      );
      if (a.scheduleText) {
        top.appendChild(el("span", { className: "slide-ann-sched" }, makeIcon("schedule", 12), a.scheduleText));
      }
      body = el("div", { className: "slide-ann slide-body" },
        top,
        el("div", { className: "slide-ann-title", text: a.title }),
        a.description ? el("div", { className: "slide-ann-desc", text: a.description }) : null,
        a.speakerOrOrganizer ? el("div", { className: "slide-ann-speaker", text: `Bersama ${a.speakerOrOrganizer}` }) : null
      );
    } else if (item.type === "verse") {
      const v = item.data;
      body = el("div", { className: "slide-verse slide-body" },
        el("span", { className: "slide-eyebrow" }, makeIcon("book", 12), `AYAT PILIHAN • ${v.surahName}: ${v.ayatNumber}`),
        el("div", { className: "slide-verse-ar arabic", text: v.arabic }),
        el("div", { className: "slide-verse-tr", text: v.translation })
      );
    } else if (item.type === "hadith") {
      const h = item.data;
      body = el("div", { className: "slide-verse slide-body" },
        el("span", { className: "slide-eyebrow" }, makeIcon("sparkle", 12), `HADIS PENDEK • ${h.narrator}`),
        el("div", { className: "slide-verse-ar arabic", text: h.arabic }),
        el("div", { className: "slide-verse-tr", text: h.translation })
      );
    } else {
      const a = item.data;
      body = el("div", { className: "slide-asma slide-body" },
        el("span", { className: "slide-eyebrow" }, makeIcon("sparkle", 12), `ASMAUL HUSNA #${a.number}`),
        el("div", { className: "slide-asma-ar arabic", text: a.arabic }),
        el("div", { className: "slide-asma-latin", text: a.latin }),
        el("div", { className: "slide-asma-dua", text: a.meaning })
      );
    }

    const dotCount = Math.min(total, 8);
    const activeDot = idx % dotCount;
    const dots = el("div", { className: "slide-dots" });
    for (let i = 0; i < dotCount; i++) {
      dots.appendChild(el("button", {
        type: "button",
        className: `slide-dot ${i === activeDot ? "active" : ""}`,
        "aria-label": `Slide ${i + 1}`,
        onClick: isPreview ? null : (ev) => {
          ev.stopPropagation();
          state.manualSlideOffset += (i - activeDot);
          renderAll(false);
        }
      }));
    }

    const inner = el("div", { className: "slide-inner" }, body, dots);
    return buildMihrabBox(inner, item.type === "ann", vs.settings.ornamentFrameStyle, refs);
  }

  function buildPrayerItemsList(vs) {
    const items = [];
    const byId = {};
    vs.slots.forEach((s) => { byId[s.prayer] = s; });
    const pushPrayer = (id) => {
      const meta = DATA.PRAYERS.find((p) => p.id === id);
      const slot = byId[id];
      if (!meta || !slot) return;
      items.push({
        id,
        label: meta.label,
        arabic: meta.arabicLabel,
        time24: slot.time24,
        isNext: slot.isNext,
        isCurrent: slot.isCurrentActive,
        isSyuruq: false
      });
    };
    pushPrayer("SUBUH");
    if (vs.settings.showTerbitTime && vs.terbitTime) {
      items.push({ id: "SYURUQ", label: "SYURUQ", arabic: "الشروق", time24: vs.terbitTime, isNext: false, isCurrent: false, isSyuruq: true });
    }
    pushPrayer("DZUHUR");
    pushPrayer("ASHAR");
    pushPrayer("MAGHRIB");
    pushPrayer("ISYA");
    return items;
  }

  function buildPrayerDock(vs, isCompactGrid, isPreview) {
    if (vs.slots.length === 0) {
      return el("div", { className: "prayer-empty" },
        el("div", { className: "prayer-empty-msg", text: vs.syncError || (vs.isSyncing ? "Memuat jadwal salat dari Aladhan API..." : "Jadwal salat belum tersinkron.") }),
        !isPreview && !vs.apkSynced ? el("button", {
          type: "button",
          className: "btn-primary",
          onClick: () => syncPrayerTimes(true)
        }, makeIcon("refresh", 18), "Sinkronkan Sekarang") : null
      );
    }

    const items = buildPrayerItemsList(vs);
    const makeCell = (it) => {
      let eyebrow;
      if (it.isNext) {
        eyebrow = el("span", { className: "prayer-badge-next", text: vs.isPreAzan ? "SEBENTAR LAGI" : "BERIKUTNYA" });
      } else if (it.isCurrent) {
        eyebrow = el("span", { className: "prayer-badge-now", text: "SAAT INI" });
      } else {
        eyebrow = el("span", { className: "prayer-ar arabic", text: it.arabic });
      }
      return el("div", {
        className: `prayer-cell ${it.isNext ? "is-next" : ""} ${it.isNext && vs.isPreAzan && vs.settings.alertBlinkEnabled ? "is-blinking" : ""} ${it.isCurrent ? "is-current" : ""} ${it.isSyuruq ? "is-syuruq" : ""}`.trim()
      },
        el("div", { className: "prayer-eyebrow" }, eyebrow),
        el("div", { className: "prayer-name ellipsis", text: it.label }),
        el("div", { className: "prayer-time tnum", text: it.time24 })
      );
    };

    const makeStrip = (list) => {
      const strip = el("div", { className: "prayer-strip" });
      list.forEach((it, idx) => {
        strip.appendChild(makeCell(it));
        if (idx < list.length - 1) {
          const next = list[idx + 1];
          strip.appendChild(el("div", { className: (it.isNext || next.isNext) ? "prayer-vgap" : "prayer-vdiv" }));
        }
      });
      return strip;
    };

    if (isCompactGrid) {
      const split = Math.ceil(items.length / 2);
      return el("div", { className: "prayer-dock compact-grid" },
        makeStrip(items.slice(0, split)),
        el("div", { className: "prayer-grid-divider" }),
        makeStrip(items.slice(split))
      );
    }
    return el("div", { className: "prayer-dock" }, makeStrip(items));
  }

  function buildPrayerVerticalList(vs) {
    const list = el("div", { className: "prayer-vlist" });
    buildPrayerItemsList(vs).forEach((it) => {
      list.appendChild(el("div", {
        className: `prayer-vrow ${it.isNext ? "is-next" : ""} ${it.isNext && vs.isPreAzan && vs.settings.alertBlinkEnabled ? "is-blinking" : ""} ${it.isCurrent ? "is-current" : ""}`.trim()
      },
        el("div", { className: "prayer-vrow-left" },
          el("span", { className: "prayer-vrow-label", text: it.label }),
          el("span", { className: "prayer-vrow-ar arabic", text: it.arabic })
        ),
        el("span", { className: "prayer-vrow-time tnum", text: it.time24 })
      ));
    });
    return list;
  }

  function renderDisplaySurface(surface, vs) {
    const isPreview = surface.isPreview;
    const isFs = isPreview ? true : state.isFullscreen;
    const rect = isPreview ? { width: 1280, height: 720 } : surface.rootEl.getBoundingClientRect();
    const isPortrait = !isPreview && rect.height > rect.width * 1.05;
    const s = vs.settings;
    const mode = vs.effectiveMode;
    const showEditHint = !isPreview && !isFs && !vs.apkSynced;

    const slides = buildSlides(vs);
    const activeSlideIdx = ((vs.insightTick % slides.length) + slides.length) % slides.length;
    const slotsSig = vs.slots.map((x) => `${x.prayer}:${x.time24}:${x.isNext ? 1 : 0}:${x.isCurrentActive ? 1 : 0}`).join("|");
    const structSig = JSON.stringify([
      mode, vs.isIqamahBannerActive, vs.activePrayer, s.layoutPreset, isFs, isPortrait, isPreview,
      s.mosqueName, s.mosqueLocationLabel, s.logoUri, s.showSeconds, s.showTerbitTime, s.showIslamicInsights,
      s.ornamentFrameStyle, s.runningTextEnabled, s.alertBlinkEnabled, s.alertSoundEnabled, s.timezone,
      s.jumatKhatib, s.jumatImam, s.jumatMuadzin, s.jumatTopic,
      vs.isOnline, vs.isSyncing, vs.syncError, vs.isAlertMuted, vs.isUrgentBlink, vs.isPreAzan,
      vs.hijriText, vs.hijriAr, vs.gregorianText, vs.sourceCaption, vs.terbitTime, slotsSig,
      activeSlideIdx, state.listVersion, vs.apkSynced
    ]);

    if (surface.lastSig !== structSig) {
      surface.lastSig = structSig;
      const refs = { mihrabCanvases: [] };
      surface.refs = refs;
      const root = surface.rootEl;
      root.className = `display-canvas ${isFs ? "is-fullscreen" : ""} ${isPortrait ? "is-portrait" : ""} ${isPreview ? "is-preview" : ""}`.trim();
      const frag = document.createDocumentFragment();
      let tickerHost = null;

      if (mode === "SHOLAT") {
        const sholatClock = el("strong", { text: `${vs.nowParts.hh}:${vs.nowParts.mm}` });
        const sholatRem = el("span", { text: R.formatMmSs(vs.sholatRemainingSec) });
        refs.sholatClock = sholatClock;
        refs.sholatTimer = sholatRem;
        frag.appendChild(el("div"));
        frag.appendChild(el("div", { className: "canvas-center" },
          el("div", { className: "mode-center-col" },
            el("div", { className: "sholat-circle" }, makeIcon("phoneOff", 42)),
            el("div", { className: "sholat-title", text: "SHOLAT SEDANG BERLANGSUNG" }),
            el("div", { className: "sholat-ar arabic", text: "أَقِيمُوا الصَّلَاةَ وَآتُوا الزَّكَاةَ" }),
            el("div", { className: "sholat-desc", text: "Mohon matikan atau silent ponsel • Luruskan & rapatkan shaf" }),
            el("div", { className: "sholat-note", text: "Layar diredupkan agar jamaah tetap khusyuk melaksanakan salat." }),
            el("div", { className: "sholat-pill" }, sholatClock, "•", "Sisa", sholatRem)
          )
        ));
        frag.appendChild(el("div"));
      } else if (mode === "NORMAL" && s.layoutPreset === "INFORMATIVE_GRID" && !isPortrait) {
        tickerHost = el("div", { className: "ticker-host" });
        const hijriRow = el("div", { className: "date-hijri-row" },
          vs.hijriText ? el("span", { className: "date-hijri", text: vs.hijriText }) : null,
          vs.hijriAr ? el("span", { className: "date-sep", text: "•" }) : null,
          vs.hijriAr ? el("span", { className: "date-hijri-ar arabic", text: vs.hijriAr }) : null
        );
        frag.appendChild(el("div", { className: "sidebar-layout" },
          el("aside", { className: "sidebar-pane" },
            el("div", { className: "mosque-identity" },
              buildLogo(s, "sm"),
              el("div", { className: "mosque-text" },
                el("div", { className: "mosque-name ellipsis", text: s.mosqueName }),
                el("div", { className: "mosque-location ellipsis", text: s.mosqueLocationLabel })
              )
            ),
            el("div", { className: "sidebar-divider" }),
            buildDigitalClock(vs, "clamp(48px, 4.6vw, 68px)", refs),
            el("div", { style: { height: "10px" } }),
            buildCountdownPill(vs, refs),
            el("div", { className: "sidebar-divider" }),
            el("div", { className: "sidebar-prayer-scroll" },
              vs.slots.length > 0 ? buildPrayerVerticalList(vs) : buildPrayerDock(vs, false, isPreview)
            )
          ),
          el("section", { className: "sidebar-stage" },
            el("div", { className: "sidebar-stage-top" },
              el("div", { className: "header-dates" },
                el("div", { className: "date-gregorian", text: vs.gregorianText }),
                hijriRow
              )
            ),
            el("div", { className: "sidebar-stage-center" },
              s.showIslamicInsights ? buildInfoSlideStage(vs, refs, isPreview) : null
            ),
            tickerHost
          )
        ));
      } else if (mode === "NORMAL") {
        frag.appendChild(buildTopHeader(vs, isPortrait, isPreview));
        tickerHost = el("div", { className: "ticker-host" });
        if (isPortrait) {
          frag.appendChild(el("div", { className: "canvas-center no-pad" },
            el("div", { className: "hero-portrait" },
              el("div", { className: "portrait-date-stack" },
                el("div", { className: "portrait-date-greg", text: vs.gregorianText }),
                vs.hijriText ? el("div", { className: "portrait-date-hijri", text: vs.hijriText }) : null,
                vs.hijriAr ? el("div", { className: "portrait-date-ar arabic", text: vs.hijriAr }) : null
              ),
              el("div", { className: `portrait-clock-wrap ${s.layoutPreset === "FOCUS_CLOCK" ? "focus-pad" : ""}` },
                buildDigitalClock(vs, "clamp(58px, 16vw, 76px)", refs),
                buildCountdownPill(vs, refs),
                vs.sourceCaption ? el("div", { className: "source-caption ellipsis", text: vs.sourceCaption }) : null
              ),
              s.showIslamicInsights && s.layoutPreset !== "FOCUS_CLOCK" ? buildInfoSlideStage(vs, refs, isPreview) : null,
              s.layoutPreset === "INFORMATIVE_GRID" && vs.slots.length > 0 ? el("div", { className: "portrait-vertical-panel" }, buildPrayerVerticalList(vs)) : null
            )
          ));
        } else if (s.layoutPreset === "FOCUS_CLOCK" || !s.showIslamicInsights) {
          const verse = DATA.QURAN_VERSES[Math.abs(vs.insightTick) % DATA.QURAN_VERSES.length];
          frag.appendChild(el("div", { className: "canvas-center" },
            el("div", { className: "hero-focus" },
              buildDigitalClock(vs, "clamp(88px, 10vw, 152px)", refs),
              buildCountdownPill(vs, refs),
              vs.sourceCaption ? el("div", { className: "source-caption", text: vs.sourceCaption }) : null,
              s.showIslamicInsights ? el("div", { className: "focus-quote", text: `“${verse.translation}” — ${verse.surahName}: ${verse.ayatNumber}` }) : null
            )
          ));
        } else {
          frag.appendChild(el("div", { className: "canvas-center" },
            el("div", { className: "hero-split" },
              el("div", { className: "hero-split-left" },
                buildDigitalClock(vs, "clamp(72px, 8.2vw, 128px)", refs),
                buildCountdownPill(vs, refs),
                vs.sourceCaption ? el("div", { className: "source-caption ellipsis", text: vs.sourceCaption }) : null
              ),
              el("div", { className: "hero-split-right" },
                buildInfoSlideStage(vs, refs, isPreview)
              )
            )
          ));
        }
        const bottom = el("div", { className: "canvas-bottom-group" });
        if (!(isPortrait && s.layoutPreset === "INFORMATIVE_GRID" && vs.slots.length > 0)) {
          bottom.appendChild(buildPrayerDock(vs, isPortrait, isPreview));
        }
        bottom.appendChild(tickerHost);
        frag.appendChild(bottom);
      } else if (mode === "AZAN") {
        frag.appendChild(buildTopHeader(vs, isPortrait, isPreview));
        tickerHost = el("div", { className: "ticker-host" });
        const azTimer = el("div", { className: "alert-countdown-text tnum" });
        const azFill = el("div", { className: "alert-progress-fill" });
        refs.azanTimer = azTimer; refs.azanFill = azFill;
        const actions = (!isPreview && !vs.apkSynced) ? el("div", { className: "alert-actions" },
          el("button", { type: "button", className: "btn-primary gold", onClick: skipAzanToIqamah }, makeIcon("skipNext", 18), "Lewati ke Iqamah"),
          s.alertSoundEnabled ? el("button", {
            type: "button",
            className: "btn-outlined gold",
            onClick: () => { state.isAlertMuted = !state.isAlertMuted; renderAll(false); }
          }, makeIcon(vs.isAlertMuted ? "volumeOff" : "volumeUp", 18), vs.isAlertMuted ? "Suara Dibisukan" : "Bisukan Suara") : null
        ) : null;

        frag.appendChild(el("div", { className: "canvas-center" },
          el("div", { className: "mode-center-col" },
            el("div", { className: "azan-bell-wrap" },
              s.alertBlinkEnabled ? el("div", { className: "azan-halo" }) : null,
              el("div", { className: `azan-bell-circle ${s.alertBlinkEnabled ? "blinking" : ""}` }, makeIcon("bell", 36))
            ),
            el("div", { className: "azan-arabic arabic", text: "اللهُ أَكْبَرُ اللهُ أَكْبَرُ" }),
            el("div", { className: `azan-badge ${s.alertBlinkEnabled ? "blinking" : ""}`, text: "WAKTU AZAN" }),
            el("div", { className: "azan-title", text: `SALAT ${vs.activePrayer}` }),
            el("div", { className: "azan-subtitle", text: s.mosqueName }),
            el("div", { className: "alert-countdown-card" },
              azTimer,
              el("div", { className: "alert-progress-track" }, azFill)
            ),
            actions
          )
        ));
        frag.appendChild(el("div", { className: "canvas-bottom-group" }, buildPrayerDock(vs, isPortrait, isPreview), tickerHost));
      } else if (mode === "IQAMAH") {
        frag.appendChild(buildTopHeader(vs, isPortrait, isPreview));
        tickerHost = el("div", { className: "ticker-host" });
        const centerCol = el("div", { className: "mode-center-col" });
        if (vs.isIqamahBannerActive) {
          centerCol.appendChild(el("div", { className: `iqamah-banner ${s.alertBlinkEnabled ? "blinking" : ""}` },
            el("div", { className: "iqamah-banner-ar arabic", text: "قَدْ قَامَتِ الصَّلَاةُ" }),
            el("div", { className: "iqamah-banner-title", text: "IQAMAH" }),
            el("div", { className: "iqamah-banner-sub", text: `SALAT ${vs.activePrayer} AKAN DIMULAI` }),
            el("div", { className: "iqamah-banner-note", text: "LURUSKAN & RAPATKAN SHAF" })
          ));
        } else {
          const iqTimer = el("div", { className: "iqamah-timer tnum" });
          const iqFill = el("div", { className: "alert-progress-fill" });
          refs.iqamahTimer = iqTimer; refs.iqamahFill = iqFill;
          centerCol.appendChild(el("div", { className: `iqamah-heading-pill ${vs.isUrgentBlink ? "warning" : ""}` }, makeIcon("timer", 18), `MENUJU IQAMAH ${vs.activePrayer}`));
          centerCol.appendChild(el("div", { className: `iqamah-box ${vs.isUrgentBlink ? "warning" : ""} ${vs.isUrgentBlink && s.alertBlinkEnabled ? "blinking" : ""}` },
            iqTimer,
            el("div", { className: "alert-progress-track" }, iqFill)
          ));
          centerCol.appendChild(el("div", { className: "iqamah-dua-ar arabic", text: "الدُّعَاءُ لَا يُرَدُّ بَيْنَ الْأَذَانِ وَالْإِقَامَةِ" }));
          centerCol.appendChild(el("div", { className: "iqamah-dua-tr", text: "“Doa antara azan dan iqamah tidak akan ditolak.” (HR. Abu Dawud)" }));
          if (!isPreview && !vs.apkSynced && s.alertSoundEnabled) {
            centerCol.appendChild(el("button", {
              type: "button",
              className: "btn-outlined gold",
              onClick: () => { state.isAlertMuted = !state.isAlertMuted; renderAll(false); }
            }, makeIcon(vs.isAlertMuted ? "volumeOff" : "volumeUp", 18), vs.isAlertMuted ? "Suara Dibisukan" : "Bisukan Suara"));
          }
        }
        frag.appendChild(el("div", { className: "canvas-center" }, centerCol));
        frag.appendChild(el("div", { className: "canvas-bottom-group" }, buildPrayerDock(vs, isPortrait, isPreview), tickerHost));
      } else if (mode === "JUMAT") {
        frag.appendChild(buildTopHeader(vs, isPortrait, isPreview));
        tickerHost = el("div", { className: "ticker-host" });
        const jClock = el("div", { className: "jumat-clock tnum", text: `${vs.nowParts.hh}:${vs.nowParts.mm}:${vs.nowParts.ss}` });
        refs.jumatClock = jClock;
        const officerCard = (iconName, role, name) => el("div", { className: "jumat-card" },
          el("div", { className: "jumat-card-icon" }, makeIcon(iconName, 18)),
          el("div", null,
            el("div", { className: "jumat-role", text: role }),
            el("div", { className: "jumat-officer-name", text: name || "-" })
          )
        );
        frag.appendChild(el("div", { className: "canvas-center" },
          el("div", { className: "jumat-wrap" },
            el("div", { className: "jumat-badge" }, makeIcon("mosque", 20), "KHUTBAH & SHOLAT JUMAT"),
            el("div", { className: "jumat-hadith arabic", text: "إِذَا قُلْتَ لِصَاحِبِكَ يَوْمَ الْجُمُعَةِ أَنْصِتْ وَالْإِمَامُ يَخْطُبُ فَقَدْ لَغَوْتَ" }),
            el("div", { className: "jumat-etiquette", text: "Harap diam & menyimak khutbah dengan khidmat • Matikan atau silent HP" }),
            el("div", { className: "jumat-officers" },
              officerCard("voice", "KHATIB", s.jumatKhatib),
              officerCard("mosque", "IMAM", s.jumatImam),
              officerCard("person", "MUADZIN", s.jumatMuadzin)
            ),
            el("div", { className: "jumat-topic-bar" },
              el("div", null,
                el("div", { className: "jumat-role", text: "TEMA KHUTBAH JUMAT" }),
                el("div", { className: "jumat-topic-title", text: s.jumatTopic || "-" })
              ),
              jClock
            )
          )
        ));
        frag.appendChild(el("div", { className: "canvas-bottom-group" }, tickerHost));
      } else if (mode === "PENGUMUMAN") {
        frag.appendChild(buildTopHeader(vs, isPortrait, isPreview));
        tickerHost = el("div", { className: "ticker-host" });
        const activeList = vs.announcements.filter((a) => a.isActive);
        const grid = el("div", { className: "pengumuman-grid" });
        if (activeList.length === 0) {
          grid.appendChild(el("div", { className: "bulletin-card", style: { gridColumn: "1 / -1", alignItems: "center", textAlign: "center", padding: "32px" } },
            el("div", { className: "bulletin-title", text: "Belum ada pengumuman aktif" }),
            el("div", { className: "bulletin-desc", text: "Tambahkan informasi kajian atau kegiatan masjid melalui Panel Admin." })
          ));
        } else {
          activeList.forEach((a) => {
            grid.appendChild(el("article", { className: "bulletin-card" },
              el("div", { style: { display: "flex", alignItems: "center", justifyContent: "space-between", gap: "8px", flexWrap: "wrap" } },
                el("span", { className: "cat-chip", text: a.category }),
                a.scheduleText ? el("span", { className: "slide-ann-sched" }, makeIcon("schedule", 12), a.scheduleText) : null
              ),
              el("div", { className: "bulletin-title", text: a.title }),
              a.description ? el("div", { className: "bulletin-desc", text: a.description }) : null,
              a.speakerOrOrganizer ? el("div", { className: "bulletin-speaker", text: `Bersama ${a.speakerOrOrganizer}` }) : null
            ));
          });
        }
        frag.appendChild(el("div", { className: "canvas-center" },
          el("div", { className: "pengumuman-wrap" },
            el("div", { className: "pengumuman-head" },
              el("div", { className: "pengumuman-head-left" },
                makeIcon("campaign", 22),
                el("div", { className: "pengumuman-head-title ellipsis", text: "PAPAN PENGUMUMAN & AGENDA MASJID" })
              ),
              el("span", { className: "count-pill", text: `${activeList.length} agenda aktif` })
            ),
            grid
          )
        ));
        frag.appendChild(el("div", { className: "canvas-bottom-group" }, buildPrayerDock(vs, isPortrait, isPreview), tickerHost));
      } else {
        // ISTIRAHAT
        if (isFs) {
          frag.appendChild(el("div", { className: "istirahat-top-strip" },
            el("div", { className: "istirahat-top-left" }, makeIcon("mosque", 16), el("span", { className: "ellipsis", text: s.mosqueName })),
            el("div", { className: "istirahat-top-right ellipsis", text: vs.hijriText || vs.gregorianText })
          ));
        } else {
          frag.appendChild(buildTopHeader(vs, isPortrait, isPreview));
        }
        tickerHost = el("div", { className: "ticker-host" });
        const iClock = el("div", { className: "istirahat-clock tnum", text: `${vs.nowParts.hh}:${vs.nowParts.mm}:${vs.nowParts.ss}` });
        refs.istirahatClock = iClock;
        const pool = DATA.QURAN_VERSES.map((v) => ({ ar: v.arabic, tr: v.translation, ref: `${v.surahName}: ${v.ayatNumber}` }))
          .concat(DATA.SHORT_HADITHS.map((h) => ({ ar: h.arabic, tr: h.translation, ref: `${h.title} • ${h.narrator}` })));
        const pick = pool[Math.abs(vs.insightTick) % pool.length];
        const asma = DATA.ASMAUL_HUSNA[Math.abs(vs.insightTick) % DATA.ASMAUL_HUSNA.length];
        frag.appendChild(el("div", { className: "canvas-center" },
          el("div", { className: "istirahat-wrap" },
            el("div", { className: "istirahat-badge" }, makeIcon("selfImprovement", 16), "MODE ISTIRAHAT & TADABBUR"),
            iClock,
            buildMihrabBox(
              el("div", { className: "istirahat-verse-inner" },
                el("div", { className: "istirahat-ar arabic", text: pick.ar }),
                el("div", { className: "istirahat-tr", text: `“${pick.tr}”` }),
                el("div", { className: "istirahat-ref", text: pick.ref })
              ),
              true, s.ornamentFrameStyle, refs
            ),
            el("div", { className: "istirahat-asma-pill" },
              el("span", { className: "arabic", style: { fontSize: "20px", color: "var(--gold)" }, text: asma.arabic }),
              el("strong", { text: asma.latin }),
              el("span", { style: { color: "var(--text-secondary)" }, text: `• ${asma.meaning}` })
            )
          )
        ));
        frag.appendChild(el("div", { className: "canvas-bottom-group" }, tickerHost));
      }

      root.replaceChildren(frag);
      refs.tickerHost = tickerHost;
      if (refs.mihrabCanvases.length > 0) {
        requestAnimationFrame(() => {
          refs.mihrabCanvases.forEach(({ canvas, frameStyle }) => {
            R.drawMihrabFrame(canvas, frameStyle, vs.palette.ornamentColor, vs.palette.primary);
          });
        });
      }
    }

    if (surface.refs.tickerHost) {
      surface.marquee.update(vs, showEditHint);
      if (surface.marquee.el.parentNode !== surface.refs.tickerHost) {
        surface.refs.tickerHost.appendChild(surface.marquee.el);
      }
    }
    patchDisplayTick(surface, vs);
  }

  function patchDisplayTick(surface, vs) {
    const r = surface.refs;
    if (r.hh) r.hh.textContent = vs.nowParts.hh;
    if (r.mm) r.mm.textContent = vs.nowParts.mm;
    if (r.ss) r.ss.textContent = vs.nowParts.ss;
    if (r.colon) r.colon.classList.toggle("dim", vs.nowParts.second % 2 === 1);
    if (r.countdownPill) {
      r.countdownPill.classList.toggle("blinking", vs.isPreAzan && vs.settings.alertBlinkEnabled);
      r.countdownPill.style.setProperty("--prog", String(vs.prayerProgress.toFixed(4)));
      r.countdownLabel.textContent = vs.nextPrayer
        ? (vs.isPreAzan ? `SEBENTAR LAGI ${vs.nextPrayer}` : `MENUJU ${vs.nextPrayer}`)
        : "MENUNGGU JADWAL";
      r.countdownTime.textContent = vs.countdownText;
    }
    if (r.azanTimer) {
      r.azanTimer.textContent = `Menuju Iqamah • ${R.formatMmSs(vs.azanRemainingSec)}`;
      r.azanFill.style.width = `${(clamp(vs.azanRemainingSec / Math.max(1, vs.azanTotalSec), 0, 1) * 100).toFixed(1)}%`;
    }
    if (r.iqamahTimer) {
      r.iqamahTimer.textContent = R.formatMmSs(vs.iqamahRemainingSec);
      r.iqamahFill.style.width = `${(clamp(vs.iqamahRemainingSec / Math.max(1, vs.iqamahTotalSec), 0, 1) * 100).toFixed(1)}%`;
    }
    if (r.sholatClock) r.sholatClock.textContent = `${vs.nowParts.hh}:${vs.nowParts.mm}`;
    if (r.sholatTimer) r.sholatTimer.textContent = R.formatMmSs(vs.sholatRemainingSec);
    if (r.jumatClock) r.jumatClock.textContent = `${vs.nowParts.hh}:${vs.nowParts.mm}:${vs.nowParts.ss}`;
    if (r.istirahatClock) r.istirahatClock.textContent = `${vs.nowParts.hh}:${vs.nowParts.mm}:${vs.nowParts.ss}`;
  }

  /* ---------- Floating Bars & HUD ---------- */
  function renderBottomBar(vs) {
    if (state.isFullscreen || state.activeOverlay) {
      dom.bottomControlBar.classList.add("hidden");
      return;
    }
    dom.bottomControlBar.classList.remove("hidden");
    const btn = (icon, label, highlight, onClick) => el("button", {
      type: "button",
      className: `control-item ${highlight ? "highlight" : ""}`,
      onClick
    }, makeIcon(icon, 21), el("span", { className: "control-item-label ellipsis", text: label }));

    dom.bottomControlBar.replaceChildren(
      btn("grid", "7 Mode", Boolean(state.manual || vs.isSimulationRunning), () => { state.activeSheet = true; renderModeSheet(); }),
      btn("book", "Islami", false, () => openOverlay("islamic")),
      btn("tv", "TV 16:9", false, () => openOverlay("tv")),
      btn("fullscreen", "Penuh", false, () => setFullscreen(true, true)),
      btn("admin", "Admin", false, () => openAdmin("hub"))
    );
  }

  function renderFullscreenHud(vsArg) {
    if (!state.isFullscreen || state.activeOverlay) {
      dom.fullscreenHud.classList.add("hidden");
      dom.fullscreenHud.classList.remove("visible");
      return;
    }
    dom.fullscreenHud.classList.remove("hidden");
    dom.fullscreenHud.classList.toggle("visible", state.hudVisible);
    dom.fullscreenHud.setAttribute("aria-hidden", state.hudVisible ? "false" : "true");
    if (!state.hudVisible) return;

    const vs = vsArg || computeViewState(false);
    const idx = Math.max(0, DATA.DISPLAY_MODES.findIndex((m) => m.id === vs.effectiveMode));
    const currentMeta = DATA.DISPLAY_MODES[idx];

    const dock = el("div", { className: "hud-dock" },
      el("button", {
        type: "button",
        className: `hud-dock-pill ${!state.manual && !vs.isSimulationRunning ? "selected" : ""}`,
        onClick: () => { selectDisplayMode("AUTO"); showHudTemporarily(); }
      }, "Otomatis")
    );
    DATA.DISPLAY_MODES.forEach((m) => {
      const isSelected = state.manual && state.manual.mode === m.id;
      const isCurrent = vs.effectiveMode === m.id;
      dock.appendChild(el("button", {
        type: "button",
        className: `hud-dock-pill ${isSelected ? "selected" : isCurrent ? "current" : ""}`,
        onClick: () => { selectDisplayMode(m.id); showHudTemporarily(); }
      }, makeIcon(m.icon, 16), m.shortLabel));
    });

    dom.fullscreenHud.replaceChildren(
      el("div", { className: "hud-top" },
        el("button", {
          type: "button",
          className: "hud-mode-pill",
          onClick: () => { state.activeSheet = true; renderModeSheet(); }
        },
          el("span", { className: "hud-counter", text: `${idx + 1}/7` }),
          el("strong", { text: currentMeta.label }),
          el("span", { style: { fontSize: "11px", color: "var(--text-secondary)" }, text: state.manual ? "Manual" : "Otomatis" })
        ),
        el("div", { className: "hud-top-actions" },
          el("button", { type: "button", className: "hud-circle-btn", "aria-label": "Mode sebelumnya", onClick: () => cycleDisplayMode(-1) }, makeIcon("prev", 22)),
          el("button", { type: "button", className: "hud-circle-btn", "aria-label": "Mode berikutnya", onClick: () => cycleDisplayMode(1) }, makeIcon("next", 22)),
          el("button", { type: "button", className: "hud-circle-btn gold", "aria-label": "Panel Admin", onClick: () => { setFullscreen(false, true); openAdmin("hub"); } }, makeIcon("admin", 20)),
          el("button", { type: "button", className: "hud-circle-btn", "aria-label": "Keluar layar penuh", onClick: () => setFullscreen(false, true) }, makeIcon("fullscreenExit", 20))
        )
      ),
      el("div", { className: "hud-bottom" },
        el("div", { className: "hud-hint", text: "Ketuk layar untuk menyembunyikan kontrol • Tombol 1–7 / ← → / F" }),
        dock
      )
    );
  }

  /* ---------- 7-Mode Picker Sheet ---------- */
  function renderModeSheet() {
    if (!state.activeSheet) {
      dom.modeSheetBackdrop.classList.add("hidden");
      return;
    }
    const vs = computeViewState(false);
    dom.modeSheetBackdrop.classList.remove("hidden");
    const grid = el("div", { className: "mode-gallery-grid" });
    const canvases = [];

    DATA.DISPLAY_MODES.forEach((m, i) => {
      const isSelected = vs.effectiveMode === m.id;
      const cv = el("canvas", { className: "mode-thumb-canvas" });
      canvases.push({ cv, id: m.id });
      const card = el("div", {
        className: `mode-card ${isSelected ? "selected" : ""}`,
        role: "button",
        tabIndex: 0,
        onClick: () => { selectDisplayMode(m.id); state.activeSheet = false; renderModeSheet(); },
        onKeydown: (ev) => { if (ev.key === "Enter" || ev.key === " ") { ev.preventDefault(); selectDisplayMode(m.id); state.activeSheet = false; renderModeSheet(); } }
      },
        el("div", { className: "mode-thumb-wrap" },
          cv,
          el("span", { className: "mode-thumb-num", text: `${i + 1}/7` }),
          isSelected ? el("span", { className: "mode-thumb-check" }, makeIcon("check", 16)) : null
        ),
        el("div", { className: "mode-card-footer" },
          el("div", { style: { flex: 1, minWidth: 0 } },
            el("div", { className: "mode-card-title" }, makeIcon(m.icon, 15), el("span", { className: "ellipsis", text: m.shortLabel })),
            el("div", { className: "mode-card-sub", text: m.subtitle })
          ),
          el("button", {
            type: "button",
            className: "icon-btn",
            "aria-label": `Buka ${m.label} layar penuh`,
            onClick: (ev) => {
              ev.stopPropagation();
              selectDisplayMode(m.id);
              state.activeSheet = false;
              renderModeSheet();
              setFullscreen(true, true);
            }
          }, makeIcon("fullscreen", 20))
        )
      );
      grid.appendChild(card);
    });

    const panel = el("div", { className: "sheet-panel", onClick: (ev) => ev.stopPropagation() },
      el("div", { className: "sheet-handle" }),
      el("div", { style: { display: "flex", alignItems: "center", justifyContent: "space-between", gap: "8px" } },
        el("div", null,
          el("div", { className: "overlay-title", text: "7 Mode Tampilan Layar Penuh" }),
          el("div", { className: "overlay-subtitle", text: "Pilih tampilan utama masjid atau ketuk ikon layar penuh pada tiap mode." })
        ),
        el("button", { type: "button", className: "icon-btn", "aria-label": "Tutup", onClick: () => { state.activeSheet = false; renderModeSheet(); } }, makeIcon("close", 22))
      ),
      el("div", { className: "chip-row" },
        el("button", {
          type: "button",
          className: `chip ${!state.manual && !vs.isSimulationRunning ? "selected" : ""}`,
          onClick: () => { selectDisplayMode("AUTO"); state.activeSheet = false; renderModeSheet(); }
        }, makeIcon("schedule", 15), "Otomatis (Ikuti Jadwal)"),
        !vs.apkSynced ? el("button", {
          type: "button",
          className: "chip",
          onClick: () => { vs.isSimulationRunning ? stopSimulation() : startSimulation(); }
        }, makeIcon(vs.isSimulationRunning ? "stop" : "play", 15), vs.isSimulationRunning ? "Hentikan Simulasi" : "Simulasi Cepat (27 dtk)") : null
      ),
      grid
    );
    dom.modeSheetBackdrop.replaceChildren(panel);
    requestAnimationFrame(() => {
      canvases.forEach(({ cv, id }) => R.drawModeSchematic(cv, id, vs.palette));
    });
  }

  /* ---------- Overlay Management ---------- */
  function openOverlay(name) {
    state.activeOverlay = name;
    renderOverlays();
    renderBottomBar(computeViewState(false));
  }

  function openAdmin(page) {
    state.adminPage = page || "hub";
    openOverlay("admin");
  }

  function closeOverlay() {
    if (tvResizeObserver) { tvResizeObserver.disconnect(); tvResizeObserver = null; }
    tvSurface = null;
    state.activeOverlay = null;
    dom.islamicOverlay.classList.add("hidden");
    dom.tvPreviewOverlay.classList.add("hidden");
    dom.adminOverlay.classList.add("hidden");
    renderBottomBar(computeViewState(false));
    renderFullscreenHud();
  }

  function buildOverlayTopbar(title, subtitle, onBack, rightNode) {
    return el("div", { className: "overlay-topbar" },
      el("button", { type: "button", className: "icon-btn", "aria-label": "Kembali", onClick: onBack }, makeIcon("back", 22)),
      el("div", { style: { flex: 1, minWidth: 0 } },
        el("div", { className: "overlay-title ellipsis", text: title }),
        subtitle ? el("div", { className: "overlay-subtitle ellipsis", text: subtitle }) : null
      ),
      rightNode || null
    );
  }

  function renderOverlays() {
    dom.islamicOverlay.classList.toggle("hidden", state.activeOverlay !== "islamic");
    dom.tvPreviewOverlay.classList.toggle("hidden", state.activeOverlay !== "tv");
    dom.adminOverlay.classList.toggle("hidden", state.activeOverlay !== "admin");
    if (state.activeOverlay === "islamic") renderIslamicHub();
    if (state.activeOverlay === "tv") renderTvPreview();
    if (state.activeOverlay === "admin") renderAdminOverlay();
  }

  /* ---------- Khazanah Islami (6 Tabs) ---------- */
  function renderIslamicHub() {
    const vs = computeViewState(false);
    const tabs = ["Asmaul Husna", "Ayat Pilihan", "Hadis Pendek", "Doa Harian", "Kajian & Kegiatan", "Kalender Hijriah"];
    const tabBar = el("div", { className: "overlay-tabs" });
    tabs.forEach((label, i) => {
      tabBar.appendChild(el("button", {
        type: "button",
        className: `tab-btn ${state.islamicTab === i ? "active" : ""}`,
        onClick: () => { state.islamicTab = i; renderIslamicHub(); }
      }, label));
    });

    const container = el("div", { className: "overlay-container" });
    if (state.islamicTab === 0) {
      const grid = el("div", { className: "asma-grid" });
      const fillAsma = () => {
        const q = state.asmaQuery.trim().toLowerCase();
        const filtered = DATA.ASMAUL_HUSNA.filter((a) =>
          !q || a.latin.toLowerCase().includes(q) || a.meaning.toLowerCase().includes(q) || String(a.number) === q
        );
        grid.replaceChildren(...filtered.map((a) => el("div", { className: "asma-card" },
          el("span", { className: "asma-num", text: String(a.number) }),
          el("div", { className: "arabic", style: { fontSize: "28px", color: "var(--gold)" }, text: a.arabic }),
          el("strong", { style: { fontSize: "14px" }, text: a.latin }),
          el("div", { style: { fontSize: "11.5px", color: "var(--text-secondary)" }, text: a.meaning })
        )));
      };
      const search = el("input", {
        type: "search",
        className: "field-input",
        placeholder: "Cari dari 99 Asmaul Husna (mis. Ar-Rahman, nomor, atau arti)...",
        value: state.asmaQuery,
        onInput: (ev) => { state.asmaQuery = ev.target.value; fillAsma(); }
      });
      fillAsma();
      container.appendChild(search);
      container.appendChild(grid);
    } else if (state.islamicTab === 1) {
      DATA.QURAN_VERSES.forEach((v) => {
        container.appendChild(el("div", { className: "section-card" },
          el("div", { style: { display: "flex", justifyContent: "space-between", alignItems: "center", gap: "8px" } },
            el("span", { className: "section-title", text: `${v.surahName} : ${v.ayatNumber}` }),
            el("span", { className: "cat-chip", text: v.themeTag })
          ),
          el("div", { className: "arabic", style: { fontSize: "26px", lineHeight: "1.7", color: "var(--gold)", textAlign: "right" }, text: v.arabic }),
          el("div", { style: { fontSize: "14px", lineHeight: "1.55" }, text: v.translation })
        ));
      });
    } else if (state.islamicTab === 2) {
      DATA.SHORT_HADITHS.forEach((h) => {
        container.appendChild(el("div", { className: "section-card" },
          el("span", { className: "section-title", text: h.title }),
          el("div", { className: "arabic", style: { fontSize: "24px", lineHeight: "1.7", color: "var(--gold)", textAlign: "right" }, text: h.arabic }),
          el("div", { style: { fontSize: "14px", lineHeight: "1.55" }, text: h.translation }),
          el("div", { style: { fontSize: "12px", color: "var(--primary)", fontWeight: "700" }, text: h.narrator })
        ));
      });
    } else if (state.islamicTab === 3) {
      DATA.DAILY_DUAS.forEach((d) => {
        container.appendChild(el("div", { className: "section-card" },
          el("span", { className: "section-title", text: d.title }),
          el("div", { className: "arabic", style: { fontSize: "24px", lineHeight: "1.7", color: "var(--gold)", textAlign: "right" }, text: d.arabic }),
          el("div", { style: { fontSize: "13px", fontStyle: "italic", color: "var(--text-secondary)" }, text: d.latin }),
          el("div", { style: { fontSize: "14px", lineHeight: "1.55" }, text: d.translation })
        ));
      });
    } else if (state.islamicTab === 4) {
      const list = vs.announcements.filter((a) => a.isActive);
      if (list.length === 0) {
        container.appendChild(el("div", { className: "section-card" }, el("div", { className: "section-desc", text: "Belum ada agenda kajian atau kegiatan aktif." })));
      } else {
        list.forEach((a) => {
          container.appendChild(el("div", { className: "section-card" },
            el("div", { style: { display: "flex", justifyContent: "space-between", gap: "8px", flexWrap: "wrap" } },
              el("span", { className: "cat-chip", text: a.category }),
              a.scheduleText ? el("span", { className: "slide-ann-sched" }, makeIcon("schedule", 12), a.scheduleText) : null
            ),
            el("strong", { style: { fontSize: "17px" }, text: a.title }),
            el("div", { className: "section-desc", style: { fontSize: "13.5px" }, text: a.description }),
            a.speakerOrOrganizer ? el("div", { style: { fontSize: "12.5px", color: "var(--primary)", fontWeight: "600" }, text: `Bersama ${a.speakerOrOrganizer}` }) : null
          ));
        });
      }
    } else {
      container.appendChild(el("div", { className: "section-card summary" },
        el("div", { className: "section-title", text: "Tanggal Hijriah Hari Ini" }),
        el("div", { style: { fontSize: "20px", fontWeight: "700" }, text: vs.hijriText || "Menunggu sinkronisasi jadwal" }),
        vs.hijriAr ? el("div", { className: "arabic", style: { fontSize: "24px", color: "var(--gold)" }, text: vs.hijriAr }) : null,
        el("div", { className: "section-desc", text: vs.gregorianText })
      ));
      const mGrid = el("div", { className: "asma-grid" });
      DATA.HIJRI_MONTHS.forEach((m) => {
        mGrid.appendChild(el("div", { className: "asma-card" },
          el("span", { className: "asma-num", text: String(m.number) }),
          el("div", { className: "arabic", style: { fontSize: "24px", color: "var(--gold)" }, text: m.arabic }),
          el("strong", { text: m.name })
        ));
      });
      container.appendChild(mGrid);
    }

    dom.islamicOverlay.replaceChildren(
      buildOverlayTopbar("Khazanah Islami", "Asmaul Husna, Ayat, Hadis, Doa & Kalender Hijriah", closeOverlay),
      tabBar,
      el("div", { className: "overlay-scroll" }, container)
    );
  }

  /* ---------- TV 16:9 Preview Overlay ---------- */
  function renderTvPreview(existingVs) {
    const vs = existingVs || computeViewState(false);
    if (!tvSurface) {
      const clonedBackdrop = dom.mainBackdrop.cloneNode(true);
      clonedBackdrop.id = "tvBackdrop";
      const stageCanvas = el("div", { className: "display-canvas is-preview is-fullscreen" });
      const stageRoot = el("div", { className: "tv-stage-root" }, clonedBackdrop, stageCanvas);
      const scaler = el("div", { className: "tv-scaler" }, stageRoot);
      const viewport = el("div", { className: "tv-viewport" }, scaler);
      const bezel = el("div", { className: "tv-bezel" }, viewport);

      tvSurface = createDisplaySurface(stageCanvas, true);
      tvSurface.backdropEl = clonedBackdrop;
      state.lastTvBackdropKey = "";

      const updateScale = () => {
        const vw = viewport.clientWidth || 640;
        const scale = vw / 1280;
        scaler.style.transform = `scale(${scale.toFixed(5)})`;
      };
      if (typeof ResizeObserver !== "undefined") {
        tvResizeObserver = new ResizeObserver(updateScale);
        tvResizeObserver.observe(viewport);
      }
      requestAnimationFrame(updateScale);

      const controlsHost = el("div", { className: "overlay-container", style: { marginTop: "14px" } });
      tvSurface.controlsHost = controlsHost;

      dom.tvPreviewOverlay.replaceChildren(
        buildOverlayTopbar("Preview Tampilan TV (16:9)", "Skala nyata 1280×720 Full HD", closeOverlay),
        el("div", { className: "overlay-scroll" },
          el("div", { className: "overlay-container", style: { maxWidth: "960px" } }, bezel, controlsHost)
        )
      );
    }

    const modeChips = el("div", { className: "chip-row" },
      el("button", { type: "button", className: `chip ${!state.manual ? "selected" : ""}`, onClick: () => selectDisplayMode("AUTO") }, "Otomatis"),
      ...DATA.DISPLAY_MODES.map((m) => el("button", {
        type: "button",
        className: `chip ${vs.effectiveMode === m.id && state.manual ? "selected" : ""}`,
        onClick: () => selectDisplayMode(m.id)
      }, makeIcon(m.icon, 15), m.shortLabel))
    );

    const layoutChips = el("div", { className: "chip-row" },
      ...DATA.LAYOUT_PRESETS.map((l) => el("button", {
        type: "button",
        className: `chip ${vs.settings.layoutPreset === l.id ? "selected" : ""}`,
        onClick: () => updateSettings({ layoutPreset: l.id })
      }, l.label))
    );

    const themeChips = el("div", { className: "chip-row" },
      ...Object.values(DATA.THEMES).map((t) => el("button", {
        type: "button",
        className: `chip ${vs.settings.theme === t.id && !R.hasCustomThemeColors(vs.settings) ? "selected" : ""}`,
        onClick: () => updateSettings({ theme: t.id, customBgTopHex: "", customBgBottomHex: "", customOrnamentHex: "", customAccentHex: "" })
      }, t.displayName))
    );

    tvSurface.controlsHost.replaceChildren(
      el("div", { className: "section-card" },
        el("div", { className: "section-title", text: "Uji 7 Mode Tampilan" }),
        modeChips,
        !vs.apkSynced ? el("div", { className: "chip-row", style: { marginTop: "6px" } },
          el("button", { type: "button", className: "btn-outlined gold", onClick: () => vs.isSimulationRunning ? stopSimulation() : startSimulation() }, makeIcon(vs.isSimulationRunning ? "stop" : "play", 17), vs.isSimulationRunning ? "Hentikan Simulasi" : "Simulasi Azan → Sholat (27 dtk)")
        ) : null
      ),
      !vs.apkSynced ? el("div", { className: "section-card" },
        el("div", { className: "section-title", text: "Tata Letak & Tema Cepat" }),
        layoutChips,
        themeChips
      ) : null,
      el("button", {
        type: "button",
        className: "btn-primary btn-block",
        onClick: () => { closeOverlay(); setFullscreen(true, true); }
      }, makeIcon("fullscreen", 20), "Tampilkan Layar Penuh di TV / Layar Ini")
    );

    updateSurfaceBackdrop(tvSurface.backdropEl, vs, true);
    renderDisplaySurface(tvSurface, vs);
  }

  /* ---------- Passwordless Panel Admin Overlay ---------- */
  function makeSwitchRow(title, subtitle, checked, onChange) {
    return el("div", { className: "switch-row" },
      el("div", { style: { flex: 1, minWidth: 0 } },
        el("div", { className: "switch-title", text: title }),
        subtitle ? el("div", { className: "switch-sub", text: subtitle }) : null
      ),
      el("button", {
        type: "button",
        role: "switch",
        "aria-checked": checked ? "true" : "false",
        className: `toggle ${checked ? "on" : ""}`,
        onClick: () => onChange(!checked)
      })
    );
  }

  function makeSwatchRow(swatches, activeHex, onPick) {
    return el("div", { className: "swatch-grid" },
      ...swatches.map((sw) => el("button", {
        type: "button",
        className: `swatch-btn ${(activeHex || "").toUpperCase() === sw.hex.toUpperCase() ? "selected" : ""}`,
        style: { background: sw.hex },
        title: `${sw.name} (${sw.hex})`,
        "aria-label": sw.name,
        onClick: () => onPick(sw.hex)
      }))
    );
  }

  function makeImageUploadButton(label, onDataUrl) {
    const input = el("input", {
      type: "file",
      accept: "image/png,image/jpeg,image/webp,image/gif",
      className: "hidden",
      onChange: (ev) => {
        const file = ev.target.files && ev.target.files[0];
        ev.target.value = "";
        if (!file) return;
        const allowed = ["image/png", "image/jpeg", "image/webp", "image/gif"];
        if (!allowed.includes(file.type)) {
          showToast("Format file harus PNG, JPG, WEBP, atau GIF.");
          return;
        }
        if (file.size > 4 * 1024 * 1024) {
          showToast("Ukuran gambar maksimal 4 MB.");
          return;
        }
        const reader = new FileReader();
        reader.onload = () => {
          const safe = R.sanitizeImageSrc(String(reader.result || ""));
          if (!safe) { showToast("Gambar tidak valid."); return; }
          onDataUrl(safe);
        };
        reader.readAsDataURL(file);
      }
    });
    return el("span", null,
      input,
      el("button", { type: "button", className: "btn-outlined gold", onClick: () => input.click() }, makeIcon("upload", 17), label)
    );
  }

  const BACKUP_SCHEMA_V1 = "masajidun_config_v1";
  const MAX_BACKUP_BYTES = 2 * 1024 * 1024;
  const PRAYER_SETTING_KEYS = new Set([
    "mosqueLocationLabel", "locationInputMode", "selectedCityName", "selectedCountryName",
    "useCityEndpoint", "latitude", "longitude", "timezone", "calculationMethod", "asrSchool",
    "autoSyncEnabled", "autoSyncIntervalHours", "azanDurationSeconds", "iqamahSubuhMinutes",
    "iqamahDzuhurMinutes", "iqamahAsharMinutes", "iqamahMaghribMinutes", "iqamahIsyaMinutes",
    "sholatDurationMinutes", "autoPrayerModeEnabled", "autoJumatModeEnabled",
    "alertSoundEnabled", "alertBlinkEnabled", "iqamahFinalBeepEnabled", "iqamahWarningSeconds",
    "preAzanAlertEnabled", "alertToneType", "hijriAdjustmentDays", "manualHijriOverride",
    "ihtiyatSubuh", "ihtiyatDzuhur", "ihtiyatAshar", "ihtiyatMaghrib", "ihtiyatIsya"
  ]);

  function mergeSettingsBackup(current, restored, includePrayer, includeTheme) {
    const out = Object.assign({}, current);
    Object.keys(DATA.DEFAULT_SETTINGS).forEach((k) => {
      if (k === "logoUri" || k === "backgroundImageUri") return;
      const isPrayer = PRAYER_SETTING_KEYS.has(k);
      if ((isPrayer && includePrayer) || (!isPrayer && includeTheme)) {
        out[k] = restored[k];
      }
    });
    out.latitude = clamp(Number(out.latitude) || DATA.DEFAULT_SETTINGS.latitude, -90, 90);
    out.longitude = clamp(Number(out.longitude) || DATA.DEFAULT_SETTINGS.longitude, -180, 180);
    out.autoSyncIntervalHours = clamp(Math.round(Number(out.autoSyncIntervalHours) || 6), 1, 24);
    out.logoUri = current.logoUri;
    out.backgroundImageUri = current.backgroundImageUri;
    return out;
  }

  function exportConfigJson() {
    const portableSettings = Object.assign({}, state.settings);
    delete portableSettings.logoUri;
    delete portableSettings.backgroundImageUri;
    const payload = {
      schema: BACKUP_SCHEMA_V1,
      exportedAt: new Date().toISOString(),
      settings: portableSettings,
      runningTexts: state.tickers.slice(0, 200),
      announcements: state.announcements.slice(0, 200)
    };
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `masajidun-backup-${new Date().toISOString().slice(0, 10)}.json`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    showToast(`Cadangan JSON disimpan (${payload.announcements.length} pengumuman, ${payload.runningTexts.length} running text).`);
  }

  function showRestoreBackupModal(parsed) {
    if (!dom.modalBackdrop) return;
    modalPrevFocus = document.activeElement;
    const hasSettings = Boolean(parsed.settings && typeof parsed.settings === "object" && !Array.isArray(parsed.settings));
    const hasAnnouncements = Array.isArray(parsed.announcements);
    const hasTickers = Array.isArray(parsed.runningTexts);
    const sanitizedSettings = hasSettings ? sanitizeSettings(parsed.settings) : null;
    const sanitizedAnnouncements = hasAnnouncements ? sanitizeAnnouncements(parsed.announcements.slice(0, 200)) : null;
    const sanitizedTickers = hasTickers ? sanitizeTickers(parsed.runningTexts.slice(0, 200)) : null;

    const opts = {
      prayer: hasSettings,
      theme: hasSettings,
      announcements: hasAnnouncements,
      tickers: hasTickers
    };

    const confirmBtn = el("button", {
      type: "button",
      className: "btn-primary",
      onClick: () => {
        if (hasSettings && (opts.prayer || opts.theme)) {
          const prevSettings = state.settings;
          state.settings = mergeSettingsBackup(state.settings, sanitizedSettings, opts.prayer, opts.theme);
          if (!safeWriteJson(STORAGE_KEYS.settings, state.settings)) {
            state.settings = prevSettings;
            closeModal();
            showToast("Konfigurasi terlalu besar untuk penyimpanan browser.");
            return;
          }
        }
        if (hasAnnouncements && opts.announcements) saveAnnouncements(sanitizedAnnouncements);
        if (hasTickers && opts.tickers) saveTickers(sanitizedTickers);
        closeModal();
        if (hasSettings && opts.prayer) syncPrayerTimes(true);
        renderAll(false);
        if (state.activeOverlay === "admin") refreshAdminPreservingScroll();
        showToast("Data yang dipilih berhasil dipulihkan.");
      }
    }, "Pulihkan");

    const syncConfirmDisabled = () => {
      confirmBtn.disabled = !(opts.prayer || opts.theme || opts.announcements || opts.tickers);
    };

    const makeOptionRow = (title, sub, key, enabled) => {
      const cb = el("input", { type: "checkbox", checked: Boolean(opts[key] && enabled), disabled: !enabled });
      cb.style.width = "18px";
      cb.style.height = "18px";
      cb.style.accentColor = "var(--primary)";
      cb.addEventListener("change", () => {
        opts[key] = cb.checked;
        syncConfirmDisabled();
      });
      return el("label", {
        style: {
          display: "flex", alignItems: "center", gap: "10px", minHeight: "48px", padding: "8px 10px",
          borderRadius: "10px", border: "1px solid var(--border-subtle)", background: "var(--surface-card)",
          cursor: enabled ? "pointer" : "not-allowed", opacity: enabled ? "1" : "0.55"
        }
      },
        cb,
        el("span", { style: { display: "flex", flexDirection: "column", gap: "2px", flex: "1" } },
          el("strong", { style: { fontSize: "12.5px" }, text: title }),
          el("span", { style: { fontSize: "11px", color: "var(--text-secondary)" }, text: sub })
        )
      );
    };

    let exportedText = "";
    if (typeof parsed.exportedAt === "string" && parsed.exportedAt.trim()) {
      const d = new Date(parsed.exportedAt);
      exportedText = Number.isNaN(d.getTime())
        ? parsed.exportedAt.slice(0, 19).replace("T", " ")
        : d.toLocaleString("id-ID", { dateStyle: "medium", timeStyle: "short" });
    }

    const summaryCard = el("div", {
      style: {
        padding: "10px 12px", borderRadius: "10px", background: "var(--surface-card)",
        border: "1px solid var(--border-subtle)", display: "flex", flexDirection: "column", gap: "3px"
      }
    },
      sanitizedSettings ? el("strong", { style: { fontSize: "13.5px" }, text: sanitizedSettings.mosqueName }) : null,
      sanitizedSettings ? el("span", { style: { fontSize: "11.5px", color: "var(--text-secondary)" }, text: `${sanitizedSettings.selectedCityName} • ${sanitizedSettings.timezone} • ${sanitizedSettings.calculationMethod}` }) : null,
      exportedText ? el("span", { style: { fontSize: "11px", color: "var(--gold)" }, text: `Dicadangkan: ${exportedText}` }) : null
    );

    const box = el("div", {
      className: "modal-box",
      style: { maxHeight: "88vh", overflowY: "auto" },
      onClick: (ev) => ev.stopPropagation()
    },
      el("div", { className: "section-title", text: "Konfirmasi Pemulihan Data" }),
      summaryCard,
      el("div", { style: { fontSize: "12px", fontWeight: "600" }, text: "Pilih bagian yang akan dipulihkan:" }),
      makeOptionRow("Pengaturan Jadwal Salat & Iqamah", hasSettings ? "Lokasi, koordinat, metode, zona, ihtiyat, azan & iqamah" : "Tidak tersedia di file ini", "prayer", hasSettings),
      makeOptionRow("Identitas, Tema & Tampilan", hasSettings ? "Nama masjid, alamat, petugas Jumat, tema & ornamen (foto lokal tetap aman)" : "Tidak tersedia di file ini", "theme", hasSettings),
      makeOptionRow(`Pengumuman & Kajian (${hasAnnouncements ? sanitizedAnnouncements.length : 0} item)`, hasAnnouncements ? "Mengganti daftar pengumuman saat ini" : "Tidak tersedia di file ini", "announcements", hasAnnouncements),
      makeOptionRow(`Running Text (${hasTickers ? sanitizedTickers.length : 0} item)`, hasTickers ? "Mengganti daftar teks berjalan saat ini" : "Tidak tersedia di file ini", "tickers", hasTickers),
      el("div", { style: { fontSize: "11px", color: "var(--status-offline)" }, text: "Bagian yang dicentang akan menggantikan data saat ini di browser ini." }),
      el("div", { style: { display: "flex", justifyContent: "flex-end", gap: "8px", marginTop: "4px" } },
        el("button", { type: "button", className: "btn-outlined", onClick: closeModal }, "Batal"),
        confirmBtn
      )
    );
    syncConfirmDisabled();
    dom.modalBackdrop.setAttribute("aria-label", "Konfirmasi Pemulihan Data");
    dom.modalBackdrop.replaceChildren(box);
    dom.modalBackdrop.onclick = closeModal;
    dom.modalBackdrop.classList.remove("hidden");
    requestAnimationFrame(() => confirmBtn.focus());
  }

  function makeImportConfigButton() {
    const input = el("input", {
      type: "file",
      accept: "application/json,.json,text/plain",
      className: "hidden",
      onChange: (ev) => {
        const file = ev.target.files && ev.target.files[0];
        ev.target.value = "";
        if (!file) return;
        if (file.size === 0) { showToast("File cadangan kosong."); return; }
        if (file.size > MAX_BACKUP_BYTES) { showToast("Ukuran file cadangan terlalu besar (maksimal 2 MB)."); return; }
        const reader = new FileReader();
        reader.onload = () => {
          try {
            const raw = String(reader.result || "").replace(/^\uFEFF/, "").trim();
            if (!raw) { showToast("File cadangan kosong."); return; }
            const parsed = JSON.parse(raw);
            if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) throw new Error("invalid");
            if (parsed.schema !== BACKUP_SCHEMA_V1) {
              showToast("File ini bukan file cadangan Masajidun yang didukung.");
              return;
            }
            const hasAny = (parsed.settings && typeof parsed.settings === "object") ||
              Array.isArray(parsed.runningTexts) || Array.isArray(parsed.announcements);
            if (!hasAny) {
              showToast("File cadangan tidak berisi pengaturan atau pengumuman.");
              return;
            }
            showRestoreBackupModal(parsed);
          } catch (_) {
            showToast("Format file JSON tidak valid atau rusak.");
          }
        };
        reader.onerror = () => showToast("File cadangan tidak dapat dibaca.");
        reader.readAsText(file);
      }
    });
    return el("span", null,
      input,
      el("button", { type: "button", className: "btn-outlined gold", onClick: () => input.click() }, makeIcon("upload", 17), "Pulihkan JSON")
    );
  }

  function renderAdminOverlay() {
    const vs = computeViewState(false);
    const s = vs.settings;
    const container = el("div", { className: "overlay-container" });
    let title = "Panel Admin Masjid";
    let subtitle = s.mosqueName;
    let onBack = closeOverlay;
    let tabBar = null;

    if (vs.apkSynced) {
      container.appendChild(el("div", { className: "section-card", style: { borderColor: "var(--status-online)" } },
        el("div", { className: "section-title", text: "Mode Tersinkron APK (Baca-Saja)" }),
        el("div", { className: "section-desc", text: "Layar TV ini menampilkan pengaturan langsung dari aplikasi Masajidun di HP/Android Box Anda. Ubah pengaturan dari APK agar tampil otomatis di TV." }),
        el("div", null,
          el("button", { type: "button", className: "btn-outlined", onClick: disconnectApkSync }, "Putuskan & Edit Lokal di Browser")
        )
      ));
    }

    if (state.adminPage === "hub") {
      const activeTickerCount = vs.tickers.filter((t) => t.isEnabled).length;
      const sampleTicker = (vs.tickers.find((t) => t.isEnabled) || {}).content || "Selamat datang di masjid kami.";
      const rc = R.resolveRunningTextColors(s, vs.palette);
      container.appendChild(el("div", { className: "section-card summary" },
        el("div", { style: { fontSize: "10.5px", fontWeight: "800", letterSpacing: "1px", color: "var(--gold)" }, text: "STATUS SISTEM & PENYIMPANAN" }),
        el("strong", { style: { fontSize: "16px" }, text: `${s.mosqueName} (${vs.tz.code})` }),
        el("div", { className: "section-desc", text: `Tema: ${R.activeThemeDisplayLabel(s)} • Mode: ${vs.effectiveMode} • Running Text Aktif: ${activeTickerCount}` }),
        el("div", { style: { fontSize: "11px", color: "var(--primary)", fontWeight: "600" }, text: vs.apkSynced ? "Sumber data: Live dari APK Masajidun via Wi-Fi lokal." : "Semua pengaturan tersimpan otomatis di penyimpanan lokal browser (tanpa login)." })
      ));

      if (!vs.apkSynced) {
        container.appendChild(el("div", {
          className: "section-card featured",
          role: "button",
          tabIndex: 0,
          onClick: () => { state.adminPage = "ticker"; renderAdminOverlay(); }
        },
          el("div", { style: { display: "flex", justifyContent: "space-between", alignItems: "center" } },
            el("div", { style: { display: "flex", gap: "8px", alignItems: "center" } },
              el("span", { className: "hub-badge", text: "FITUR UTAMA" }),
              el("span", { className: "hub-pill", text: `${activeTickerCount}/${vs.tickers.length} aktif` })
            ),
            makeIcon("chevronRight", 20)
          ),
          el("div", { style: { display: "flex", alignItems: "center", gap: "14px" } },
            el("div", { className: "hub-icon-box" }, makeIcon("campaign", 24)),
            el("div", null,
              el("strong", { style: { fontSize: "16px" }, text: "Running Text, Warna & Pengumuman" }),
              el("div", { className: "section-desc", text: "Kelola teks berjalan, pilih preset warna LED/masjid, dan agenda kajian" })
            )
          ),
          el("div", {
            style: {
              display: "flex", alignItems: "center", gap: "8px", padding: "7px 10px", borderRadius: "10px",
              background: `linear-gradient(90deg, ${rc.backgroundStart}, ${rc.backgroundCenterCss}, ${rc.backgroundStart})`,
              border: `1px solid ${rc.border}`
            }
          },
            el("span", { style: { padding: "3px 7px", borderRadius: "6px", fontSize: "9px", fontWeight: "800", background: `linear-gradient(90deg, ${rc.badgeStart}, ${rc.badgeEnd})`, color: rc.onBadge }, text: (s.runningTextBadgeLabel || "INFO MASJID").toUpperCase() }),
            el("span", { className: "ellipsis", style: { fontSize: "12px", color: rc.text, flex: 1 }, text: sampleTicker })
          )
        ));

        const hubCard = (icon, t, sub, page) => el("button", {
          type: "button",
          className: "hub-card",
          onClick: () => { if (page === "tv") openOverlay("tv"); else { state.adminPage = page; renderAdminOverlay(); } }
        },
          el("div", { className: "hub-icon-box" }, makeIcon(icon, 24)),
          el("div", { style: { flex: 1, minWidth: 0 } },
            el("strong", { style: { fontSize: "15px" }, text: t }),
            el("div", { className: "section-desc", text: sub })
          ),
          makeIcon("chevronRight", 20)
        );

        container.appendChild(hubCard("mosque", "Pengaturan Masjid", "Nama, alamat, logo, background, tanggal Hijriah & jadwal petugas Jumat", "mosque"));
        container.appendChild(hubCard("schedule", "Pengaturan Jadwal Salat", "Cari kota online/lokal, koordinat GPS, metode Kemenag/MWL, zona & ihtiyat", "prayer"));
        container.appendChild(hubCard("timer", "Pengaturan Iqamah & Mode Sholat", "Durasi azan, jeda countdown iqamah 5 waktu, suara/kedip & mode otomatis", "iqamah"));
        container.appendChild(hubCard("palette", "Tema & Ornamen Islami", "8 preset interior masjid, warna latar/ornamen, 6 motif Islami & 4 bingkai", "theme"));
        container.appendChild(hubCard("tv", "Preview Tampilan TV (16:9)", "Simulasi layar TV 1280×720 & uji coba semua 7 mode tampilan", "tv"));

        container.appendChild(el("div", { className: "section-card" },
          el("div", { className: "section-title", text: "Cadangan & Pulihkan (JSON)" }),
          el("div", { className: "section-desc", text: "Kompatibel dengan file cadangan dari APK Android Masajidun. Foto logo/latar lokal tidak ikut diekspor." }),
          el("div", { className: "chip-row" },
            el("button", { type: "button", className: "btn-outlined", onClick: exportConfigJson }, makeIcon("download", 17), "Simpan Cadangan (.json)"),
            makeImportConfigButton(),
            (window.location.protocol === "http:" || window.location.protocol === "https:") ? el("button", {
              type: "button",
              className: "btn-outlined",
              onClick: () => {
                try {
                  const u = new URL(window.location.href);
                  u.searchParams.set("tv", "1");
                  if (navigator.clipboard && navigator.clipboard.writeText) {
                    navigator.clipboard.writeText(u.toString())
                      .then(() => showToast("Tautan TV layar penuh (?tv=1) disalin."))
                      .catch(() => showToast(`Buka di TV: ${u.toString()}`));
                  } else {
                    showToast(`Buka di TV: ${u.toString()}`);
                  }
                } catch (_) {}
              }
            }, makeIcon("tv", 17), "Salin Link TV (?tv=1)") : null,
            el("button", {
              type: "button",
              className: "btn-outlined danger",
              onClick: () => {
                showModal({
                  title: "Reset Pengaturan Bawaan",
                  message: "Kembalikan semua pengaturan ke nilai bawaan Masajidun?",
                  confirmLabel: "Ya, Reset",
                  danger: true,
                  onConfirm: () => {
                    state.settings = Object.assign({}, DATA.DEFAULT_SETTINGS);
                    safeWriteJson(STORAGE_KEYS.settings, state.settings);
                    syncPrayerTimes(true);
                    renderAll(false);
                    refreshAdminPreservingScroll();
                    showToast("Pengaturan dikembalikan ke bawaan.");
                  }
                });
              }
            }, "Reset Bawaan")
          )
        ));
      }
      container.appendChild(el("button", { type: "button", className: "btn-primary btn-block", onClick: closeOverlay }, "Ke Dashboard Utama"));
    } else if (state.adminPage === "mosque") {
      title = "Pengaturan Masjid"; onBack = () => { state.adminPage = "hub"; renderAdminOverlay(); };
      const nameIn = el("input", { className: "field-input", value: s.mosqueName });
      const addrIn = el("input", { className: "field-input", value: s.mosqueAddress });
      const locIn = el("input", { className: "field-input", value: s.mosqueLocationLabel });
      const hijriAdjIn = el("input", { type: "number", min: "-3", max: "3", className: "field-input", value: String(s.hijriAdjustmentDays) });
      const hijriManIn = el("input", { className: "field-input", value: s.manualHijriOverride, placeholder: "Kosongkan untuk otomatis" });
      const khatibIn = el("input", { className: "field-input", value: s.jumatKhatib });
      const imamIn = el("input", { className: "field-input", value: s.jumatImam });
      const muadzinIn = el("input", { className: "field-input", value: s.jumatMuadzin });
      const topicIn = el("input", { className: "field-input", value: s.jumatTopic });
      const field = (lbl, node) => el("div", null, el("label", { className: "field-label", text: lbl }), node);

      container.appendChild(el("div", { className: "section-card" },
        el("div", { className: "section-title", text: "Identitas Masjid" }),
        field("Nama Masjid", nameIn),
        field("Alamat", addrIn),
        field("Label Lokasi (tampil di bawah nama)", locIn)
      ));
      container.appendChild(el("div", { className: "section-card" },
        el("div", { className: "section-title", text: "Logo & Foto Latar Kustom" }),
        el("div", { className: "chip-row" },
          makeImageUploadButton("Pilih Logo Masjid", (url) => { if (updateSettings({ logoUri: url }, { revertOnQuota: true })) showToast("Logo masjid diperbarui."); }),
          s.logoUri ? el("button", { type: "button", className: "btn-outlined danger", onClick: () => updateSettings({ logoUri: "" }) }, "Hapus Logo") : null,
          makeImageUploadButton("Pilih Foto Latar", (url) => { if (updateSettings({ backgroundImageUri: url }, { revertOnQuota: true })) showToast("Foto latar diperbarui."); }),
          s.backgroundImageUri ? el("button", { type: "button", className: "btn-outlined danger", onClick: () => updateSettings({ backgroundImageUri: "" }) }, "Hapus Foto Latar") : null
        )
      ));
      container.appendChild(el("div", { className: "section-card" },
        el("div", { className: "section-title", text: "Kalender Hijriah & Petugas Jumat" }),
        el("div", { className: "field-grid-2" }, field("Koreksi Hijriah (-3 s.d. +3 hari)", hijriAdjIn), field("Override Teks Hijriah", hijriManIn)),
        el("div", { className: "field-grid-3" }, field("Khatib Jumat", khatibIn), field("Imam Jumat", imamIn), field("Muadzin Jumat", muadzinIn)),
        field("Tema Khutbah Jumat", topicIn)
      ));
      container.appendChild(el("button", {
        type: "button", className: "btn-primary btn-block",
        onClick: () => {
          updateSettings({
            mosqueName: nameIn.value.trim() || DATA.DEFAULT_SETTINGS.mosqueName,
            mosqueAddress: addrIn.value.trim(),
            mosqueLocationLabel: locIn.value.trim(),
            hijriAdjustmentDays: parseInt(hijriAdjIn.value, 10) || 0,
            manualHijriOverride: hijriManIn.value.trim(),
            jumatKhatib: khatibIn.value.trim(),
            jumatImam: imamIn.value.trim(),
            jumatMuadzin: muadzinIn.value.trim(),
            jumatTopic: topicIn.value.trim()
          });
          showToast("Pengaturan masjid disimpan.");
        }
      }, "Simpan Pengaturan Masjid"));
    } else if (state.adminPage === "prayer") {
      title = "Pengaturan Jadwal Salat"; onBack = () => { state.adminPage = "hub"; renderAdminOverlay(); };
      const field = (lbl, node) => el("div", null, el("label", { className: "field-label", text: lbl }), node);
      const searchIn = el("input", { className: "field-input", placeholder: "Cari kota (49 kota Indonesia + pencarian online)...", value: state.cityQuery });
      const resultsBox = el("div", { className: "chip-row" });
      const renderCityChips = (list) => {
        resultsBox.replaceChildren(...list.slice(0, 12).map((c) => el("button", {
          type: "button",
          className: `chip ${s.selectedCityName === c.name ? "selected" : ""}`,
          onClick: () => {
            updateSettings({
              locationInputMode: "CITY",
              selectedCityName: c.name,
              selectedCountryName: c.country || "Indonesia",
              mosqueLocationLabel: `${c.name}, ${c.province}`,
              latitude: c.latitude,
              longitude: c.longitude,
              timezone: c.timezone,
              useCityEndpoint: false
            }, { forceSync: true });
            showToast(`Kota diatur ke ${c.name}.`);
          }
        }, `${c.name}, ${c.province} (${c.timezone})`)));
      };
      const filterLocal = (q) => {
        const lq = q.trim().toLowerCase();
        const matches = DATA.INDONESIAN_CITIES.filter((c) => !lq || c.name.toLowerCase().includes(lq) || c.province.toLowerCase().includes(lq));
        renderCityChips(matches.length ? matches : state.cityResults);
      };
      searchIn.addEventListener("input", (ev) => { state.cityQuery = ev.target.value; filterLocal(state.cityQuery); });
      filterLocal(state.cityQuery);

      const latIn = el("input", { type: "number", step: "0.0001", className: "field-input", value: String(s.latitude) });
      const lngIn = el("input", { type: "number", step: "0.0001", className: "field-input", value: String(s.longitude) });
      const tzSel = el("select", { className: "field-select" }, ...DATA.TIMEZONES.map((t) => el("option", { value: t.id, text: t.fullLabel })));
      tzSel.value = s.timezone;
      const methodSel = el("select", { className: "field-select" }, ...DATA.CALCULATION_METHODS.map((m) => el("option", { value: m.id, text: m.label })));
      methodSel.value = s.calculationMethod;
      const schoolSel = el("select", { className: "field-select" }, ...DATA.ASR_SCHOOLS.map((a) => el("option", { value: a.id, text: a.label })));
      schoolSel.value = s.asrSchool;
      const ihInputs = {};
      DATA.PRAYERS.forEach((p) => { ihInputs[p.ihtiyatKey] = el("input", { type: "number", min: "-30", max: "30", className: "field-input", value: String(s[p.ihtiyatKey]) }); });

      container.appendChild(el("div", { className: "section-card" },
        el("div", { className: "section-title", text: "Pilih Kota / Cari Online" }),
        el("div", { style: { display: "flex", gap: "8px" } },
          searchIn,
          el("button", {
            type: "button", className: "btn-outlined gold",
            onClick: async () => {
              if (searchIn.value.trim().length < 2) return;
              try {
                state.cityResults = await R.searchCitiesOnline(searchIn.value);
                renderCityChips(state.cityResults);
                if (state.cityResults.length === 0) showToast("Kota tidak ditemukan.");
              } catch (_) { showToast("Pencarian online gagal."); }
            }
          }, makeIcon("search", 18), "Cari")
        ),
        resultsBox
      ));

      container.appendChild(el("div", { className: "section-card" },
        el("div", { className: "section-title", text: "Koordinat, Zona & Metode Hisab" }),
        el("div", { className: "field-grid-2" }, field("Latitude", latIn), field("Longitude", lngIn)),
        "geolocation" in navigator ? el("button", {
          type: "button", className: "btn-outlined",
          onClick: () => navigator.geolocation.getCurrentPosition(
            (pos) => {
              latIn.value = pos.coords.latitude.toFixed(5);
              lngIn.value = pos.coords.longitude.toFixed(5);
              tzSel.value = R.inferIndonesiaTimezone(pos.coords.longitude, "");
              showToast("Koordinat lokasi diperoleh.");
            },
            () => showToast("Izin lokasi ditolak atau tidak tersedia.")
          )
        }, makeIcon("gps", 17), "Gunakan Lokasi Perangkat") : null,
        el("div", { className: "field-grid-3" }, field("Zona Waktu", tzSel), field("Metode Perhitungan", methodSel), field("Mazhab Ashar", schoolSel)),
        el("div", { className: "section-title", style: { marginTop: "6px" }, text: "Koreksi Ihtiyat (Menit)" }),
        el("div", { className: "field-grid-3" }, ...DATA.PRAYERS.map((p) => field(p.label, ihInputs[p.ihtiyatKey]))),
        el("div", { className: "chip-row" },
          el("button", {
            type: "button", className: "btn-primary",
            onClick: () => {
              const patch = {
                locationInputMode: "COORDINATES",
                latitude: parseFloat(latIn.value) || s.latitude,
                longitude: parseFloat(lngIn.value) || s.longitude,
                timezone: tzSel.value,
                calculationMethod: methodSel.value,
                asrSchool: schoolSel.value,
                useCityEndpoint: false
              };
              DATA.PRAYERS.forEach((p) => { patch[p.ihtiyatKey] = parseInt(ihInputs[p.ihtiyatKey].value, 10) || 0; });
              updateSettings(patch, { forceSync: true });
              showToast("Jadwal salat disimpan & disinkronkan.");
            }
          }, "Simpan & Sinkronkan"),
          el("button", { type: "button", className: "btn-outlined gold", onClick: () => syncPrayerTimes(true) }, makeIcon("refresh", 17), "Muat Ulang Jadwal")
        )
      ));
    } else if (state.adminPage === "iqamah") {
      title = "Iqamah & Mode Sholat"; onBack = () => { state.adminPage = "hub"; renderAdminOverlay(); };
      const field = (lbl, node) => el("div", null, el("label", { className: "field-label", text: lbl }), node);
      const azIn = el("input", { type: "number", min: "0", max: "600", className: "field-input", value: String(s.azanDurationSeconds) });
      const shIn = el("input", { type: "number", min: "1", max: "60", className: "field-input", value: String(s.sholatDurationMinutes) });
      const warnIn = el("input", { type: "number", min: "3", max: "60", className: "field-input", value: String(s.iqamahWarningSeconds) });
      const iqInputs = {};
      DATA.PRAYERS.forEach((p) => { iqInputs[p.iqamahKey] = el("input", { type: "number", min: "1", max: "60", className: "field-input", value: String(s[p.iqamahKey]) }); });

      container.appendChild(el("div", { className: "section-card" },
        el("div", { className: "section-title", text: "Durasi Azan, Iqamah & Sholat" }),
        el("div", { className: "field-grid-3" }, field("Durasi Azan (detik)", azIn), field("Durasi Sholat (menit)", shIn), field("Peringatan Akhir Iqamah (dtk)", warnIn)),
        el("div", { className: "field-grid-3" }, ...DATA.PRAYERS.map((p) => field(`Iqamah ${p.label} (mnt)`, iqInputs[p.iqamahKey]))),
        el("button", {
          type: "button", className: "btn-primary",
          onClick: () => {
            const patch = {
              azanDurationSeconds: parseInt(azIn.value, 10) || 0,
              sholatDurationMinutes: parseInt(shIn.value, 10) || 12,
              iqamahWarningSeconds: parseInt(warnIn.value, 10) || 10
            };
            DATA.PRAYERS.forEach((p) => { patch[p.iqamahKey] = parseInt(iqInputs[p.iqamahKey].value, 10) || 10; });
            updateSettings(patch);
            showToast("Durasi azan & iqamah disimpan.");
          }
        }, "Simpan Durasi")
      ));
      container.appendChild(el("div", { className: "section-card" },
        el("div", { className: "section-title", text: "Otomasi & Peringatan Audio/Visual" }),
        makeSwitchRow("Mode Salat Otomatis", "Berpindah otomatis ke Azan → Iqamah → Sholat saat waktu tiba", s.autoPrayerModeEnabled, (v) => updateSettings({ autoPrayerModeEnabled: v })),
        makeSwitchRow("Mode Jumat Otomatis", "Tampilkan papan Khutbah Jumat setiap Jumat waktu Dzuhur", s.autoJumatModeEnabled, (v) => updateSettings({ autoJumatModeEnabled: v })),
        makeSwitchRow("Suara Peringatan", "Bunyikan nada saat azan & iqamah tiba", s.alertSoundEnabled, (v) => updateSettings({ alertSoundEnabled: v })),
        makeSwitchRow("Kedip Tepi Visual", "Sorotan tepi layar saat azan & detik akhir iqamah", s.alertBlinkEnabled, (v) => updateSettings({ alertBlinkEnabled: v })),
        makeSwitchRow("Bip Detik Akhir Iqamah", "Bip lembut 5 detik sebelum iqamah", s.iqamahFinalBeepEnabled, (v) => updateSettings({ iqamahFinalBeepEnabled: v })),
        makeSwitchRow("Peringatan Pra-Azan", "Tandai kartu salat 10 detik sebelum waktu masuk", s.preAzanAlertEnabled, (v) => updateSettings({ preAzanAlertEnabled: v })),
        el("div", { className: "chip-row" },
          ...DATA.ALERT_TONES.map((t) => el("button", {
            type: "button",
            className: `chip ${s.alertToneType === t.id ? "selected" : ""}`,
            onClick: () => { R.AlertAudio.unlock(); updateSettings({ alertToneType: t.id }); R.AlertAudio.play("AZAN_ARRIVED", t.id, false); }
          }, makeIcon("volumeUp", 15), t.label))
        ),
        el("button", { type: "button", className: "btn-outlined gold btn-block", onClick: startSimulation }, makeIcon("play", 18), "Simulasi Cepat di Dashboard (27 dtk)")
      ));
    } else if (state.adminPage === "ticker") {
      title = "Running Text & Pengumuman"; onBack = () => { state.adminPage = "hub"; renderAdminOverlay(); };
      const tNames = ["Daftar Teks", "Warna & Gaya", "Pengumuman"];
      tabBar = el("div", { className: "overlay-tabs" }, ...tNames.map((n, i) => el("button", {
        type: "button", className: `tab-btn ${state.adminTickerTab === i ? "active" : ""}`,
        onClick: () => { state.adminTickerTab = i; renderAdminOverlay(); }
      }, n)));

      if (state.adminTickerTab === 0) {
        const newIn = el("input", { className: "field-input", placeholder: "Tulis teks berjalan baru..." });
        const addTicker = (txt) => {
          const clean = String(txt || "").trim();
          if (!clean) return;
          saveTickers(state.tickers.concat([{ id: Date.now(), content: clean, isEnabled: true, sortOrder: state.tickers.length + 1 }]));
          newIn.value = "";
          showToast("Running text ditambahkan.");
        };
        container.appendChild(el("div", { className: "section-card" },
          makeSwitchRow("Aktifkan Running Text", "Tampilkan pita informasi berjalan di bagian bawah layar", s.runningTextEnabled, (v) => updateSettings({ runningTextEnabled: v })),
          el("div", { style: { display: "flex", gap: "8px" } },
            newIn,
            el("button", { type: "button", className: "btn-primary", onClick: () => addTicker(newIn.value) }, makeIcon("plus", 18), "Tambah")
          ),
          el("div", { className: "chip-row" }, ...DATA.RUNNING_TEXT_QUICK_TEMPLATES.map((tp) => el("button", {
            type: "button", className: "chip", onClick: () => addTicker(tp.content)
          }, `+ ${tp.chipLabel}`)))
        ));
        state.tickers.forEach((t, idx) => {
          container.appendChild(el("div", { className: "list-item-row" },
            el("div", { style: { fontSize: "14px", opacity: t.isEnabled ? 1 : 0.55 }, text: t.content }),
            el("div", { className: "chip-row" },
              el("button", { type: "button", className: `chip ${t.isEnabled ? "selected" : ""}`, onClick: () => { const c = state.tickers.slice(); c[idx] = Object.assign({}, t, { isEnabled: !t.isEnabled }); saveTickers(c); } }, t.isEnabled ? "Aktif" : "Nonaktif"),
              el("button", { type: "button", className: "chip", disabled: idx === 0, onClick: () => { const c = state.tickers.slice(); [c[idx - 1], c[idx]] = [c[idx], c[idx - 1]]; saveTickers(c); } }, makeIcon("up", 15)),
              el("button", { type: "button", className: "chip", disabled: idx === state.tickers.length - 1, onClick: () => { const c = state.tickers.slice(); [c[idx + 1], c[idx]] = [c[idx], c[idx + 1]]; saveTickers(c); } }, makeIcon("down", 15)),
              el("button", {
                type: "button",
                className: "chip",
                onClick: () => {
                  showModal({
                    title: "Ubah Teks Berjalan",
                    inputValue: t.content,
                    inputPlaceholder: "Tulis teks berjalan...",
                    confirmLabel: "Simpan",
                    maxLength: 400,
                    onConfirm: (edited) => {
                      if (edited && edited.trim()) {
                        const c = state.tickers.slice();
                        c[idx] = Object.assign({}, t, { content: edited.trim() });
                        saveTickers(c);
                      }
                    }
                  });
                }
              }, makeIcon("edit", 14), "Ubah"),
              el("button", { type: "button", className: "chip", onClick: () => saveTickers(state.tickers.filter((_, j) => j !== idx)) }, makeIcon("delete", 14), "Hapus")
            )
          ));
        });
      } else if (state.adminTickerTab === 1) {
        const badgeIn = el("input", { className: "field-input", value: s.runningTextBadgeLabel, onChange: (ev) => updateSettings({ runningTextBadgeLabel: ev.target.value }) });
        container.appendChild(el("div", { className: "section-card" },
          el("div", { className: "section-title", text: "Preset Warna Running Text" }),
          el("div", { className: "preset-grid" }, ...DATA.RUNNING_TEXT_PRESETS.map((p) => el("button", {
            type: "button",
            className: `preset-card ${R.matchingTickerPresetId(s) === p.id ? "selected" : ""}`,
            style: { background: p.bgHex || "var(--surface-elevated)", color: p.textHex || "var(--text-primary)" },
            onClick: () => updateSettings({ runningTextBgHex: p.bgHex, runningTextColorHex: p.textHex, runningTextBadgeHex: p.badgeHex, runningTextBorderHex: p.borderHex })
          },
            el("strong", { style: { fontSize: "12.5px" }, text: p.label }),
            el("span", { style: { fontSize: "10.5px", opacity: 0.8 }, text: p.subtitle })
          )))
        ));
        container.appendChild(el("div", { className: "section-card" },
          el("div", { className: "section-title", text: "Warna Kustom & Tipografi" }),
          el("label", { className: "field-label", text: "Warna Latar Pita" }),
          makeSwatchRow(DATA.TICKER_BG_SWATCHES, s.runningTextBgHex, (hex) => updateSettings({ runningTextBgHex: hex })),
          el("label", { className: "field-label", text: "Warna Teks" }),
          makeSwatchRow(DATA.TICKER_TEXT_SWATCHES, s.runningTextColorHex, (hex) => updateSettings({ runningTextColorHex: hex })),
          el("label", { className: "field-label", text: "Warna Lencana" }),
          makeSwatchRow(DATA.TICKER_ACCENT_SWATCHES, s.runningTextBadgeHex, (hex) => updateSettings({ runningTextBadgeHex: hex })),
          el("label", { className: "field-label", text: "Label Lencana" }),
          badgeIn,
          el("div", { className: "chip-row" }, ...DATA.RUNNING_TEXT_BADGE_PRESETS.map((b) => el("button", { type: "button", className: `chip ${s.runningTextBadgeLabel === b ? "selected" : ""}`, onClick: () => updateSettings({ runningTextBadgeLabel: b }) }, b))),
          el("label", { className: "field-label", text: "Pemisah Antar Teks" }),
          el("div", { className: "chip-row" }, ...DATA.RUNNING_TEXT_SEPARATORS.map((sep) => el("button", { type: "button", className: `chip ${s.runningTextSeparator === sep ? "selected" : ""}`, onClick: () => updateSettings({ runningTextSeparator: sep }) }, sep))),
          (() => {
            const speedLbl = el("label", { className: "field-label", text: `Kecepatan Gulir (${s.runningTextSpeed.toFixed(1)}x)` });
            return el("div", null, speedLbl, el("input", {
              type: "range", min: "0.4", max: "2.5", step: "0.1", value: String(s.runningTextSpeed),
              onInput: (ev) => {
                const v = parseFloat(ev.target.value);
                speedLbl.textContent = `Kecepatan Gulir (${v.toFixed(1)}x)`;
                updateSettings({ runningTextSpeed: v }, { skipAdminRerender: true });
              }
            }));
          })(),
          (() => {
            const fontLbl = el("label", { className: "field-label", text: `Ukuran Font (${s.runningTextFontSizeSp} px)` });
            return el("div", null, fontLbl, el("input", {
              type: "range", min: "12", max: "26", step: "1", value: String(s.runningTextFontSizeSp),
              onInput: (ev) => {
                const v = parseInt(ev.target.value, 10);
                fontLbl.textContent = `Ukuran Font (${v} px)`;
                updateSettings({ runningTextFontSizeSp: v }, { skipAdminRerender: true });
              }
            }));
          })(),
          makeSwitchRow("Teks Tebal (Bold)", "Pertegas keterbacaan dari jarak jauh", s.runningTextBold, (v) => updateSettings({ runningTextBold: v }))
        ));
      } else {
        const tIn = el("input", { className: "field-input", placeholder: "Judul kajian / pengumuman" });
        const dIn = el("textarea", { className: "field-textarea", placeholder: "Deskripsi singkat..." });
        const cSel = el("select", { className: "field-select" },
          el("option", { value: "KAJIAN", text: "KAJIAN" }),
          el("option", { value: "PENGUMUMAN", text: "PENGUMUMAN" }),
          el("option", { value: "INFAQ", text: "INFAQ" })
        );
        const spIn = el("input", { className: "field-input", placeholder: "Pemateri / Penyelenggara" });
        const scIn = el("input", { className: "field-input", placeholder: "Jadwal (mis. Ahad Ba'da Subuh)" });
        container.appendChild(el("div", { className: "section-card" },
          el("div", { className: "section-title", text: "Tambah Pengumuman / Kajian" }),
          tIn, dIn,
          el("div", { className: "field-grid-3" }, cSel, spIn, scIn),
          el("button", {
            type: "button", className: "btn-primary",
            onClick: () => {
              if (!tIn.value.trim()) { showToast("Judul wajib diisi."); return; }
              saveAnnouncements(state.announcements.concat([{
                id: Date.now(), title: tIn.value.trim(), description: dIn.value.trim(),
                category: cSel.value, speakerOrOrganizer: spIn.value.trim(), scheduleText: scIn.value.trim(), isActive: true
              }]));
              showToast("Pengumuman ditambahkan.");
            }
          }, makeIcon("plus", 18), "Tambah Agenda")
        ));
        state.announcements.forEach((a, idx) => {
          container.appendChild(el("div", { className: "list-item-row" },
            el("strong", { text: `[${a.category}] ${a.title}` }),
            el("div", { className: "section-desc", text: a.description }),
            el("div", { className: "chip-row" },
              el("button", { type: "button", className: `chip ${a.isActive ? "selected" : ""}`, onClick: () => { const c = state.announcements.slice(); c[idx] = Object.assign({}, a, { isActive: !a.isActive }); saveAnnouncements(c); } }, a.isActive ? "Aktif" : "Nonaktif"),
              el("button", { type: "button", className: "chip", onClick: () => saveAnnouncements(state.announcements.filter((_, j) => j !== idx)) }, makeIcon("delete", 14), "Hapus")
            )
          ));
        });
      }
    } else if (state.adminPage === "theme") {
      title = "Tema & Ornamen Islami"; onBack = () => { state.adminPage = "hub"; renderAdminOverlay(); };
      const tNames = ["Warna & Interior", "Ornamen Islami", "Tampilan & Jam"];
      tabBar = el("div", { className: "overlay-tabs" }, ...tNames.map((n, i) => el("button", {
        type: "button", className: `tab-btn ${state.adminThemeTab === i ? "active" : ""}`,
        onClick: () => { state.adminThemeTab = i; renderAdminOverlay(); }
      }, n)));

      if (state.adminThemeTab === 0) {
        container.appendChild(el("div", { className: "section-card" },
          el("div", { className: "section-title", text: "5 Tema Dasar Masajidun" }),
          el("div", { className: "chip-row" }, ...Object.values(DATA.THEMES).map((t) => el("button", {
            type: "button",
            className: `chip ${s.theme === t.id && !R.hasCustomThemeColors(s) ? "selected" : ""}`,
            onClick: () => updateSettings({ theme: t.id, customBgTopHex: "", customBgBottomHex: "", customOrnamentHex: "", customAccentHex: "", showBackdropTexture: true, ornamentStyle: "MINIMAL_FRAME", ornamentFrameStyle: "CLEAN_MODERN", patternOpacity: 0.08 })
          }, t.displayName)))
        ));
        container.appendChild(el("div", { className: "section-card" },
          el("div", { className: "section-title", text: "8 Preset Interior Masjid" }),
          el("div", { className: "preset-grid" }, ...DATA.INTERIOR_PRESETS.map((p) => {
            const isLight = R.relativeLuminance(p.bgTopHex) > 0.25;
            return el("button", {
              type: "button",
              className: `preset-card ${R.matchingInteriorPresetId(s) === p.id ? "selected" : ""}`,
              style: { background: `linear-gradient(135deg, ${p.bgTopHex}, ${p.bgBottomHex})`, color: isLight ? "#0F172A" : "#F8FAFC" },
              onClick: () => { updateSettings((cur) => R.applyInteriorPreset(cur, p)); showToast(`Preset "${p.label}" diterapkan.`); }
            },
              el("div", { className: "preset-dots" },
                el("span", { className: "preset-dot", style: { background: p.bgTopHex } }),
                el("span", { className: "preset-dot", style: { background: p.accentHex } }),
                el("span", { className: "preset-dot", style: { background: p.ornamentHex } })
              ),
              el("strong", { style: { fontSize: "12.5px" }, text: p.label }),
              el("span", { style: { fontSize: "10.5px", opacity: 0.8 }, text: p.subtitle })
            );
          }))
        ));
        container.appendChild(el("div", { className: "section-card" },
          el("div", { className: "section-title", text: "Warna Kustom Latar, Aksen & Ornamen" }),
          el("label", { className: "field-label", text: "Latar Atas" }),
          makeSwatchRow(DATA.INTERIOR_BG_SWATCHES, s.customBgTopHex, (hex) => updateSettings({ customBgTopHex: hex })),
          el("label", { className: "field-label", text: "Latar Bawah" }),
          makeSwatchRow(DATA.INTERIOR_BG_SWATCHES, s.customBgBottomHex, (hex) => updateSettings({ customBgBottomHex: hex })),
          el("label", { className: "field-label", text: "Warna Ornamen" }),
          makeSwatchRow(DATA.INTERIOR_ORNAMENT_SWATCHES, s.customOrnamentHex, (hex) => updateSettings({ customOrnamentHex: hex })),
          el("label", { className: "field-label", text: "Warna Aksen Utama" }),
          makeSwatchRow(DATA.INTERIOR_ACCENT_SWATCHES, s.customAccentHex, (hex) => updateSettings({ customAccentHex: hex })),
          el("label", { className: "field-label", text: "Gaya Gradasi" }),
          el("div", { className: "chip-row" }, ...DATA.GRADIENT_STYLES.map((g) => el("button", { type: "button", className: `chip ${s.backgroundGradientStyle === g.id ? "selected" : ""}`, onClick: () => updateSettings({ backgroundGradientStyle: g.id }) }, g.label)))
        ));
      } else if (state.adminThemeTab === 1) {
        container.appendChild(el("div", { className: "section-card" },
          el("div", { className: "section-title", text: "6 Gaya Ornamen Latar" }),
          el("div", { className: "chip-row" }, ...DATA.ORNAMENT_STYLES.map((o) => el("button", { type: "button", className: `chip ${s.ornamentStyle === o.id ? "selected" : ""}`, onClick: () => updateSettings({ ornamentStyle: o.id }) }, o.label))),
          el("div", { className: "section-title", style: { marginTop: "6px" }, text: "4 Gaya Bingkai Kartu" }),
          el("div", { className: "chip-row" }, ...DATA.FRAME_STYLES.map((f) => el("button", { type: "button", className: `chip ${s.ornamentFrameStyle === f.id ? "selected" : ""}`, onClick: () => updateSettings({ ornamentFrameStyle: f.id }) }, f.label))),
          (() => {
            const opLbl = el("label", { className: "field-label", text: `Intensitas Ornamen (${Math.round(s.patternOpacity * 100)}%)` });
            return el("div", null, opLbl, el("input", {
              type: "range", min: "0", max: "0.85", step: "0.02", value: String(s.patternOpacity),
              onInput: (ev) => {
                const v = parseFloat(ev.target.value);
                opLbl.textContent = `Intensitas Ornamen (${Math.round(v * 100)}%)`;
                updateSettings({ patternOpacity: v }, { skipAdminRerender: true });
              }
            }));
          })(),
          el("label", { className: "field-label", text: "Skala Ornamen" }),
          el("div", { className: "chip-row" }, ...DATA.ORNAMENT_SCALES.map((sc) => el("button", { type: "button", className: `chip ${s.ornamentScale === sc.id ? "selected" : ""}`, onClick: () => updateSettings({ ornamentScale: sc.id }) }, sc.label))),
          makeSwitchRow("Foto Masjid Bawaan", "Tampilkan foto arsitektur masjid senja/fajar di latar", s.showBackdropTexture, (v) => updateSettings({ showBackdropTexture: v })),
          makeSwitchRow("Cahaya Ambien Kubah", "Pendaran lembut di belakang jam & kubah", s.ambientGlowEnabled, (v) => updateSettings({ ambientGlowEnabled: v })),
          makeSwitchRow("Animasi Rotasi Halus", "Putar perlahan ornamen Rub el Hizb & Rosette", s.ornamentAnimationEnabled, (v) => updateSettings({ ornamentAnimationEnabled: v }))
        ));
      } else {
        container.appendChild(el("div", { className: "section-card" },
          el("div", { className: "section-title", text: "Gaya Jam & Tata Letak" }),
          el("label", { className: "field-label", text: "Tata Letak Dashboard 16:9" }),
          el("div", { className: "chip-row" }, ...DATA.LAYOUT_PRESETS.map((l) => el("button", { type: "button", className: `chip ${s.layoutPreset === l.id ? "selected" : ""}`, onClick: () => updateSettings({ layoutPreset: l.id }) }, l.label))),
          el("label", { className: "field-label", text: "Gaya Font Jam Digital" }),
          el("div", { className: "chip-row" }, ...DATA.CLOCK_STYLES.map((c) => el("button", { type: "button", className: `chip ${s.clockStyle === c.id ? "selected" : ""}`, onClick: () => updateSettings({ clockStyle: c.id }) }, c.label))),
          el("label", { className: "field-label", text: "Skala Font TV LED" }),
          el("div", { className: "chip-row" }, ...DATA.FONT_SCALES.map((f) => el("button", { type: "button", className: `chip ${s.fontScale === f.id ? "selected" : ""}`, onClick: () => updateSettings({ fontScale: f.id }) }, f.label))),
          makeSwitchRow("Tampilkan Detik", "Tampilkan angka detik & zona waktu di samping jam", s.showSeconds, (v) => updateSettings({ showSeconds: v })),
          makeSwitchRow("Tampilkan Waktu Syuruq", "Sertakan kolom Syuruq (terbit) di jadwal salat", s.showTerbitTime, (v) => updateSettings({ showTerbitTime: v })),
          makeSwitchRow("Kartu Slide Islami", "Tampilkan ayat, hadis & agenda di sisi kanan jam", s.showIslamicInsights, (v) => updateSettings({ showIslamicInsights: v })),
          makeSwitchRow("Layar Penuh Otomatis", "Mulai langsung dalam mode layar penuh", s.fullscreenByDefault, (v) => updateSettings({ fullscreenByDefault: v }))
        ));
      }
    }

    const children = [buildOverlayTopbar(title, subtitle, onBack)];
    if (tabBar) children.push(tabBar);
    children.push(el("div", { className: "overlay-scroll" }, container));
    dom.adminOverlay.replaceChildren(...children);
  }

  /* ---------- Backdrop & Alert Overlay Updates ---------- */
  function updateSurfaceBackdrop(backdropEl, vs, isTv) {
    const s = vs.settings;
    const key = JSON.stringify([
      s.theme, s.customBgTopHex, s.customBgBottomHex, s.customOrnamentHex, s.customAccentHex,
      s.backgroundGradientStyle, s.backgroundImageUri, s.backgroundImageDim, s.showBackdropTexture,
      s.ambientGlowEnabled, s.ornamentStyle, s.ornamentScale, s.patternOpacity,
      vs.effectiveMode, vs.isUrgentBlink, isTv ? "1280x720" : `${window.innerWidth}x${window.innerHeight}`
    ]);
    if (isTv) {
      if (state.lastTvBackdropKey === key) return;
      state.lastTvBackdropKey = key;
      R.updateBackdrop(backdropEl, vs.palette, s, vs.effectiveMode, vs.isUrgentBlink, state.rotationDeg, 1280, 720);
    } else {
      if (state.lastBackdropKey === key) return;
      state.lastBackdropKey = key;
      R.updateBackdrop(backdropEl, vs.palette, s, vs.effectiveMode, vs.isUrgentBlink, state.rotationDeg);
    }
  }

  function renderAll(isClockTick) {
    const vs = computeViewState(isClockTick);
    R.applyPaletteToElement(document.documentElement, vs.palette, vs.settings);
    updateSurfaceBackdrop(dom.mainBackdrop, vs, false);
    renderDisplaySurface(mainSurface, vs);

    dom.alertBlinkOverlay.classList.toggle("hidden", !vs.isVisualAlertBlinking);
    dom.alertBlinkOverlay.classList.toggle("urgent", vs.isUrgentBlink || vs.isPreAzan || vs.effectiveMode === "AZAN");
    dom.alertBlinkOverlay.classList.toggle("danger", vs.isUrgentBlink);

    dom.simulationPill.classList.toggle("hidden", !vs.isSimulationRunning || Boolean(state.activeOverlay));
    dom.apkSyncBadge.classList.toggle("hidden", !vs.apkSynced || vs.isSimulationRunning || Boolean(state.activeOverlay));

    renderBottomBar(vs);
    if (state.hudVisible) renderFullscreenHud(vs);
    if (state.activeOverlay === "tv" && tvSurface) {
      if (!isClockTick) {
        renderTvPreview(vs);
      } else {
        updateSurfaceBackdrop(tvSurface.backdropEl, vs, true);
        renderDisplaySurface(tvSurface, vs);
      }
    }
  }

  /* ---------- Gentle Ornament Rotation Loop (~20 fps) ---------- */
  let lastRotFrame = 0;
  function rotationLoop(ts) {
    const s = getEffectiveSettings();
    const shouldSpin = s.ornamentAnimationEnabled && (s.ornamentStyle === "OCTAGRAM_CORNERS" || s.ornamentStyle === "ARABESQUE_MANDALA") && Number(s.patternOpacity) > 0.005 && !state.activeOverlay && document.visibilityState === "visible";
    if (shouldSpin && ts - lastRotFrame >= 50) {
      const dt = lastRotFrame ? (ts - lastRotFrame) : 50;
      lastRotFrame = ts;
      state.rotationDeg = (state.rotationDeg + (dt / 90000) * 360) % 360;
      const vs = computeViewState(false);
      R.updateBackdrop(dom.mainBackdrop, vs.palette, s, vs.effectiveMode, vs.isUrgentBlink, state.rotationDeg);
    }
    requestAnimationFrame(rotationLoop);
  }

  /* ---------- Global Event Listeners ---------- */
  dom.simulationPillIcon.replaceChildren(makeIcon("stop", 16));
  dom.simulationPill.addEventListener("click", () => { if (!state.apkSync.active) stopSimulation(); });
  dom.modeSheetBackdrop.addEventListener("click", () => { state.activeSheet = false; renderModeSheet(); });
  dom.mainCanvas.addEventListener("click", () => {
    R.AlertAudio.unlock();
    if (state.isFullscreen && !state.activeOverlay) {
      if (state.hudVisible) hideHud(); else showHudTemporarily();
    }
  });

  window.addEventListener("keydown", (ev) => {
    if (ev.key === "Escape" && isModalOpen()) {
      ev.preventDefault();
      closeModal();
      return;
    }
    if (isModalOpen()) return;
    const tag = (ev.target && ev.target.tagName) || "";
    if (tag === "INPUT" || tag === "TEXTAREA" || tag === "SELECT") return;
    if (ev.key >= "1" && ev.key <= "7") {
      const m = DATA.DISPLAY_MODES[parseInt(ev.key, 10) - 1];
      if (m) { selectDisplayMode(m.id); if (state.isFullscreen) showHudTemporarily(); }
    } else if (ev.key === "0") {
      selectDisplayMode("AUTO");
    } else if (ev.key === "ArrowRight") {
      cycleDisplayMode(1);
    } else if (ev.key === "ArrowLeft") {
      cycleDisplayMode(-1);
    } else if (ev.key === "f" || ev.key === "F") {
      setFullscreen(!state.isFullscreen, true);
    } else if (ev.key === "Escape") {
      if (state.activeSheet) { state.activeSheet = false; renderModeSheet(); }
      else if (state.activeOverlay) closeOverlay();
      else if (state.isFullscreen) setFullscreen(false, true);
    } else if ((ev.key === "Enter" || ev.key === " ") && state.isFullscreen && !state.activeOverlay && !state.hudVisible) {
      ev.preventDefault();
      showHudTemporarily();
    }
  });

  window.addEventListener("resize", () => {
    state.lastBackdropKey = "";
    renderAll(false);
  });
  window.addEventListener("online", () => { state.isOnline = true; syncPrayerTimes(false); renderAll(false); });
  window.addEventListener("offline", () => { state.isOnline = false; renderAll(false); });
  document.addEventListener("visibilitychange", () => {
    if (document.visibilityState === "visible") {
      requestWakeLock();
      renderAll(false);
    }
  });

  /* ---------- Boot ---------- */
  if (
    "serviceWorker" in navigator &&
    (window.location.protocol === "https:" || window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1")
  ) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }
  renderAll(false);
  requestWakeLock();
  probeOrPollApk(true).then(() => {
    if (!state.apkSync.active) syncPrayerTimes(false);
  });

  setInterval(() => {
    renderAll(true);
    if (!state.apkSync.active) {
      const tz = R.getTimezoneInfo(state.settings.timezone);
      const np = R.getZonedParts(new Date(), tz.zoneId);
      if (np.second === 5 && np.minute % 30 === 0) syncPrayerTimes(false);
    }
  }, 1000);

  requestAnimationFrame(rotationLoop);
})();
