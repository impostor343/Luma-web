/**
 * LUMA Web Edition — Main Application Shell, Router, Modals & Interactions
 */

import { LUMA_WEB_CONFIG } from "../config.js";
import {
  TimeEngine, ScoringEngine, GtuGradeCalculator, GTU_GRADES,
  CollegeImportParser, MediaImportParser, REVIEW_CATEGORIES,
  FREESTYLE_ACTIVITY_TYPES, escapeHtml
} from "./engines.js";
import { store, hashPin } from "./store.js";
import { hydrateMascots } from "./mascot.js";
import { renderHomeView, renderCalendarView, computeTodayContext } from "./views-primary.js";
import {
  renderCollegeView, renderJournalView, renderAlarmsView,
  renderSleepView, renderFreestyleView, renderLedgerView,
  renderRulebookView, renderSettingsView
} from "./views-secondary.js";

const VALID_ROUTES = ["home", "calendar", "college", "journal", "alarms", "sleep", "freestyle", "ledger", "rulebook", "settings"];

const uiState = {
  route: "home",
  selectedBlockIdx: null,
  lastMascotQuip: "",
  calendarMode: "DAY",
  calendarDateIso: TimeEngine.todayIso(),
  collegeTab: "SUBJECTS",
  timetableDow: TimeEngine.isoDayOfWeek(TimeEngine.todayIso()),
  collegeImportText: "",
  collegeImportPreview: null,
  journalTab: "DIARY",
  diarySearch: "",
  reviewCategory: "All",
  ringingAlarm: null,
  firedAlarmKeys: new Set()
};

// ============================================================================
// Icons (Minimalist Inline SVGs)
// ============================================================================
const ICONS = {
  home: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 10.5 12 3l9 7.5"/><path d="M5 10v10a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V10"/></svg>`,
  calendar: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="18" rx="3"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>`,
  college: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 10v6M2 10l10-5 10 5-10 5z"/><path d="M6 12v5c3 3 9 3 12 0v-5"/></svg>`,
  journal: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>`,
  alarms: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="13" r="8"/><path d="M12 9v4l2 2"/><path d="M5 3 2 6"/><path d="m22 6-3-3"/></svg>`,
  sleep: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>`,
  freestyle: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/></svg>`,
  ledger: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="12" y1="1" x2="12" y2="23"/><path d="M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"/></svg>`,
  rulebook: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>`,
  settings: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>`,
  download: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>`
};

// ============================================================================
// Theme, Toast & Modal Utilities
// ============================================================================
function applyThemeAttributes() {
  const s = store.state.settings;
  const prefersDark = window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
  const effectiveTheme = s.themeMode === "SYSTEM" ? (prefersDark ? "dark" : "light") : s.themeMode.toLowerCase();
  const root = document.documentElement;
  root.dataset.theme = effectiveTheme;
  root.dataset.palette = s.accentPalette || "EUCALYPTUS";
  root.dataset.font = s.fontStyle || "LUMA_SANS";
  root.dataset.fontScale = s.fontScale || "MEDIUM";
  root.dataset.compact = String(Boolean(s.compactDashboard));
  root.dataset.reducedMotion = String(Boolean(s.reducedMotion));

  const metaTheme = document.querySelector('meta[name="theme-color"]');
  if (metaTheme) metaTheme.setAttribute("content", effectiveTheme === "dark" ? "#090B0E" : "#F6F6F4");
}

function showToast(message) {
  const host = document.getElementById("toast-container");
  if (!host) return;
  const el = document.createElement("div");
  el.className = "toast";
  el.textContent = message;
  host.appendChild(el);
  setTimeout(() => { el.remove(); }, 2800);
}

function openModal(title, bodyHtml, onMount = null) {
  const host = document.getElementById("modal-host");
  if (!host) return;
  host.innerHTML = `
    <div class="modal-backdrop" data-modal-backdrop>
      <div class="modal-card" role="dialog" aria-modal="true" aria-label="${escapeHtml(title)}">
        <div class="modal-header">
          <h3 class="font-display" style="font-size:1.15rem;">${escapeHtml(title)}</h3>
          <button class="btn btn-icon" data-close-modal aria-label="Close">✕</button>
        </div>
        ${bodyHtml}
      </div>
    </div>
  `;
  const close = () => { host.innerHTML = ""; };
  host.querySelector("[data-close-modal]")?.addEventListener("click", close);
  host.querySelector("[data-modal-backdrop]")?.addEventListener("click", e => {
    if (e.target === e.currentTarget) close();
  });
  if (onMount) onMount(host.querySelector(".modal-card"), close);
}

function closeModal() {
  const host = document.getElementById("modal-host");
  if (host) host.innerHTML = "";
}

function playGentleChime() {
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    [523.25, 659.25, 783.99].forEach((freq, idx) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = "sine";
      osc.frequency.value = freq;
      gain.gain.setValueAtTime(0.001, ctx.currentTime + idx * 0.22);
      gain.gain.exponentialRampToValueAtTime(0.14, ctx.currentTime + idx * 0.22 + 0.05);
      gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + idx * 0.22 + 0.55);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(ctx.currentTime + idx * 0.22);
      osc.stop(ctx.currentTime + idx * 0.22 + 0.6);
    });
  } catch {
    // Ignore audio context block before gesture
  }
}

function triggerAlarmRing(alarm) {
  uiState.ringingAlarm = {
    alarmId: alarm.id,
    label: alarm.label || "LUMA Alarm",
    mode: alarm.mode,
    deliveredMillis: Date.now(),
    graceMinutes: alarm.graceMinutes || store.state.settings.alarmGracePeriodMinutes,
    snoozeCount: 0
  };
  if (alarm.mode === "Read Aloud" && "speechSynthesis" in window) {
    try {
      const utter = new SpeechSynthesisUtterance(alarm.label || "LUMA Alarm. Time for your next block.");
      window.speechSynthesis.cancel();
      window.speechSynthesis.speak(utter);
    } catch { /* ignore */ }
  } else if (alarm.mode === "Vibrate Only") {
    if (navigator.vibrate) navigator.vibrate([250, 120, 250, 120, 350]);
  } else {
    playGentleChime();
    if (alarm.vibrate && navigator.vibrate) navigator.vibrate([200, 100, 200]);
  }
  renderApp();
}

// ============================================================================
// Download LUMA for Android Handler (Never invents a URL)
// ============================================================================
function handleDownloadAndroid() {
  const url = String(LUMA_WEB_CONFIG.ANDROID_APK_RELEASE_URL || "").trim();
  const releasesUrl = String(LUMA_WEB_CONFIG.ANDROID_RELEASES_PAGE_URL || "").trim();
  const filename = String(LUMA_WEB_CONFIG.ANDROID_APK_FILENAME || "LUMA.apk").trim();

  if (url) {
    // Trigger immediate 1-tap browser download for both relative (./downloads/LUMA.apk) and GitHub Release URLs
    const a = document.createElement("a");
    a.href = url;
    a.setAttribute("download", filename);
    a.rel = "noopener noreferrer";
    document.body.appendChild(a);
    a.click();
    a.remove();
    showToast(`Downloading ${filename}...`);
    return;
  }

  openModal("Download LUMA for Android", `
    <p class="text-sm muted">
      Connect your APK once in <code>docs/config.js</code> so tapping <strong>Download LUMA for Android</strong> starts downloading immediately.
    </p>
    <div class="card-subtle col" style="gap:8px;">
      <strong class="text-sm">Option 1 (Recommended): GitHub Releases Auto-Build</strong>
      <ol class="text-xs muted" style="margin:0;padding-left:18px;display:flex;flex-direction:column;gap:5px;">
        <li>Push a release tag (<code>git tag v1.0.0 && git push origin v1.0.0</code>) so <code>.github/workflows/build-apk.yml</code> builds and publishes <code>LUMA-debug.apk</code>.</li>
        <li>Set <code>ANDROID_APK_RELEASE_URL</code> in <code>docs/config.js</code> to:<br><code>https://github.com/&lt;username&gt;/&lt;repo&gt;/releases/latest/download/LUMA-debug.apk</code></li>
      </ol>
    </div>
    <div class="card-subtle col" style="gap:8px;">
      <strong class="text-sm">Option 2: Host APK Directly Inside <code>docs/downloads/</code></strong>
      <ol class="text-xs muted" style="margin:0;padding-left:18px;display:flex;flex-direction:column;gap:5px;">
        <li>Copy your APK into <code>docs/downloads/LUMA.apk</code> and commit it to GitHub.</li>
        <li>Set <code>ANDROID_APK_RELEASE_URL: "./downloads/LUMA.apk"</code> in <code>docs/config.js</code>.</li>
      </ol>
    </div>
    <div class="modal-actions">
      ${releasesUrl ? `<a class="btn btn-secondary" href="${escapeHtml(releasesUrl)}" target="_blank" rel="noopener">Open Releases Page</a>` : ""}
      <button class="btn btn-primary" data-close-modal-btn>Got It</button>
    </div>
  `, (card, close) => {
    card.querySelector("[data-close-modal-btn]")?.addEventListener("click", close);
  });
}

// ============================================================================
// Navigation & Shell Rendering
// ============================================================================
function getPrimaryNavItems() {
  const s = store.state.settings;
  const items = [
    { id: "home", label: "Home", icon: ICONS.home },
    { id: "calendar", label: "Calendar", icon: ICONS.calendar }
  ];
  if (s.collegeModuleEnabled) items.push({ id: "college", label: s.collegeModuleTitle || "College", icon: ICONS.college });
  if (s.diaryModuleEnabled || s.reviewsModuleEnabled) items.push({ id: "journal", label: "Journal", icon: ICONS.journal });
  items.push({ id: "alarms", label: "Alarms", icon: ICONS.alarms });
  return items;
}

