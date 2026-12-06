/**
 * LUMA Web Edition — Independent Local Browser Store (localStorage)
 * Zero external servers or cloud sync; completely independent from Android Room DB.
 */

import { TimeEngine, ScoringEngine } from "./engines.js";

const STORAGE_KEY = "luma_web_edition_state_v1";

export const DEFAULT_CATEGORIES = [
  { id: "cat_study", name: "Study", colorHex: "#3B82F6", plannedRate: 26, unplannedRate: 16 },
  { id: "cat_work", name: "Deep Work", colorHex: "#10B981", plannedRate: 28, unplannedRate: 18 },
  { id: "cat_college", name: "College", colorHex: "#8B5CF6", plannedRate: 24, unplannedRate: 14 },
  { id: "cat_health", name: "Health & Fitness", colorHex: "#14B8A6", plannedRate: 22, unplannedRate: 14 },
  { id: "cat_personal", name: "Personal", colorHex: "#F59E0B", plannedRate: 16, unplannedRate: 10 },
  { id: "cat_exams", name: "College Exams", colorHex: "#EF4444", plannedRate: 30, unplannedRate: 18 },
  { id: "cat_rest", name: "Rest & Leisure", colorHex: "#EC4899", plannedRate: 10, unplannedRate: 8 }
];

export const BUILTIN_QUOTES = [
  { id: "q1", text: "Small consistent blocks build extraordinary years.", author: "LUMA", isCustom: false },
  { id: "q2", text: "Quiet focus beats noisy rush.", author: "LUMA", isCustom: false },
  { id: "q3", text: "Rest is part of the craft, not a break from it.", author: "LUMA", isCustom: false },
  { id: "q4", text: "Clarity comes from showing up for the next three hours.", author: "LUMA", isCustom: false },
  { id: "q5", text: "Protect your attention like your most precious resource.", author: "LUMA", isCustom: false },
  { id: "q6", text: "Momentum favors the first five minutes.", author: "LUMA", isCustom: false },
  { id: "q7", text: "Measure progress honestly, then adjust gently.", author: "LUMA", isCustom: false }
];

export const DEFAULT_SETTINGS = {
  themeMode: "SYSTEM",          // SYSTEM | LIGHT | DARK
  accentPalette: "EUCALYPTUS",
  fontStyle: "LUMA_SANS",
  fontScale: "MEDIUM",
  reducedMotion: false,
  compactDashboard: false,
  use24HourFormat: false,

  // Modules
  collegeModuleEnabled: true,
  collegeModuleTitle: "College",
  scoringModuleEnabled: true,
  mascotModuleEnabled: true,
  freestyleModuleEnabled: true,
  diaryModuleEnabled: true,
  reviewsModuleEnabled: true,

  // Dashboard Card Order & Visibility
  dashboardOrder: ["MASCOT", "BLOCKS", "DEADLINES", "LECTURES", "SLEEP", "FREESTYLE", "AGENDA", "QUOTE"],
  hiddenDashboardCards: [],

  // Central Scoring & Sleep & Alarm Rules
  blockMaxPoints: 100,
  sleepTargetMinutes: 450,      // 7h 30m
  sleepMaxMinutes: 480,         // 8h 00m
  sleepContributionPoints: 15,
  oversleepDeductionEnabled: true,
  oversleepPointsPerExtraHour: 2,
  oversleepMaxDeduction: 16,
  oversleepRounding: "COMPLETED_HOURS", // COMPLETED_HOURS | HALF_HOURS | EXACT_PROPORTIONAL
  missedAlarmDeductionEnabled: true,
  missedAlarmPoints: 5,
  alarmGracePeriodMinutes: 5,
  snoozeMissedPolicy: "NEVER_PENALIZE_WHILE_SNOOZED",
  defaultSnoozeMinutes: 9,

  // Mascot
  selectedMascotId: "lumi",
  mascotAutoExpression: true,
  mascotManualExpression: "NEUTRAL",
  mascotCelebrateThreshold: 85,
  mascotHappyThreshold: 65,
  mascotNeutralThreshold: 40,
  mascotSadThreshold: 20,
  mascotShowDeadlineBadge: true,
  mascotDeadlineWindowDays: 3,
  mascotShowSleepyWhenSleeping: true,
  mascotShowAngryOnOversleep: true,

  // Freestyle live session state
  freestyleStatus: "OFF", // OFF | ON | PAUSE
  freestyleStartMillis: 0,
  freestyleAccumulatedMillis: 0,
  freestyleActivityType: "Study/Reading",

  // Journal Privacy PIN (local SHA-256 hash)
  journalLockEnabled: false,
  journalPinHash: "",
  quoteUseCustomOnly: false,
  quoteVisibleOnHome: true
};

