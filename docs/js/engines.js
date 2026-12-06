/**
 * LUMA Web Edition — Authoritative Domain Engines
 * 1:1 port of Android LUMA's ScoringEngine, TimeEngine, MascotEngine,
 * AttendanceCalculator, GtuGradeCalculator, CollegeImportParser, and MediaImportParser.
 */

export const MINUTES_PER_DAY = 1440;
export const BLOCKS_PER_DAY = 8;
export const BLOCK_DURATION_MINUTES = 180;

export const ACCENT_PALETTES = [
  { id: "EUCALYPTUS", label: "Eucalyptus Forest", dots: ["#111815", "#0F766E", "#E07A5F"] },
  { id: "ROYAL_BLUE", label: "Royal Blue", dots: ["#2563EB", "#0D9488", "#7C3AED"] },
  { id: "SKY_TEAL", label: "Sky & Teal", dots: ["#0284C7", "#0D9488", "#F43F5E"] },
  { id: "SOFT_LAVENDER", label: "Soft Lavender", dots: ["#6D28D9", "#0EA5E9", "#EC4899"] },
  { id: "WARM_TERRACOTTA", label: "Warm Terracotta", dots: ["#C2410C", "#0F766E", "#D97706"] },
  { id: "CORAL_ROSE", label: "Coral & Sand", dots: ["#E11D48", "#2563EB", "#D97706"] },
  { id: "COBALT_AMBER", label: "Cobalt & Amber", dots: ["#1D4ED8", "#D97706", "#0D9488"] },
  { id: "PLUM_GOLD", label: "Plum & Gold", dots: ["#7E22CE", "#CA8A04", "#0D9488"] }
];

export const REVIEW_CATEGORIES = [
  "All", "Movies", "Series", "Books", "Exams", "Lectures", "Study Topics", "Projects", "Others"
];

export const FREESTYLE_ACTIVITY_TYPES = [
  { name: "Study/Reading", ratePerHour: 24, reviewCategory: "Study Topics" },
  { name: "Learning", ratePerHour: 24, reviewCategory: "Study Topics" },
  { name: "Deep Work", ratePerHour: 26, reviewCategory: "Projects" },
  { name: "Coding/Build", ratePerHour: 26, reviewCategory: "Projects" },
  { name: "Exercise/Health", ratePerHour: 20, reviewCategory: "Others" },
  { name: "Creative", ratePerHour: 22, reviewCategory: "Projects" },
  { name: "Reading Book", ratePerHour: 20, reviewCategory: "Books" },
  { name: "Movie/Series", ratePerHour: 12, reviewCategory: "Movies" }
];

export function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function round1(v) {
  return Math.floor(v * 10 + 0.5) / 10;
}

function round2(v) {
  return Math.floor(v * 100 + 0.5) / 100;
}

function clamp(v, minVal, maxVal) {
  return Math.max(minVal, Math.min(maxVal, v));
}