function getSecondaryNavItems() {
  const s = store.state.settings;
  const items = [{ id: "sleep", label: "Sleep", icon: ICONS.sleep }];
  if (s.freestyleModuleEnabled) items.push({ id: "freestyle", label: "Freestyle", icon: ICONS.freestyle });
  if (s.scoringModuleEnabled) items.push({ id: "ledger", label: "Points Ledger", icon: ICONS.ledger });
  items.push({ id: "rulebook", label: "Rulebook", icon: ICONS.rulebook });
  items.push({ id: "settings", label: "Settings", icon: ICONS.settings });
  return items;
}

function navigate(route) {
  const clean = VALID_ROUTES.includes(route) ? route : "home";
  uiState.route = clean;
  if (window.location.hash !== `#${clean}`) {
    window.history.replaceState(null, "", `#${clean}`);
  }
  renderApp();
  window.scrollTo({ top: 0, behavior: "instant" });
}

function renderApp() {
  applyThemeAttributes();
  const state = store.state;
  const s = state.settings;
  const primaryNav = getPrimaryNavItems();
  const secondaryNav = getSecondaryNavItems();
  const route = uiState.route;

  // Render Side Rail
  const railEl = document.getElementById("side-rail");
  if (railEl) {
    railEl.innerHTML = `
      <div class="rail-brand">
        <img src="./assets/luma-icon.png" alt="LUMA icon" />
        <div>
          <div class="rail-brand-title">LUMA</div>
          <div class="rail-brand-sub">Web Edition</div>
        </div>
      </div>
      <nav class="rail-nav" aria-label="Primary navigation">
        ${primaryNav.map(item => `
          <button class="rail-item ${route === item.id ? "active" : ""}" data-nav="${item.id}">
            ${item.icon}<span>${escapeHtml(item.label)}</span>
          </button>
        `).join("")}
        <div class="rail-section-label">Studios & System</div>
        ${secondaryNav.map(item => `
          <button class="rail-item ${route === item.id ? "active" : ""}" data-nav="${item.id}">
            ${item.icon}<span>${escapeHtml(item.label)}</span>
          </button>
        `).join("")}
      </nav>
      <div class="rail-footer">
        <button class="btn btn-android btn-sm" style="width:100%;" data-action="download-android">
          ${ICONS.download}<span>Download Android</span>
        </button>
      </div>
    `;
  }

  // Render Mobile Floating Pill Dock
  const dockEl = document.getElementById("mobile-dock");
  if (dockEl) {
    dockEl.innerHTML = primaryNav.map(item => `
      <button class="dock-item ${route === item.id ? "active" : ""}" data-nav="${item.id}" aria-label="${escapeHtml(item.label)}">
        ${item.icon}<span>${escapeHtml(item.label)}</span>
      </button>
    `).join("");
  }

  // Render Topbar
  const routeMeta = {
    home: { title: "LUMA", sub: TimeEngine.formatPrettyDate(TimeEngine.todayIso()) },
    calendar: { title: "Calendar", sub: "Month Grid · Spacious Day Timeline · Monthly Wrap" },
    college: { title: s.collegeModuleTitle || "College", sub: "Subjects · Timetable · GTU SPI/CPI/CGPA · AI Import" },
    journal: { title: "Journal", sub: "Private Diary & Media Reviews" },
    alarms: { title: "Alarms", sub: "Chime · Read-Aloud · Vibrate-Only · Grace Rules" },
    sleep: { title: "Sleep", sub: "Session Tracker & Fair Oversleep Rules" },
    freestyle: { title: "Freestyle", sub: "Focus Timer & Activity Logs" },
    ledger: { title: "Points Ledger", sub: "Transparent Audit Trail & Refunds" },
    rulebook: { title: "Rulebook", sub: "Deterministic Scoring, Attendance & GTU Formulas" },
    settings: { title: "Settings", sub: "Themes · 8 Palettes · Companion Studio · Backup" }
  }[route] || { title: "LUMA", sub: "" };

  const topbarEl = document.getElementById("topbar");
  if (topbarEl) {
    topbarEl.innerHTML = `
      <div class="topbar-inner">
        <div class="topbar-left">
          <img class="topbar-logo topbar-logo-mobile" src="./assets/luma-icon.png" alt="LUMA" />
          <div class="col" style="gap:1px;min-width:0;">
            <div class="topbar-title">${escapeHtml(routeMeta.title)}</div>
            <div class="topbar-subtitle">${escapeHtml(routeMeta.sub)}</div>
          </div>
        </div>
        <div class="topbar-actions">
          <button class="btn btn-icon" data-nav="rulebook" title="Rulebook" aria-label="Rulebook">${ICONS.rulebook}</button>
          <button class="btn btn-icon" data-nav="settings" title="Settings" aria-label="Settings">${ICONS.settings}</button>
        </div>
      </div>
    `;
  }

  // Render Page Content
  const ctx = { state, uiState, store, config: LUMA_WEB_CONFIG };
  let viewHtml = "";
  switch (route) {
    case "calendar": viewHtml = renderCalendarView(ctx); break;
    case "college": viewHtml = renderCollegeView(ctx); break;
    case "journal": viewHtml = renderJournalView(ctx); break;
    case "alarms": viewHtml = renderAlarmsView(ctx); break;
    case "sleep": viewHtml = renderSleepView(ctx); break;
    case "freestyle": viewHtml = renderFreestyleView(ctx); break;
    case "ledger": viewHtml = renderLedgerView(ctx); break;
    case "rulebook": viewHtml = renderRulebookView(ctx); break;
    case "settings": viewHtml = renderSettingsView(ctx); break;
    case "home":
    default: viewHtml = renderHomeView(ctx); break;
  }

  // Active Ringing Alarm Banner
  const ringBannerHtml = uiState.ringingAlarm ? `
    <div class="ring-banner">
      <div class="col" style="gap:2px;">
        <strong>⏰ Alarm Ringing: ${escapeHtml(uiState.ringingAlarm.label)}</strong>
        <span class="text-xs" style="opacity:0.9;">Mode: ${escapeHtml(uiState.ringingAlarm.mode)} · Dismiss within ${uiState.ringingAlarm.graceMinutes}m grace window for 0 penalty</span>
      </div>
      <div class="row-wrap">
        <button class="btn btn-sm" style="background:rgba(255,255,255,0.2);color:#fff;" data-action="snooze-ringing">Snooze ${s.defaultSnoozeMinutes}m</button>
        <button class="btn btn-sm" style="background:#fff;color:#101216;" data-action="dismiss-ringing">Dismiss</button>
      </div>
    </div>
  ` : "";

  const mainEl = document.getElementById("page-container");
  if (mainEl) {
    mainEl.innerHTML = `${ringBannerHtml}${viewHtml}`;
    hydrateMascots(mainEl, {
      reducedMotion: s.reducedMotion,
      onReaction: (quip) => {
        uiState.lastMascotQuip = quip;
        const bubble = document.getElementById("home-mascot-quip");
        if (bubble) bubble.textContent = quip;
      }
    });
    if (route === "calendar" && uiState.calendarMode === "DAY") {
      attachTimelineResizeHandlers(mainEl);
      const scrollEl = document.getElementById("luma-day-timeline-scroll");
      if (scrollEl && !scrollEl.dataset.scrolled) {
        scrollEl.dataset.scrolled = "1";
        const targetHour = Math.max(6, new Date().getHours() - 1);
        scrollEl.scrollTop = targetHour * 76;
      }
    }
  }
}

// ============================================================================
// Google Calendar-Style Drag-to-Resize Handles on Day Timeline
// ============================================================================
function attachTimelineResizeHandlers(root) {
  const canvas = root.querySelector("#luma-day-timeline-canvas");
  if (!canvas) return;
  const hourPx = Number(canvas.dataset.hourPx || 76);

  canvas.querySelectorAll("[data-resize-item]").forEach(handle => {
    handle.addEventListener("pointerdown", e => {
      e.stopPropagation();
      e.preventDefault();
      const itemId = Number(handle.dataset.resizeItem);
      const edge = handle.dataset.edge;
      const item = store.state.calendarItems.find(x => x.id === itemId);
      if (!item) return;

      const startY = e.clientY;
      const origStart = item.startMinute ?? 540;
      const origEnd = item.endMinute ?? (origStart + 60);

      const onMove = ev => {
        const deltaMin = Math.round(((ev.clientY - startY) / hourPx) * 60 / 15) * 15;
        if (edge === "end") {
          item.endMinute = Math.max(origStart + 15, Math.min(1440, origEnd + deltaMin));
        } else {
          item.startMinute = Math.max(0, Math.min(origEnd - 15, origStart + deltaMin));
        }
        const evCard = handle.closest(".timeline-event");
        if (evCard) {
          evCard.style.top = `${(item.startMinute / 60) * hourPx}px`;
          evCard.style.height = `${Math.max(38, ((item.endMinute - item.startMinute) / 60) * hourPx - 2)}px`;
        }
      };

      const onUp = () => {
        window.removeEventListener("pointermove", onMove);
        window.removeEventListener("pointerup", onUp);
        store.emit();
        showToast(`Updated time: ${TimeEngine.formatMinute(item.startMinute, store.state.settings.use24HourFormat)} – ${TimeEngine.formatMinute(item.endMinute, store.state.settings.use24HourFormat)}`);
      };

      window.addEventListener("pointermove", onMove);
      window.addEventListener("pointerup", onUp);
    });
  });
}

