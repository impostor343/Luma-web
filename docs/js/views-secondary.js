/**
 * LUMA Web Edition — Secondary & Studio Views
 * College (Attendance + Timetable + GTU SPI/CPI/CGPA Results + PDF + AI Import),
 * Journal (Private Diary + PIN Lock + Reviews + Strictly Scoped Series & Movies/Series Bulk AI Import),
 * Alarms, Sleep, Freestyle, Points Ledger, Rulebook, and Settings Hub.
 */

import {
  TimeEngine, AttendanceCalculator, GtuGradeCalculator, GTU_GRADES,
  CollegeImportParser, MediaImportParser, MASCOT_COMPANIONS, MASCOT_EXPRESSIONS,
  ACCENT_PALETTES, REVIEW_CATEGORIES, FREESTYLE_ACTIVITY_TYPES, escapeHtml
} from "./engines.js";

// ============================================================================
// COLLEGE HUB
// ============================================================================
export function renderCollegeView(ctx) {
  const { state, uiState, store } = ctx;
  const s = state.settings;
  const todayIso = TimeEngine.todayIso();
  const tab = uiState.collegeTab || "SUBJECTS"; // SUBJECTS | TIMETABLE | RESULTS | IMPORT
  const activeSem = state.semesters.find(x => x.id === state.activeSemesterId) || state.semesters[0];
  const semSubjects = state.subjects.filter(sub => sub.semesterId === activeSem?.id);
  const semLectures = state.lectures.filter(l => l.semesterId === activeSem?.id);
  const semResults = state.subjectResults.filter(r => r.semesterId === activeSem?.id);

  // Overall semester attendance
  const semSubjectIds = new Set(semSubjects.map(x => x.id));
  const semRecords = state.attendanceRecords.filter(r => semSubjectIds.has(r.subjectId));
  const overallAtt = AttendanceCalculator.calculate(
    semRecords, todayIso, activeSem?.attendanceThresholdPercent ?? 75, Boolean(activeSem?.countCancelledInTotal)
  );

  // GTU Cumulative & Active Semester Summary
  const gtuSem = GtuGradeCalculator.calculateSemesterSpi(semResults);
  const gtuCum = GtuGradeCalculator.calculateCumulative(state.semesters, state.subjectResults, activeSem?.id);
  const pdfBlobUrl = activeSem ? store.sessionPdfUrls.get(activeSem.id) : null;

  let tabBody = "";

  if (tab === "SUBJECTS") {
    tabBody = `
      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">Semester Attendance Overview</h3>
            <p class="card-subtitle">${escapeHtml(overallAtt.explanation)}</p>
          </div>
          <span class="badge ${overallAtt.meetsThreshold ? "badge-emerald" : "badge-danger"}">
            ${overallAtt.countableTotal > 0 ? `${overallAtt.percentage.toFixed(1)}%` : "No data"} (Target ${activeSem?.attendanceThresholdPercent ?? 75}%)
          </span>
        </div>
        <div class="grid-4">
          <div class="stat-tile"><span class="stat-tile-value">${overallAtt.attended}</span><span class="stat-tile-label">Attended</span></div>
          <div class="stat-tile"><span class="stat-tile-value">${overallAtt.absent}</span><span class="stat-tile-label">Absent</span></div>
          <div class="stat-tile"><span class="stat-tile-value">${overallAtt.safeAbsences}</span><span class="stat-tile-label">Safe Skips</span></div>
          <div class="stat-tile"><span class="stat-tile-value">${overallAtt.recoveryLecturesNeeded === Infinity ? "∞" : overallAtt.recoveryLecturesNeeded}</span><span class="stat-tile-label">Need to Recover</span></div>
        </div>
      </section>

      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">Subjects (${semSubjects.length})</h3>
            <p class="card-subtitle">Tap +P / +A to quickly record attendance for any subject</p>
          </div>
          <button class="btn btn-primary btn-sm" data-action="open-subject-editor">+ Add Subject</button>
        </div>
        ${semSubjects.length === 0 ? `
          <div class="empty-state">
            <p>No subjects added in ${escapeHtml(activeSem?.name || "this semester")} yet.</p>
            <button class="btn btn-primary" data-action="open-subject-editor">+ Add First Subject</button>
          </div>
        ` : `
          <div class="list-stack">
            ${semSubjects.map(sub => {
              const recs = state.attendanceRecords.filter(r => r.subjectId === sub.id);
              const att = AttendanceCalculator.calculate(recs, todayIso, activeSem?.attendanceThresholdPercent ?? 75, Boolean(activeSem?.countCancelledInTotal));
              return `
                <div class="list-row" style="flex-wrap:wrap;">
                  <div class="row" style="min-width:200px;flex:1;">
                    <span style="width:12px;height:36px;border-radius:6px;background:${escapeHtml(sub.colorHex || "#3B82F6")};flex-shrink:0;"></span>
                    <div class="col" style="gap:2px;">
                      <strong class="text-sm">${escapeHtml(sub.name)} ${sub.code ? `<span class="muted">(${escapeHtml(sub.code)})</span>` : ""}</strong>
                      <span class="text-xs muted">${sub.teacher ? `${escapeHtml(sub.teacher)} · ` : ""}${sub.room ? `Room ${escapeHtml(sub.room)} · ` : ""}${att.attended}/${att.countableTotal} (${att.countableTotal ? `${att.percentage.toFixed(1)}%` : "—"})</span>
                      <span class="text-xs" style="color:${att.meetsThreshold ? "var(--emerald)" : "var(--danger)"};">
                        ${att.countableTotal === 0 ? "No classes marked yet" : (att.meetsThreshold ? `Safe to skip: ${att.safeAbsences}` : `Attend ${att.recoveryLecturesNeeded} consecutive class(es)`)}
                      </span>
                    </div>
                  </div>
                  <div class="row-wrap">
                    <button class="btn btn-secondary btn-sm" data-action="quick-subject-attendance" data-subject-id="${sub.id}" data-status="ATTENDED">+P</button>
                    <button class="btn btn-danger btn-sm" data-action="quick-subject-attendance" data-subject-id="${sub.id}" data-status="ABSENT">+A</button>
                    <button class="btn btn-tonal btn-sm" data-action="quick-subject-attendance" data-subject-id="${sub.id}" data-status="CANCELLED">+C</button>
                    <button class="btn btn-outline btn-sm" data-action="delete-subject" data-id="${sub.id}" title="Delete subject">✕</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>
        `}
      </section>
    `;
  } else if (tab === "TIMETABLE") {
    const selectedDow = uiState.timetableDow || TimeEngine.isoDayOfWeek(todayIso);
    const dayLectures = semLectures.filter(l => l.dayOfWeek === selectedDow).sort((a, b) => a.startMinute - b.startMinute);

    tabBody = `
      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">Weekly Timetable</h3>
            <p class="card-subtitle">${TimeEngine.dayNameFull(selectedDow)} · ${dayLectures.length} lecture(s)</p>
          </div>
          <button class="btn btn-primary btn-sm" data-action="open-lecture-editor" data-dow="${selectedDow}">+ Add Lecture</button>
        </div>
        <div class="chip-scroll" style="margin-bottom:14px;">
          ${[1, 2, 3, 4, 5, 6, 7].map(d => `
            <button class="chip ${selectedDow === d ? "active" : ""}" data-action="timetable-dow" data-dow="${d}">${TimeEngine.dayNameShort(d)}</button>
          `).join("")}
        </div>
        ${dayLectures.length === 0 ? `
          <p class="text-sm muted">No lectures on ${TimeEngine.dayNameFull(selectedDow)}. Tap "+ Add Lecture" or use AI Import.</p>
        ` : `
          <div class="list-stack">
            ${dayLectures.map(lec => {
              const sub = state.subjects.find(x => x.id === lec.subjectId);
              const rec = state.attendanceRecords.find(r => r.lectureId === lec.id && r.dateIso === todayIso);
              const st = rec?.status || "PENDING";
              return `
                <div class="list-row" style="flex-wrap:wrap;">
                  <div class="col" style="gap:2px;">
                    <strong class="text-sm">${escapeHtml(sub?.name || "Subject")}</strong>
                    <span class="text-xs muted">${TimeEngine.formatMinute(lec.startMinute, s.use24HourFormat)} – ${TimeEngine.formatMinute(lec.endMinute, s.use24HourFormat)}${lec.room ? ` · ${escapeHtml(lec.room)}` : ""}${lec.building ? ` (${escapeHtml(lec.building)})` : ""}</span>
                  </div>
                  <div class="row-wrap">
                    <button class="chip ${st === "ATTENDED" ? "active" : ""}" data-action="mark-attendance" data-lecture-id="${lec.id}" data-subject-id="${lec.subjectId}" data-status="ATTENDED">Present</button>
                    <button class="chip ${st === "ABSENT" ? "active" : ""}" data-action="mark-attendance" data-lecture-id="${lec.id}" data-subject-id="${lec.subjectId}" data-status="ABSENT">Absent</button>
                    <button class="chip ${st === "CANCELLED" ? "active" : ""}" data-action="mark-attendance" data-lecture-id="${lec.id}" data-subject-id="${lec.subjectId}" data-status="CANCELLED">Cancelled</button>
                    <button class="btn btn-outline btn-sm" data-action="delete-lecture" data-id="${lec.id}">✕</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>
        `}
      </section>
    `;
  } else if (tab === "RESULTS") {
    tabBody = `
      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">GTU Academic Standing</h3>
            <p class="card-subtitle">Gujarat Technological University 10-Point CBCS · % = (CGPA − 0.5) × 10</p>
          </div>
          <span class="badge ${gtuCum.totalBacklogs > 0 ? "badge-danger" : "badge-emerald"}">${escapeHtml(gtuCum.degreeClass)}</span>
        </div>
        <div class="grid-4">
          <div class="stat-tile"><span class="stat-tile-value">${gtuSem.spi.toFixed(2)}</span><span class="stat-tile-label">Active Sem SPI</span></div>
          <div class="stat-tile"><span class="stat-tile-value">${gtuCum.cpiUpToActiveSemester.toFixed(2)}</span><span class="stat-tile-label">CPI (Up to Sem ${activeSem?.semesterNumber || 1})</span></div>
          <div class="stat-tile"><span class="stat-tile-value">${gtuCum.cgpaOverall.toFixed(2)}</span><span class="stat-tile-label">Overall CGPA</span></div>
          <div class="stat-tile"><span class="stat-tile-value">${gtuCum.equivalentPercentage.toFixed(2)}%</span><span class="stat-tile-label">GTU Percentage</span></div>
        </div>
        <div class="row-between" style="margin-top:14px;flex-wrap:wrap;gap:10px;">
          <span class="text-xs muted">Credits earned: <strong>${gtuCum.earnedCreditsOverall} / ${gtuCum.totalCreditsOverall}</strong> · Backlogs: <strong>${gtuCum.totalBacklogs}</strong></span>
          <div class="row-wrap">
            <label class="btn btn-tonal btn-sm" style="cursor:pointer;">
              Attach Result PDF
              <input type="file" accept="application/pdf" data-action="attach-gtu-pdf" style="display:none;" />
            </label>
            ${pdfBlobUrl ? `<a class="btn btn-secondary btn-sm" href="${pdfBlobUrl}" target="_blank" rel="noopener">Open PDF (${escapeHtml(activeSem.resultPdfName || "Result.pdf")})</a>` : (activeSem?.resultPdfName ? `<span class="text-xs muted">Last PDF: ${escapeHtml(activeSem.resultPdfName)} (re-attach in browser session to view)</span>` : "")}
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">Semester Exam Grades (${semResults.length})</h3>
            <p class="card-subtitle">SPI = Σ(Credits × Grade Points) / Σ(Credits)</p>
          </div>
          <button class="btn btn-primary btn-sm" data-action="open-gtu-result-editor">+ Add Subject Grade</button>
        </div>
        ${semResults.length === 0 ? `
          <div class="empty-state">
            <p>Add your GTU subject grades (AA–FF) and credits to compute SPI, CPI, CGPA & percentage.</p>
            <button class="btn btn-primary" data-action="open-gtu-result-editor">+ Add First Subject Grade</button>
          </div>
        ` : `
          <div class="list-stack">
            ${semResults.map(res => {
              const g = GtuGradeCalculator.fromCode(res.gtuGrade);
              return `
                <div class="list-row">
                  <div class="row" style="min-width:0;">
                    <span class="gtu-grade-pill" style="background:${g ? g.color + "22" : "var(--surface-high)"};color:${g ? g.color : "var(--text)"};">${escapeHtml(res.gtuGrade)}</span>
                    <div class="col" style="gap:2px;min-width:0;">
                      <strong class="text-sm">${escapeHtml(res.subjectName)}${res.subjectCode ? ` <span class="muted">(${escapeHtml(res.subjectCode)})</span>` : ""}</strong>
                      <span class="text-xs muted">${res.credits} credits · ${g ? `${g.points} pts (${g.description})` : ""}</span>
                    </div>
                  </div>
                  <div class="row">
                    <button class="btn btn-tonal btn-sm" data-action="open-gtu-result-editor" data-id="${res.id}">Edit</button>
                    <button class="btn btn-outline btn-sm" data-action="delete-gtu-result" data-id="${res.id}">✕</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>
        `}
        <div class="card-subtle" style="margin-top:14px;">
          <div class="text-xs muted">
            <strong>GTU Grade Scale:</strong>
            ${GTU_GRADES.map(g => `${g.code}=${g.points}`).join(" · ")}
          </div>
        </div>
      </section>
    `;
  } else {
    // AI Import Tab
    const prompt = CollegeImportParser.generateSchemaPrompt();
    const preview = uiState.collegeImportPreview;
    tabBody = `
      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">AI Timetable & Syllabus Import</h3>
            <p class="card-subtitle">Copy the prompt into any AI assistant, then paste JSON or CSV below</p>
          </div>
          <button class="btn btn-secondary btn-sm" data-action="copy-college-prompt">Copy Prompt</button>
        </div>
        <pre class="code-block">${escapeHtml(prompt)}</pre>
        <div class="field" style="margin-top:12px;">
          <label for="college-import-input">Paste JSON or CSV (Subject, Day, Start HH:mm, End HH:mm, Room, Teacher)</label>
          <textarea id="college-import-input" class="textarea mono" placeholder='{"subjects": [...], "lectures": [...]}'>${escapeHtml(uiState.collegeImportText || "")}</textarea>
        </div>
        <div class="row-wrap" style="margin-top:10px;">
          <button class="btn btn-primary" data-action="preview-college-import">Validate & Preview</button>
          <label class="btn btn-tonal" style="cursor:pointer;">
            Upload .json / .csv
            <input type="file" accept=".json,.csv,.txt" data-action="upload-college-import" style="display:none;" />
          </label>
        </div>
        ${preview ? `
          <div class="card-subtle" style="margin-top:14px;">
            ${preview.errors.length > 0 ? `<p class="text-sm" style="color:var(--danger);">${preview.errors.map(escapeHtml).join("<br>")}</p>` : `
              <strong class="text-sm">Ready to import into ${escapeHtml(activeSem?.name || "Active Semester")}:</strong>
              <p class="text-xs muted" style="margin-top:4px;">
                ${preview.subjects.filter(x => !x.isDuplicate).length} new subject(s) ·
                ${preview.lectures.filter(x => !x.isDuplicate).length} new lecture(s) ·
                ${preview.events.length} academic event(s)
              </p>
              ${preview.warnings.length > 0 ? `<p class="text-xs muted" style="margin-top:6px;">Warnings: ${preview.warnings.map(escapeHtml).join(" | ")}</p>` : ""}
              <button class="btn btn-primary btn-sm" style="margin-top:10px;" data-action="commit-college-import">Confirm Import</button>
            `}
          </div>
        ` : ""}
      </section>
    `;
  }

  return `
    <div class="card" style="padding:14px;">
      <div class="row-between" style="flex-wrap:wrap;gap:10px;">
        <div class="row-wrap">
          <select class="select" style="width:auto;min-width:170px;" data-action="switch-semester" aria-label="Select semester">
            ${state.semesters.map(sem => `
              <option value="${sem.id}" ${sem.id === activeSem?.id ? "selected" : ""}>Sem ${sem.semesterNumber}: ${escapeHtml(sem.name)}</option>
            `).join("")}
          </select>
          <button class="btn btn-tonal btn-sm" data-action="open-semester-editor">+ New Semester</button>
        </div>
        <div class="segmented">
          <button class="seg-btn ${tab === "SUBJECTS" ? "active" : ""}" data-action="college-tab" data-tab="SUBJECTS">Subjects</button>
          <button class="seg-btn ${tab === "TIMETABLE" ? "active" : ""}" data-action="college-tab" data-tab="TIMETABLE">Timetable</button>
          <button class="seg-btn ${tab === "RESULTS" ? "active" : ""}" data-action="college-tab" data-tab="RESULTS">GTU Results</button>
          <button class="seg-btn ${tab === "IMPORT" ? "active" : ""}" data-action="college-tab" data-tab="IMPORT">AI Import</button>
        </div>
      </div>
    </div>
    ${tabBody}
  `;
}

// ============================================================================
// JOURNAL (Private Diary with PIN Lock + Reviews with Strict Scoping)
// ============================================================================
export function renderJournalView(ctx) {
  const { state, uiState, store } = ctx;
  const s = state.settings;
  const tab = uiState.journalTab || (s.diaryModuleEnabled ? "DIARY" : "REVIEWS");
  const reviewCategory = uiState.reviewCategory || "All";

  if (tab === "DIARY" && s.journalLockEnabled && s.journalPinHash && !store.journalUnlocked) {
    return `
      <div class="segmented" style="align-self:flex-start;">
        <button class="seg-btn active" data-action="journal-tab" data-tab="DIARY">Private Diary</button>
        ${s.reviewsModuleEnabled ? `<button class="seg-btn" data-action="journal-tab" data-tab="REVIEWS">Reviews</button>` : ""}
      </div>
      <section class="card" style="max-width:420px;margin:16px auto;">
        <div class="col" style="align-items:center;text-align:center;gap:12px;">
          <span class="badge">Private Lock Enabled</span>
          <h3 class="font-display">Unlock Private Diary</h3>
          <p class="text-sm muted">Enter your local Diary PIN to read or write private entries.</p>
          <input id="diary-pin-unlock-input" type="password" inputmode="numeric" maxlength="8" class="input" style="text-align:center;letter-spacing:0.25em;max-width:220px;" placeholder="••••" />
          <button class="btn btn-primary" data-action="unlock-diary-pin">Unlock</button>
        </div>
      </section>
    `;
  }

  let bodyHtml = "";
  if (tab === "DIARY") {
    const query = (uiState.diarySearch || "").toLowerCase();
    const entries = state.diaryEntries.filter(e =>
      !query || e.title.toLowerCase().includes(query) || e.body.toLowerCase().includes(query) || (e.tags || "").toLowerCase().includes(query)
    );

    bodyHtml = `
      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">Private Diary (${entries.length})</h3>
            <p class="card-subtitle">Stored locally in your browser · Calendar shows only a privacy-safe marker</p>
          </div>
          <div class="row">
            ${s.journalLockEnabled ? `<button class="btn btn-tonal btn-sm" data-action="lock-diary-now">Lock</button>` : ""}
            <button class="btn btn-primary btn-sm" data-action="open-diary-editor">+ New Entry</button>
          </div>
        </div>
        <input class="input" placeholder="Search diary entries or tags..." value="${escapeHtml(uiState.diarySearch || "")}" data-action="diary-search" style="margin-bottom:12px;" />
        ${entries.length === 0 ? `
          <div class="empty-state">
            <p>Your private reflection space is quiet and ready.</p>
            <button class="btn btn-primary" data-action="open-diary-editor">+ Write First Entry</button>
          </div>
        ` : `
          <div class="list-stack">
            ${entries.map(e => `
              <div class="list-row list-row-clickable" data-action="open-diary-editor" data-id="${e.id}" style="align-items:flex-start;">
                <div class="col" style="gap:4px;flex:1;">
                  <div class="row-wrap">
                    <strong class="text-sm">${escapeHtml(e.title || "Untitled Entry")}</strong>
                    <span class="badge badge-muted">${escapeHtml(e.mood || "Calm")}</span>
                    <span class="text-xs muted">${TimeEngine.formatPrettyDate(e.dateIso)}</span>
                  </div>
                  <p class="text-sm muted" style="display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">${escapeHtml(e.body)}</p>
                  ${e.tags ? `<span class="text-xs muted">#${escapeHtml(e.tags)}</span>` : ""}
                </div>
                <button class="btn btn-outline btn-sm" data-action="delete-diary" data-id="${e.id}" data-stop-prop="1">✕</button>
              </div>
            `).join("")}
          </div>
        `}
      </section>
    `;
  } else {
    // Reviews tab — STRICT SCOPING matching Android:
    // - "Add Series" and Series Shelf ONLY show when reviewCategory === "Series"
    // - "AI Import (Bulk)" ONLY shows when reviewCategory === "Movies" or "Series"
    const showSeriesControls = reviewCategory === "Series";
    const showMediaAiImport = reviewCategory === "Movies" || reviewCategory === "Series";

    const filteredReviews = state.reviews.filter(r => reviewCategory === "All" || r.category === reviewCategory);

    bodyHtml = `
      <div class="chip-scroll">
        ${REVIEW_CATEGORIES.map(cat => `
          <button class="chip ${reviewCategory === cat ? "active" : ""}" data-action="review-category" data-cat="${escapeHtml(cat)}">${escapeHtml(cat)}</button>
        `).join("")}
      </div>

      <div class="row-wrap">
        <button class="btn btn-primary btn-sm" data-action="open-review-editor" data-cat="${escapeHtml(reviewCategory === "All" ? "Movies" : reviewCategory)}">+ Add Review</button>
        ${showSeriesControls ? `<button class="btn btn-secondary btn-sm" data-action="open-series-editor">+ Add Series</button>` : ""}
        ${showMediaAiImport ? `<button class="btn btn-tonal btn-sm" data-action="open-media-import" data-focus="${escapeHtml(reviewCategory)}">AI Import (Bulk)</button>` : ""}
      </div>

      ${showSeriesControls ? `
        <section class="card">
          <div class="card-header">
            <div>
              <h3 class="card-title">Series Shelf (${state.seriesShelf.length})</h3>
              <p class="card-subtitle">Track seasons, episode counts, and episode reviews</p>
            </div>
            <button class="btn btn-tonal btn-sm" data-action="open-series-editor">+ Add Series</button>
          </div>
          ${state.seriesShelf.length === 0 ? `<p class="text-sm muted">No series added yet. Add a series manually or use AI Import (Bulk).</p>` : `
            <div class="grid-2">
              ${state.seriesShelf.map(ser => `
                <div class="card-subtle">
                  <div class="row-between">
                    <strong class="text-sm">${escapeHtml(ser.title)}</strong>
                    <button class="btn btn-outline btn-sm" data-action="delete-series" data-id="${ser.id}">✕</button>
                  </div>
                  <p class="text-xs muted" style="margin-top:4px;">${ser.seasonCount} season(s) · ${ser.episodeCount} ep(s)${ser.releaseYear ? ` · ${ser.releaseYear}` : ""}${ser.genre ? ` · ${escapeHtml(ser.genre)}` : ""}</p>
                  ${ser.description ? `<p class="text-xs muted" style="margin-top:4px;">${escapeHtml(ser.description)}</p>` : ""}
                </div>
              `).join("")}
            </div>
          `}
        </section>
      ` : ""}

      <section class="card">
        <div class="card-header">
          <div>
            <h3 class="card-title">${escapeHtml(reviewCategory)} Reviews (${filteredReviews.length})</h3>
            <p class="card-subtitle">Half-star ratings, pros, cons, and personal reflections</p>
          </div>
        </div>
        ${filteredReviews.length === 0 ? `
          <div class="empty-state">
            <p>No ${escapeHtml(reviewCategory === "All" ? "" : reviewCategory + " ")}reviews logged yet.</p>
          </div>
        ` : `
          <div class="list-stack">
            ${filteredReviews.map(rev => {
              const rating = (rev.ratingHalfSteps / 2).toFixed(1);
              return `
                <div class="list-row" style="align-items:flex-start;flex-wrap:wrap;">
                  <div class="col" style="gap:4px;flex:1;min-width:200px;">
                    <div class="row-wrap">
                      <strong class="text-sm">${escapeHtml(rev.title)}</strong>
                      <span class="badge">${escapeHtml(rev.category)}</span>
                      <span class="badge badge-tertiary">★ ${rating} / 5.0</span>
                      ${rev.seasonNumber != null && rev.episodeNumber != null ? `<span class="badge badge-muted">S${rev.seasonNumber}E${rev.episodeNumber}</span>` : ""}
                    </div>
                    <span class="text-xs muted">${TimeEngine.formatPrettyDate(rev.dateIso)}${rev.genre ? ` · ${escapeHtml(rev.genre)}` : ""}${rev.releaseYear ? ` · ${rev.releaseYear}` : ""}</span>
                    ${rev.writtenReview ? `<p class="text-sm">${escapeHtml(rev.writtenReview)}</p>` : ""}
                    ${rev.goodThings ? `<p class="text-xs" style="color:var(--emerald);">+ ${escapeHtml(rev.goodThings)}</p>` : ""}
                    ${rev.badThings ? `<p class="text-xs" style="color:var(--danger);">− ${escapeHtml(rev.badThings)}</p>` : ""}
                  </div>
                  <div class="row">
                    <button class="btn btn-tonal btn-sm" data-action="open-review-editor" data-id="${rev.id}">Edit</button>
                    <button class="btn btn-outline btn-sm" data-action="delete-review" data-id="${rev.id}">✕</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>
        `}
      </section>
    `;
  }

  return `
    <div class="segmented" style="align-self:flex-start;">
      ${s.diaryModuleEnabled ? `<button class="seg-btn ${tab === "DIARY" ? "active" : ""}" data-action="journal-tab" data-tab="DIARY">Private Diary</button>` : ""}
      ${s.reviewsModuleEnabled ? `<button class="seg-btn ${tab === "REVIEWS" ? "active" : ""}" data-action="journal-tab" data-tab="REVIEWS">Reviews</button>` : ""}
    </div>
    ${bodyHtml}
  `;
}

// ============================================================================
// ALARMS VIEW
// ============================================================================
export function renderAlarmsView(ctx) {
  const { state } = ctx;
  const s = state.settings;

  return `
    <section class="card">
      <div class="card-header">
        <div>
          <h3 class="card-title">Alarms & Grace Rules</h3>
          <p class="card-subtitle">Grace window: ${s.alarmGracePeriodMinutes}m · Missed penalty: ${s.missedAlarmDeductionEnabled ? `-${s.missedAlarmPoints} pts` : "Off"} · Rings while tab is open</p>
        </div>
        <button class="btn btn-primary btn-sm" data-action="open-alarm-editor">+ Add Alarm</button>
      </div>
      ${state.alarms.length === 0 ? `
        <div class="empty-state">
          <p>No alarms configured yet. Supports Chime Tone, Read-Aloud Speech, or Vibrate-Only modes.</p>
          <button class="btn btn-primary" data-action="open-alarm-editor">+ Create First Alarm</button>
        </div>
      ` : `
        <div class="list-stack">
          ${state.alarms.map(al => {
            const daysTxt = al.repeatDays && al.repeatDays.length > 0
              ? al.repeatDays.map(d => TimeEngine.dayNameShort(d)).join(", ")
              : "One-time";
            return `
              <div class="list-row" style="flex-wrap:wrap;">
                <div class="col" style="gap:2px;">
                  <div class="row-wrap">
                    <span class="font-display fw-700" style="font-size:1.35rem;">${TimeEngine.formatMinute(al.hour * 60 + al.minute, s.use24HourFormat)}</span>
                    <span class="badge badge-muted">${escapeHtml(al.mode)}</span>
                  </div>
                  <strong class="text-sm">${escapeHtml(al.label || "LUMA Alarm")}</strong>
                  <span class="text-xs muted">${daysTxt} · Grace ${al.graceMinutes || s.alarmGracePeriodMinutes}m</span>
                </div>
                <div class="row-wrap">
                  <button class="btn btn-tonal btn-sm" data-action="test-alarm" data-id="${al.id}">Test Ring</button>
                  <button class="btn btn-outline btn-sm" data-action="open-alarm-editor" data-id="${al.id}">Edit</button>
                  <label class="switch" aria-label="Toggle alarm">
                    <input type="checkbox" ${al.enabled ? "checked" : ""} data-action="toggle-alarm" data-id="${al.id}" />
                    <span class="switch-slider"></span>
                  </label>
                  <button class="btn btn-outline btn-sm" data-action="delete-alarm" data-id="${al.id}">✕</button>
                </div>
              </div>
            `;
          }).join("")}
        </div>
      `}
    </section>

    <section class="card">
      <div class="card-header">
        <div>
          <h3 class="card-title">Alarm Outcome Log</h3>
          <p class="card-subtitle">Transparent history with one-tap refund on missed-alarm penalties</p>
        </div>
      </div>
      ${state.alarmOutcomes.length === 0 ? `<p class="text-sm muted">No alarm rings recorded yet.</p>` : `
        <div class="list-stack">
          ${state.alarmOutcomes.slice(0, 15).map(o => `
            <div class="list-row">
              <div class="col" style="gap:2px;">
                <strong class="text-sm">${escapeHtml(o.label)} · ${escapeHtml(o.outcome)}</strong>
                <span class="text-xs muted">${o.dateIso} · ${escapeHtml(o.reason)}</span>
              </div>
              ${o.ledgerId && !o.refunded ? `<button class="btn btn-secondary btn-sm" data-action="refund-alarm-outcome" data-id="${o.id}">Refund +${o.penalty}</button>` : `<span class="badge badge-muted">${o.refunded ? "Refunded" : o.outcome}</span>`}
            </div>
          `).join("")}
        </div>
      `}
    </section>
  `;
}

// ============================================================================
// SLEEP VIEW
// ============================================================================
export function renderSleepView(ctx) {
  const { state } = ctx;
  const s = state.settings;
  const active = state.sleepLogs.find(l => l.isOpen) || null;
  const closed = state.sleepLogs.filter(l => !l.isOpen);
  const last7 = closed.slice(0, 7).reverse();

  return `
    <section class="card">
      <div class="card-header">
        <div>
          <h3 class="card-title">Sleep Tracker</h3>
          <p class="card-subtitle">Target ${TimeEngine.formatDuration(s.sleepTargetMinutes)} · Max ${TimeEngine.formatDuration(s.sleepMaxMinutes)} · +${s.sleepContributionPoints} pts sleep contribution</p>
        </div>
        <button class="btn btn-tonal btn-sm" data-action="open-sleep-editor">+ Log Sleep Manually</button>
      </div>
      ${active ? `
        <div class="card-subtle row-between" style="flex-wrap:wrap;">
          <div class="col">
            <span class="badge badge-secondary">Active Sleep Session (No penalty while open)</span>
            <strong style="margin-top:4px;">Started at ${TimeEngine.formatMinute(active.bedMinute, s.use24HourFormat)} · ${TimeEngine.formatDuration(Math.max(1, Math.round((Date.now() - active.startMillis) / 60_000)))} elapsed</strong>
          </div>
          <button class="btn btn-primary" data-action="wake-sleep">Wake Up & Confirm</button>
        </div>
      ` : `
        <div class="row-wrap">
          <button class="btn btn-primary" data-action="start-sleep">Start Sleep Session</button>
          <button class="btn btn-outline" data-action="open-sleep-editor">Log Past Sleep</button>
        </div>
      `}
    </section>

    <section class="card">
      <div class="card-header">
        <div>
          <h3 class="card-title">Recent 7-Day Trend</h3>
          <p class="card-subtitle">Bars compare against your ${TimeEngine.formatDuration(s.sleepMaxMinutes)} threshold</p>
        </div>
      </div>
      ${last7.length === 0 ? `<p class="text-sm muted">Log sleep sessions to view your 7-day trend.</p>` : `
        <div class="blocks-grid" style="grid-template-columns:repeat(${last7.length}, 1fr);height:130px;">
          ${last7.map(sl => {
            const pct = Math.min(100, Math.round((sl.durationMinutes / 660) * 100));
            const over = sl.durationMinutes > s.sleepMaxMinutes;
            return `
              <div class="block-col" style="cursor:default;">
                <span class="block-pts">${(sl.durationMinutes / 60).toFixed(1)}h</span>
                <div class="block-bar-track">
                  <div class="block-bar-fill" style="height:${pct}%;background:${over ? "var(--danger)" : "var(--secondary)"};"></div>
                </div>
                <span class="block-time">${sl.dateIso.slice(5)}</span>
              </div>
            `;
          }).join("")}
        </div>
      `}
    </section>

    <section class="card">
      <div class="card-header"><h3 class="card-title">Sleep History (${closed.length})</h3></div>
      ${closed.length === 0 ? `<p class="text-sm muted">No closed sleep records yet.</p>` : `
        <div class="list-stack">
          ${closed.map(sl => `
            <div class="list-row" style="flex-wrap:wrap;">
              <div class="col" style="gap:2px;">
                <strong class="text-sm">${TimeEngine.formatPrettyDate(sl.dateIso)} · ${TimeEngine.formatDuration(sl.durationMinutes)}</strong>
                <span class="text-xs muted">${TimeEngine.formatMinute(sl.bedMinute, s.use24HourFormat)} → ${TimeEngine.formatMinute(sl.wakeMinute, s.use24HourFormat)}${sl.notes ? ` · ${escapeHtml(sl.notes)}` : ""}</span>
              </div>
              <div class="row-wrap">
                ${sl.oversleepPenaltyApplied > 0 ? `<span class="badge badge-danger">-${sl.oversleepPenaltyApplied} pts</span>` : `<span class="badge badge-emerald">On target</span>`}
                <button class="btn btn-tonal btn-sm" data-action="open-sleep-editor" data-id="${sl.id}">Edit</button>
                <button class="btn btn-outline btn-sm" data-action="delete-sleep" data-id="${sl.id}">✕</button>
              </div>
            </div>
          `).join("")}
        </div>
      `}
    </section>
  `;
}

// ============================================================================
// FREESTYLE STUDIO
// ============================================================================
export function renderFreestyleView(ctx) {
  const { state } = ctx;
  const s = state.settings;
  let totalSec = Math.floor((s.freestyleAccumulatedMillis || 0) / 1000);
  if (s.freestyleStatus === "ON" && s.freestyleStartMillis) {
    totalSec += Math.floor((Date.now() - s.freestyleStartMillis) / 1000);
  }
  const hh = String(Math.floor(totalSec / 3600)).padStart(2, "0");
  const mm = String(Math.floor((totalSec % 3600) / 60)).padStart(2, "0");
  const ss = String(totalSec % 60).padStart(2, "0");

  return `
    <section class="card" style="text-align:center;">
      <span class="badge ${s.freestyleStatus === "ON" ? "badge-emerald" : "badge-muted"}">Freestyle · ${s.freestyleStatus}</span>
      <div class="font-display fw-700 mono" id="freestyle-live-clock" style="font-size:2.6rem;margin:14px 0 8px;">${hh}:${mm}:${ss}</div>
      <p class="text-sm muted" style="margin-bottom:14px;">Select activity type (points auto-deduplicate against timed schedules)</p>
      <div class="chip-row" style="justify-content:center;margin-bottom:16px;">
        ${FREESTYLE_ACTIVITY_TYPES.map(a => `
          <button class="chip ${s.freestyleActivityType === a.name ? "active" : ""}" data-action="freestyle-type" data-type="${escapeHtml(a.name)}">${escapeHtml(a.name)} (${a.ratePerHour}/hr)</button>
        `).join("")}
      </div>
      <div class="row-wrap" style="justify-content:center;">
        ${s.freestyleStatus === "OFF" ? `<button class="btn btn-primary" data-action="freestyle-start">Start Session</button>` : ""}
        ${s.freestyleStatus === "ON" ? `<button class="btn btn-tonal" data-action="freestyle-pause">Pause</button>` : ""}
        ${s.freestyleStatus === "PAUSE" ? `<button class="btn btn-primary" data-action="freestyle-resume">Resume</button>` : ""}
        ${s.freestyleStatus !== "OFF" ? `<button class="btn btn-secondary" data-action="freestyle-stop">Stop & Log Points</button>` : ""}
      </div>
    </section>

    <section class="card">
      <div class="card-header"><h3 class="card-title">Freestyle History (${state.freestyleLogs.length})</h3></div>
      ${state.freestyleLogs.length === 0 ? `<p class="text-sm muted">No freestyle sessions logged yet.</p>` : `
        <div class="list-stack">
          ${state.freestyleLogs.map(f => {
            const meta = FREESTYLE_ACTIVITY_TYPES.find(a => a.name === f.activityType);
            const targetCat = meta?.reviewCategory || "Others";
            return `
              <div class="list-row" style="flex-wrap:wrap;">
                <div class="col" style="gap:2px;">
                  <strong class="text-sm">${escapeHtml(f.activityType)} · ${TimeEngine.formatDuration(f.durationMinutes)}</strong>
                  <span class="text-xs muted">${f.dateIso} · ${f.pointsPerHourSnapshot} pts/hr</span>
                </div>
                <div class="row-wrap">
                  <button class="btn btn-secondary btn-sm" data-action="open-review-editor" data-cat="${escapeHtml(targetCat)}" data-preset-title="${escapeHtml(f.activityType)} Session">Create Review</button>
                  <button class="btn btn-outline btn-sm" data-action="delete-freestyle" data-id="${f.id}">✕</button>
                </div>
              </div>
            `;
          }).join("")}
        </div>
      `}
    </section>
  `;
}

// ============================================================================
// POINTS LEDGER
// ============================================================================
export function renderLedgerView(ctx) {
  const { state } = ctx;
  return `
    <section class="card">
      <div class="card-header">
        <div>
          <h3 class="card-title">Transparent Points Ledger</h3>
          <p class="card-subtitle">Every bonus, oversleep penalty, missed-alarm penalty, and reversal audit record</p>
        </div>
        <button class="btn btn-primary btn-sm" data-action="open-manual-ledger">+ Bonus / Adjustment</button>
      </div>
      ${state.ledgerEntries.length === 0 ? `<p class="text-sm muted">No manual adjustments or penalty ledger entries recorded yet.</p>` : `
        <div class="list-stack">
          ${state.ledgerEntries.map(e => {
            const sign = e.pointsDelta >= 0 ? "+" : "";
            return `
              <div class="list-row" style="flex-wrap:wrap;${e.isReversed ? "opacity:0.55;" : ""}">
                <div class="col" style="gap:2px;">
                  <div class="row-wrap">
                    <strong class="text-sm">${escapeHtml(e.reason)}</strong>
                    <span class="badge badge-muted">${escapeHtml(e.sourceType)}</span>
                    ${e.isReversed ? `<span class="badge badge-secondary">Reversed</span>` : ""}
                  </div>
                  <span class="text-xs muted">${e.dateIso}${e.blockIndex != null ? ` · Block ${e.blockIndex + 1}` : ""}</span>
                </div>
                <div class="row">
                  <strong class="font-display" style="color:${e.pointsDelta >= 0 ? "var(--emerald)" : "var(--danger)"};">${sign}${e.pointsDelta} pts</strong>
                  ${!e.isReversed && e.sourceType !== "REVERSAL" ? `<button class="btn btn-tonal btn-sm" data-action="reverse-ledger" data-id="${e.id}">Reverse</button>` : ""}
                </div>
              </div>
            `;
          }).join("")}
        </div>
      `}
    </section>
  `;
}

// ============================================================================
// RULEBOOK
// ============================================================================
export function renderRulebookView(ctx) {
  const s = ctx.state.settings;
  return `
    <section class="card">
      <h2 class="font-display" style="margin-bottom:8px;">LUMA Rulebook</h2>
      <p class="text-sm muted">Every calculation across Home, Calendar, Mascot, College, and Ledger runs on one deterministic offline rulebook.</p>
    </section>

    <div class="grid-2">
      <section class="card">
        <h3 class="card-title" style="margin-bottom:8px;">1. Eight 3-Hour Daily Blocks</h3>
        <p class="text-sm muted">Each day is divided into 8 equal 3-hour blocks (12AM–3AM through 9PM–12AM), capped at <strong>${s.blockMaxPoints} pts</strong> per block and floored at 0. Future blocks are always excluded from your daily average denominator.</p>
      </section>
      <section class="card">
        <h3 class="card-title" style="margin-bottom:8px;">2. Overlap Priority (Zero Double-Counting)</h3>
        <p class="text-sm muted">Every minute of the day is counted at most once using deterministic priority: <strong>Completed Task &gt; Elapsed Schedule &gt; Freestyle &gt; Sleep</strong>.</p>
      </section>
      <section class="card">
        <h3 class="card-title" style="margin-bottom:8px;">3. Fair Sleep & Oversleep Rules</h3>
        <p class="text-sm muted">Open sleep sessions are never penalized. Closed sessions above <strong>${TimeEngine.formatDuration(s.sleepMaxMinutes)}</strong> apply <strong>-${s.oversleepPointsPerExtraHour} pts/hr</strong> (capped at -${s.oversleepMaxDeduction}) using your chosen rounding rule, and edits automatically reverse old ledger penalties.</p>
      </section>
      <section class="card">
        <h3 class="card-title" style="margin-bottom:8px;">4. Alarm Grace Window</h3>
        <p class="text-sm muted">Dismissing within your <strong>${s.alarmGracePeriodMinutes}-minute</strong> grace window applies zero penalty. Missed-alarm deductions are always visible in the Ledger and refundable with one click.</p>
      </section>
      <section class="card">
        <h3 class="card-title" style="margin-bottom:8px;">5. Integer-Safe Attendance</h3>
        <p class="text-sm muted">Thresholds use exact integer arithmetic (<code>attended × 100 ≥ threshold × countableTotal</code>). Pending and future classes are never counted as absences.</p>
      </section>
      <section class="card">
        <h3 class="card-title" style="margin-bottom:8px;">6. GTU SPI, CPI & CGPA</h3>
        <p class="text-sm muted">Official Gujarat Technological University 10-point CBCS scale (AA=10 … DD=4, FF=0). <strong>SPI</strong> is credit-weighted per semester; <strong>CPI</strong> spans semesters 1..current; <strong>CGPA</strong> spans all semesters; GTU Equivalent <strong>% = (CGPA − 0.5) × 10</strong>.</p>
      </section>
    </div>
  `;
}

// ============================================================================
// SETTINGS HUB (Theme, 8 Palettes, Mascot Studio, Rules, Privacy, Backup, APK)
// ============================================================================
export function renderSettingsView(ctx) {
  const { state, config } = ctx;
  const s = state.settings;
  const previewExpr = s.mascotAutoExpression ? "NEUTRAL" : s.mascotManualExpression;

  return `
    <section class="card">
      <div class="card-header">
        <div>
          <h3 class="card-title">Appearance & Theme</h3>
          <p class="card-subtitle">Porcelain Light & OLED Obsidian Dark + all 8 LUMA Accent Palettes</p>
        </div>
      </div>
      <div class="row-wrap" style="margin-bottom:14px;">
        ${["SYSTEM", "LIGHT", "DARK"].map(m => `
          <button class="chip ${s.themeMode === m ? "active" : ""}" data-action="set-setting" data-key="themeMode" data-val="${m}">${m[0] + m.slice(1).toLowerCase()}</button>
        `).join("")}
      </div>
      <div class="grid-4" style="margin-bottom:16px;">
        ${ACCENT_PALETTES.map(p => `
          <button class="palette-swatch ${s.accentPalette === p.id ? "active" : ""}" data-action="set-setting" data-key="accentPalette" data-val="${p.id}">
            <div class="swatch-dots">${p.dots.map(d => `<span style="background:${d};"></span>`).join("")}</div>
            <span class="text-xs fw-700">${escapeHtml(p.label)}</span>
          </button>
        `).join("")}
      </div>
      <div class="grid-2">
        <div class="list-row">
          <div class="col" style="gap:2px;"><strong class="text-sm">24-Hour Time Format</strong><span class="text-xs muted">Switch between 12h AM/PM and 24h</span></div>
          <label class="switch"><input type="checkbox" ${s.use24HourFormat ? "checked" : ""} data-action="toggle-setting" data-key="use24HourFormat" /><span class="switch-slider"></span></label>
        </div>
        <div class="list-row">
          <div class="col" style="gap:2px;"><strong class="text-sm">Compact Dashboard</strong><span class="text-xs muted">Tighter card padding</span></div>
          <label class="switch"><input type="checkbox" ${s.compactDashboard ? "checked" : ""} data-action="toggle-setting" data-key="compactDashboard" /><span class="switch-slider"></span></label>
        </div>
        <div class="list-row">
          <div class="col" style="gap:2px;"><strong class="text-sm">Reduced Motion</strong><span class="text-xs muted">Disable spring transitions</span></div>
          <label class="switch"><input type="checkbox" ${s.reducedMotion ? "checked" : ""} data-action="toggle-setting" data-key="reducedMotion" /><span class="switch-slider"></span></label>
        </div>
        <div class="list-row">
          <div class="col" style="gap:2px;"><strong class="text-sm">Font Scale</strong><span class="text-xs muted">Small / Medium / Large</span></div>
          <select class="select" style="width:auto;" data-action="select-setting" data-key="fontScale">
            <option value="SMALL" ${s.fontScale === "SMALL" ? "selected" : ""}>Small</option>
            <option value="MEDIUM" ${s.fontScale === "MEDIUM" ? "selected" : ""}>Medium</option>
            <option value="LARGE" ${s.fontScale === "LARGE" ? "selected" : ""}>Large</option>
          </select>
        </div>
      </div>
    </section>

    <section class="card">
      <div class="card-header">
        <div>
          <h3 class="card-title">Companion Studio</h3>
          <p class="card-subtitle">Pick your sculpted non-living companion & preview all 15 realistic expressions</p>
        </div>
      </div>
      <div class="grid-3" style="margin-bottom:14px;">
        ${MASCOT_COMPANIONS.map(c => `
          <button class="palette-swatch ${s.selectedMascotId === c.id ? "active" : ""}" style="flex-direction:column;align-items:center;text-align:center;padding:14px;" data-action="set-setting" data-key="selectedMascotId" data-val="${c.id}">
            <canvas class="mascot-canvas" data-mascot-canvas data-mascot-id="${c.id}" data-expression="${previewExpr}" data-size="76" data-interactive="false"></canvas>
            <strong class="text-sm">${escapeHtml(c.name)}</strong>
            <span class="text-xs muted">${escapeHtml(c.archetype)}</span>
          </button>
        `).join("")}
      </div>
      <div class="list-row" style="margin-bottom:10px;">
        <div class="col" style="gap:2px;"><strong class="text-sm">Automatic Mood Engine</strong><span class="text-xs muted">Reacts to score, sleep, deadlines, and freestyle</span></div>
        <label class="switch"><input type="checkbox" ${s.mascotAutoExpression ? "checked" : ""} data-action="toggle-setting" data-key="mascotAutoExpression" /><span class="switch-slider"></span></label>
      </div>
      <div class="col" style="gap:8px;">
        <span class="text-xs muted fw-700">Expression Preview / Manual Mood (tap any expression to preview or lock):</span>
        <div class="chip-row">
          ${MASCOT_EXPRESSIONS.map(ex => `
            <button class="chip ${!s.mascotAutoExpression && s.mascotManualExpression === ex.id ? "active" : ""}" data-action="set-manual-expression" data-expr="${ex.id}">${escapeHtml(ex.label)}</button>
          `).join("")}
        </div>
      </div>
    </section>

    <section class="card">
      <div class="card-header"><h3 class="card-title">Scoring, Sleep & Alarm Rules</h3></div>
      <div class="grid-2">
        <div class="field"><label>Max Sleep Before Penalty (minutes)</label><input type="number" class="input" min="240" max="720" step="15" value="${s.sleepMaxMinutes}" data-action="num-setting" data-key="sleepMaxMinutes" /></div>
        <div class="field"><label>Oversleep Penalty (pts / extra hour)</label><input type="number" class="input" min="0" max="20" step="0.5" value="${s.oversleepPointsPerExtraHour}" data-action="num-setting" data-key="oversleepPointsPerExtraHour" /></div>
        <div class="field"><label>Oversleep Rounding Policy</label>
          <select class="select" data-action="select-setting" data-key="oversleepRounding">
            <option value="COMPLETED_HOURS" ${s.oversleepRounding === "COMPLETED_HOURS" ? "selected" : ""}>Completed extra hours only</option>
            <option value="HALF_HOURS" ${s.oversleepRounding === "HALF_HOURS" ? "selected" : ""}>Completed half-hours</option>
            <option value="EXACT_PROPORTIONAL" ${s.oversleepRounding === "EXACT_PROPORTIONAL" ? "selected" : ""}>Proportional by minute</option>
          </select>
        </div>
        <div class="field"><label>Alarm Grace Window (minutes)</label><input type="number" class="input" min="1" max="30" value="${s.alarmGracePeriodMinutes}" data-action="num-setting" data-key="alarmGracePeriodMinutes" /></div>
        <div class="field"><label>Missed Alarm Penalty (pts)</label><input type="number" class="input" min="0" max="25" step="0.5" value="${s.missedAlarmPoints}" data-action="num-setting" data-key="missedAlarmPoints" /></div>
        <div class="field"><label>Deadline Warning Window (days)</label><input type="number" class="input" min="1" max="14" value="${s.mascotDeadlineWindowDays}" data-action="num-setting" data-key="mascotDeadlineWindowDays" /></div>
      </div>
    </section>

    <section class="card">
      <div class="card-header"><h3 class="card-title">Modules & Navigation</h3></div>
      <div class="grid-2">
        ${[
          ["collegeModuleEnabled", "College Module", "Subjects, timetable, attendance, GTU results"],
          ["scoringModuleEnabled", "8-Block Scoring Engine", "Daily & monthly rhythm gauges"],
          ["mascotModuleEnabled", "Companion Widget", "Interactive companion on Home"],
          ["freestyleModuleEnabled", "Freestyle Focus", "Live focus timer & logs"],
          ["diaryModuleEnabled", "Private Diary", "Personal journal inside Journal"],
          ["reviewsModuleEnabled", "Media & Topic Reviews", "Movies, Series, Books, Exams"]
        ].map(([key, title, desc]) => `
          <div class="list-row">
            <div class="col" style="gap:2px;"><strong class="text-sm">${title}</strong><span class="text-xs muted">${desc}</span></div>
            <label class="switch"><input type="checkbox" ${s[key] ? "checked" : ""} data-action="toggle-setting" data-key="${key}" /><span class="switch-slider"></span></label>
          </div>
        `).join("")}
      </div>
    </section>

    <section class="card">
      <div class="card-header"><h3 class="card-title">Privacy Lock, Local Data & Android App</h3></div>
      <div class="list-stack">
        <div class="list-row" style="flex-wrap:wrap;">
          <div class="col" style="gap:2px;"><strong class="text-sm">Private Diary PIN Lock</strong><span class="text-xs muted">${s.journalLockEnabled ? "Enabled locally in this browser" : "Optional 4–8 digit local PIN lock"}</span></div>
          <div class="row">
            <button class="btn btn-tonal btn-sm" data-action="open-pin-setup">${s.journalLockEnabled ? "Change PIN" : "Set PIN"}</button>
            ${s.journalLockEnabled ? `<button class="btn btn-danger btn-sm" data-action="disable-diary-pin">Disable</button>` : ""}
          </div>
        </div>
        <div class="list-row" style="flex-wrap:wrap;">
          <div class="col" style="gap:2px;"><strong class="text-sm">Local JSON Backup & Restore</strong><span class="text-xs muted">Web data stays strictly in your browser (independent from Android)</span></div>
          <div class="row-wrap">
            <button class="btn btn-secondary btn-sm" data-action="export-backup">Export JSON</button>
            <label class="btn btn-tonal btn-sm" style="cursor:pointer;">
              Import JSON
              <input type="file" accept=".json" data-action="import-backup" style="display:none;" />
            </label>
            <button class="btn btn-danger btn-sm" data-action="clear-all-data">Reset All Data</button>
          </div>
        </div>
        <div class="list-row" style="flex-wrap:wrap;">
          <div class="col" style="gap:2px;">
            <strong class="text-sm">LUMA for Android</strong>
            <span class="text-xs muted">${config.ANDROID_APK_RELEASE_URL ? "Direct APK download configured" : "Configure ANDROID_APK_RELEASE_URL in docs/config.js"}</span>
          </div>
          <button class="btn btn-android btn-sm" data-action="download-android">Download LUMA for Android</button>
        </div>
      </div>
    </section>
  `;
}