// ============================================================================
// TimeEngine
// ============================================================================
export const TimeEngine = {
  todayIso(date = new Date()) {
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, "0");
    const d = String(date.getDate()).padStart(2, "0");
    return `${y}-${m}-${d}`;
  },

  nowMinuteOfDay(date = new Date()) {
    return date.getHours() * 60 + date.getMinutes();
  },

  minuteOfDayFromMillis(ms) {
    const d = new Date(ms);
    return d.getHours() * 60 + d.getMinutes();
  },

  parseIsoDate(iso) {
    const [y, m, d] = String(iso).split("-").map(Number);
    return new Date(y, (m || 1) - 1, d || 1);
  },

  addDaysIso(iso, deltaDays) {
    const dt = this.parseIsoDate(iso);
    dt.setDate(dt.getDate() + deltaDays);
    return this.todayIso(dt);
  },

  daysBetweenIso(fromIso, toIso) {
    const a = this.parseIsoDate(fromIso);
    const b = this.parseIsoDate(toIso);
    return Math.round((b.getTime() - a.getTime()) / 86_400_000);
  },

  isoDayOfWeek(iso) {
    // 1=Mon .. 7=Sun
    const d = this.parseIsoDate(iso).getDay();
    return d === 0 ? 7 : d;
  },

  dayNameShort(isoDay) {
    return ["", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"][isoDay] || "";
  },

  dayNameFull(isoDay) {
    return ["", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"][isoDay] || "";
  },

  blockIndexForMinute(min) {
    return clamp(Math.floor(min / BLOCK_DURATION_MINUTES), 0, BLOCKS_PER_DAY - 1);
  },

  blockStartMinute(idx) {
    return idx * BLOCK_DURATION_MINUTES;
  },

  blockEndMinute(idx) {
    return (idx + 1) * BLOCK_DURATION_MINUTES;
  },

  blockShortLabel(idx, use24h = false) {
    const h = idx * 3;
    if (use24h) return `${String(h).padStart(2, "0")}h`;
    if (h === 0) return "12a";
    if (h < 12) return `${h}a`;
    if (h === 12) return "12p";
    return `${h - 12}p`;
  },

  blockRangeLabel(idx, use24h = false) {
    return `${this.formatMinute(this.blockStartMinute(idx), use24h)} – ${this.formatMinute(this.blockEndMinute(idx) % 1440, use24h)}`;
  },

  formatMinute(totalMin, use24h = false) {
    const normalized = ((Math.round(totalMin) % 1440) + 1440) % 1440;
    const h = Math.floor(normalized / 60);
    const m = normalized % 60;
    const mm = String(m).padStart(2, "0");
    if (use24h) return `${String(h).padStart(2, "0")}:${mm}`;
    const suffix = h >= 12 ? "PM" : "AM";
    const h12 = h % 12 === 0 ? 12 : h % 12;
    return `${h12}:${mm} ${suffix}`;
  },

  formatDuration(minutes) {
    const m = Math.max(0, Math.round(minutes));
    const h = Math.floor(m / 60);
    const rem = m % 60;
    if (h === 0) return `${rem}m`;
    if (rem === 0) return `${h}h`;
    return `${h}h ${rem}m`;
  },

  formatPrettyDate(iso) {
    const d = this.parseIsoDate(iso);
    return d.toLocaleDateString(undefined, { weekday: "short", month: "short", day: "numeric", year: "numeric" });
  },

  formatMonthYear(year, month1Based) {
    const d = new Date(year, month1Based - 1, 1);
    return d.toLocaleDateString(undefined, { month: "long", year: "numeric" });
  },

  monthDatesUpTo(year, month1Based, todayIso) {
    const daysInMonth = new Date(year, month1Based, 0).getDate();
    const out = [];
    for (let day = 1; day <= daysInMonth; day++) {
      const iso = `${year}-${String(month1Based).padStart(2, "0")}-${String(day).padStart(2, "0")}`;
      if (iso <= todayIso) out.push(iso);
    }
    return out;
  },

  overnightDurationMinutes(startMin, endMin) {
    if (endMin >= startMin) return endMin - startMin;
    return (1440 - startMin) + endMin;
  },

  parseTimeInputToMinutes(str) {
    if (!str || !str.includes(":")) return null;
    const [h, m] = str.split(":").map(Number);
    if (Number.isNaN(h) || Number.isNaN(m) || h < 0 || h > 23 || m < 0 || m > 59) return null;
    return h * 60 + m;
  },

  minutesToTimeInput(min) {
    const n = ((Math.round(min) % 1440) + 1440) % 1440;
    return `${String(Math.floor(n / 60)).padStart(2, "0")}:${String(n % 60).padStart(2, "0")}`;
  }
};

// ============================================================================
// ScoringEngine (1:1 port of ScoringEngine.kt)
// ============================================================================
export const ScoringEngine = {
  calculateOversleepPenalty(durationMinutes, isOpen, settings) {
    if (isOpen || !settings.oversleepDeductionEnabled || durationMinutes <= settings.sleepMaxMinutes) {
      return 0;
    }
    const extraMinutes = durationMinutes - settings.sleepMaxMinutes;
    let raw = 0;
    switch (settings.oversleepRounding) {
      case "HALF_HOURS":
        raw = Math.floor(extraMinutes / 30) * (settings.oversleepPointsPerExtraHour / 2);
        break;
      case "EXACT_PROPORTIONAL":
        raw = (extraMinutes / 60) * settings.oversleepPointsPerExtraHour;
        break;
      case "COMPLETED_HOURS":
      default:
        raw = Math.floor(extraMinutes / 60) * settings.oversleepPointsPerExtraHour;
        break;
    }
    return round1(clamp(raw, 0, settings.oversleepMaxDeduction));
  },

  previewSleepEditAdjustment(existing, newDurationMinutes, isOpen, settings) {
    const oldDur = existing ? existing.durationMinutes : 0;
    const oldPenalty = existing ? (existing.oversleepPenaltyApplied || 0) : 0;
    const newPenalty = this.calculateOversleepPenalty(newDurationMinutes, isOpen, settings);
    return {
      oldDurationMinutes: oldDur,
      newDurationMinutes,
      oldPenalty,
      newPenalty,
      netAdjustment: round1(oldPenalty - newPenalty)
    };
  },

  evaluateAlarmOutcome({ deliveredMillis, handledAtMillis, wasSnoozed, snoozeCount, nowMillis, gracePeriodMinutes, settings }) {
    if (!settings.missedAlarmDeductionEnabled || settings.missedAlarmPoints <= 0) {
      return { shouldMarkMissed: false, penaltyAmount: 0, reason: "Missed alarm penalty disabled" };
    }
    if (deliveredMillis == null) {
      return { shouldMarkMissed: false, penaltyAmount: 0, reason: "Delivery uncertain — no penalty applied" };
    }
    const graceEnd = deliveredMillis + Math.max(1, gracePeriodMinutes) * 60_000;
    if (handledAtMillis != null && handledAtMillis <= graceEnd) {
      return { shouldMarkMissed: false, penaltyAmount: 0, reason: `Dismissed within ${gracePeriodMinutes}-min grace window` };
    }
    if (wasSnoozed) {
      if (settings.snoozeMissedPolicy === "NEVER_PENALIZE_WHILE_SNOOZED") {
        return { shouldMarkMissed: false, penaltyAmount: 0, reason: "Snoozed — grace window reset" };
      }
      if (settings.snoozeMissedPolicy === "MAX_THREE_SNOOZES") {
        return snoozeCount <= 3
          ? { shouldMarkMissed: false, penaltyAmount: 0, reason: `Snooze ${snoozeCount} of 3 allowed` }
          : { shouldMarkMissed: true, penaltyAmount: settings.missedAlarmPoints, reason: "Exceeded 3 snoozes" };
      }
      return { shouldMarkMissed: true, penaltyAmount: settings.missedAlarmPoints, reason: "Snoozed past grace policy" };
    }
    const checkTime = handledAtMillis ?? nowMillis;
    if (checkTime > graceEnd) {
      return {
        shouldMarkMissed: true,
        penaltyAmount: settings.missedAlarmPoints,
        reason: `Unhandled after ${gracePeriodMinutes}m grace period`
      };
    }
    return { shouldMarkMissed: false, penaltyAmount: 0, reason: "Within active grace period" };
  },

  calculateDailyScore({ dateIso, todayIso, nowMinuteOfDay, calendarItems, freestyleLogs, sleepLogs, ledgerEntries, settings }) {
    const isFutureDate = dateIso > todayIso;
    const isToday = dateIso === todayIso;
    const currentBlockIndex = isFutureDate ? -1 : (isToday ? TimeEngine.blockIndexForMinute(nowMinuteOfDay) : 7);
    const cutoffMinute = isFutureDate ? 0 : (isToday ? clamp(nowMinuteOfDay, 0, MINUTES_PER_DAY) : MINUTES_PER_DAY);

    const claims = [];

    // 1. Sleep contribution claims
    const daySleeps = sleepLogs.filter(s => s.dateIso === dateIso);
    for (const sleep of daySleeps) {
      if (!sleep.durationMinutes || sleep.durationMinutes <= 0) continue;
      const endMin = Math.max(60, Math.min(cutoffMinute, 7 * 60 + 30));
      const startMin = Math.max(0, endMin - Math.min(sleep.durationMinutes, 480));
      if (endMin > startMin) {
        claims.push({
          startMinute: startMin,
          endMinute: endMin,
          pointsPerMinute: settings.sleepContributionPoints / Math.max(1, endMin - startMin),
          isPlanned: true,
          isSleep: true,
          priority: 1
        });
      }
    }

    // 2. Calendar timed items (completed tasks or elapsed schedules)
    const dayItems = calendarItems.filter(it =>
      it.dateIso === dateIso && !it.isDiaryMarker && (it.itemType === "SCHEDULE" || it.itemType === "TASK")
    );
    for (const item of dayItems) {
      if (item.itemType === "TASK" && !item.isCompleted) continue;
      if (item.startMinute == null) continue;
      const rawStart = item.startMinute;
      const rawEnd = Math.max(rawStart + 1, item.endMinute ?? (rawStart + 60));
      const clampedEnd = Math.min(rawEnd, cutoffMinute);
      if (clampedEnd <= rawStart) continue;

      let ratePerHour;
      if (item.pointOverride != null && item.pointOverride !== "") {
        const durHours = Math.max(1, rawEnd - rawStart) / 60;
        ratePerHour = Number(item.pointOverride) / durHours;
      } else {
        ratePerHour = item.isPlanned ? (item.plannedRateSnapshot ?? 24) : (item.unplannedRateSnapshot ?? 14);
      }

      claims.push({
        startMinute: clamp(rawStart, 0, 1439),
        endMinute: clamp(clampedEnd, 1, 1440),
        pointsPerMinute: ratePerHour / 60,
        isPlanned: Boolean(item.isPlanned),
        isSleep: false,
        priority: item.itemType === "TASK" ? 4 : 3
      });
    }

    // 3. Freestyle logs
    const dayFreestyle = freestyleLogs.filter(f => f.dateIso === dateIso && f.durationMinutes > 0);
    for (const log of dayFreestyle) {
      const startMin = log.startMinute != null ? log.startMinute : TimeEngine.minuteOfDayFromMillis(log.startMillis);
      const rawEnd = Math.min(MINUTES_PER_DAY, startMin + log.durationMinutes);
      const clampedEnd = Math.min(rawEnd, cutoffMinute);
      if (clampedEnd <= startMin) continue;
      claims.push({
        startMinute: clamp(startMin, 0, 1439),
        endMinute: clamp(clampedEnd, 1, 1440),
        pointsPerMinute: (log.pointsPerHourSnapshot ?? 20) / 60,
        isPlanned: Boolean(log.isPlanned),
        isSleep: false,
        priority: 2
      });
    }

    // Deterministic per-minute ownership (highest priority wins)
    const winningClaimPerMinute = new Array(MINUTES_PER_DAY).fill(null);
    const sortedClaims = [...claims].sort((a, b) => a.priority - b.priority);
    for (const claim of sortedClaims) {
      const s = clamp(claim.startMinute, 0, MINUTES_PER_DAY - 1);
      const e = clamp(claim.endMinute, 0, MINUTES_PER_DAY);
      for (let m = s; m < e; m++) {
        const existing = winningClaimPerMinute[m];
        if (!existing || claim.priority >= existing.priority) {
          winningClaimPerMinute[m] = claim;
        }
      }
    }

    const activeLedger = ledgerEntries.filter(e =>
      e.dateIso === dateIso && !e.isReversed && e.sourceType !== "REVERSAL"
    );

    const blocks = [];
    for (let idx = 0; idx < BLOCKS_PER_DAY; idx++) {
      const bStart = TimeEngine.blockStartMinute(idx);
      const bEnd = TimeEngine.blockEndMinute(idx);
      const isFuture = isFutureDate || idx > currentBlockIndex;
      const isCurrent = isToday && idx === currentBlockIndex;
      const elapsed = isFuture
        ? 0
        : (isCurrent ? clamp(cutoffMinute - bStart, 0, BLOCK_DURATION_MINUTES) : BLOCK_DURATION_MINUTES);

      let sleepPts = 0;
      let plannedPts = 0;
      let unplannedPts = 0;
      if (!isFuture && elapsed > 0) {
        const scanEnd = bStart + elapsed;
        for (let m = bStart; m < scanEnd; m++) {
          const c = winningClaimPerMinute[m];
          if (!c) continue;
          if (c.isSleep) sleepPts += c.pointsPerMinute;
          else if (c.isPlanned) plannedPts += c.pointsPerMinute;
          else unplannedPts += c.pointsPerMinute;
        }
      }

      const targetBlock = currentBlockIndex >= 0 ? currentBlockIndex : 0;
      const blockLedger = activeLedger.filter(e => (e.blockIndex ?? targetBlock) === idx);
      const bonuses = blockLedger.filter(e => e.pointsDelta > 0).reduce((s, e) => s + e.pointsDelta, 0);
      const deductions = blockLedger.filter(e => e.pointsDelta < 0).reduce((s, e) => s - e.pointsDelta, 0);

      const rawScore = isFuture ? 0 : (sleepPts + plannedPts + unplannedPts + bonuses - deductions);
      const clampedScore = clamp(rawScore, 0, settings.blockMaxPoints);

      blocks.push({
        blockIndex: idx,
        startMinute: bStart,
        endMinute: bEnd,
        isFuture,
        isCurrent,
        elapsedMinutes: elapsed,
        sleepPoints: round1(sleepPts),
        plannedPoints: round1(plannedPts),
        unplannedPoints: round1(unplannedPts),
        bonusPoints: round1(bonuses),
        deductionPoints: round1(deductions),
        finalScore: round1(clampedScore)
      });
    }

    const startedBlocks = blocks.filter(b => !b.isFuture);
    const cumulative = startedBlocks.reduce((s, b) => s + b.finalScore, 0);
    const avgPercent = startedBlocks.length === 0
      ? 0
      : clamp(Math.round(((cumulative / startedBlocks.length) / Math.max(1, settings.blockMaxPoints)) * 100), 0, 100);

    return {
      dateIso,
      blocks,
      startedBlockCount: startedBlocks.length,
      dailyAveragePercent: avgPercent,
      cumulativePoints: round1(cumulative),
      hasEligibleActivity: claims.length > 0 || activeLedger.length > 0
    };
  },

  calculateMonthScore({ year, month1Based, todayIso, nowMinuteOfDay, calendarItems, freestyleLogs, sleepLogs, ledgerEntries, settings }) {
    const dates = TimeEngine.monthDatesUpTo(year, month1Based, todayIso);
    const dailyReports = dates.map(dateIso => this.calculateDailyScore({
      dateIso, todayIso, nowMinuteOfDay, calendarItems, freestyleLogs, sleepLogs, ledgerEntries, settings
    }));
    const eligible = dailyReports.filter(r => r.hasEligibleActivity || r.dateIso === todayIso);
    const monthlyAveragePercent = eligible.length === 0
      ? 0
      : clamp(Math.round(eligible.reduce((s, r) => s + r.dailyAveragePercent, 0) / eligible.length), 0, 100);

    return {
      year,
      month1Based,
      eligibleDayCount: eligible.length,
      monthlyAveragePercent,
      cumulativePoints: round1(dailyReports.reduce((s, r) => s + r.cumulativePoints, 0)),
      dailyReports
    };
  }
};

// ============================================================================
// MascotEngine (All 6 Sculpted Non-Living Companions & 15 Realistic Expressions)
// ============================================================================
export const MASCOT_EXPRESSIONS = [
  { id: "NEUTRAL", label: "Neutral", shortCaption: "Steady and ready" },
  { id: "HAPPY", label: "Happy", shortCaption: "Good momentum" },
  { id: "VERY_HAPPY", label: "Very Happy", shortCaption: "Thriving today" },
  { id: "CELEBRATE", label: "Celebrate", shortCaption: "Outstanding rhythm" },
  { id: "SLEEPY", label: "Sleepy", shortCaption: "Resting peacefully" },
  { id: "SAD", label: "Sad", shortCaption: "Gentle reset ahead" },
  { id: "DISAPPOINTED", label: "Disappointed", shortCaption: "Room to bounce back" },
  { id: "WORRIED", label: "Worried", shortCaption: "Keep an eye on timing" },
  { id: "PANIC", label: "Panic", shortCaption: "Urgent deadline nearby" },
  { id: "CRYING", label: "Crying", shortCaption: "Tough day — take a breath" },
  { id: "ANGRY", label: "Angry", shortCaption: "Oversleep threshold crossed" },
  { id: "FOCUSED", label: "Focused", shortCaption: "Deep in the flow" },
  { id: "CURIOUS", label: "Curious", shortCaption: "Exploring new ground" },
  { id: "ENCOURAGING", label: "Encouraging", shortCaption: "One small step next" },
  { id: "RESTING", label: "Resting", shortCaption: "Quiet recharge" }
];

export const MASCOT_COMPANIONS = [
  {
    id: "lumi",
    name: "Lumi",
    archetype: "Porcelain Moon Orb",
    personality: "Luminous, serene, and keeps a quiet orbit around your daily rhythm.",
    form: "MOON_ORB",
    primary: "#34D399",
    secondary: "#ECFDF5",
    accent: "#0F766E",
    tapQuips: [
      "Orbit steady. Ready for your next block.",
      "Small consistent wins glow the brightest.",
      "Breathe in. One clear task at a time.",
      "Quiet focus beats noisy rush."
    ]
  },
  {
    id: "kibo",
    name: "Kibo",
    archetype: "Pocket OLED Bot",
    personality: "Crisp, witty desk companion with an expressive pixel-glow visor.",
    form: "POCKET_BOT",
    primary: "#38BDF8",
    secondary: "#E0F2FE",
    accent: "#0369A1",
    tapQuips: [
      "Systems nominal. Let's ship something cool.",
      "Beep — hydration & posture check.",
      "Focus mode primed whenever you are.",
      "Clean schedule, clear mind."
    ]
  },
  {
    id: "origa",
    name: "Origa",
    archetype: "Origami Fox Lantern",
    personality: "Warm folded-paper lantern that lights up late study sessions.",
    form: "ORIGAMI_LANTERN",
    primary: "#F97316",
    secondary: "#FFEDD5",
    accent: "#C2410C",
    tapQuips: [
      "Every fold counts — keep shaping today.",
      "Warm light on, distractions off.",
      "Sharp edges, calm mind.",
      "Let's turn this block into gold."
    ]
  },
  {
    id: "prism",
    name: "Prism",
    archetype: "Crystal Gem Sprite",
    personality: "Faceted geometric gem that refracts your focus into clarity.",
    form: "CRYSTAL_PRISM",
    primary: "#8B5CF6",
    secondary: "#EDE9FE",
    accent: "#5B21B6",
    tapQuips: [
      "Clarity achieved. Next milestone ahead.",
      "Refracting busy hours into clean momentum.",
      "Stay sharp — you've got this.",
      "Precision over perfection."
    ]
  },
  {
    id: "nori",
    name: "Nori",
    archetype: "Studio Cloud Charm",
    personality: "Weightless ceramic cloud charm that reminds you to rest well too.",
    form: "CLOUD_CHARM",
    primary: "#EC4899",
    secondary: "#FCE7F3",
    accent: "#BE185D",
    tapQuips: [
      "Floating light — zero pressure, pure flow.",
      "Rest is part of the craft.",
      "Soft pace, strong finish.",
      "You're doing better than you think."
    ]
  },
  {
    id: "solis",
    name: "Solis",
    archetype: "Solar Halo Dial",
    personality: "Brushed-gold sun dial built for bright mornings and clean streaks.",
    form: "SOLAR_DIAL",
    primary: "#EAB308",
    secondary: "#FEF9C3",
    accent: "#A16207",
    tapQuips: [
      "High energy block unlocked.",
      "Keep the streak warm.",
      "Bright start, smooth landing.",
      "Momentum favors the first 5 minutes."
    ]
  }
];

export const MascotEngine = {
  companionById(id) {
    return MASCOT_COMPANIONS.find(c => c.id === String(id || "").toLowerCase()) || MASCOT_COMPANIONS[0];
  },

  expressionMeta(exprId) {
    return MASCOT_EXPRESSIONS.find(e => e.id === exprId) || MASCOT_EXPRESSIONS[0];
  },

  combineScores(daily, monthly) {
    if (daily != null && monthly != null) return Math.round((daily + monthly) / 2);
    if (daily != null) return daily;
    if (monthly != null) return monthly;
    return null;
  },

  evaluateMood({ dailyScorePercent, monthlyScorePercent, isCurrentlySleeping, confirmedLatestSleepMinutes, urgentDeadlineCount, isFreestyleActive, settings }) {
    const combined = this.combineScores(dailyScorePercent, monthlyScorePercent);
    const showBadge = Boolean(settings.mascotShowDeadlineBadge && urgentDeadlineCount > 0);

    if (!settings.mascotAutoExpression) {
      const meta = this.expressionMeta(settings.mascotManualExpression);
      return {
        expression: meta.id,
        combinedScorePercent: combined,
        urgentDeadlineCount,
        showDeadlineBadge: showBadge,
        explanation: `Manual mood set to ${meta.label}.`
      };
    }

    if (isCurrentlySleeping && settings.mascotShowSleepyWhenSleeping) {
      return {
        expression: "SLEEPY",
        combinedScorePercent: combined,
        urgentDeadlineCount,
        showDeadlineBadge: showBadge,
        explanation: "Resting peacefully while your active sleep session runs."
      };
    }

    const angryThreshold = settings.sleepMaxMinutes + 60;
    if (settings.mascotShowAngryOnOversleep && confirmedLatestSleepMinutes != null && confirmedLatestSleepMinutes > angryThreshold) {
      return {
        expression: "ANGRY",
        combinedScorePercent: combined,
        urgentDeadlineCount,
        showDeadlineBadge: showBadge,
        explanation: `Confirmed sleep exceeded ${Math.floor(angryThreshold / 60)}h.`
      };
    }

    if (urgentDeadlineCount > 0) {
      return {
        expression: "PANIC",
        combinedScorePercent: combined,
        urgentDeadlineCount,
        showDeadlineBadge: showBadge,
        explanation: `${urgentDeadlineCount} upcoming deadline(s) within ${settings.mascotDeadlineWindowDays} day(s).`
      };
    }

    if (isFreestyleActive && (combined == null || combined >= settings.mascotNeutralThreshold)) {
      return {
        expression: "FOCUSED",
        combinedScorePercent: combined,
        urgentDeadlineCount: 0,
        showDeadlineBadge: false,
        explanation: "In flow with an active Freestyle session."
      };
    }

    if (combined == null) {
      return {
        expression: "NEUTRAL",
        combinedScorePercent: null,
        urgentDeadlineCount: 0,
        showDeadlineBadge: false,
        explanation: "Calm start — your companion reacts as your day unfolds."
      };
    }

    const veryHappyThreshold = Math.floor((settings.mascotCelebrateThreshold + settings.mascotHappyThreshold) / 2);
    let expr = "CRYING";
    if (combined >= settings.mascotCelebrateThreshold) expr = "CELEBRATE";
    else if (combined >= veryHappyThreshold) expr = "VERY_HAPPY";
    else if (combined >= settings.mascotHappyThreshold) expr = "HAPPY";
    else if (combined >= settings.mascotNeutralThreshold) expr = "NEUTRAL";
    else if (combined >= settings.mascotSadThreshold) expr = "DISAPPOINTED";
    else if (combined >= 10) expr = "SAD";

    const meta = this.expressionMeta(expr);
    return {
      expression: expr,
      combinedScorePercent: combined,
      urgentDeadlineCount: 0,
      showDeadlineBadge: false,
      explanation: `Combined rhythm: ${combined}% (${meta.shortCaption}).`
    };
  }
};

// ============================================================================
// AttendanceCalculator (Exact integer-safe parity with AttendanceCalculator.kt)
// ============================================================================
export const AttendanceCalculator = {
  calculate(records, todayIso, thresholdPercent = 75, countCancelledInTotal = false) {
    const eligible = records.filter(r => r.dateIso <= todayIso);
    const attended = eligible.filter(r => r.status === "ATTENDED").length;
    const absent = eligible.filter(r => r.status === "ABSENT").length;
    const cancelled = eligible.filter(r => r.status === "CANCELLED").length;
    const holiday = eligible.filter(r => r.status === "HOLIDAY").length;
    const pending = eligible.filter(r => r.status === "PENDING").length;

    const countableTotal = attended + absent + (countCancelledInTotal ? cancelled : 0);
    const safeThreshold = clamp(Math.round(thresholdPercent), 1, 100);

    if (countableTotal === 0) {
      return {
        attended, absent, cancelled, holiday, pending,
        countableTotal: 0,
        percentage: 0,
        meetsThreshold: true,
        safeAbsences: 0,
        recoveryLecturesNeeded: 0,
        explanation: "No marked countable lectures yet. Pending and future classes are excluded."
      };
    }

    const meets = attended * 100 >= safeThreshold * countableTotal;
    const pct = (attended * 100) / countableTotal;

    const safeAbsences = meets
      ? Math.max(0, Math.floor((attended * 100) / safeThreshold) - countableTotal)
      : 0;

    let recoveryLecturesNeeded = 0;
    if (!meets) {
      if (safeThreshold >= 100) {
        recoveryLecturesNeeded = Infinity;
      } else {
        const numerator = safeThreshold * countableTotal - 100 * attended;
        const denominator = 100 - safeThreshold;
        recoveryLecturesNeeded = Math.max(1, Math.floor((numerator + denominator - 1) / denominator));
      }
    }

    const pctRounded = round1(pct);
    const explanation = meets
      ? `${attended} of ${countableTotal} attended (${pctRounded.toFixed(1)}%). You can safely skip ${safeAbsences} class(es) while staying at or above ${safeThreshold}%.`
      : `${attended} of ${countableTotal} attended (${pctRounded.toFixed(1)}%). Attend ${recoveryLecturesNeeded} consecutive class(es) to reach ${safeThreshold}%.`;

    return {
      attended, absent, cancelled, holiday, pending,
      countableTotal,
      percentage: pctRounded,
      meetsThreshold: meets,
      safeAbsences,
      recoveryLecturesNeeded,
      explanation
    };
  }
};

// ============================================================================
// GtuGradeCalculator (Official Gujarat Technological University 10-point CBCS)
// ============================================================================
export const GTU_GRADES = [
  { code: "AA", points: 10, description: "Outstanding", isPass: true, color: "#10B981" },
  { code: "AB", points: 9, description: "Excellent", isPass: true, color: "#14B8A6" },
  { code: "BB", points: 8, description: "Very Good", isPass: true, color: "#0EA5E9" },
  { code: "BC", points: 7, description: "Good", isPass: true, color: "#3B82F6" },
  { code: "CC", points: 6, description: "Average", isPass: true, color: "#8B5CF6" },
  { code: "CD", points: 5, description: "Below Average", isPass: true, color: "#F59E0B" },
  { code: "DD", points: 4, description: "Pass", isPass: true, color: "#F97316" },
  { code: "FF", points: 0, description: "Fail / Backlog", isPass: false, color: "#EF4444" }
];

export const GtuGradeCalculator = {
  fromCode(code) {
    const clean = String(code || "").trim().toUpperCase();
    return GTU_GRADES.find(g => g.code === clean) || null;
  },

  gtuPercentageFromGpa(gpa) {
    if (gpa < 0.5) return 0;
    return round2(clamp((gpa - 0.5) * 10, 0, 100));
  },

  calculateSemesterSpi(results) {
    let totalCredits = 0;
    let earnedCredits = 0;
    let weightedSum = 0;
    let gradedSubjectCount = 0;
    let backlogCount = 0;

    for (const res of results) {
      const grade = this.fromCode(res.gtuGrade);
      const credits = Number(res.credits);
      if (!grade || Number.isNaN(credits) || credits <= 0) continue;
      gradedSubjectCount++;
      totalCredits += credits;
      weightedSum += credits * grade.points;
      if (grade.isPass) earnedCredits += credits;
      else backlogCount++;
    }

    const spi = totalCredits > 0 ? round2(weightedSum / totalCredits) : 0;
    return {
      gradedSubjectCount,
      totalCredits: round1(totalCredits),
      earnedCredits: round1(earnedCredits),
      weightedPointsSum: round2(weightedSum),
      spi,
      equivalentPercentage: this.gtuPercentageFromGpa(spi),
      backlogCount
    };
  },

  calculateCumulative(semesters, allResults, activeSemesterId) {
    const sorted = [...semesters].sort((a, b) => a.semesterNumber - b.semesterNumber);
    const activeSem = sorted.find(s => s.id === activeSemesterId) || sorted[sorted.length - 1] || null;
    const activeNum = activeSem ? activeSem.semesterNumber : Infinity;

    const activeResults = activeSem ? allResults.filter(r => r.semesterId === activeSem.id) : [];
    const activeSpi = this.calculateSemesterSpi(activeResults).spi;

    const upToIds = new Set(sorted.filter(s => s.semesterNumber <= activeNum).map(s => s.id));
    const cpiSummary = this.calculateSemesterSpi(allResults.filter(r => upToIds.has(r.semesterId)));
    const cgpaSummary = this.calculateSemesterSpi(allResults);

    const gradedSemestersCount = sorted.filter(sem =>
      allResults.some(r => r.semesterId === sem.id && this.fromCode(r.gtuGrade) && Number(r.credits) > 0)
    ).length;

    let degreeClass = "No Grades Yet";
    if (cgpaSummary.gradedSubjectCount > 0) {
      if (cgpaSummary.backlogCount > 0) degreeClass = `Active Backlogs (${cgpaSummary.backlogCount})`;
      else if (cgpaSummary.spi >= 7.1) degreeClass = "First Class with Distinction";
      else if (cgpaSummary.spi >= 6.5) degreeClass = "First Class";
      else if (cgpaSummary.spi >= 5.5) degreeClass = "Second Class";
      else if (cgpaSummary.spi >= 4.0) degreeClass = "Pass Class";
      else degreeClass = "Below Passing";
    }

    return {
      activeSemesterSpi: activeSpi,
      cpiUpToActiveSemester: cpiSummary.spi,
      cgpaOverall: cgpaSummary.spi,
      equivalentPercentage: this.gtuPercentageFromGpa(cgpaSummary.spi),
      degreeClass,
      totalCreditsOverall: cgpaSummary.totalCredits,
      earnedCreditsOverall: cgpaSummary.earnedCredits,
      totalBacklogs: cgpaSummary.backlogCount,
      gradedSemestersCount
    };
  }
};

// ============================================================================
// CollegeImportParser (JSON + CSV/Table)
// ============================================================================
export const CollegeImportParser = {
  generateSchemaPrompt() {
    return `Convert my college timetable and syllabus into strict JSON matching this LUMA schema:
{
  "semester": { "name": "Fall 2026", "number": 5, "startDate": "2026-08-24", "endDate": "2026-12-18" },
  "subjects": [
    { "name": "Data Structures", "code": "CS201", "teacher": "Dr. Patel", "room": "Room 302", "color": "#2D6A4F" }
  ],
  "lectures": [
    { "subject": "Data Structures", "day": "Monday", "lectureNumber": 1, "start": "09:00", "end": "10:00", "room": "302", "building": "Science Hall" }
  ],
  "events": [
    { "title": "Midterm Exam", "date": "2026-10-15", "type": "SCHEDULE", "category": "College Exams", "notes": "Chapters 1-5" }
  ]
}
Return valid JSON only. Use 24-hour HH:mm times and YYYY-MM-DD dates.`;
  },

  parseDayOfWeek(raw) {
    const clean = String(raw || "").trim().toLowerCase();
    const num = Number(clean);
    if (Number.isInteger(num) && num >= 1 && num <= 7) return num;
    if (clean.startsWith("mon")) return 1;
    if (clean.startsWith("tue")) return 2;
    if (clean.startsWith("wed")) return 3;
    if (clean.startsWith("thu")) return 4;
    if (clean.startsWith("fri")) return 5;
    if (clean.startsWith("sat")) return 6;
    if (clean.startsWith("sun")) return 7;
    return null;
  },

  parseMinute(raw) {
    const trimmed = String(raw || "").trim().toUpperCase();
    const isPm = trimmed.endsWith("PM");
    const isAm = trimmed.endsWith("AM");
    const timePart = trimmed.replace(/AM$|PM$/, "").trim();
    const parts = timePart.split(":");
    if (parts.length !== 2) return null;
    let h = Number(parts[0]);
    const m = Number(parts[1]);
    if (!Number.isInteger(h) || !Number.isInteger(m) || m < 0 || m > 59) return null;
    if (isPm && h >= 1 && h <= 11) h += 12;
    if (isAm && h === 12) h = 0;
    if (h < 0 || h > 23) return null;
    return h * 60 + m;
  },

  parse(rawInput, existingSubjectNames = new Set(), existingLectureKeys = new Set()) {
    const trimmed = String(rawInput || "").trim();
    if (!trimmed) {
      return { semesterName: null, semesterNumber: null, startDateIso: null, endDateIso: null, subjects: [], lectures: [], events: [], warnings: [], errors: ["Input is empty."], isValid: false };
    }
    const cleaned = trimmed.replace(/^```(?:json|JSON)?\s*/i, "").replace(/\s*```$/, "").trim();
    const warnings = [];
    const errors = [];
    const subjects = [];
    const lectures = [];
    const events = [];
    const seenSubs = new Set([...existingSubjectNames].map(s => s.toLowerCase()));
    const seenLecs = new Set(existingLectureKeys);

    if (cleaned.startsWith("{") || cleaned.startsWith("[")) {
      try {
        const root = JSON.parse(cleaned);
        const sem = root.semester || {};
        const subArr = Array.isArray(root.subjects) ? root.subjects : [];
        subArr.forEach((o, i) => {
          const name = String(o?.name || "").trim();
          if (!name) { warnings.push(`Subject row ${i + 1} skipped: missing name.`); return; }
          const isDuplicate = seenSubs.has(name.toLowerCase());
          seenSubs.add(name.toLowerCase());
          subjects.push({
            name,
            code: String(o.code || "").trim(),
            teacher: String(o.teacher || "").trim(),
            room: String(o.room || "").trim(),
            colorHex: String(o.color || "#3B82F6").trim() || "#3B82F6",
            isDuplicate
          });
        });

        const lecArr = Array.isArray(root.lectures) ? root.lectures : [];
        lecArr.forEach((o, i) => {
          const sub = String(o?.subject || "").trim();
          const day = this.parseDayOfWeek(o?.day ?? o?.dayOfWeek);
          const startMin = this.parseMinute(o?.start);
          const endMin = this.parseMinute(o?.end);
          if (!sub || !day || startMin == null || endMin == null || endMin <= startMin) {
            warnings.push(`Lecture row ${i + 1} skipped: invalid subject, day, or time.`);
            return;
          }
          const key = `${sub.toLowerCase()}|${day}|${startMin}`;
          const isDuplicate = seenLecs.has(key);
          seenLecs.add(key);
          lectures.push({
            subjectName: sub,
            dayOfWeek: day,
            lectureNumber: Math.max(1, Number(o.lectureNumber) || (i + 1)),
            startMinute: startMin,
            endMinute: endMin,
            room: String(o.room || "").trim(),
            building: String(o.building || "").trim(),
            teacher: String(o.teacher || "").trim(),
            isDuplicate
          });
        });

        const evArr = Array.isArray(root.events) ? root.events : [];
        evArr.forEach((o, i) => {
          const title = String(o?.title || "").trim();
          const dateIso = String(o?.date || "").trim();
          if (!title || !/^\d{4}-\d{2}-\d{2}$/.test(dateIso)) {
            warnings.push(`Event row ${i + 1} skipped: invalid title or YYYY-MM-DD date.`);
            return;
          }
          const rawType = String(o?.type || "SCHEDULE").toUpperCase();
          const itemType = ["EVENT", "SCHEDULE", "TASK", "REMINDER"].includes(rawType) ? rawType : "SCHEDULE";
          events.push({
            title,
            dateIso,
            itemType,
            categoryName: String(o?.category || "College Exams").trim() || "College Exams",
            notes: String(o?.notes || "").trim()
          });
        });

        return {
          semesterName: sem.name ? String(sem.name).trim() : null,
          semesterNumber: Number(sem.number) > 0 ? Number(sem.number) : null,
          startDateIso: /^\d{4}-\d{2}-\d{2}$/.test(sem.startDate || "") ? sem.startDate : null,
          endDateIso: /^\d{4}-\d{2}-\d{2}$/.test(sem.endDate || "") ? sem.endDate : null,
          subjects, lectures, events, warnings, errors,
          isValid: errors.length === 0 && (subjects.length > 0 || lectures.length > 0 || events.length > 0)
        };
      } catch (err) {
        errors.push(`Malformed JSON: ${err.message}`);
        return { semesterName: null, semesterNumber: null, startDateIso: null, endDateIso: null, subjects: [], lectures: [], events: [], warnings, errors, isValid: false };
      }
    }

    // CSV / Table fallback
    const lines = cleaned.split(/\r?\n/).map(l => l.trim()).filter(Boolean);
    lines.forEach((line, idx) => {
      const cols = line.split(/[,|\t]+/).map(c => c.trim());
      if (cols.length < 4) return;
      if (idx === 0 && cols[0].toLowerCase() === "subject") return;
      const subName = cols[0];
      const day = this.parseDayOfWeek(cols[1]);
      const startMin = this.parseMinute(cols[2]);
      const endMin = this.parseMinute(cols[3]);
      const room = cols[4] || "";
      const teacher = cols[5] || "";
      if (!subName || !day || startMin == null || endMin == null || endMin <= startMin) {
        warnings.push(`Line ${idx + 1} skipped: expected Subject, Day, Start(HH:mm), End(HH:mm).`);
        return;
      }
      if (!seenSubs.has(subName.toLowerCase())) {
        seenSubs.add(subName.toLowerCase());
        subjects.push({ name: subName, code: "", teacher, room, colorHex: "#3B82F6", isDuplicate: false });
      }
      const key = `${subName.toLowerCase()}|${day}|${startMin}`;
      const isDuplicate = seenLecs.has(key);
      seenLecs.add(key);
      lectures.push({
        subjectName: subName, dayOfWeek: day, lectureNumber: lectures.length + 1,
        startMinute: startMin, endMinute: endMin, room, building: "", teacher, isDuplicate
      });
    });

    if (subjects.length === 0 && lectures.length === 0) {
      errors.push("Could not detect valid CSV/table rows. Format: Subject, Monday, 09:00, 10:00, Room, Teacher");
    }

    return {
      semesterName: null, semesterNumber: null, startDateIso: null, endDateIso: null,
      subjects, lectures, events, warnings, errors,
      isValid: errors.length === 0 && (subjects.length > 0 || lectures.length > 0)
    };
  }
};

// ============================================================================
// MediaImportParser (Strictly for Movies & Series bulk JSON import)
// ============================================================================
export const MediaImportParser = {
  generateMoviesAndSeriesPrompt(focusCategory = "Movies") {
    const focusNote = String(focusCategory).toLowerCase() === "series"
      ? "Include all my TV series, anime, or mini-series (with seasons, episodes, overall reviews, and optional episodeReviews), plus any movies if mentioned."
      : "Include all my movies and any TV/web series I list below.";

    return `Convert my list of Movies and Series into strict JSON for bulk import into LUMA.
${focusNote}
ONLY include Movies and Series (do NOT include books, exams, lectures, or other categories).

Return ONLY valid JSON matching this exact structure (bulk arrays supported — add as many movies and series as needed):
{
  "movies": [
    {
      "title": "Interstellar",
      "genre": "Sci-Fi, Drama",
      "releaseYear": 2014,
      "rating": 4.5,
      "date": "2026-04-10",
      "review": "Emotional score and breathtaking visuals.",
      "good": "Hans Zimmer soundtrack, Docking scene",
      "bad": "Slightly long third act"
    }
  ],
  "series": [
    {
      "title": "Dark",
      "seasons": 3,
      "episodes": 26,
      "genre": "Sci-Fi, Mystery",
      "releaseYear": 2017,
      "rating": 5.0,
      "date": "2026-04-12",
      "review": "Tightly plotted time-travel thriller with zero loose ends.",
      "good": "Casting, atmosphere, puzzle-box writing",
      "bad": "Needs focus to track family trees",
      "episodeReviews": [
        {
          "season": 1,
          "episode": 1,
          "title": "Secrets",
          "rating": 4.5,
          "review": "Eerie opening that immediately hooks you."
        }
      ]
    }
  ]
}

Rules:
- Ratings must be numbers from 0.0 to 5.0 in 0.5 steps (e.g., 3.5, 4.0, 4.5, 5.0).
- Dates are optional; when provided use YYYY-MM-DD format.
- Omit empty arrays or leave them as [] if I only gave movies or only gave series.
- Output raw JSON only with no extra commentary.`;
  },

  reviewDedupKey(category, title, season = null, episode = null) {
    const cat = String(category || "").trim().toLowerCase();
    const t = String(title || "").trim().toLowerCase();
    return season != null && episode != null ? `${cat}|${t}|s${season}e${episode}` : `${cat}|${t}`;
  },

  extractJsonPayload(raw) {
    const fence = raw.match(/```(?:json|JSON)?\s*([\s\S]*?)\s*```/);
    if (fence) return fence[1].trim();
    const iBrace = raw.indexOf("{");
    const iBrack = raw.indexOf("[");
    const starts = [iBrace, iBrack].filter(i => i >= 0);
    if (starts.length === 0) return raw;
    const start = Math.min(...starts);
    const end = raw[start] === "{" ? raw.lastIndexOf("}") : raw.lastIndexOf("]");
    return end > start ? raw.slice(start, end + 1).trim() : raw;
  },

  parseRatingHalfSteps(val, fallback = 8) {
    const num = Number(val);
    if (val == null || val === "" || Number.isNaN(num)) return fallback;
    const norm5 = num > 5 && num <= 10 ? num / 2 : num;
    return clamp(Math.round(norm5 * 2), 0, 10);
  },

  parse(rawInput, existingSeriesTitles = new Set(), existingReviewKeys = new Set()) {
    const trimmed = String(rawInput || "").trim();
    if (!trimmed) {
      return { movies: [], series: [], warnings: [], errors: ["Paste JSON or pick a JSON file first."], isValid: false, newMovieCount: 0, newSeriesShelfCount: 0, newSeriesOverallReviewCount: 0, newEpisodeReviewCount: 0, totalSkippedDuplicates: 0 };
    }

    const cleaned = this.extractJsonPayload(trimmed).replace(/,\s*([}\]])/g, "$1");
    const warnings = [];
    const errors = [];
    const movies = [];
    const series = [];
    const seenSeries = new Set([...existingSeriesTitles].map(s => s.trim().toLowerCase()));
    const seenKeys = new Set([...existingReviewKeys].map(k => k.trim().toLowerCase()));

    const firstNonBlank = (o, keys) => {
      for (const k of keys) {
        const v = String(o?.[k] ?? "").trim();
        if (v && v.toLowerCase() !== "null") return v;
      }
      return "";
    };
    const optDate = (o) => {
      const d = firstNonBlank(o, ["date", "dateIso"]);
      return /^\d{4}-\d{2}-\d{2}$/.test(d) ? d : null;
    };
    const optYear = (o) => {
      const y = Number(o?.releaseYear ?? o?.year);
      return Number.isInteger(y) && y >= 1888 && y <= 2100 ? y : null;
    };

    const parseMovie = (o, idx) => {
      const title = firstNonBlank(o, ["title"]);
      if (!title) { warnings.push(`Movie #${idx + 1} skipped: missing title.`); return; }
      const key = this.reviewDedupKey("Movies", title);
      const isDuplicate = seenKeys.has(key);
      seenKeys.add(key);
      movies.push({
        title,
        genre: firstNonBlank(o, ["genre"]),
        releaseYear: optYear(o),
        ratingHalfSteps: this.parseRatingHalfSteps(o.rating, 8),
        dateIso: optDate(o),
        writtenReview: firstNonBlank(o, ["review", "writtenReview", "notes"]),
        goodThings: firstNonBlank(o, ["good", "goodThings", "pros"]),
        badThings: firstNonBlank(o, ["bad", "badThings", "cons"]),
        isDuplicate
      });
    };

    const parseSeries = (o, idx) => {
      const title = firstNonBlank(o, ["title"]);
      if (!title) { warnings.push(`Series #${idx + 1} skipped: missing title.`); return; }
      const seasonCount = Math.max(1, Number(o.seasons ?? o.seasonCount) || 1);
      const episodeCount = Math.max(1, Number(o.episodes ?? o.episodeCount) || 10);
      const written = firstNonBlank(o, ["review", "writtenReview", "notes"]);
      const good = firstNonBlank(o, ["good", "goodThings", "pros"]);
      const bad = firstNonBlank(o, ["bad", "badThings", "cons"]);
      const overallRatingHalfSteps = o.rating != null ? this.parseRatingHalfSteps(o.rating, 8) : null;

      const isDuplicateSeries = seenSeries.has(title.toLowerCase());
      seenSeries.add(title.toLowerCase());

      const wantsOverall = overallRatingHalfSteps != null || written || good || bad;
      const overallKey = this.reviewDedupKey("Series", title);
      const isDuplicateOverallReview = wantsOverall ? seenKeys.has(overallKey) : false;
      if (wantsOverall) seenKeys.add(overallKey);

      const episodeReviews = [];
      const epArr = Array.isArray(o.episodeReviews) ? o.episodeReviews : (Array.isArray(o.episodesList) ? o.episodesList : []);
      epArr.forEach((ep, j) => {
        if (!ep || typeof ep !== "object") return;
        const seasonNumber = Math.max(1, Number(ep.season ?? ep.seasonNumber) || 1);
        const episodeNumber = Math.max(1, Number(ep.episode ?? ep.episodeNumber) || (j + 1));
        const epTitle = firstNonBlank(ep, ["title"]) || `${title} S${seasonNumber}E${episodeNumber}`;
        const epKey = this.reviewDedupKey("Series", epTitle, seasonNumber, episodeNumber);
        const isDuplicate = seenKeys.has(epKey);
        seenKeys.add(epKey);
        episodeReviews.push({
          seasonNumber,
          episodeNumber,
          title: epTitle,
          ratingHalfSteps: this.parseRatingHalfSteps(ep.rating, 8),
          dateIso: optDate(ep) || optDate(o),
          writtenReview: firstNonBlank(ep, ["review", "writtenReview", "notes"]),
          goodThings: firstNonBlank(ep, ["good", "goodThings", "pros"]),
          badThings: firstNonBlank(ep, ["bad", "badThings", "cons"]),
          isDuplicate
        });
      });

      series.push({
        title, seasonCount, episodeCount,
        genre: firstNonBlank(o, ["genre"]),
        releaseYear: optYear(o),
        description: firstNonBlank(o, ["description"]),
        overallRatingHalfSteps,
        dateIso: optDate(o),
        writtenReview: written,
        goodThings: good,
        badThings: bad,
        isDuplicateSeries,
        isDuplicateOverallReview,
        episodeReviews
      });
    };

    const parseFlat = (o, idx) => {
      if (!o || typeof o !== "object") return;
      const rawCat = firstNonBlank(o, ["category", "type", "mediaType"]).toLowerCase();
      const looksSeries = ["series", "tv", "tv show", "show", "anime", "web series", "miniseries", "mini-series"].includes(rawCat)
        || o.seasons != null || o.seasonCount != null || Array.isArray(o.episodeReviews);
      const looksMovie = !rawCat || ["movie", "movies", "film", "films"].includes(rawCat);
      if (looksSeries) parseSeries(o, idx);
      else if (looksMovie) parseMovie(o, idx);
      else warnings.push(`Skipped "${firstNonBlank(o, ["title"]) || `#${idx + 1}`}" (category "${rawCat}"): AI Media Import is strictly for Movies & Series.`);
    };

    try {
      const parsed = JSON.parse(cleaned);
      if (Array.isArray(parsed)) {
        parsed.forEach((item, i) => parseFlat(item, i));
      } else if (parsed && typeof parsed === "object") {
        const hasCollections = Array.isArray(parsed.movies) || Array.isArray(parsed.series) || Array.isArray(parsed.items) || Array.isArray(parsed.reviews);
        if (!hasCollections) {
          if (parsed.title) parseFlat(parsed, 0);
          else errors.push('JSON object must contain "movies" and/or "series" arrays.');
        } else {
          if (Array.isArray(parsed.movies)) parsed.movies.forEach((m, i) => parseMovie(m, i));
          if (Array.isArray(parsed.series)) parsed.series.forEach((s, i) => parseSeries(s, i));
          const extra = parsed.items || parsed.reviews;
          if (Array.isArray(extra)) extra.forEach((it, i) => parseFlat(it, i));
        }
      } else {
        errors.push("Expected a JSON object or JSON array for Movies & Series import.");
      }
    } catch (err) {
      errors.push(`Invalid JSON format: ${err.message}`);
    }

    if (errors.length === 0 && movies.length === 0 && series.length === 0) {
      errors.push("No valid Movie or Series items found. Only Movies and Series are supported here.");
    }

    const newMovieCount = movies.filter(m => !m.isDuplicate).length;
    const newSeriesShelfCount = series.filter(s => !s.isDuplicateSeries).length;
    const newSeriesOverallReviewCount = series.filter(s => !s.isDuplicateOverallReview && (s.overallRatingHalfSteps != null || s.writtenReview || s.goodThings || s.badThings)).length;
    const newEpisodeReviewCount = series.reduce((sum, s) => sum + s.episodeReviews.filter(e => !e.isDuplicate).length, 0);
    const totalSkippedDuplicates = movies.filter(m => m.isDuplicate).length
      + series.filter(s => s.isDuplicateSeries).length
      + series.reduce((sum, s) => sum + s.episodeReviews.filter(e => e.isDuplicate).length, 0);

    return {
      movies, series, warnings, errors,
      newMovieCount, newSeriesShelfCount, newSeriesOverallReviewCount, newEpisodeReviewCount, totalSkippedDuplicates,
      isValid: errors.length === 0 && (newMovieCount > 0 || newSeriesShelfCount > 0 || newSeriesOverallReviewCount > 0 || newEpisodeReviewCount > 0)
    };
  }
};