// ============================================================================
// Editors & Modals
// ============================================================================
function openCalendarItemEditor({ id = null, dateIso = null, startMin = null, presetDeadline = false } = {}) {
  const existing = id ? store.state.calendarItems.find(x => x.id === Number(id)) : null;
  const s = store.state.settings;
  const cats = store.state.categories;
  const item = existing || {
    title: "",
    itemType: presetDeadline ? "TASK" : "SCHEDULE",
    dateIso: dateIso || uiState.calendarDateIso || TimeEngine.todayIso(),
    startMinute: startMin != null ? Number(startMin) : 9 * 60,
    endMinute: startMin != null ? Math.min(1440, Number(startMin) + 60) : 10 * 60,
    categoryId: cats[0]?.id || "cat_study",
    isPlanned: true,
    isDeadline: Boolean(presetDeadline),
    isCompleted: false,
    notes: ""
  };

  openModal(existing ? "Edit Calendar Item" : "Add Calendar Item", `
    <form id="item-editor-form" class="col" style="gap:12px;">
      <div class="field">
        <label>Title</label>
        <input name="title" class="input" required placeholder="e.g., Study Algorithms, Morning Run, Project Deadline" value="${escapeHtml(item.title)}" />
      </div>
      <div class="grid-2">
        <div class="field">
          <label>Type</label>
          <select name="itemType" class="select">
            ${["SCHEDULE", "TASK", "EVENT", "REMINDER"].map(t => `<option value="${t}" ${item.itemType === t ? "selected" : ""}>${t}</option>`).join("")}
          </select>
        </div>
        <div class="field">
          <label>Category</label>
          <select name="categoryId" class="select">
            ${cats.map(c => `<option value="${c.id}" ${item.categoryId === c.id ? "selected" : ""}>${escapeHtml(c.name)} (${c.plannedRate}/${c.unplannedRate} pts/hr)</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="grid-3">
        <div class="field"><label>Date</label><input name="dateIso" type="date" class="input" value="${escapeHtml(item.dateIso)}" required /></div>
        <div class="field"><label>Start</label><input name="startTime" type="time" class="input" value="${TimeEngine.minutesToTimeInput(item.startMinute ?? 540)}" /></div>
        <div class="field"><label>End</label><input name="endTime" type="time" class="input" value="${TimeEngine.minutesToTimeInput(item.endMinute ?? 600)}" /></div>
      </div>
      <div class="row-wrap" style="gap:14px;">
        <label class="row text-sm"><input type="checkbox" name="isPlanned" ${item.isPlanned ? "checked" : ""} /> Planned</label>
        <label class="row text-sm"><input type="checkbox" name="isDeadline" ${item.isDeadline ? "checked" : ""} /> Mark as Deadline</label>
        <label class="row text-sm"><input type="checkbox" name="isCompleted" ${item.isCompleted ? "checked" : ""} /> Completed</label>
      </div>
      <div class="field"><label>Notes</label><textarea name="notes" class="textarea" style="min-height:70px;">${escapeHtml(item.notes || "")}</textarea></div>
      <div class="modal-actions">
        ${existing ? `<button type="button" class="btn btn-danger" id="btn-delete-item">Delete</button>` : ""}
        <button type="submit" class="btn btn-primary">${existing ? "Save Changes" : "Add to Calendar"}</button>
      </div>
    </form>
  `, (card, close) => {
    card.querySelector("#btn-delete-item")?.addEventListener("click", () => {
      store.state.calendarItems = store.state.calendarItems.filter(x => x.id !== existing.id);
      store.emit();
      close();
      showToast("Item deleted.");
    });
    card.querySelector("#item-editor-form").addEventListener("submit", e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const startMinVal = TimeEngine.parseTimeInputToMinutes(fd.get("startTime"));
      const endMinVal = TimeEngine.parseTimeInputToMinutes(fd.get("endTime"));
      const cat = cats.find(c => c.id === fd.get("categoryId")) || cats[0];
      const payload = {
        title: String(fd.get("title")).trim(),
        itemType: String(fd.get("itemType")),
        dateIso: String(fd.get("dateIso")),
        startMinute: startMinVal,
        endMinute: startMinVal != null ? Math.max(startMinVal + 15, endMinVal ?? (startMinVal + 60)) : null,
        categoryId: cat.id,
        plannedRateSnapshot: cat.plannedRate,
        unplannedRateSnapshot: cat.unplannedRate,
        isPlanned: fd.get("isPlanned") === "on",
        isDeadline: fd.get("isDeadline") === "on",
        isCompleted: fd.get("isCompleted") === "on",
        notes: String(fd.get("notes") || "").trim(),
        isDiaryMarker: false
      };
      if (existing) {
        Object.assign(existing, payload);
      } else {
        store.state.calendarItems.push({ id: store.genId(), ...payload });
      }
      store.emit();
      close();
      showToast(existing ? "Schedule updated." : "Added to LUMA Calendar.");
    });
  });
}

function openDashboardCustomizer() {
  const s = store.state.settings;
  const labels = {
    MASCOT: "Companion & Daily/Month Gauges",
    BLOCKS: "8-Block Rhythm Breakdown",
    DEADLINES: "Upcoming Deadlines",
    LECTURES: "Today's College Lectures",
    SLEEP: "Sleep Rhythm",
    FREESTYLE: "Freestyle Focus",
    AGENDA: "Today's Agenda",
    QUOTE: "Daily Quote"
  };
  let order = [...(s.dashboardOrder || Object.keys(labels))];
  let hidden = new Set(s.hiddenDashboardCards || []);

  const renderList = (container) => {
    container.innerHTML = order.map((key, idx) => `
      <div class="list-row">
        <label class="row text-sm" style="flex:1;">
          <input type="checkbox" data-vis="${key}" ${!hidden.has(key) ? "checked" : ""} />
          <span>${labels[key] || key}</span>
        </label>
        <div class="row">
          <button type="button" class="btn btn-tonal btn-sm" data-move="${idx}" data-dir="-1" ${idx === 0 ? "disabled" : ""}>↑</button>
          <button type="button" class="btn btn-tonal btn-sm" data-move="${idx}" data-dir="1" ${idx === order.length - 1 ? "disabled" : ""}>↓</button>
        </div>
      </div>
    `).join("");

    container.querySelectorAll("[data-vis]").forEach(cb => {
      cb.addEventListener("change", () => {
        if (cb.checked) hidden.delete(cb.dataset.vis);
        else hidden.add(cb.dataset.vis);
      });
    });
    container.querySelectorAll("[data-move]").forEach(btn => {
      btn.addEventListener("click", () => {
        const i = Number(btn.dataset.move);
        const dir = Number(btn.dataset.dir);
        const j = i + dir;
        if (j < 0 || j >= order.length) return;
        [order[i], order[j]] = [order[j], order[i]];
        renderList(container);
      });
    });
  };

  openModal("Customize Home Cards", `
    <div id="customizer-list" class="list-stack"></div>
    <div class="modal-actions">
      <button class="btn btn-primary" id="save-customizer">Save Layout</button>
    </div>
  `, (card, close) => {
    renderList(card.querySelector("#customizer-list"));
    card.querySelector("#save-customizer").addEventListener("click", () => {
      store.updateSettings({ dashboardOrder: order, hiddenDashboardCards: [...hidden] });
      close();
      showToast("Dashboard layout updated.");
    });
  });
}

function openSemesterEditor() {
  const nextNum = (store.state.semesters.reduce((m, x) => Math.max(m, x.semesterNumber || 0), 0) || 0) + 1;
  openModal("Create Semester", `
    <form id="sem-form" class="col" style="gap:12px;">
      <div class="grid-2">
        <div class="field"><label>Semester Name</label><input name="name" class="input" required value="Semester ${nextNum}" /></div>
        <div class="field"><label>Semester Number</label><input name="semesterNumber" type="number" min="1" max="12" class="input" required value="${nextNum}" /></div>
      </div>
      <div class="grid-2">
        <div class="field"><label>Attendance Target (%)</label><input name="threshold" type="number" min="1" max="100" class="input" value="75" /></div>
        <div class="field"><label>Count Cancelled in Total?</label><select name="countCancelled" class="select"><option value="0">No (Default)</option><option value="1">Yes</option></select></div>
      </div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">Create Semester</button></div>
    </form>
  `, (card, close) => {
    card.querySelector("#sem-form").addEventListener("submit", e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const id = store.genId();
      store.state.semesters.push({
        id,
        name: String(fd.get("name")).trim(),
        semesterNumber: Math.max(1, Number(fd.get("semesterNumber")) || nextNum),
        startDateIso: TimeEngine.todayIso(),
        endDateIso: TimeEngine.addDaysIso(TimeEngine.todayIso(), 120),
        attendanceThresholdPercent: Number(fd.get("threshold")) || 75,
        countCancelledInTotal: fd.get("countCancelled") === "1",
        resultPdfName: ""
      });
      store.state.activeSemesterId = id;
      store.emit();
      close();
      showToast("Semester created.");
    });
  });
}

function openSubjectEditor() {
  const activeSem = store.state.semesters.find(x => x.id === store.state.activeSemesterId) || store.state.semesters[0];
  openModal("Add Subject", `
    <form id="sub-form" class="col" style="gap:12px;">
      <div class="field"><label>Subject Name</label><input name="name" class="input" required placeholder="e.g., Data Structures" /></div>
      <div class="grid-2">
        <div class="field"><label>Subject Code</label><input name="code" class="input" placeholder="e.g., 3130702" /></div>
        <div class="field"><label>Color</label><input name="colorHex" type="color" class="input" value="#3B82F6" style="padding:4px;" /></div>
      </div>
      <div class="grid-2">
        <div class="field"><label>Faculty / Teacher</label><input name="teacher" class="input" placeholder="Dr. Patel" /></div>
        <div class="field"><label>Room / Lab</label><input name="room" class="input" placeholder="Room 302" /></div>
      </div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">Save Subject</button></div>
    </form>
  `, (card, close) => {
    card.querySelector("#sub-form").addEventListener("submit", e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      store.state.subjects.push({
        id: store.genId(),
        semesterId: activeSem.id,
        name: String(fd.get("name")).trim(),
        code: String(fd.get("code") || "").trim(),
        teacher: String(fd.get("teacher") || "").trim(),
        room: String(fd.get("room") || "").trim(),
        colorHex: String(fd.get("colorHex") || "#3B82F6")
      });
      store.emit();
      close();
      showToast("Subject added.");
    });
  });
}

function openLectureEditor(defaultDow = 1) {
  const activeSem = store.state.semesters.find(x => x.id === store.state.activeSemesterId) || store.state.semesters[0];
  const subs = store.state.subjects.filter(s => s.semesterId === activeSem?.id);
  if (subs.length === 0) {
    showToast("Add at least one subject first.");
    openSubjectEditor();
    return;
  }
  openModal("Add Weekly Lecture", `
    <form id="lec-form" class="col" style="gap:12px;">
      <div class="field"><label>Subject</label>
        <select name="subjectId" class="select">${subs.map(s => `<option value="${s.id}">${escapeHtml(s.name)}</option>`).join("")}</select>
      </div>
      <div class="grid-3">
        <div class="field"><label>Day</label>
          <select name="dayOfWeek" class="select">${[1, 2, 3, 4, 5, 6, 7].map(d => `<option value="${d}" ${Number(defaultDow) === d ? "selected" : ""}>${TimeEngine.dayNameFull(d)}</option>`).join("")}</select>
        </div>
        <div class="field"><label>Start</label><input name="start" type="time" class="input" value="09:00" required /></div>
        <div class="field"><label>End</label><input name="end" type="time" class="input" value="10:00" required /></div>
      </div>
      <div class="grid-2">
        <div class="field"><label>Room</label><input name="room" class="input" placeholder="302" /></div>
        <div class="field"><label>Building</label><input name="building" class="input" placeholder="Engineering Block" /></div>
      </div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">Add Lecture</button></div>
    </form>
  `, (card, close) => {
    card.querySelector("#lec-form").addEventListener("submit", e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const startMinute = TimeEngine.parseTimeInputToMinutes(fd.get("start")) ?? 540;
      const endMinute = Math.max(startMinute + 15, TimeEngine.parseTimeInputToMinutes(fd.get("end")) ?? 600);
      store.state.lectures.push({
        id: store.genId(),
        semesterId: activeSem.id,
        subjectId: Number(fd.get("subjectId")),
        dayOfWeek: Number(fd.get("dayOfWeek")),
        startMinute,
        endMinute,
        room: String(fd.get("room") || "").trim(),
        building: String(fd.get("building") || "").trim()
      });
      store.emit();
      close();
      showToast("Lecture added to timetable.");
    });
  });
}

function openGtuResultEditor(id = null) {
  const activeSem = store.state.semesters.find(x => x.id === store.state.activeSemesterId) || store.state.semesters[0];
  const existing = id ? store.state.subjectResults.find(r => r.id === Number(id)) : null;
  const item = existing || { subjectName: "", subjectCode: "", credits: 4, gtuGrade: "AA" };

  openModal(existing ? "Edit GTU Subject Grade" : "Add GTU Subject Grade", `
    <form id="gtu-form" class="col" style="gap:12px;">
      <div class="field"><label>Subject Name</label><input name="subjectName" class="input" required placeholder="e.g., Operating System" value="${escapeHtml(item.subjectName)}" /></div>
      <div class="grid-2">
        <div class="field"><label>Subject Code (Optional)</label><input name="subjectCode" class="input" placeholder="e.g., 3140702" value="${escapeHtml(item.subjectCode || "")}" /></div>
        <div class="field"><label>GTU Credits</label><input name="credits" type="number" step="0.5" min="0.5" max="20" class="input" required value="${item.credits}" /></div>
      </div>
      <div class="field"><label>GTU Grade (10-Point CBCS)</label>
        <select name="gtuGrade" class="select">
          ${GTU_GRADES.map(g => `<option value="${g.code}" ${item.gtuGrade === g.code ? "selected" : ""}>${g.code} — ${g.points} pts (${g.description})</option>`).join("")}
        </select>
      </div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">${existing ? "Save Changes" : "Add Grade"}</button></div>
    </form>
  `, (card, close) => {
    card.querySelector("#gtu-form").addEventListener("submit", e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const payload = {
        semesterId: activeSem.id,
        subjectName: String(fd.get("subjectName")).trim(),
        subjectCode: String(fd.get("subjectCode") || "").trim(),
        credits: Math.max(0.5, Number(fd.get("credits")) || 4),
        gtuGrade: String(fd.get("gtuGrade"))
      };
      if (existing) Object.assign(existing, payload);
      else store.state.subjectResults.push({ id: store.genId(), ...payload });
      store.emit();
      close();
      showToast("GTU grade saved — SPI/CPI/CGPA updated.");
    });
  });
}

function openDiaryEditor(id = null) {
  const existing = id ? store.state.diaryEntries.find(e => e.id === Number(id)) : null;
  const entry = existing || { dateIso: TimeEngine.todayIso(), title: "", mood: "Calm", tags: "", body: "" };

  openModal(existing ? "Edit Private Diary Entry" : "New Private Diary Entry", `
    <form id="diary-form" class="col" style="gap:12px;">
      <div class="grid-2">
        <div class="field"><label>Date</label><input name="dateIso" type="date" class="input" value="${escapeHtml(entry.dateIso)}" required /></div>
        <div class="field"><label>Mood</label>
          <select name="mood" class="select">
            ${["Calm", "Happy", "Focused", "Grateful", "Tired", "Stressed", "Reflective"].map(m => `<option value="${m}" ${entry.mood === m ? "selected" : ""}>${m}</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="field"><label>Title</label><input name="title" class="input" placeholder="A quiet thought..." value="${escapeHtml(entry.title)}" /></div>
      <div class="field"><label>Reflection</label><textarea name="body" class="textarea" style="min-height:140px;" required placeholder="Write freely — stays strictly in your local browser.">${escapeHtml(entry.body)}</textarea></div>
      <div class="field"><label>Tags (optional)</label><input name="tags" class="input" placeholder="gratitude, college, ideas" value="${escapeHtml(entry.tags || "")}" /></div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">Save Entry</button></div>
    </form>
  `, (card, close) => {
    card.querySelector("#diary-form").addEventListener("submit", e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const dateIso = String(fd.get("dateIso"));
      const payload = {
        dateIso,
        mood: String(fd.get("mood")),
        title: String(fd.get("title") || "").trim(),
        body: String(fd.get("body") || "").trim(),
        tags: String(fd.get("tags") || "").trim()
      };
      if (existing) {
        Object.assign(existing, payload);
      } else {
        const newId = store.genId();
        store.state.diaryEntries.unshift({ id: newId, ...payload });
        // Add privacy-safe Calendar marker if not already present on that date
        const hasMarker = store.state.calendarItems.some(it => it.isDiaryMarker && it.dateIso === dateIso);
        if (!hasMarker) {
          store.state.calendarItems.push({
            id: store.genId(),
            title: "Diary Entry",
            itemType: "EVENT",
            dateIso,
            startMinute: null,
            endMinute: null,
            categoryId: "cat_personal",
            isPlanned: false,
            isDeadline: false,
            isCompleted: false,
            isDiaryMarker: true,
            notes: ""
          });
        }
      }
      store.emit();
      close();
      showToast("Diary entry saved privately.");
    });
  });
}

function openSeriesEditor() {
  openModal("Add Series to Shelf", `
    <form id="series-form" class="col" style="gap:12px;">
      <div class="field"><label>Series Title</label><input name="title" class="input" required placeholder="e.g., Dark, Breaking Bad" /></div>
      <div class="grid-3">
        <div class="field"><label>Seasons</label><input name="seasonCount" type="number" min="1" class="input" value="1" /></div>
        <div class="field"><label>Episodes</label><input name="episodeCount" type="number" min="1" class="input" value="10" /></div>
        <div class="field"><label>Year</label><input name="releaseYear" type="number" min="1900" max="2100" class="input" placeholder="2024" /></div>
      </div>
      <div class="field"><label>Genre</label><input name="genre" class="input" placeholder="Sci-Fi, Mystery" /></div>
      <div class="field"><label>Description</label><textarea name="description" class="textarea" style="min-height:70px;"></textarea></div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">Add Series</button></div>
    </form>
  `, (card, close) => {
    card.querySelector("#series-form").addEventListener("submit", e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      store.state.seriesShelf.unshift({
        id: store.genId(),
        title: String(fd.get("title")).trim(),
        seasonCount: Math.max(1, Number(fd.get("seasonCount")) || 1),
        episodeCount: Math.max(1, Number(fd.get("episodeCount")) || 10),
        releaseYear: Number(fd.get("releaseYear")) || null,
        genre: String(fd.get("genre") || "").trim(),
        description: String(fd.get("description") || "").trim()
      });
      store.emit();
      close();
      showToast("Series added to shelf.");
    });
  });
}

