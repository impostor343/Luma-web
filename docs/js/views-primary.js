/**
 * LUMA Web Edition — Primary Views (Home Dashboard & Calendar)
 */

import {
  TimeEngine, ScoringEngine, MascotEngine, AttendanceCalculator,
  escapeHtml, BLOCKS_PER_DAY
} from "./engines.js";

function renderProgressRing(percent, label, size = 86, stroke = 7, colorVar = "var(--primary)") {
  const r = (size - stroke) / 2;
  const c = 2 * Math.PI * r;
  const clamped = Math.max(0, Math.min(100, percent || 0));
  const offset = c * (1 - clamped / 100);
  return `
    <div class="ring-wrap" style="width:${size}px;height:${size}px;">
      <svg width="${size}" height="${size}" viewBox="0 0 ${size} ${size}">
        <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="var(--surface-variant)" stroke-width="${stroke}" />
        <circle cx="${size / 2}" cy="${size / 2}" r="${r}" fill="none" stroke="${colorVar}" stroke-width="${stroke}"
          stroke-linecap="round" stroke-dasharray="${c.toFixed(1)}" stroke-dashoffset="${offset.toFixed(1)}"
          transform="rotate(-90 ${size / 2} ${size / 2})" />
      </svg>
      <div class="ring-label">
        <div class="ring-value">${clamped}%</div>
        <div class="ring-caption">${escapeHtml(label)}</div>
      </div>
    </div>
  `;
}

export function computeTodayContext(state) {
  const now = new Date();
  const todayIso = TimeEngine.todayIso(now);
  const nowMin = TimeEngine.nowMinuteOfDay(now);
  const s = state.settings;

  const dailyReport = ScoringEngine.calculateDailyScore({
    dateIso: todayIso,
    todayIso,
    nowMinuteOfDay: nowMin,
    calendarItems: state.calendarItems,
    freestyleLogs: state.freestyleLogs,
    sleepLogs: state.sleepLogs,
    ledgerEntries: state.ledgerEntries,
    settings: s
  });

  const monthReport = ScoringEngine.calculateMonthScore({
    year: now.getFullYear(),
    month1Based: now.getMonth() + 1,
    todayIso,
    nowMinuteOfDay: nowMin,
    calendarItems: state.calendarItems,
    freestyleLogs: state.freestyleLogs,
    sleepLogs: state.sleepLogs,
    ledgerEntries: state.ledgerEntries,
    settings: s
  });

  const activeSleep = state.sleepLogs.find(l => l.isOpen) || null;
  const latestClosedSleep = state.sleepLogs.find(l => !l.isOpen) || null;

  const urgentDeadlines = state.calendarItems.filter(it => {
    if (!it.isDeadline || it.isCompleted || it.isDiaryMarker) return false;
    const diff = TimeEngine.daysBetweenIso(todayIso, it.dateIso);
    return diff >= 0 && diff <= s.mascotDeadlineWindowDays;
  }).sort((a, b) => a.dateIso.localeCompare(b.dateIso));

  const mood = MascotEngine.evaluateMood({
    dailyScorePercent: dailyReport.hasEligibleActivity ? dailyReport.dailyAveragePercent : null,
    monthlyScorePercent: monthReport.eligibleDayCount > 0 ? monthReport.monthlyAveragePercent : null,
    isCurrentlySleeping: Boolean(activeSleep),
    confirmedLatestSleepMinutes: latestClosedSleep ? latestClosedSleep.durationMinutes : null,
    urgentDeadlineCount: urgentDeadlines.length,
    isFreestyleActive: s.freestyleStatus === "ON",
    settings: s
  });

  return { now, todayIso, nowMin, dailyReport, monthReport, activeSleep, latestClosedSleep, urgentDeadlines, mood };
}