export function createInitialState() {
  return {
    version: 1,
    nextId: 100,
    settings: { ...DEFAULT_SETTINGS },
    categories: DEFAULT_CATEGORIES.map(c => ({ ...c })),
    calendarItems: [],
    semesters: [
      {
        id: 1,
        name: "Semester 1",
        semesterNumber: 1,
        startDateIso: TimeEngine.todayIso(),
        endDateIso: TimeEngine.addDaysIso(TimeEngine.todayIso(), 120),
        attendanceThresholdPercent: 75,
        countCancelledInTotal: false,
        resultPdfName: ""
      }
    ],
    activeSemesterId: 1,
    subjects: [],
    lectures: [],
    attendanceRecords: [],
    subjectResults: [],
    sleepLogs: [],
    freestyleLogs: [],
    alarms: [],
    alarmOutcomes: [],
    diaryEntries: [],
    seriesShelf: [],
    reviews: [],
    ledgerEntries: [],
    quotes: BUILTIN_QUOTES.map(q => ({ ...q }))
  };
}

export async function hashPin(pin) {
  const text = `luma-web-salt::${String(pin)}`;
  if (typeof crypto !== "undefined" && crypto.subtle) {
    const buf = new TextEncoder().encode(text);
    const digest = await crypto.subtle.digest("SHA-256", buf);
    return Array.from(new Uint8Array(digest)).map(b => b.toString(16).padStart(2, "0")).join("");
  }
  // Fallback deterministic hash for non-HTTPS local testing
  let h = 2166136261;
  for (let i = 0; i < text.length; i++) {
    h ^= text.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return (h >>> 0).toString(16);
}

class LumaStore {
  constructor() {
    this.state = this.load();
    this.listeners = new Set();
    // Session-only blob URLs for uploaded semester GTU result PDFs (not persisted across reload)
    this.sessionPdfUrls = new Map();
    this.journalUnlocked = false;
  }

  load() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return createInitialState();
      const parsed = JSON.parse(raw);
      const base = createInitialState();
      return {
        ...base,
        ...parsed,
        settings: { ...DEFAULT_SETTINGS, ...(parsed.settings || {}) },
        categories: Array.isArray(parsed.categories) && parsed.categories.length > 0 ? parsed.categories : base.categories,
        semesters: Array.isArray(parsed.semesters) && parsed.semesters.length > 0 ? parsed.semesters : base.semesters,
        quotes: Array.isArray(parsed.quotes) && parsed.quotes.length > 0 ? parsed.quotes : base.quotes
      };
    } catch {
      return createInitialState();
    }
  }

  save() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(this.state));
    } catch {
      // Ignore quota errors gracefully
    }
  }

  subscribe(fn) {
    this.listeners.add(fn);
    return () => this.listeners.delete(fn);
  }

  emit() {
    this.save();
    for (const fn of this.listeners) fn(this.state);
  }

  genId() {
    this.state.nextId = (this.state.nextId || 100) + 1;
    return this.state.nextId;
  }

  updateSettings(patch) {
    this.state.settings = { ...this.state.settings, ...patch };
    this.emit();
  }

  // Ledger helpers (with reversible audit trail)
  addLedgerEntry({ dateIso, blockIndex = null, sourceType, sourceId = null, pointsDelta, reason }) {
    const entry = {
      id: this.genId(),
      dateIso: dateIso || TimeEngine.todayIso(),
      blockIndex,
      sourceType,
      sourceId,
      pointsDelta: Math.round(Number(pointsDelta) * 10) / 10,
      reason: String(reason || ""),
      isReversed: false,
      createdAtMillis: Date.now()
    };
    this.state.ledgerEntries.unshift(entry);
    this.emit();
    return entry;
  }

  reverseLedgerEntry(entryId, reason = "Reversed / refunded by user") {
    const target = this.state.ledgerEntries.find(e => e.id === entryId);
    if (!target || target.isReversed) return false;
    target.isReversed = true;
    this.state.ledgerEntries.unshift({
      id: this.genId(),
      dateIso: target.dateIso,
      blockIndex: target.blockIndex,
      sourceType: "REVERSAL",
      sourceId: target.id,
      pointsDelta: -target.pointsDelta,
      reason: `${reason} (${target.reason})`,
      isReversed: false,
      createdAtMillis: Date.now()
    });
    this.emit();
    return true;
  }

  // Sleep lifecycle (Start / Wake / Manual Edit with reversible oversleep deduction)
  getActiveSleep() {
    return this.state.sleepLogs.find(s => s.isOpen) || null;
  }

  startSleep() {
    if (this.getActiveSleep()) return null;
    const now = new Date();
    const log = {
      id: this.genId(),
      dateIso: TimeEngine.todayIso(now),
      bedMinute: TimeEngine.nowMinuteOfDay(now),
      wakeMinute: null,
      startMillis: now.getTime(),
      endMillis: null,
      durationMinutes: 0,
      isOpen: true,
      oversleepPenaltyApplied: 0,
      penaltyLedgerId: null,
      notes: ""
    };
    this.state.sleepLogs.unshift(log);
    this.emit();
    return log;
  }

  wakeSleep(notes = "") {
    const active = this.getActiveSleep();
    if (!active) return null;
    const now = new Date();
    const wakeMin = TimeEngine.nowMinuteOfDay(now);
    const durMin = Math.max(1, Math.round((now.getTime() - active.startMillis) / 60_000));
    active.dateIso = TimeEngine.todayIso(now);
    active.wakeMinute = wakeMin;
    active.endMillis = now.getTime();
    active.durationMinutes = durMin;
    active.isOpen = false;
    if (notes) active.notes = notes;

    const penalty = ScoringEngine.calculateOversleepPenalty(durMin, false, this.state.settings);
    active.oversleepPenaltyApplied = penalty;
    if (penalty > 0) {
      const ledger = this.addLedgerEntry({
        dateIso: active.dateIso,
        blockIndex: TimeEngine.blockIndexForMinute(wakeMin),
        sourceType: "OVERSLEEP_PENALTY",
        sourceId: active.id,
        pointsDelta: -penalty,
        reason: `Oversleep (${TimeEngine.formatDuration(durMin)} vs ${TimeEngine.formatDuration(this.state.settings.sleepMaxMinutes)} max)`
      });
      active.penaltyLedgerId = ledger.id;
    } else {
      this.emit();
    }
    return active;
  }

  saveManualSleep({ id = null, dateIso, bedMinute, wakeMinute, notes = "" }) {
    const durationMinutes = TimeEngine.overnightDurationMinutes(bedMinute, wakeMinute);
    let existing = id ? this.state.sleepLogs.find(s => s.id === id) : null;
    if (existing && existing.penaltyLedgerId) {
      this.reverseLedgerEntry(existing.penaltyLedgerId, "Sleep edited — prior penalty adjusted");
      existing.penaltyLedgerId = null;
    }

    const newPenalty = ScoringEngine.calculateOversleepPenalty(durationMinutes, false, this.state.settings);

    if (existing) {
      existing.dateIso = dateIso;
      existing.bedMinute = bedMinute;
      existing.wakeMinute = wakeMinute;
      existing.durationMinutes = durationMinutes;
      existing.isOpen = false;
      existing.notes = notes;
      existing.oversleepPenaltyApplied = newPenalty;
    } else {
      existing = {
        id: this.genId(),
        dateIso,
        bedMinute,
        wakeMinute,
        startMillis: Date.now() - durationMinutes * 60_000,
        endMillis: Date.now(),
        durationMinutes,
        isOpen: false,
        oversleepPenaltyApplied: newPenalty,
        penaltyLedgerId: null,
        notes
      };
      this.state.sleepLogs.unshift(existing);
    }

    if (newPenalty > 0) {
      const ledger = this.addLedgerEntry({
        dateIso,
        blockIndex: TimeEngine.blockIndexForMinute(wakeMinute),
        sourceType: "OVERSLEEP_PENALTY",
        sourceId: existing.id,
        pointsDelta: -newPenalty,
        reason: `Oversleep (${TimeEngine.formatDuration(durationMinutes)} logged)`
      });
      existing.penaltyLedgerId = ledger.id;
    } else {
      this.emit();
    }
    return existing;
  }

  deleteSleep(id) {
    const target = this.state.sleepLogs.find(s => s.id === id);
    if (target?.penaltyLedgerId) {
      this.reverseLedgerEntry(target.penaltyLedgerId, "Sleep log deleted");
    }
    this.state.sleepLogs = this.state.sleepLogs.filter(s => s.id !== id);
    this.emit();
  }

  // Export & Import full backup JSON
  exportBackupJson() {
    return JSON.stringify({
      exportedAt: new Date().toISOString(),
      app: "LUMA Web Edition",
      schemaVersion: 1,
      data: this.state
    }, null, 2);
  }

  importBackupJson(raw) {
    const parsed = JSON.parse(raw);
    const payload = parsed?.data || parsed;
    if (!payload || typeof payload !== "object" || !payload.settings) {
      throw new Error("Invalid LUMA backup JSON file.");
    }
    const base = createInitialState();
    this.state = {
      ...base,
      ...payload,
      settings: { ...DEFAULT_SETTINGS, ...payload.settings }
    };
    this.emit();
  }

  clearAllData() {
    this.state = createInitialState();
    this.journalUnlocked = false;
    this.emit();
  }
}

export const store = new LumaStore();