function openReviewEditor({ id = null, category = "Movies", presetTitle = "" } = {}) {
  const existing = id ? store.state.reviews.find(r => r.id === Number(id)) : null;
  const rev = existing || {
    title: presetTitle || "",
    category: REVIEW_CATEGORIES.includes(category) && category !== "All" ? category : "Movies",
    dateIso: TimeEngine.todayIso(),
    ratingHalfSteps: 8,
    genre: "",
    releaseYear: "",
    seasonNumber: "",
    episodeNumber: "",
    writtenReview: "",
    goodThings: "",
    badThings: ""
  };

  openModal(existing ? "Edit Review" : "Add Review", `
    <form id="review-form" class="col" style="gap:12px;">
      <div class="grid-2">
        <div class="field"><label>Category</label>
          <select name="category" class="select" id="rev-cat-select">
            ${REVIEW_CATEGORIES.filter(c => c !== "All").map(c => `<option value="${c}" ${rev.category === c ? "selected" : ""}>${c}</option>`).join("")}
          </select>
        </div>
        <div class="field"><label>Rating (0.0 – 5.0)</label>
          <select name="ratingHalfSteps" class="select">
            ${Array.from({ length: 11 }, (_, i) => `<option value="${i}" ${rev.ratingHalfSteps === i ? "selected" : ""}>★ ${(i / 2).toFixed(1)} / 5.0</option>`).join("")}
          </select>
        </div>
      </div>
      <div class="field"><label>Title</label><input name="title" class="input" required value="${escapeHtml(rev.title)}" placeholder="Title of movie, series, book, topic..." /></div>
      <div class="grid-3">
        <div class="field"><label>Date</label><input name="dateIso" type="date" class="input" value="${escapeHtml(rev.dateIso)}" /></div>
        <div class="field"><label>Genre (optional)</label><input name="genre" class="input" value="${escapeHtml(rev.genre || "")}" /></div>
        <div class="field"><label>Year</label><input name="releaseYear" type="number" class="input" value="${rev.releaseYear || ""}" /></div>
      </div>
      <div class="grid-2" id="rev-series-fields" style="${rev.category === "Series" ? "" : "display:none;"}">
        <div class="field"><label>Season # (optional)</label><input name="seasonNumber" type="number" min="1" class="input" value="${rev.seasonNumber || ""}" /></div>
        <div class="field"><label>Episode # (optional)</label><input name="episodeNumber" type="number" min="1" class="input" value="${rev.episodeNumber || ""}" /></div>
      </div>
      <div class="field"><label>Review</label><textarea name="writtenReview" class="textarea" style="min-height:80px;">${escapeHtml(rev.writtenReview || "")}</textarea></div>
      <div class="grid-2">
        <div class="field"><label>Good Things</label><input name="goodThings" class="input" value="${escapeHtml(rev.goodThings || "")}" /></div>
        <div class="field"><label>Could Be Better</label><input name="badThings" class="input" value="${escapeHtml(rev.badThings || "")}" /></div>
      </div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">${existing ? "Save Changes" : "Save Review"}</button></div>
    </form>
  `, (card, close) => {
    const catSel = card.querySelector("#rev-cat-select");
    const serFields = card.querySelector("#rev-series-fields");
    catSel.addEventListener("change", () => {
      serFields.style.display = catSel.value === "Series" ? "" : "none";
    });
    card.querySelector("#review-form").addEventListener("submit", e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const cat = String(fd.get("category"));
      const payload = {
        category: cat,
        title: String(fd.get("title")).trim(),
        dateIso: String(fd.get("dateIso") || TimeEngine.todayIso()),
        ratingHalfSteps: Number(fd.get("ratingHalfSteps")),
        genre: String(fd.get("genre") || "").trim(),
        releaseYear: Number(fd.get("releaseYear")) || null,
        seasonNumber: cat === "Series" && fd.get("seasonNumber") ? Number(fd.get("seasonNumber")) : null,
        episodeNumber: cat === "Series" && fd.get("episodeNumber") ? Number(fd.get("episodeNumber")) : null,
        writtenReview: String(fd.get("writtenReview") || "").trim(),
        goodThings: String(fd.get("goodThings") || "").trim(),
        badThings: String(fd.get("badThings") || "").trim()
      };
      if (existing) Object.assign(existing, payload);
      else store.state.reviews.unshift({ id: store.genId(), ...payload });
      store.emit();
      close();
      showToast("Review saved.");
    });
  });
}