// ============================================================================
// HOME DASHBOARD
// ============================================================================
export function renderHomeView(ctx) {
  const { state, uiState, config } = ctx;
  const s = state.settings;
  const today = computeTodayContext(state);
  const companion = MascotEngine.companionById(s.selectedMascotId);
  const exprMeta = MascotEngine.expressionMeta(today.mood.expression);

  const selectedBlockIdx = uiState.selectedBlockIdx ?? TimeEngine.blockIndexForMinute(today.nowMin);
  const selectedBlock = today.dailyReport.blocks[selectedBlockIdx] || today.dailyReport.blocks[0];

  // Today's college lectures
  const todayDow = TimeEngine.isoDayOfWeek(today.todayIso);
  const activeSem = state.semesters.find(sem => sem.id === state.activeSemesterId) || state.semesters[0];
  const todayLectures = state.lectures
    .filter(l => (!activeSem || l.semesterId === activeSem.id) && l.dayOfWeek === todayDow)
    .sort((a, b) => a.startMinute - b.startMinute);

  const todayAgenda = state.calendarItems
    .filter(it => it.dateIso === today.todayIso)
    .sort((a, b) => (a.startMinute ?? 1440) - (b.startMinute ?? 1440));

  // Daily deterministic quote
  const pool = s.quoteUseCustomOnly
    ? state.quotes.filter(q => q.isCustom)
    : state.quotes;
  const activePool = pool.length > 0 ? pool : state.quotes;
  const daySeed = Number(today.todayIso.replace(/-/g, "")) || 1;
  const dailyQuote = activePool[daySeed % activePool.length] || { text: "Quiet focus beats noisy rush.", author: "LUMA" };

  // Freestyle elapsed preview
  let freestyleMins = Math.floor((s.freestyleAccumulatedMillis || 0) / 60_000);
  if (s.freestyleStatus === "ON" && s.freestyleStartMillis) {
    freestyleMins += Math.floor((Date.now() - s.freestyleStartMillis) / 60_000);
  }

  const hidden = new Set(s.hiddenDashboardCards || []);

  const cards = {
    MASCOT: () => {
      if (!s.mascotModuleEnabled && !s.scoringModuleEnabled) return "";
      return `
        <section class="card">
          <div class="mascot-hero">
            <div class="row" style="gap:16px;flex:1;min-width:240px;">
              ${s.mascotModuleEnabled ? `
                <div class="mascot-stage" title="Tap ${escapeHtml(companion.name)} to interact">
                  <canvas class="mascot-canvas" data-mascot-canvas data-mascot-id="${escapeHtml(companion.id)}"
                    data-expression="${escapeHtml(today.mood.expression)}" data-size="96" data-interactive="true"></canvas>
                  ${today.mood.showDeadlineBadge ? `<span class="mascot-deadline-badge">${today.mood.urgentDeadlineCount}</span>` : ""}
                </div>
              ` : ""}
              <div class="col" style="flex:1;min-width:0;">
                <div class="row-wrap">
                  <h2 class="font-display" style="font-size:1.25rem;">${escapeHtml(companion.name)}</h2>
                  <span class="badge">${escapeHtml(exprMeta.label)}</span>
                  <span class="badge badge-muted">${escapeHtml(companion.archetype)}</span>
                </div>
                <p class="text-sm muted">${escapeHtml(today.mood.explanation)}</p>
                <div class="quip-bubble" id="home-mascot-quip">${escapeHtml(uiState.lastMascotQuip || `Tap ${companion.name} for a quick boost.`)}</div>
              </div>
            </div>
            ${s.scoringModuleEnabled ? `
              <div class="row" style="gap:14px;">
                ${renderProgressRing(today.dailyReport.dailyAveragePercent, "Today", 88, 7, "var(--primary)")}
                ${renderProgressRing(today.monthReport.monthlyAveragePercent, "Month", 88, 7, "var(--secondary)")}
              </div>
            ` : ""}
          </div>
        </section>
      `;
    },

    BLOCKS: () => {
      if (!s.scoringModuleEnabled) return "";
      const b = selectedBlock;
      return `
        <section class="card">
          <div class="card-header">
            <div>
              <h3 class="card-title">8-Block Rhythm</h3>
              <p class="card-subtitle">${today.dailyReport.startedBlockCount} of ${BLOCKS_PER_DAY} blocks active · ${today.dailyReport.cumulativePoints} pts earned today</p>
            </div>
            <button class="btn btn-tonal btn-sm" data-nav="ledger">Points Ledger</button>
          </div>
          <div class="blocks-grid">
            ${today.dailyReport.blocks.map(blk => {
              const pct = Math.min(100, Math.round((blk.finalScore / Math.max(1, s.blockMaxPoints)) * 100));
              const cls = [
                "block-col",
                blk.isCurrent ? "current" : "",
                blk.isFuture ? "future" : ""
              ].filter(Boolean).join(" ");
              return `
                <button class="${cls}" data-action="select-block" data-idx="${blk.blockIndex}"
                  aria-label="Block ${blk.blockIndex + 1} score ${blk.finalScore}">
                  <span class="block-pts">${blk.isFuture ? "—" : Math.round(blk.finalScore)}</span>
                  <div class="block-bar-track">
                    <div class="block-bar-fill" style="height:${blk.isFuture ? 0 : pct}%;"></div>
                  </div>
                  <span class="block-time">${TimeEngine.blockShortLabel(blk.blockIndex, s.use24HourFormat)}</span>
                </button>
              `;
            }).join("")}
          </div>
          <div class="card-subtle" style="margin-top:14px;">
            <div class="row-between">
              <strong class="text-sm">Block ${b.blockIndex + 1}: ${TimeEngine.blockRangeLabel(b.blockIndex, s.use24HourFormat)}</strong>
              <span class="badge">${b.isFuture ? "Upcoming (excluded)" : `${b.finalScore} / ${s.blockMaxPoints} pts`}</span>
            </div>
            <div class="row-wrap text-xs muted" style="margin-top:8px;gap:12px;">
              <span>Sleep: <strong>+${b.sleepPoints}</strong></span>
              <span>Planned: <strong>+${b.plannedPoints}</strong></span>
              <span>Unplanned: <strong>+${b.unplannedPoints}</strong></span>
              <span>Bonus: <strong>+${b.bonusPoints}</strong></span>
              <span>Deduction: <strong style="color:var(--danger);">-${b.deductionPoints}</strong></span>
            </div>
          </div>
        </section>
      `;
    },

    DEADLINES: () => `
      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">Upcoming Deadlines</h3>
            <p class="card-subtitle">Within next ${s.mascotDeadlineWindowDays} day(s)</p>
          </div>
          <button class="btn btn-tonal btn-sm" data-action="open-item-editor" data-preset-deadline="1">+ Deadline</button>
        </div>
        ${today.urgentDeadlines.length === 0 ? `
          <p class="text-sm muted">Clear horizon — no urgent deadlines due in the next ${s.mascotDeadlineWindowDays} day(s).</p>
        ` : `
          <div class="list-stack">
            ${today.urgentDeadlines.slice(0, 5).map(d => {
              const daysLeft = TimeEngine.daysBetweenIso(today.todayIso, d.dateIso);
              const badgeTxt = daysLeft === 0 ? "Due Today" : `In ${daysLeft}d`;
              return `
                <div class="list-row">
                  <div class="col" style="gap:2px;">
                    <strong class="text-sm">${escapeHtml(d.title)}</strong>
                    <span class="text-xs muted">${TimeEngine.formatPrettyDate(d.dateIso)}${d.startMinute != null ? ` · ${TimeEngine.formatMinute(d.startMinute, s.use24HourFormat)}` : ""}</span>
                  </div>
                  <div class="row">
                    <span class="badge badge-danger">${badgeTxt}</span>
                    <button class="btn btn-secondary btn-sm" data-action="toggle-item-complete" data-id="${d.id}">Done</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>
        `}
      </section>
    `,

    LECTURES: () => {
      if (!s.collegeModuleEnabled) return "";
      return `
        <section class="card">
          <div class="card-header">
            <div>
              <h3 class="card-title">Today's ${escapeHtml(s.collegeModuleTitle)} Lectures</h3>
              <p class="card-subtitle">${TimeEngine.dayNameFull(todayDow)} · Quick attendance marking</p>
            </div>
            <button class="btn btn-tonal btn-sm" data-nav="college">Open ${escapeHtml(s.collegeModuleTitle)}</button>
          </div>
          ${todayLectures.length === 0 ? `
            <p class="text-sm muted">No lectures scheduled for ${TimeEngine.dayNameFull(todayDow)} yet.</p>
          ` : `
            <div class="list-stack">
              ${todayLectures.map(lec => {
                const sub = state.subjects.find(x => x.id === lec.subjectId);
                const rec = state.attendanceRecords.find(r => r.lectureId === lec.id && r.dateIso === today.todayIso);
                const st = rec?.status || "PENDING";
                return `
                  <div class="list-row">
                    <div class="col" style="gap:2px;">
                      <strong class="text-sm">${escapeHtml(sub?.name || "Subject")}</strong>
                      <span class="text-xs muted">${TimeEngine.formatMinute(lec.startMinute, s.use24HourFormat)} – ${TimeEngine.formatMinute(lec.endMinute, s.use24HourFormat)}${lec.room ? ` · ${escapeHtml(lec.room)}` : ""}</span>
                    </div>
                    <div class="row" style="gap:6px;">
                      <button class="chip ${st === "ATTENDED" ? "active" : ""}" data-action="mark-attendance" data-lecture-id="${lec.id}" data-subject-id="${lec.subjectId}" data-status="ATTENDED">P</button>
                      <button class="chip ${st === "ABSENT" ? "active" : ""}" data-action="mark-attendance" data-lecture-id="${lec.id}" data-subject-id="${lec.subjectId}" data-status="ABSENT">A</button>
                      <button class="chip ${st === "CANCELLED" ? "active" : ""}" data-action="mark-attendance" data-lecture-id="${lec.id}" data-subject-id="${lec.subjectId}" data-status="CANCELLED">C</button>
                    </div>
                  </div>
                `;
              }).join("")}
            </div>
          `}
        </section>
      `;
    },

    SLEEP: () => `
      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">Sleep Rhythm</h3>
            <p class="card-subtitle">Target ${TimeEngine.formatDuration(s.sleepTargetMinutes)} · Max ${TimeEngine.formatDuration(s.sleepMaxMinutes)}</p>
          </div>
          <button class="btn btn-tonal btn-sm" data-nav="sleep">Sleep Log</button>
        </div>
        ${today.activeSleep ? `
          <div class="row-between">
            <div class="col">
              <span class="badge badge-secondary">Sleeping now</span>
              <span class="text-sm muted">Started at ${TimeEngine.formatMinute(today.activeSleep.bedMinute, s.use24HourFormat)} · ${TimeEngine.formatDuration(Math.max(1, Math.round((Date.now() - today.activeSleep.startMillis) / 60_000)))} elapsed</span>
            </div>
            <button class="btn btn-primary" data-action="wake-sleep">Wake Up</button>
          </div>
        ` : `
          <div class="row-between">
            <div class="col">
              <strong class="text-sm">${today.latestClosedSleep ? `Last: ${TimeEngine.formatDuration(today.latestClosedSleep.durationMinutes)}` : "No sleep logged yet"}</strong>
              <span class="text-xs muted">${today.latestClosedSleep ? `${today.latestClosedSleep.dateIso}${today.latestClosedSleep.oversleepPenaltyApplied > 0 ? ` · -${today.latestClosedSleep.oversleepPenaltyApplied} oversleep` : " · On target"}` : "Start sleep when resting or log manually."}</span>
            </div>
            <button class="btn btn-primary" data-action="start-sleep">Start Sleep</button>
          </div>
        `}
      </section>
    `,

    FREESTYLE: () => {
      if (!s.freestyleModuleEnabled) return "";
      return `
        <section class="card">
          <div class="card-header">
            <div>
              <h3 class="card-title">Freestyle Focus</h3>
              <p class="card-subtitle">${escapeHtml(s.freestyleActivityType)} · Status: <strong>${s.freestyleStatus}</strong></p>
            </div>
            <button class="btn btn-tonal btn-sm" data-nav="freestyle">Open Studio</button>
          </div>
          <div class="row-between">
            <div class="font-display fw-700" style="font-size:1.45rem;">${TimeEngine.formatDuration(freestyleMins)}</div>
            <div class="row">
              ${s.freestyleStatus === "OFF" ? `<button class="btn btn-primary btn-sm" data-action="freestyle-start">Start</button>` : ""}
              ${s.freestyleStatus === "ON" ? `<button class="btn btn-tonal btn-sm" data-action="freestyle-pause">Pause</button>` : ""}
              ${s.freestyleStatus === "PAUSE" ? `<button class="btn btn-primary btn-sm" data-action="freestyle-resume">Resume</button>` : ""}
              ${s.freestyleStatus !== "OFF" ? `<button class="btn btn-secondary btn-sm" data-action="freestyle-stop">Stop & Log</button>` : ""}
            </div>
          </div>
        </section>
      `;
    },

    AGENDA: () => `
      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">Today's Agenda</h3>
            <p class="card-subtitle">${todayAgenda.length} item(s) scheduled for ${TimeEngine.formatPrettyDate(today.todayIso)}</p>
          </div>
          <button class="btn btn-primary btn-sm" data-action="open-item-editor">+ Add Item</button>
        </div>
        ${todayAgenda.length === 0 ? `
          <p class="text-sm muted">Your timeline is open. Tap "+ Add Item" or switch to Calendar Day View to block your hours.</p>
        ` : `
          <div class="list-stack">
            ${todayAgenda.map(it => {
              const cat = state.categories.find(c => c.id === it.categoryId);
              return `
                <div class="list-row list-row-clickable" data-action="edit-item" data-id="${it.id}">
                  <div class="row" style="min-width:0;">
                    <span style="width:10px;height:10px;border-radius:50%;background:${escapeHtml(cat?.colorHex || "#3B82F6")};flex-shrink:0;"></span>
                    <div class="col" style="gap:2px;min-width:0;">
                      <strong class="text-sm" style="${it.isCompleted ? "text-decoration:line-through;opacity:0.6;" : ""}">${escapeHtml(it.isDiaryMarker ? "Diary Entry (Private)" : it.title)}</strong>
                      <span class="text-xs muted">${it.startMinute != null ? `${TimeEngine.formatMinute(it.startMinute, s.use24HourFormat)} – ${TimeEngine.formatMinute(it.endMinute ?? it.startMinute + 60, s.use24HourFormat)}` : "All day"} · ${escapeHtml(it.itemType)}</span>
                    </div>
                  </div>
                  ${it.itemType === "TASK" ? `
                    <button class="btn btn-sm ${it.isCompleted ? "btn-secondary" : "btn-outline"}" data-action="toggle-item-complete" data-id="${it.id}" data-stop-prop="1">${it.isCompleted ? "Done ✓" : "Complete"}</button>
                  ` : `<span class="badge badge-muted">${escapeHtml(cat?.name || it.itemType)}</span>`}
                </div>
              `;
            }).join("")}
          </div>
        `}
      </section>
    `,

    QUOTE: () => {
      if (!s.quoteVisibleOnHome) return "";
      return `
        <section class="card" style="background:linear-gradient(135deg, var(--surface), var(--surface-variant));">
          <div class="col" style="gap:6px;">
            <span class="text-xs muted fw-700" style="letter-spacing:0.08em;text-transform:uppercase;">Daily Reflection</span>
            <p class="font-display" style="font-size:1.06rem;font-weight:600;">“${escapeHtml(dailyQuote.text)}”</p>
            <span class="text-xs muted">— ${escapeHtml(dailyQuote.author || "LUMA")}</span>
          </div>
        </section>
      `;
    }
  };

  const orderedHtml = (s.dashboardOrder || [])
    .filter(key => !hidden.has(key) && cards[key])
    .map(key => cards[key]())
    .join("");

  return `
    <div class="android-banner">
      <div class="col" style="gap:3px;">
        <div class="row-wrap">
          <span class="badge badge-emerald">LUMA Web Edition</span>
          <span class="text-xs muted">Independent local browser storage · Works offline</span>
        </div>
        <strong class="font-display" style="font-size:1.05rem;">Take LUMA everywhere on Android</strong>
        <span class="text-xs muted">Native widgets, background alarms, offline Room database, and full OLED minimalism.</span>
      </div>
      <button class="btn btn-android" data-action="download-android">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>
        Download LUMA for Android
      </button>
    </div>

    <div class="chip-scroll">
      <button class="chip active" data-action="open-item-editor">+ Quick Log</button>
      <button class="chip" data-nav="calendar">Day Timeline</button>
      <button class="chip" data-nav="sleep">Sleep</button>
      ${s.freestyleModuleEnabled ? `<button class="chip" data-nav="freestyle">Freestyle</button>` : ""}
      <button class="chip" data-nav="ledger">Points Ledger</button>
      <button class="chip" data-nav="rulebook">Rulebook</button>
      <button class="chip" data-action="open-flash-check">Flash Check</button>
      <button class="chip" data-action="open-dashboard-customizer">Customize Cards</button>
    </div>

    ${orderedHtml}
  `;
}

// ============================================================================
// CALENDAR VIEW (Month Grid + Spacious Google Calendar Day Timeline + Wrap)
// ============================================================================
export function renderCalendarView(ctx) {
  const { state, uiState } = ctx;
  const s = state.settings;
  const now = new Date();
  const todayIso = TimeEngine.todayIso(now);
  const selectedDate = uiState.calendarDateIso || todayIso;
  const calMode = uiState.calendarMode || "DAY"; // DAY | MONTH | WRAP
  const selObj = TimeEngine.parseIsoDate(selectedDate);
  const year = selObj.getFullYear();
  const month1Based = selObj.getMonth() + 1;

  const dayItems = state.calendarItems
    .filter(it => it.dateIso === selectedDate)
    .sort((a, b) => (a.startMinute ?? 1440) - (b.startMinute ?? 1440));

  const timedItems = dayItems.filter(it => it.startMinute != null && !it.isDiaryMarker);
  const allDayItems = dayItems.filter(it => it.startMinute == null || it.isDiaryMarker);

  let bodyHtml = "";

  if (calMode === "MONTH") {
    const firstOfMonth = new Date(year, month1Based - 1, 1);
    const startDow = firstOfMonth.getDay() === 0 ? 7 : firstOfMonth.getDay(); // 1..7 Mon..Sun
    const daysInMonth = new Date(year, month1Based, 0).getDate();
    const cells = [];
    for (let i = 1; i < startDow; i++) {
      cells.push({ iso: null, day: "" });
    }
    for (let d = 1; d <= daysInMonth; d++) {
      const iso = `${year}-${String(month1Based).padStart(2, "0")}-${String(d).padStart(2, "0")}`;
      const items = state.calendarItems.filter(it => it.dateIso === iso);
      const report = iso <= todayIso
        ? ScoringEngine.calculateDailyScore({
            dateIso: iso, todayIso, nowMinuteOfDay: TimeEngine.nowMinuteOfDay(now),
            calendarItems: state.calendarItems, freestyleLogs: state.freestyleLogs,
            sleepLogs: state.sleepLogs, ledgerEntries: state.ledgerEntries, settings: s
          })
        : null;
      cells.push({ iso, day: d, items, score: report?.hasEligibleActivity ? report.dailyAveragePercent : null });
    }

    bodyHtml = `
      <section class="card">
        <div class="row-between" style="margin-bottom:14px;">
          <button class="btn btn-tonal btn-sm" data-action="cal-shift-month" data-delta="-1">← Prev</button>
          <h3 class="font-display">${TimeEngine.formatMonthYear(year, month1Based)}</h3>
          <button class="btn btn-tonal btn-sm" data-action="cal-shift-month" data-delta="1">Next →</button>
        </div>
        <div class="month-weekdays">
          <span>Mon</span><span>Tue</span><span>Wed</span><span>Thu</span><span>Fri</span><span>Sat</span><span>Sun</span>
        </div>
        <div class="month-grid">
          ${cells.map(c => {
            if (!c.iso) return `<div class="month-cell other-month" style="pointer-events:none;"></div>`;
            const cls = [
              "month-cell",
              c.iso === todayIso ? "today" : "",
              c.iso === selectedDate ? "selected" : ""
            ].filter(Boolean).join(" ");
            return `
              <button class="${cls}" data-action="cal-select-date" data-date="${c.iso}">
                <span class="cell-day">${c.day}</span>
                <div class="cell-dots">
                  ${c.items.slice(0, 4).map(it => {
                    const cat = state.categories.find(x => x.id === it.categoryId);
                    return `<span style="background:${escapeHtml(cat?.colorHex || "#3B82F6")};"></span>`;
                  }).join("")}
                </div>
                <span class="cell-score">${c.score != null ? `${c.score}%` : ""}</span>
              </button>
            `;
          }).join("")}
        </div>
      </section>

      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">${TimeEngine.formatPrettyDate(selectedDate)}</h3>
            <p class="card-subtitle">${dayItems.length} item(s)</p>
          </div>
          <div class="row">
            <button class="btn btn-tonal btn-sm" data-action="cal-mode" data-mode="DAY">Open Day View</button>
            <button class="btn btn-primary btn-sm" data-action="open-item-editor" data-date="${selectedDate}">+ Add</button>
          </div>
        </div>
        ${dayItems.length === 0 ? `<p class="text-sm muted">No items on this day yet.</p>` : `
          <div class="list-stack">
            ${dayItems.map(it => `
              <div class="list-row list-row-clickable" data-action="edit-item" data-id="${it.id}">
                <div class="col" style="gap:2px;">
                  <strong class="text-sm">${escapeHtml(it.isDiaryMarker ? "Diary Entry (Private)" : it.title)}</strong>
                  <span class="text-xs muted">${it.startMinute != null ? `${TimeEngine.formatMinute(it.startMinute, s.use24HourFormat)} – ${TimeEngine.formatMinute(it.endMinute ?? it.startMinute + 60, s.use24HourFormat)}` : "All day"} · ${escapeHtml(it.itemType)}</span>
                </div>
                <span class="badge badge-muted">${it.isPlanned ? "Planned" : "Unplanned"}</span>
              </div>
            `).join("")}
          </div>
        `}
      </section>
    `;
  } else if (calMode === "WRAP") {
    const monthReport = ScoringEngine.calculateMonthScore({
      year, month1Based, todayIso, nowMinuteOfDay: TimeEngine.nowMinuteOfDay(now),
      calendarItems: state.calendarItems, freestyleLogs: state.freestyleLogs,
      sleepLogs: state.sleepLogs, ledgerEntries: state.ledgerEntries, settings: s
    });
    const bestDay = [...monthReport.dailyReports].sort((a, b) => b.dailyAveragePercent - a.dailyAveragePercent)[0];
    const monthPrefix = `${year}-${String(month1Based).padStart(2, "0")}`;
    const monthItems = state.calendarItems.filter(it => it.dateIso.startsWith(monthPrefix) && !it.isDiaryMarker);
    const completedTasks = monthItems.filter(it => it.itemType === "TASK" && it.isCompleted).length;
    const monthSleeps = state.sleepLogs.filter(sl => !sl.isOpen && sl.dateIso.startsWith(monthPrefix));
    const avgSleep = monthSleeps.length > 0
      ? Math.round(monthSleeps.reduce((sum, x) => sum + x.durationMinutes, 0) / monthSleeps.length)
      : 0;

    bodyHtml = `
      <section class="card">
        <div class="row-between" style="margin-bottom:14px;">
          <button class="btn btn-tonal btn-sm" data-action="cal-shift-month" data-delta="-1">← Prev</button>
          <h3 class="font-display">Monthly Wrap · ${TimeEngine.formatMonthYear(year, month1Based)}</h3>
          <button class="btn btn-tonal btn-sm" data-action="cal-shift-month" data-delta="1">Next →</button>
        </div>
        <div class="grid-4">
          <div class="stat-tile">
            <span class="stat-tile-value">${monthReport.monthlyAveragePercent}%</span>
            <span class="stat-tile-label">Month Avg Rhythm</span>
          </div>
          <div class="stat-tile">
            <span class="stat-tile-value">${monthReport.cumulativePoints}</span>
            <span class="stat-tile-label">Total Points</span>
          </div>
          <div class="stat-tile">
            <span class="stat-tile-value">${completedTasks}</span>
            <span class="stat-tile-label">Tasks Completed</span>
          </div>
          <div class="stat-tile">
            <span class="stat-tile-value">${avgSleep > 0 ? TimeEngine.formatDuration(avgSleep) : "—"}</span>
            <span class="stat-tile-label">Avg Sleep</span>
          </div>
        </div>
        ${bestDay && bestDay.hasEligibleActivity ? `
          <div class="card-subtle" style="margin-top:14px;">
            <strong class="text-sm">Peak Day: ${TimeEngine.formatPrettyDate(bestDay.dateIso)}</strong>
            <p class="text-xs muted">${bestDay.dailyAveragePercent}% rhythm · ${bestDay.cumulativePoints} pts across ${bestDay.startedBlockCount} block(s).</p>
          </div>
        ` : `<p class="text-sm muted" style="margin-top:14px;">Log schedules, tasks, freestyle sessions, or sleep to generate monthly highlights.</p>`}
      </section>
    `;
  } else {
    // Spacious Google Calendar-style Day View (76px per hour, 24h grid, drag bottom/top handles!)
    const HOUR_PX = 76;
    const nowMin = TimeEngine.nowMinuteOfDay(now);
    const nowTopPx = (nowMin / 60) * HOUR_PX;

    // Simple overlap column placement for clean side-by-side layout
    const placed = [];
    timedItems.forEach(item => {
      const start = item.startMinute;
      const end = Math.max(start + 20, item.endMinute ?? (start + 60));
      let col = 0;
      while (placed.some(p => p.col === col && p.start < end && p.end > start)) {
        col++;
      }
      placed.push({ item, start, end, col });
    });
    const maxCol = placed.reduce((m, p) => Math.max(m, p.col), 0) + 1;

    bodyHtml = `
      <section class="card" style="padding:14px;">
        <div class="row-between" style="margin-bottom:10px;flex-wrap:wrap;">
          <div class="row">
            <button class="btn btn-tonal btn-sm" data-action="cal-shift-day" data-delta="-1">←</button>
            <strong class="font-display">${TimeEngine.formatPrettyDate(selectedDate)}</strong>
            <button class="btn btn-tonal btn-sm" data-action="cal-shift-day" data-delta="1">→</button>
            ${selectedDate !== todayIso ? `<button class="btn btn-outline btn-sm" data-action="cal-select-date" data-date="${todayIso}">Today</button>` : ""}
          </div>
          <span class="text-xs muted">Tap any hour slot to schedule · Drag bottom handle to resize</span>
        </div>

        ${allDayItems.length > 0 ? `
          <div class="chip-row" style="margin-bottom:10px;">
            ${allDayItems.map(it => `
              <button class="chip" data-action="edit-item" data-id="${it.id}">
                ${escapeHtml(it.isDiaryMarker ? "🔒 Diary Entry (Private)" : `${it.title} (All day)`)}
              </button>
            `).join("")}
          </div>
        ` : ""}

        <div class="timeline-shell">
          <div class="timeline-scroll" id="luma-day-timeline-scroll">
            <div class="timeline-grid" style="height:${24 * HOUR_PX}px;">
              <div class="timeline-hours-col">
                ${Array.from({ length: 24 }, (_, h) => `
                  <div class="timeline-hour-label">${TimeEngine.formatMinute(h * 60, s.use24HourFormat)}</div>
                `).join("")}
              </div>
              <div class="timeline-canvas-col" id="luma-day-timeline-canvas" data-hour-px="${HOUR_PX}">
                ${Array.from({ length: 24 }, (_, h) => `
                  <div class="timeline-hour-slot" data-action="open-item-editor" data-date="${selectedDate}" data-start-min="${h * 60}" title="Add at ${TimeEngine.formatMinute(h * 60, s.use24HourFormat)}"></div>
                `).join("")}

                ${selectedDate === todayIso ? `<div class="timeline-now-line" style="top:${nowTopPx}px;"></div>` : ""}

                ${placed.map(({ item, start, end, col }) => {
                  const cat = state.categories.find(c => c.id === item.categoryId);
                  const color = cat?.colorHex || "#3B82F6";
                  const topPx = (start / 60) * HOUR_PX;
                  const heightPx = Math.max(38, ((end - start) / 60) * HOUR_PX - 2);
                  const widthPct = 96 / maxCol;
                  const leftPct = 2 + col * widthPct;
                  return `
                    <div class="timeline-event ${item.isCompleted ? "completed" : ""}"
                      data-action="edit-item" data-id="${item.id}"
                      style="top:${topPx}px;height:${heightPx}px;left:${leftPct}%;width:calc(${widthPct}% - 4px);border-left-color:${escapeHtml(color)};color:${escapeHtml(color)};background:color-mix(in srgb, ${escapeHtml(color)} 15%, var(--surface));">
                      <div class="timeline-handle timeline-handle-top" data-resize-item="${item.id}" data-edge="start" title="Drag to adjust start time"></div>
                      <div style="color:var(--text);padding-top:4px;">
                        <div class="timeline-event-title" style="${item.isCompleted ? "text-decoration:line-through;" : ""}">${escapeHtml(item.title)}</div>
                        <div class="timeline-event-meta">
                          <span>${TimeEngine.formatMinute(start, s.use24HourFormat)} – ${TimeEngine.formatMinute(end, s.use24HourFormat)}</span>
                          <span>${item.isDeadline ? "Deadline" : escapeHtml(item.itemType)}</span>
                        </div>
                      </div>
                      <div class="timeline-handle timeline-handle-bottom" data-resize-item="${item.id}" data-edge="end" title="Drag to adjust duration"></div>
                    </div>
                  `;
                }).join("")}
              </div>
            </div>
          </div>
        </div>
      </section>
    `;
  }

  return `
    <div class="row-between" style="flex-wrap:wrap;gap:10px;">
      <div class="segmented">
        <button class="seg-btn ${calMode === "DAY" ? "active" : ""}" data-action="cal-mode" data-mode="DAY">Day View</button>
        <button class="seg-btn ${calMode === "MONTH" ? "active" : ""}" data-action="cal-mode" data-mode="MONTH">Month</button>
        <button class="seg-btn ${calMode === "WRAP" ? "active" : ""}" data-action="cal-mode" data-mode="WRAP">Monthly Wrap</button>
      </div>
      <button class="btn btn-primary" data-action="open-item-editor" data-date="${selectedDate}">+ New Schedule / Task</button>
    </div>
    ${bodyHtml}
  `;
}