function openMediaBulkImportModal(focusCategory = "Movies") {
  const prompt = MediaImportParser.generateMoviesAndSeriesPrompt(focusCategory);
  let lastPreview = null;

  openModal("AI Bulk Import — Movies & Series Only", `
    <p class="text-xs muted">Strictly for bulk importing Movies, TV/Web Series, and Episode Reviews. Copy the prompt below into any AI chat, then paste the returned JSON.</p>
    <div class="row-between">
      <strong class="text-xs">LUMA Movies & Series Bulk Prompt</strong>
      <button class="btn btn-secondary btn-sm" id="btn-copy-media-prompt">Copy Prompt</button>
    </div>
    <pre class="code-block">${escapeHtml(prompt)}</pre>
    <div class="field">
      <label>Paste Bulk JSON or Upload .json File</label>
      <textarea id="media-import-textarea" class="textarea mono" placeholder='{"movies": [...], "series": [...]}'></textarea>
    </div>
    <div class="row-wrap">
      <button class="btn btn-primary btn-sm" id="btn-validate-media">Validate & Preview</button>
      <label class="btn btn-tonal btn-sm" style="cursor:pointer;">
        Upload .json
        <input type="file" accept=".json,.txt" id="file-media-json" style="display:none;" />
      </label>
    </div>
    <div id="media-preview-box"></div>
  `, (card, close) => {
    const ta = card.querySelector("#media-import-textarea");
    const previewBox = card.querySelector("#media-preview-box");

    card.querySelector("#btn-copy-media-prompt").addEventListener("click", () => {
      navigator.clipboard?.writeText(prompt);
      showToast("Movies & Series prompt copied!");
    });

    card.querySelector("#file-media-json").addEventListener("change", e => {
      const f = e.target.files?.[0];
      if (!f) return;
      const reader = new FileReader();
      reader.onload = () => { ta.value = String(reader.result || ""); };
      reader.readAsText(f);
    });

    const runPreview = () => {
      const existingSeries = new Set(store.state.seriesShelf.map(s => s.title.toLowerCase()));
      const existingKeys = new Set(store.state.reviews.map(r => MediaImportParser.reviewDedupKey(r.category, r.title, r.seasonNumber, r.episodeNumber)));
      lastPreview = MediaImportParser.parse(ta.value, existingSeries, existingKeys);
      if (lastPreview.errors.length > 0) {
        previewBox.innerHTML = `<div class="card-subtle text-sm" style="color:var(--danger);">${lastPreview.errors.map(escapeHtml).join("<br>")}</div>`;
        return;
      }
      previewBox.innerHTML = `
        <div class="card-subtle col" style="gap:8px;">
          <strong class="text-sm">Bulk Validation Passed</strong>
          <p class="text-xs muted">
            New Movies: <strong>${lastPreview.newMovieCount}</strong> ·
            New Series Shelf: <strong>${lastPreview.newSeriesShelfCount}</strong> ·
            Series Overall Reviews: <strong>${lastPreview.newSeriesOverallReviewCount}</strong> ·
            Episode Reviews: <strong>${lastPreview.newEpisodeReviewCount}</strong> ·
            Duplicates Skipped: <strong>${lastPreview.totalSkippedDuplicates}</strong>
          </p>
          ${lastPreview.warnings.length > 0 ? `<p class="text-xs muted">Warnings: ${lastPreview.warnings.map(escapeHtml).join(" | ")}</p>` : ""}
          <button class="btn btn-primary btn-sm" id="btn-commit-media">Import All Items</button>
        </div>
      `;
      previewBox.querySelector("#btn-commit-media")?.addEventListener("click", () => {
        const today = TimeEngine.todayIso();
        let inserted = 0;
        lastPreview.movies.filter(m => !m.isDuplicate).forEach(m => {
          store.state.reviews.unshift({
            id: store.genId(), category: "Movies", title: m.title, genre: m.genre,
            releaseYear: m.releaseYear, ratingHalfSteps: m.ratingHalfSteps,
            dateIso: m.dateIso || today, writtenReview: m.writtenReview,
            goodThings: m.goodThings, badThings: m.badThings,
            seasonNumber: null, episodeNumber: null
          });
          inserted++;
        });
        lastPreview.series.forEach(s => {
          if (!s.isDuplicateSeries) {
            store.state.seriesShelf.unshift({
              id: store.genId(), title: s.title, seasonCount: s.seasonCount,
              episodeCount: s.episodeCount, genre: s.genre, releaseYear: s.releaseYear, description: s.description
            });
            inserted++;
          }
          if (!s.isDuplicateOverallReview && (s.overallRatingHalfSteps != null || s.writtenReview || s.goodThings || s.badThings)) {
            store.state.reviews.unshift({
              id: store.genId(), category: "Series", title: s.title, genre: s.genre,
              releaseYear: s.releaseYear, ratingHalfSteps: s.overallRatingHalfSteps ?? 8,
              dateIso: s.dateIso || today, writtenReview: s.writtenReview,
              goodThings: s.goodThings, badThings: s.badThings,
              seasonNumber: null, episodeNumber: null
            });
            inserted++;
          }
          s.episodeReviews.filter(ep => !ep.isDuplicate).forEach(ep => {
            store.state.reviews.unshift({
              id: store.genId(), category: "Series", title: ep.title, genre: s.genre,
              releaseYear: s.releaseYear, ratingHalfSteps: ep.ratingHalfSteps,
              dateIso: ep.dateIso || s.dateIso || today, writtenReview: ep.writtenReview,
              goodThings: ep.goodThings, badThings: ep.badThings,
              seasonNumber: ep.seasonNumber, episodeNumber: ep.episodeNumber
            });
            inserted++;
          });
        });
        store.emit();
        close();
        showToast(`Imported ${inserted} Movies & Series item(s)!`);
      });
    };

    card.querySelector("#btn-validate-media").addEventListener("click", runPreview);
  });
}

function openAlarmEditor(id = null) {
  const existing = id ? store.state.alarms.find(a => a.id === Number(id)) : null;
  const al = existing || {
    hour: 7, minute: 0, label: "Morning Rhythm",
    mode: "Tone", vibrate: true,
    repeatDays: [1, 2, 3, 4, 5],
    graceMinutes: store.state.settings.alarmGracePeriodMinutes,
    enabled: true
  };
  const selectedDays = new Set(al.repeatDays || []);

  openModal(existing ? "Edit Alarm" : "New Alarm", `
    <form id="alarm-form" class="col" style="gap:12px;">
      <div class="grid-2">
        <div class="field"><label>Time</label><input name="time" type="time" class="input" required value="${TimeEngine.minutesToTimeInput(al.hour * 60 + al.minute)}" /></div>
        <div class="field"><label>Grace Window (min)</label><input name="graceMinutes" type="number" min="1" max="30" class="input" value="${al.graceMinutes || 5}" /></div>
      </div>
      <div class="field"><label>Label</label><input name="label" class="input" value="${escapeHtml(al.label)}" placeholder="Wake up / Deep work" /></div>
      <div class="field"><label>Alert Mode</label>
        <select name="mode" id="alarm-mode-select" class="select">
          ${["Tone", "Read Aloud", "Vibrate Only"].map(m => `<option value="${m}" ${al.mode === m ? "selected" : ""}>${m}</option>`).join("")}
        </select>
      </div>
      <div id="alarm-vibrate-row" class="list-row" style="${al.mode === "Vibrate Only" ? "display:none;" : ""}">
        <span class="text-sm fw-700">Also Vibrate</span>
        <label class="switch"><input type="checkbox" name="vibrate" ${al.vibrate ? "checked" : ""} /><span class="switch-slider"></span></label>
      </div>
      <div class="field">
        <label>Repeat Days (leave empty for one-time)</label>
        <div class="chip-row" id="alarm-days-chips">
          ${[1, 2, 3, 4, 5, 6, 7].map(d => `<button type="button" class="chip ${selectedDays.has(d) ? "active" : ""}" data-day="${d}">${TimeEngine.dayNameShort(d)}</button>`).join("")}
        </div>
      </div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">${existing ? "Save Alarm" : "Create Alarm"}</button></div>
    </form>
  `, (card, close) => {
    const modeSel = card.querySelector("#alarm-mode-select");
    const vibRow = card.querySelector("#alarm-vibrate-row");
    modeSel.addEventListener("change", () => {
      vibRow.style.display = modeSel.value === "Vibrate Only" ? "none" : "";
    });
    card.querySelectorAll("#alarm-days-chips [data-day]").forEach(btn => {
      btn.addEventListener("click", () => {
        const d = Number(btn.dataset.day);
        if (selectedDays.has(d)) { selectedDays.delete(d); btn.classList.remove("active"); }
        else { selectedDays.add(d); btn.classList.add("active"); }
      });
    });
    card.querySelector("#alarm-form").addEventListener("submit", e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const totalMin = TimeEngine.parseTimeInputToMinutes(fd.get("time")) ?? 420;
      const mode = String(fd.get("mode"));
      const payload = {
        hour: Math.floor(totalMin / 60),
        minute: totalMin % 60,
        label: String(fd.get("label") || "LUMA Alarm").trim(),
        mode,
        vibrate: mode === "Vibrate Only" ? true : fd.get("vibrate") === "on",
        repeatDays: [...selectedDays].sort((a, b) => a - b),
        graceMinutes: Math.max(1, Number(fd.get("graceMinutes")) || 5),
        enabled: true
      };
      if (existing) Object.assign(existing, payload);
      else store.state.alarms.push({ id: store.genId(), ...payload });
      store.emit();
      close();
      showToast("Alarm saved.");
    });
  });
}

function openSleepEditor(id = null) {
  const existing = id ? store.state.sleepLogs.find(s => s.id === Number(id)) : null;
  const s = store.state.settings;
  const rec = existing || {
    dateIso: TimeEngine.todayIso(),
    bedMinute: 23 * 60,
    wakeMinute: 6 * 60 + 30,
    notes: ""
  };

  openModal(existing ? "Edit Sleep Log" : "Log Sleep Manually", `
    <form id="sleep-form" class="col" style="gap:12px;">
      <div class="grid-3">
        <div class="field"><label>Wake Date</label><input name="dateIso" type="date" class="input" value="${escapeHtml(rec.dateIso)}" required /></div>
        <div class="field"><label>Bed Time</label><input name="bed" type="time" class="input" value="${TimeEngine.minutesToTimeInput(rec.bedMinute)}" required /></div>
        <div class="field"><label>Wake Time</label><input name="wake" type="time" class="input" value="${TimeEngine.minutesToTimeInput(rec.wakeMinute ?? 390)}" required /></div>
      </div>
      <div id="sleep-preview-box" class="card-subtle text-xs muted"></div>
      <div class="field"><label>Notes (optional)</label><input name="notes" class="input" value="${escapeHtml(rec.notes || "")}" placeholder="How rested do you feel?" /></div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">${existing ? "Save & Adjust Ledger" : "Save Sleep Log"}</button></div>
    </form>
  `, (card, close) => {
    const form = card.querySelector("#sleep-form");
    const box = card.querySelector("#sleep-preview-box");
    const updatePreview = () => {
      const bed = TimeEngine.parseTimeInputToMinutes(form.bed.value) ?? 1380;
      const wake = TimeEngine.parseTimeInputToMinutes(form.wake.value) ?? 390;
      const dur = TimeEngine.overnightDurationMinutes(bed, wake);
      const preview = ScoringEngine.previewSleepEditAdjustment(existing, dur, false, s);
      box.innerHTML = `Duration: <strong>${TimeEngine.formatDuration(dur)}</strong> · Oversleep penalty: <strong style="color:${preview.newPenalty > 0 ? "var(--danger)" : "var(--emerald)"};">${preview.newPenalty > 0 ? `-${preview.newPenalty} pts` : "0 pts (on target)"}</strong>${existing && preview.netAdjustment !== 0 ? ` · Net ledger adjustment: <strong>${preview.netAdjustment > 0 ? "+" : ""}${preview.netAdjustment} pts</strong>` : ""}`;
    };
    form.bed.addEventListener("input", updatePreview);
    form.wake.addEventListener("input", updatePreview);
    updatePreview();

    form.addEventListener("submit", e => {
      e.preventDefault();
      const bed = TimeEngine.parseTimeInputToMinutes(form.bed.value) ?? 1380;
      const wake = TimeEngine.parseTimeInputToMinutes(form.wake.value) ?? 390;
      store.saveManualSleep({
        id: existing?.id || null,
        dateIso: form.dateIso.value,
        bedMinute: bed,
        wakeMinute: wake,
        notes: form.notes.value.trim()
      });
      close();
      showToast("Sleep log saved.");
    });
  });
}

function openManualLedgerModal() {
  openModal("Add Manual Bonus / Adjustment", `
    <form id="ledger-form" class="col" style="gap:12px;">
      <div class="grid-2">
        <div class="field"><label>Date</label><input name="dateIso" type="date" class="input" value="${TimeEngine.todayIso()}" required /></div>
        <div class="field"><label>Points (+/-)</label><input name="pointsDelta" type="number" step="0.5" class="input" required value="5" /></div>
      </div>
      <div class="field"><label>Reason</label><input name="reason" class="input" required placeholder="e.g., Finished extra chapter ahead of schedule" /></div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">Record Entry</button></div>
    </form>
  `, (card, close) => {
    card.querySelector("#ledger-form").addEventListener("submit", e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const pts = Number(fd.get("pointsDelta"));
      if (Number.isNaN(pts) || pts === 0) return;
      store.addLedgerEntry({
        dateIso: String(fd.get("dateIso")),
        blockIndex: TimeEngine.blockIndexForMinute(TimeEngine.nowMinuteOfDay()),
        sourceType: pts > 0 ? "MANUAL_BONUS" : "MANUAL_DEDUCTION",
        pointsDelta: pts,
        reason: String(fd.get("reason")).trim()
      });
      close();
      showToast("Ledger entry recorded.");
    });
  });
}

function openPinSetupModal() {
  openModal("Set Private Diary PIN", `
    <form id="pin-form" class="col" style="gap:12px;">
      <p class="text-xs muted">Stored as a SHA-256 hash locally in your browser. Protects your Private Diary tab.</p>
      <div class="field"><label>New PIN (4–8 digits)</label><input name="pin" type="password" inputmode="numeric" minlength="4" maxlength="8" class="input" required /></div>
      <div class="modal-actions"><button type="submit" class="btn btn-primary">Enable Diary PIN</button></div>
    </form>
  `, (card, close) => {
    card.querySelector("#pin-form").addEventListener("submit", async e => {
      e.preventDefault();
      const pin = new FormData(e.target).get("pin");
      if (!pin || String(pin).length < 4) return;
      const hashed = await hashPin(pin);
      store.updateSettings({ journalLockEnabled: true, journalPinHash: hashed });
      store.journalUnlocked = true;
      close();
      showToast("Diary PIN lock enabled.");
    });
  });
}

function openFlashCheckModal() {
  const today = computeTodayContext(store.state);
  const s = store.state.settings;
  const nextItem = store.state.calendarItems
    .filter(it => it.dateIso === today.todayIso && !it.isDiaryMarker && (it.startMinute ?? 1440) >= today.nowMin)
    .sort((a, b) => (a.startMinute ?? 1440) - (b.startMinute ?? 1440))[0];

  openModal("LUMA Flash Check", `
    <div class="col" style="gap:10px;">
      <div class="grid-2">
        <div class="stat-tile"><span class="stat-tile-value">${today.dailyReport.dailyAveragePercent}%</span><span class="stat-tile-label">Today's Rhythm</span></div>
        <div class="stat-tile"><span class="stat-tile-value">${today.urgentDeadlines.length}</span><span class="stat-tile-label">Urgent Deadlines</span></div>
      </div>
      <div class="card-subtle">
        <strong class="text-sm">${nextItem ? `Up Next: ${escapeHtml(nextItem.title)}` : "Clear runway ahead today"}</strong>
        <p class="text-xs muted" style="margin-top:4px;">${nextItem ? `${TimeEngine.formatMinute(nextItem.startMinute, s.use24HourFormat)} · ${nextItem.itemType}` : "Start a Freestyle session or block time on Calendar."}</p>
      </div>
      <div class="modal-actions">
        <button class="btn btn-tonal" id="flash-open-freestyle">Open Freestyle</button>
        <button class="btn btn-primary" data-close-flash>Back to Flow</button>
      </div>
    </div>
  `, (card, close) => {
    card.querySelector("[data-close-flash]").addEventListener("click", close);
    card.querySelector("#flash-open-freestyle").addEventListener("click", () => {
      close();
      navigate("freestyle");
    });
  });
}

// ============================================================================
// Global Delegated Event Handlers
// ============================================================================
document.addEventListener("click", async e => {
  const navBtn = e.target.closest("[data-nav]");
  if (navBtn) {
    navigate(navBtn.dataset.nav);
    return;
  }

  const actEl = e.target.closest("[data-action]");
  if (!actEl) return;
  if (actEl.dataset.stopProp === "1") e.stopPropagation();

  const action = actEl.dataset.action;
  const s = store.state.settings;

  switch (action) {
    case "download-android": handleDownloadAndroid(); break;
    case "select-block":
      uiState.selectedBlockIdx = Number(actEl.dataset.idx);
      renderApp();
      break;
    case "open-item-editor":
      openCalendarItemEditor({
        dateIso: actEl.dataset.date || uiState.calendarDateIso,
        startMin: actEl.dataset.startMin != null ? Number(actEl.dataset.startMin) : null,
        presetDeadline: actEl.dataset.presetDeadline === "1"
      });
      break;
    case "edit-item":
      openCalendarItemEditor({ id: Number(actEl.dataset.id) });
      break;
    case "toggle-item-complete": {
      const item = store.state.calendarItems.find(x => x.id === Number(actEl.dataset.id));
      if (item) {
        item.isCompleted = !item.isCompleted;
        store.emit();
        showToast(item.isCompleted ? "Marked completed!" : "Marked active.");
      }
      break;
    }
    case "open-dashboard-customizer": openDashboardCustomizer(); break;
    case "open-flash-check": openFlashCheckModal(); break;

    // Calendar navigation
    case "cal-mode": uiState.calendarMode = actEl.dataset.mode; renderApp(); break;
    case "cal-select-date": uiState.calendarDateIso = actEl.dataset.date; renderApp(); break;
    case "cal-shift-day":
      uiState.calendarDateIso = TimeEngine.addDaysIso(uiState.calendarDateIso, Number(actEl.dataset.delta));
      renderApp();
      break;
    case "cal-shift-month": {
      const dt = TimeEngine.parseIsoDate(uiState.calendarDateIso);
      dt.setMonth(dt.getMonth() + Number(actEl.dataset.delta));
      dt.setDate(1);
      uiState.calendarDateIso = TimeEngine.todayIso(dt);
      renderApp();
      break;
    }

    // Sleep
    case "start-sleep":
      store.startSleep();
      showToast("Sleep session started. Sweet dreams!");
      break;
    case "wake-sleep": {
      const woken = store.wakeSleep();
      if (woken) showToast(`Logged ${TimeEngine.formatDuration(woken.durationMinutes)} sleep.`);
      break;
    }
    case "open-sleep-editor": openSleepEditor(actEl.dataset.id ? Number(actEl.dataset.id) : null); break;
    case "delete-sleep":
      store.deleteSleep(Number(actEl.dataset.id));
      showToast("Sleep log deleted & ledger adjusted.");
      break;

    // Freestyle
    case "freestyle-type":
      store.updateSettings({ freestyleActivityType: actEl.dataset.type });
      break;
    case "freestyle-start":
      store.updateSettings({ freestyleStatus: "ON", freestyleStartMillis: Date.now(), freestyleAccumulatedMillis: 0 });
      showToast("Freestyle session started.");
      break;
    case "freestyle-pause": {
      const elapsed = s.freestyleStartMillis ? (Date.now() - s.freestyleStartMillis) : 0;
      store.updateSettings({
        freestyleStatus: "PAUSE",
        freestyleAccumulatedMillis: (s.freestyleAccumulatedMillis || 0) + elapsed,
        freestyleStartMillis: 0
      });
      break;
    }
    case "freestyle-resume":
      store.updateSettings({ freestyleStatus: "ON", freestyleStartMillis: Date.now() });
      break;
    case "freestyle-stop": {
      let totalMs = s.freestyleAccumulatedMillis || 0;
      if (s.freestyleStatus === "ON" && s.freestyleStartMillis) totalMs += Date.now() - s.freestyleStartMillis;
      const mins = Math.max(1, Math.round(totalMs / 60_000));
      const meta = FREESTYLE_ACTIVITY_TYPES.find(a => a.name === s.freestyleActivityType) || FREESTYLE_ACTIVITY_TYPES[0];
      const startMs = Date.now() - mins * 60_000;
      store.state.freestyleLogs.unshift({
        id: store.genId(),
        dateIso: TimeEngine.todayIso(),
        startMillis: startMs,
        startMinute: TimeEngine.minuteOfDayFromMillis(startMs),
        durationMinutes: mins,
        activityType: s.freestyleActivityType,
        pointsPerHourSnapshot: meta.ratePerHour,
        isPlanned: false
      });
      store.updateSettings({ freestyleStatus: "OFF", freestyleStartMillis: 0, freestyleAccumulatedMillis: 0 });
      showToast(`Logged ${TimeEngine.formatDuration(mins)} of ${s.freestyleActivityType}.`);
      break;
    }
    case "delete-freestyle":
      store.state.freestyleLogs = store.state.freestyleLogs.filter(x => x.id !== Number(actEl.dataset.id));
      store.emit();
      break;

    // College
    case "college-tab": uiState.collegeTab = actEl.dataset.tab; renderApp(); break;
    case "timetable-dow": uiState.timetableDow = Number(actEl.dataset.dow); renderApp(); break;
    case "open-semester-editor": openSemesterEditor(); break;
    case "open-subject-editor": openSubjectEditor(); break;
    case "delete-subject": {
      const id = Number(actEl.dataset.id);
      store.state.subjects = store.state.subjects.filter(x => x.id !== id);
      store.state.lectures = store.state.lectures.filter(x => x.subjectId !== id);
      store.state.attendanceRecords = store.state.attendanceRecords.filter(x => x.subjectId !== id);
      store.emit();
      break;
    }
    case "open-lecture-editor": openLectureEditor(Number(actEl.dataset.dow || 1)); break;
    case "delete-lecture":
      store.state.lectures = store.state.lectures.filter(x => x.id !== Number(actEl.dataset.id));
      store.emit();
      break;
    case "mark-attendance": {
      const todayIso = TimeEngine.todayIso();
      const lectureId = Number(actEl.dataset.lectureId);
      const subjectId = Number(actEl.dataset.subjectId);
      const status = actEl.dataset.status;
      const existing = store.state.attendanceRecords.find(r => r.lectureId === lectureId && r.dateIso === todayIso);
      if (existing) existing.status = status;
      else store.state.attendanceRecords.push({ id: store.genId(), lectureId, subjectId, dateIso: todayIso, status });
      store.emit();
      showToast(`Marked ${status.toLowerCase()}.`);
      break;
    }
    case "quick-subject-attendance": {
      store.state.attendanceRecords.push({
        id: store.genId(),
        lectureId: null,
        subjectId: Number(actEl.dataset.subjectId),
        dateIso: TimeEngine.todayIso(),
        status: actEl.dataset.status
      });
      store.emit();
      showToast(`Recorded ${actEl.dataset.status.toLowerCase()}.`);
      break;
    }
    case "open-gtu-result-editor": openGtuResultEditor(actEl.dataset.id ? Number(actEl.dataset.id) : null); break;
    case "delete-gtu-result":
      store.state.subjectResults = store.state.subjectResults.filter(x => x.id !== Number(actEl.dataset.id));
      store.emit();
      break;
    case "copy-college-prompt":
      navigator.clipboard?.writeText(CollegeImportParser.generateSchemaPrompt());
      showToast("College AI prompt copied!");
      break;
    case "preview-college-import": {
      const input = document.getElementById("college-import-input")?.value || "";
      uiState.collegeImportText = input;
      const activeSem = store.state.semesters.find(x => x.id === store.state.activeSemesterId) || store.state.semesters[0];
      const existingSubs = new Set(store.state.subjects.filter(x => x.semesterId === activeSem?.id).map(x => x.name.toLowerCase()));
      const existingLecs = new Set(store.state.lectures.filter(l => l.semesterId === activeSem?.id).map(l => {
        const sub = store.state.subjects.find(x => x.id === l.subjectId);
        return `${(sub?.name || "").toLowerCase()}|${l.dayOfWeek}|${l.startMinute}`;
      }));
      uiState.collegeImportPreview = CollegeImportParser.parse(input, existingSubs, existingLecs);
      renderApp();
      break;
    }
    case "commit-college-import": {
      const p = uiState.collegeImportPreview;
      if (!p || !p.isValid) return;
      const activeSem = store.state.semesters.find(x => x.id === store.state.activeSemesterId) || store.state.semesters[0];
      const subByName = new Map(store.state.subjects.filter(x => x.semesterId === activeSem.id).map(x => [x.name.toLowerCase(), x.id]));
      p.subjects.filter(x => !x.isDuplicate).forEach(sub => {
        const id = store.genId();
        store.state.subjects.push({ id, semesterId: activeSem.id, name: sub.name, code: sub.code, teacher: sub.teacher, room: sub.room, colorHex: sub.colorHex });
        subByName.set(sub.name.toLowerCase(), id);
      });
      p.lectures.filter(x => !x.isDuplicate).forEach(lec => {
        let subId = subByName.get(lec.subjectName.toLowerCase());
        if (!subId) {
          subId = store.genId();
          store.state.subjects.push({ id: subId, semesterId: activeSem.id, name: lec.subjectName, code: "", teacher: lec.teacher, room: lec.room, colorHex: "#3B82F6" });
          subByName.set(lec.subjectName.toLowerCase(), subId);
        }
        store.state.lectures.push({
          id: store.genId(), semesterId: activeSem.id, subjectId: subId,
          dayOfWeek: lec.dayOfWeek, startMinute: lec.startMinute, endMinute: lec.endMinute,
          room: lec.room, building: lec.building
        });
      });
      p.events.forEach(ev => {
        store.state.calendarItems.push({
          id: store.genId(), title: ev.title, itemType: ev.itemType, dateIso: ev.dateIso,
          startMinute: 9 * 60, endMinute: 10 * 60, categoryId: "cat_exams",
          plannedRateSnapshot: 30, unplannedRateSnapshot: 18,
          isPlanned: true, isDeadline: true, isCompleted: false, isDiaryMarker: false, notes: ev.notes
        });
      });
      uiState.collegeImportPreview = null;
      uiState.collegeImportText = "";
      store.emit();
      showToast("College timetable imported!");
      break;
    }

    // Journal
    case "journal-tab": uiState.journalTab = actEl.dataset.tab; renderApp(); break;
    case "review-category": uiState.reviewCategory = actEl.dataset.cat; renderApp(); break;
    case "open-diary-editor": openDiaryEditor(actEl.dataset.id ? Number(actEl.dataset.id) : null); break;
    case "delete-diary":
      store.state.diaryEntries = store.state.diaryEntries.filter(x => x.id !== Number(actEl.dataset.id));
      store.emit();
      break;
    case "unlock-diary-pin": {
      const val = document.getElementById("diary-pin-unlock-input")?.value || "";
      const hashed = await hashPin(val);
      if (hashed === s.journalPinHash) {
        store.journalUnlocked = true;
        renderApp();
      } else {
        showToast("Incorrect PIN.");
      }
      break;
    }
    case "lock-diary-now": store.journalUnlocked = false; renderApp(); break;
    case "open-series-editor": openSeriesEditor(); break;
    case "delete-series":
      store.state.seriesShelf = store.state.seriesShelf.filter(x => x.id !== Number(actEl.dataset.id));
      store.emit();
      break;
    case "open-review-editor":
      openReviewEditor({
        id: actEl.dataset.id ? Number(actEl.dataset.id) : null,
        category: actEl.dataset.cat || uiState.reviewCategory,
        presetTitle: actEl.dataset.presetTitle || ""
      });
      break;
    case "delete-review":
      store.state.reviews = store.state.reviews.filter(x => x.id !== Number(actEl.dataset.id));
      store.emit();
      break;
    case "open-media-import": openMediaBulkImportModal(actEl.dataset.focus || "Movies"); break;

    // Alarms
    case "open-alarm-editor": openAlarmEditor(actEl.dataset.id ? Number(actEl.dataset.id) : null); break;
    case "delete-alarm":
      store.state.alarms = store.state.alarms.filter(x => x.id !== Number(actEl.dataset.id));
      store.emit();
      break;
    case "test-alarm": {
      const al = store.state.alarms.find(x => x.id === Number(actEl.dataset.id));
      if (al) triggerAlarmRing(al);
      break;
    }
    case "dismiss-ringing": {
      const r = uiState.ringingAlarm;
      if (!r) break;
      const evalRes = ScoringEngine.evaluateAlarmOutcome({
        deliveredMillis: r.deliveredMillis,
        handledAtMillis: Date.now(),
        wasSnoozed: false,
        snoozeCount: r.snoozeCount,
        nowMillis: Date.now(),
        gracePeriodMinutes: r.graceMinutes,
        settings: s
      });
      let ledgerId = null;
      if (evalRes.shouldMarkMissed && evalRes.penaltyAmount > 0) {
        const entry = store.addLedgerEntry({
          dateIso: TimeEngine.todayIso(),
          blockIndex: TimeEngine.blockIndexForMinute(TimeEngine.nowMinuteOfDay()),
          sourceType: "MISSED_ALARM",
          sourceId: r.alarmId,
          pointsDelta: -evalRes.penaltyAmount,
          reason: `Missed alarm (${r.label})`
        });
        ledgerId = entry.id;
      }
      store.state.alarmOutcomes.unshift({
        id: store.genId(),
        dateIso: TimeEngine.todayIso(),
        label: r.label,
        outcome: evalRes.shouldMarkMissed ? "Missed" : "Dismissed",
        reason: evalRes.reason,
        penalty: evalRes.penaltyAmount,
        ledgerId,
        refunded: false
      });
      uiState.ringingAlarm = null;
      store.emit();
      showToast(evalRes.shouldMarkMissed ? `Alarm missed (-${evalRes.penaltyAmount} pts, refundable).` : "Alarm dismissed cleanly!");
      break;
    }
    case "snooze-ringing": {
      const r = uiState.ringingAlarm;
      if (!r) break;
      store.state.alarmOutcomes.unshift({
        id: store.genId(),
        dateIso: TimeEngine.todayIso(),
        label: r.label,
        outcome: "Snoozed",
        reason: `Snoozed for ${s.defaultSnoozeMinutes}m`,
        penalty: 0,
        ledgerId: null,
        refunded: false
      });
      uiState.ringingAlarm = null;
      store.emit();
      showToast(`Snoozed for ${s.defaultSnoozeMinutes} minutes.`);
      break;
    }
    case "refund-alarm-outcome": {
      const out = store.state.alarmOutcomes.find(x => x.id === Number(actEl.dataset.id));
      if (out && out.ledgerId && !out.refunded) {
        store.reverseLedgerEntry(out.ledgerId, "Alarm penalty refunded");
        out.refunded = true;
        store.emit();
        showToast("Alarm penalty refunded.");
      }
      break;
    }

    // Ledger & Settings
    case "open-manual-ledger": openManualLedgerModal(); break;
    case "reverse-ledger":
      store.reverseLedgerEntry(Number(actEl.dataset.id));
      showToast("Ledger entry reversed.");
      break;
    case "set-setting":
      store.updateSettings({ [actEl.dataset.key]: actEl.dataset.val });
      break;
    case "set-manual-expression":
      store.updateSettings({ mascotAutoExpression: false, mascotManualExpression: actEl.dataset.expr });
      showToast(`Companion expression set to ${actEl.dataset.expr.toLowerCase().replace("_", " ")}.`);
      break;
    case "open-pin-setup": openPinSetupModal(); break;
    case "disable-diary-pin":
      store.updateSettings({ journalLockEnabled: false, journalPinHash: "" });
      store.journalUnlocked = true;
      showToast("Diary PIN disabled.");
      break;
    case "export-backup": {
      const blob = new Blob([store.exportBackupJson()], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `luma-web-backup-${TimeEngine.todayIso()}.json`;
      a.click();
      URL.revokeObjectURL(url);
      showToast("Backup JSON downloaded.");
      break;
    }
    case "clear-all-data":
      if (window.confirm("Reset all LUMA Web Edition data stored in this browser?")) {
        store.clearAllData();
        showToast("All local web data cleared.");
      }
      break;
  }
});

// Change / Input Delegated Listeners
document.addEventListener("change", e => {
  const el = e.target;
  const action = el.dataset?.action;
  if (!action) return;

  if (action === "toggle-setting") {
    store.updateSettings({ [el.dataset.key]: Boolean(el.checked) });
  } else if (action === "select-setting") {
    store.updateSettings({ [el.dataset.key]: el.value });
  } else if (action === "num-setting") {
    const num = Number(el.value);
    if (!Number.isNaN(num)) store.updateSettings({ [el.dataset.key]: num });
  } else if (action === "toggle-alarm") {
    const al = store.state.alarms.find(x => x.id === Number(el.dataset.id));
    if (al) { al.enabled = Boolean(el.checked); store.emit(); }
  } else if (action === "switch-semester") {
    store.state.activeSemesterId = Number(el.value);
    store.emit();
  } else if (action === "attach-gtu-pdf") {
    const file = el.files?.[0];
    const activeSem = store.state.semesters.find(x => x.id === store.state.activeSemesterId) || store.state.semesters[0];
    if (file && activeSem) {
      const prev = store.sessionPdfUrls.get(activeSem.id);
      if (prev) URL.revokeObjectURL(prev);
      store.sessionPdfUrls.set(activeSem.id, URL.createObjectURL(file));
      activeSem.resultPdfName = file.name;
      store.emit();
      showToast(`Attached ${file.name} for preview.`);
    }
  } else if (action === "upload-college-import") {
    const file = el.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      uiState.collegeImportText = String(reader.result || "");
      const ta = document.getElementById("college-import-input");
      if (ta) ta.value = uiState.collegeImportText;
      showToast(`Loaded ${file.name}. Tap Validate & Preview.`);
    };
    reader.readAsText(file);
  } else if (action === "import-backup") {
    const file = el.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        store.importBackupJson(String(reader.result || ""));
        showToast("LUMA Web backup restored!");
      } catch (err) {
        showToast(err.message || "Invalid backup file.");
      }
    };
    reader.readAsText(file);
  }
});

document.addEventListener("input", e => {
  if (e.target.dataset?.action === "diary-search") {
    uiState.diarySearch = e.target.value;
    renderApp();
    const input = document.querySelector('[data-action="diary-search"]');
    if (input) {
      input.focus();
      input.setSelectionRange(input.value.length, input.value.length);
    }
  }
});

// ============================================================================
// Lightweight Battery-Friendly Live Ticker
// ============================================================================
setInterval(() => {
  const s = store.state.settings;
  // 1. Update Freestyle clock in place without full re-render
  if (s.freestyleStatus === "ON" && uiState.route === "freestyle") {
    const clock = document.getElementById("freestyle-live-clock");
    if (clock) {
      const totalSec = Math.floor(((s.freestyleAccumulatedMillis || 0) + (Date.now() - (s.freestyleStartMillis || Date.now()))) / 1000);
      const hh = String(Math.floor(totalSec / 3600)).padStart(2, "0");
      const mm = String(Math.floor((totalSec % 3600) / 60)).padStart(2, "0");
      const ss = String(totalSec % 60).padStart(2, "0");
      clock.textContent = `${hh}:${mm}:${ss}`;
    }
  }
}, 1000);

// Alarm clock check every 15s
setInterval(() => {
  if (uiState.ringingAlarm) return;
  const now = new Date();
  const dow = TimeEngine.isoDayOfWeek(TimeEngine.todayIso(now));
  const h = now.getHours();
  const m = now.getMinutes();
  const dateKey = `${TimeEngine.todayIso(now)}-${h}:${m}`;

  for (const al of store.state.alarms) {
    if (!al.enabled) continue;
    if (al.hour !== h || al.minute !== m) continue;
    if (al.repeatDays && al.repeatDays.length > 0 && !al.repeatDays.includes(dow)) continue;
    const fireKey = `${al.id}|${dateKey}`;
    if (uiState.firedAlarmKeys.has(fireKey)) continue;
    uiState.firedAlarmKeys.add(fireKey);
    triggerAlarmRing(al);
    break;
  }
}, 15_000);

// ============================================================================
// Bootstrap
// ============================================================================
function syncRouteFromHash() {
  const hash = (window.location.hash || "#home").replace(/^#/, "").toLowerCase();
  uiState.route = VALID_ROUTES.includes(hash) ? hash : "home";
  renderApp();
}

window.addEventListener("hashchange", syncRouteFromHash);
window.matchMedia?.("(prefers-color-scheme: dark)")?.addEventListener("change", applyThemeAttributes);
store.subscribe(() => renderApp());
syncRouteFromHash();
