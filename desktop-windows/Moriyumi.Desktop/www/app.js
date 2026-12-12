(() => {
  "use strict";

  // ===== C# WebView2 Native RPC Bridge (graceful localStorage fallback if previewed in browser) =====
  const pendingRpc = new Map();
  let rpcSeq = 1;
  const hasWebViewBridge = !!(window.chrome && window.chrome.webview);

  if (hasWebViewBridge) {
    window.chrome.webview.addEventListener("message", (event) => {
      const msg = typeof event.data === "string" ? JSON.parse(event.data) : event.data;
      if (!msg || !msg.id) return;
      const entry = pendingRpc.get(msg.id);
      if (!entry) return;
      pendingRpc.delete(msg.id);
      if (msg.ok) entry.resolve(msg.data);
      else entry.reject(new Error(msg.error || "خطأ غير متوقع"));
    });
  }

  function invokeHost(action, payload = {}) {
    if (!hasWebViewBridge) {
      return Promise.resolve(localFallback(action, payload));
    }
    return new Promise((resolve, reject) => {
      const id = "rpc-" + (rpcSeq++);
      pendingRpc.set(id, { resolve, reject });
      window.chrome.webview.postMessage({ id, action, payload });
    });
  }

  function localFallback(action, payload) {
    const raw = localStorage.getItem("moriyumi_win_fallback");
    const vault = raw ? JSON.parse(raw) : { version: 6, settings: { themeMode: "MORI_GLASS", vaultName: "خزنة موريومي", quietAchievements: true }, notes: [], folders: [], tags: [], diagrams: [], gamification: { dailyWordGoal: 500, unlockedMilestones: [], dailyWordsHistory: {} } };
    if (action === "loadVault") return { vault, milestones: [], vaultDir: "localStorage" };
    if (action === "saveVault") { localStorage.setItem("moriyumi_win_fallback", JSON.stringify(payload)); return { saved: true, milestones: [] }; }
    return { cancelled: true };
  }

  // ===== App State =====
  let vault = null;
  let milestones = [];
  let integrationStatus = null;
  let currentView = "notes";
  let selectedFolderId = null;
  let selectedNoteId = null;
  let isReadingMode = false;
  let searchQuery = "";
  let saveTimer = null;
  let lastSavedWordCount = 0;

  // Idea Forest Studio state
  let selectedTreeId = null;
  let selectedTreeNodeId = null;
  let isDragPlaceMode = false;
  let forestDragNodeId = null;
  let forestDragPos = null;
  let forestHits = [];
  let forestSphereYaw = 0.45;
  let forestSpherePitch = -0.2;
  let forestImageCache = new Map();

  // 3D Planet state
  let planetYaw = 0.3;
  let planetPitch = -0.18;
  let planetDragging = false;
  let planetLastX = 0;
  let planetLastY = 0;
  let planetLockedNoteId = null;
  let planetHits = [];

  // Focus Timer state
  let focusTotalSec = 25 * 60;
  let focusRemainingSec = 25 * 60;
  let focusRunning = false;
  let focusInterval = null;

  const THEME_ORDER = ["MORI_GLASS", "DARK", "OBSIDIAN_VIOLET", "LIGHT", "AMOLED"];
  const THEME_LABELS = {
    MORI_GLASS: "🧊 موري غلاس",
    DARK: "🕯️ حبر العنبر",
    OBSIDIAN_VIOLET: "💜 أوبسيديان",
    LIGHT: "📄 ورقي",
    AMOLED: "🌑 AMOLED",
  };
  const NODE_PALETTE = ["#7BE3FF", "#F5C469", "#66E6B0", "#A882FF", "#FF8EA1", "#60A5FA", "#34D399"];
  const FOLDER_SWATCHES = ["#7BE3FF", "#F5C469", "#A882FF", "#66E6B0", "#FF8EA1", "#60A5FA"];

  const $ = (id) => document.getElementById(id);

  function uuid(prefix) {
    return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;
  }

  function countWords(text) {
    const clean = (text || "").trim();
    if (!clean) return 0;
    return clean.split(/\s+/).filter(Boolean).length;
  }

  function deriveTitle(note) {
    const t = (note.title || "").trim();
    if (t) return t;
    const first = (note.content || "").split("\n").map((l) => l.trim().replace(/^[#>*\-\s]+/, "")).find(Boolean);
    return first ? first.slice(0, 64) : "ملاحظة جديدة";
  }

  function extractWikiLinks(text) {
    const out = [];
    const rx = /\[\[([^\]\n]+)\]\]/g;
    let m;
    while ((m = rx.exec(text || "")) !== null) {
      out.push(m[1].split("|")[0].trim());
    }
    return out;
  }

  function toast(msg) {
    const el = $("toast");
    el.textContent = msg;
    el.classList.remove("hidden");
    clearTimeout(el._t);
    el._t = setTimeout(() => el.classList.add("hidden"), 2600);
  }

  function escapeHtml(s) {
    return (s || "").replace(/[&<>"']/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;" }[ch]));
  }

  // ===== Persistence =====
  async function persistVault(showBadge = true) {
    if (!vault) return;
    const res = await invokeHost("saveVault", vault);
    if (res && Array.isArray(res.milestones)) milestones = res.milestones;
    if (showBadge) {
      const b = $("save-status-badge");
      if (b) b.textContent = "✓ محفوظ تلقائياً";
    }
    refreshSidebarCounters();
  }

  function scheduleAutoSave() {
    const b = $("save-status-badge");
    if (b) b.textContent = "جارٍ الحفظ...";
    clearTimeout(saveTimer);
    saveTimer = setTimeout(async () => {
      const note = getActiveNote();
      if (note) {
        const wc = countWords(note.title + " " + note.content);
        const delta = Math.max(0, wc - lastSavedWordCount);
        lastSavedWordCount = wc;
        await persistVault(true);
        if (delta > 0) {
          const r = await invokeHost("recordWords", { delta });
          if (r && r.gamification) {
            vault.gamification = r.gamification;
            milestones = r.milestones || milestones;
            refreshSidebarCounters();
            if (r.unlockedMilestone && !vault.settings.quietAchievements) {
              toast(`🏆 إنجاز جديد: ${r.unlockedMilestone.titleAr}`);
            }
          }
        }
      } else {
        await persistVault(true);
      }
    }, 500);
  }

  function activeNotes() {
    return (vault?.notes || []).filter((n) => !n.isTrashed);
  }

  function getActiveNote() {
    return activeNotes().find((n) => n.id === selectedNoteId) || null;
  }

  // ===== Theme =====
  function applyTheme(mode) {
    const safe = THEME_ORDER.includes(mode) ? mode : "MORI_GLASS";
    document.documentElement.setAttribute("data-theme", safe);
    if (vault) vault.settings.themeMode = safe;
    $("btn-cycle-theme").textContent = THEME_LABELS[safe] || "🧊 موري غلاس";
    document.querySelectorAll("[data-theme-choice]").forEach((b) => {
      b.classList.toggle("active", b.getAttribute("data-theme-choice") === safe);
    });
  }

  // ===== Navigation =====
  function switchView(viewName) {
    currentView = viewName;
    document.querySelectorAll(".view").forEach((v) => v.classList.remove("active"));
    const target = $(`view-${viewName}`);
    if (target) target.classList.add("active");
    document.querySelectorAll(".nav-item[data-view]").forEach((b) => {
      b.classList.toggle("active", b.getAttribute("data-view") === viewName);
    });

    if (viewName === "forest") renderForestView();
    if (viewName === "planet") renderPlanetView();
    if (viewName === "achievements") {
      if (vault.gamification.unseenAchievementsCount > 0) {
        vault.gamification.unseenAchievementsCount = 0;
        persistVault(false);
      }
      renderAchievementsView();
    }
    if (viewName === "trash") renderTrashView();
    if (viewName === "settings") renderSettingsView();
    if (viewName === "focus") renderFocusView();
  }

  // ===== Sidebar & Folders =====
  function refreshSidebarCounters() {
    if (!vault) return;
    const notes = activeNotes();
    const trashed = vault.notes.filter((n) => n.isTrashed);
    const totalWords = notes.reduce((s, n) => s + countWords(n.content), 0);
    const trees = evaluateAllTrees();

    $("sidebar-vault-name").textContent = vault.settings.vaultName || "خزنة موريومي";
    $("stat-notes").textContent = String(notes.length);
    $("stat-words").textContent = String(totalWords);
    $("stat-streak").textContent = String(vault.gamification.currentStreak || 0);
    $("badge-notes-count").textContent = String(notes.length);
    $("badge-trees-count").textContent = String(trees.length);
    $("badge-trash-count").textContent = String(trashed.length);

    const unseen = vault.gamification.unseenAchievementsCount || 0;
    const ub = $("badge-unseen-ach");
    ub.textContent = `+${unseen}`;
    ub.classList.toggle("hidden", unseen <= 0);

    // Sidebar folder items
    const sList = $("sidebar-folders-list");
    sList.innerHTML = "";
    const allBtn = document.createElement("button");
    allBtn.type = "button";
    allBtn.className = "nav-item" + (selectedFolderId === null && currentView === "notes" ? " active" : "");
    allBtn.innerHTML = `<span class="nav-ico">📚</span><span>الكل</span><span class="nav-badge">${notes.length}</span>`;
    allBtn.onclick = () => { selectedFolderId = null; switchView("notes"); renderNotesWorkspace(); };
    sList.appendChild(allBtn);

    vault.folders.forEach((f) => {
      const cnt = notes.filter((n) => n.folderId === f.id).length;
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "nav-item" + (selectedFolderId === f.id ? " active" : "");
      btn.innerHTML = `<span class="folder-dot" style="background:${f.colorHex || "#7BE3FF"}"></span><span>${escapeHtml(f.name)}</span><span class="nav-badge">${cnt}</span>`;
      btn.onclick = () => { selectedFolderId = selectedFolderId === f.id ? null : f.id; switchView("notes"); renderNotesWorkspace(); };
      btn.oncontextmenu = (ev) => { ev.preventDefault(); openFolderManageModal(f); };
      sList.appendChild(btn);
    });
  }

  // ===== Notes & First-Class Folder Rail =====
  function renderNotesWorkspace() {
    if (!vault) return;
    const notes = activeNotes();
    const folderById = new Map(vault.folders.map((f) => [f.id, f]));

    const activeFld = selectedFolderId ? folderById.get(selectedFolderId) : null;
    $("active-folder-heading").textContent = activeFld ? activeFld.name : (vault.settings.vaultName || "كل الملاحظات");

    // Folder rail on Home
    const rail = $("home-folder-rail");
    rail.innerHTML = "";
    const mkPill = (label, active, dotColor, onClick) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = "folder-pill" + (active ? " active" : "");
      b.innerHTML = (dotColor ? `<span class="folder-dot" style="background:${dotColor}"></span>` : "") + `<span>${escapeHtml(label)}</span>`;
      b.onclick = onClick;
      return b;
    };
    rail.appendChild(mkPill(`الكل (${notes.length})`, selectedFolderId === null, null, () => {
      selectedFolderId = null;
      renderNotesWorkspace();
      refreshSidebarCounters();
    }));
    vault.folders.forEach((f) => {
      const cnt = notes.filter((n) => n.folderId === f.id).length;
      const pill = mkPill(`${f.name} (${cnt})`, selectedFolderId === f.id, f.colorHex, () => {
        selectedFolderId = selectedFolderId === f.id ? null : f.id;
        renderNotesWorkspace();
        refreshSidebarCounters();
      });
      pill.oncontextmenu = (e) => { e.preventDefault(); openFolderManageModal(f); };
      rail.appendChild(pill);
    });
    rail.appendChild(mkPill("+ مجلد", false, null, () => openCreateFolderModal()));

    // Filter notes
    const q = searchQuery.trim().toLowerCase();
    const filtered = notes.filter((n) => {
      if (selectedFolderId && n.folderId !== selectedFolderId) return false;
      if (q && !(n.title || "").toLowerCase().includes(q) && !(n.content || "").toLowerCase().includes(q)) return false;
      return true;
    }).sort((a, b) => (b.isPinned ? 1 : 0) - (a.isPinned ? 1 : 0) || (b.updatedAtMs || 0) - (a.updatedAtMs || 0));

    $("filtered-count-label").textContent = `${filtered.length} ملاحظة`;

    const feed = $("notes-feed");
    feed.innerHTML = "";
    if (filtered.length === 0) {
      feed.innerHTML = `<div class="muted small-txt" style="text-align:center;padding:24px 8px;">لا توجد ملاحظات هنا بعد — اضغط «+» للكتابة فوراً</div>`;
    } else {
      filtered.forEach((n) => {
        const fld = n.folderId ? folderById.get(n.folderId) : null;
        const card = document.createElement("div");
        card.className = "note-card" + (n.id === selectedNoteId ? " active" : "");
        const excerpt = (n.content || "").replace(/[#>*`]/g, "").trim().slice(0, 110);
        const wc = countWords(n.content);
        card.innerHTML = `
          <div class="note-card-top">
            <div class="note-card-title">${n.isPinned ? "📌 " : ""}${escapeHtml(deriveTitle(n))}</div>
            <div class="pill-group" style="gap:3px;">
              <button class="tiny-action btn-card-folder" title="نقل لمجلد" type="button">📁</button>
              <button class="tiny-action btn-card-del" title="حذف" type="button" style="color:var(--danger);">🗑️</button>
            </div>
          </div>
          ${excerpt ? `<div class="note-card-excerpt">${escapeHtml(excerpt)}</div>` : ""}
          <div class="note-card-tags">
            ${fld ? `<span class="mini-chip" style="color:${fld.colorHex};background:${fld.colorHex}26">${escapeHtml(fld.name)}</span>` : ""}
            ${n.treeId ? `<span class="mini-chip">🌳 شجرة</span>` : ""}
            <span class="muted" style="font-size:10.5px;">${wc} كلمة</span>
          </div>
        `;
        card.onclick = (ev) => {
          if (ev.target.closest(".btn-card-folder")) { openMoveNoteFolderModal(n); return; }
          if (ev.target.closest(".btn-card-del")) { confirmTrashNote(n); return; }
          openNoteInEditor(n.id);
        };
        feed.appendChild(card);
      });
    }

    renderActiveEditor();
  }

  function openNoteInEditor(noteId) {
    selectedNoteId = noteId;
    isReadingMode = false;
    switchView("notes");
    renderNotesWorkspace();
    const note = getActiveNote();
    if (note) {
      lastSavedWordCount = countWords(note.title + " " + note.content);
      $("editor-body-input").focus();
    }
  }

  function renderActiveEditor() {
    const note = getActiveNote();
    const emptyEl = $("editor-empty-state");
    const activeEl = $("editor-active-wrap");
    if (!note) {
      emptyEl.classList.remove("hidden");
      activeEl.classList.add("hidden");
      return;
    }
    emptyEl.classList.add("hidden");
    activeEl.classList.remove("hidden");

    const titleEl = $("editor-title-input");
    const bodyEl = $("editor-body-input");
    if (titleEl.value !== (note.title || "")) titleEl.value = note.title || "";
    if (bodyEl.value !== (note.content || "")) bodyEl.value = note.content || "";

    // True context-aware Ghost Placeholder (disappears on first keystroke!)
    if (note.parentNoteId) {
      bodyEl.placeholder = "اكتب تفاصيل هذا الغصن المتفرّع هنا...";
    } else if (note.treeId) {
      bodyEl.placeholder = "ابدأ بكتابة جذور هذه الفكرة هنا حبة بحبة...";
    } else if ((note.title || "").startsWith("يوميات ")) {
      bodyEl.placeholder = "دوّن يومك وأفكارك بحرية هنا...";
    } else {
      bodyEl.placeholder = "اكتب بحرية هنا... (يدعم [[الروابط المعرفية]] و #الوسوم)";
    }

    // Parent branch clickable glass chip
    const pRow = $("editor-parent-chip-row");
    const parentNote = note.parentNoteId ? activeNotes().find((x) => x.id === note.parentNoteId) : null;
    if (parentNote) {
      pRow.classList.remove("hidden");
      const pBtn = $("btn-jump-parent-note");
      pBtn.textContent = `🌿 متفرّع من: ${deriveTitle(parentNote)}`;
      pBtn.onclick = () => openNoteInEditor(parentNote.id);
    } else {
      pRow.classList.add("hidden");
    }

    const fld = vault.folders.find((f) => f.id === note.folderId);
    $("btn-editor-folder").textContent = fld ? `📁 ${fld.name}` : "📁 بدون مجلد";
    $("btn-editor-pin").style.borderColor = note.isPinned ? "var(--primary)" : "";
    $("btn-editor-fav").style.borderColor = note.isFavorite ? "var(--secondary)" : "";
    $("btn-toggle-reading").textContent = isReadingMode ? "✏️ تحرير" : "👁️ قراءة";

    const readEl = $("editor-reading-view");
    if (isReadingMode) {
      bodyEl.classList.add("hidden");
      readEl.classList.remove("hidden");
      renderReadingHtml(note.content || "", readEl);
    } else {
      readEl.classList.add("hidden");
      bodyEl.classList.remove("hidden");
    }

    updateEditorMetrics(note);
  }

  function renderReadingHtml(content, container) {
    const lines = content.split("\n");
    container.innerHTML = lines.map((line) => {
      let safe = escapeHtml(line);
      safe = safe.replace(/\[\[([^\]\n]+)\]\]/g, (_, inner) => {
        const target = inner.split("|")[0].trim();
        const label = (inner.split("|")[1] || target).trim();
        return `<span class="wiki-link-pill" data-wiki="${escapeHtml(target)}">${escapeHtml(label)}</span>`;
      });
      if (line.startsWith("### ")) return `<h4>${safe.slice(4)}</h4>`;
      if (line.startsWith("## ")) return `<h3>${safe.slice(3)}</h3>`;
      if (line.startsWith("# ")) return `<h2>${safe.slice(2)}</h2>`;
      if (line.trim() === "") return `<br/>`;
      return `<p style="margin:0 0 8px;">${safe}</p>`;
    }).join("");

    container.querySelectorAll("[data-wiki]").forEach((el) => {
      el.onclick = () => {
        const targetTitle = el.getAttribute("data-wiki");
        const found = activeNotes().find((n) => deriveTitle(n).toLowerCase() === targetTitle.toLowerCase());
        if (found) openNoteInEditor(found.id);
        else createNewNote(targetTitle, selectedFolderId);
      };
    });
  }

  function updateEditorMetrics(note) {
    const wc = countWords(note.content);
    const mins = Math.max(1, Math.ceil(wc / 180));
    const links = extractWikiLinks(note.content).length;
    $("editor-word-count").textContent = `${wc} كلمة`;
    $("editor-read-time").textContent = `${mins} د قراءة`;
    $("editor-links-count").textContent = `${links} رابط`;
  }

  function createNewNote(initialTitle = "", folderId = selectedFolderId) {
    const now = Date.now();
    const note = {
      id: uuid("note"),
      title: initialTitle,
      content: "", // True Ghost Placeholder — ZERO prefilled text!
      folderId: folderId || null,
      tagIds: [],
      isFavorite: false,
      isPinned: false,
      isTrashed: false,
      timeSpentSec: 0,
      attachments: [],
      createdAtMs: now,
      updatedAtMs: now,
      treeId: null,
      parentNoteId: null,
      treeWordGoal: 500,
      treeVisualStyle: "ORGANIC_TREE",
      treeNodeSlot: -1,
      treeNodePosX: null,
      treeNodePosY: null,
      treeNodeImageUri: null,
    };
    vault.notes.unshift(note);
    persistVault(false);
    openNoteInEditor(note.id);
    return note;
  }

  function openDailyNote() {
    const today = new Date().toISOString().slice(0, 10);
    const title = `يوميات ${today}`;
    const existing = activeNotes().find((n) => (n.title || "").trim() === title);
    if (existing) { openNoteInEditor(existing.id); return; }
    createNewNote(title, selectedFolderId);
  }

  function confirmTrashNote(note) {
    openModal(
      "تأكيد حذف الملاحظة",
      `<p class="muted">هل تريد نقل «${escapeHtml(deriveTitle(note))}» إلى سلة المحذوفات؟ يمكنك استعادتها لاحقاً.</p>`,
      [
        { label: "إلغاء", cls: "btn-glass", onClick: closeModal },
        {
          label: "حذف",
          cls: "btn-primary",
          style: "background:var(--danger);color:#fff;",
          onClick: () => {
            note.isTrashed = true;
            note.trashedAtMs = Date.now();
            if (selectedNoteId === note.id) selectedNoteId = activeNotes()[0]?.id || null;
            persistVault(false);
            renderNotesWorkspace();
            closeModal();
            toast("تم نقل الملاحظة إلى سلة المحذوفات");
          },
        },
      ]
    );
  }

  // ===== Folder Modals =====
  function openCreateFolderModal() {
    let chosenColor = FOLDER_SWATCHES[0];
    openModal(
      "إنشاء مجلد جديد",
      `<input id="m-fld-name" class="glass-input" type="text" placeholder="اسم المجلد (مثلاً: الرواية، الدراسة، العمل)..." />
       <div id="m-fld-colors" class="pill-group" style="margin-top:8px;"></div>`,
      [
        { label: "إلغاء", cls: "btn-glass", onClick: closeModal },
        {
          label: "إنشاء",
          cls: "btn-primary",
          onClick: () => {
            const name = ($("m-fld-name").value || "").trim();
            if (!name) return;
            vault.folders.push({ id: uuid("folder"), name, colorHex: chosenColor, createdAtMs: Date.now() });
            persistVault(false);
            renderNotesWorkspace();
            closeModal();
            toast(`تم إنشاء مجلد «${name}»`);
          },
        },
      ]
    );
    const row = $("m-fld-colors");
    FOLDER_SWATCHES.forEach((hex, idx) => {
      const sw = document.createElement("button");
      sw.type = "button";
      sw.style.cssText = `width:26px;height:26px;border-radius:50%;background:${hex};border:${idx === 0 ? "2.5px solid #fff" : "1px solid transparent"};cursor:pointer;`;
      sw.onclick = () => {
        chosenColor = hex;
        Array.from(row.children).forEach((c) => (c.style.border = "1px solid transparent"));
        sw.style.border = "2.5px solid #fff";
      };
      row.appendChild(sw);
    });
    $("m-fld-name").focus();
  }

  function openFolderManageModal(folder) {
    openModal(
      `إدارة المجلد: ${folder.name}`,
      `<input id="m-rename-fld" class="glass-input" type="text" value="${escapeHtml(folder.name)}" />
       <p class="muted small-txt">حذف المجلد لا يحذف الملاحظات — تبقى محفوظة بأمان داخل «الكل».</p>`,
      [
        {
          label: "حذف المجلد",
          cls: "btn-glass danger",
          onClick: async () => {
            if (selectedFolderId === folder.id) selectedFolderId = null;
            const snap = await invokeHost("deleteFolder", { folderId: folder.id });
            if (snap && snap.vault) vault = snap.vault;
            else {
              vault.folders = vault.folders.filter((x) => x.id !== folder.id);
              vault.notes.forEach((n) => { if (n.folderId === folder.id) n.folderId = null; });
            }
            refreshSidebarCounters();
            renderNotesWorkspace();
            closeModal();
            toast("تم حذف المجلد مع الحفاظ على الملاحظات");
          },
        },
        { label: "إلغاء", cls: "btn-glass", onClick: closeModal },
        {
          label: "حفظ الاسم",
          cls: "btn-primary",
          onClick: () => {
            const next = ($("m-rename-fld").value || "").trim();
            if (!next) return;
            folder.name = next;
            persistVault(false);
            renderNotesWorkspace();
            closeModal();
            toast("تم تحديث اسم المجلد");
          },
        },
      ]
    );
  }

  function openMoveNoteFolderModal(note) {
    const itemsHtml = [
      `<button type="button" class="nav-item ${!note.folderId ? "active" : ""}" data-move-fld="">📚 بدون مجلد (الكل)</button>`,
      ...vault.folders.map((f) => `<button type="button" class="nav-item ${note.folderId === f.id ? "active" : ""}" data-move-fld="${f.id}"><span class="folder-dot" style="background:${f.colorHex}"></span><span>${escapeHtml(f.name)}</span></button>`),
    ].join("");
    openModal("نقل الملاحظة إلى مجلد", `<div class="folders-stack">${itemsHtml}</div>`, [
      { label: "+ مجلد جديد", cls: "btn-glass", onClick: () => { closeModal(); openCreateFolderModal(); } },
      { label: "إغلاق", cls: "btn-glass", onClick: closeModal },
    ]);
    $("modal-body").querySelectorAll("[data-move-fld]").forEach((btn) => {
      btn.onclick = () => {
        const fid = btn.getAttribute("data-move-fld") || null;
        note.folderId = fid;
        note.updatedAtMs = Date.now();
        persistVault(false);
        renderNotesWorkspace();
        closeModal();
        toast("تم تصنيف الملاحظة بنجاح");
      };
    });
  }

  // ===== IDEA FOREST STUDIO v6 (Multi-Tree, 4 Visual Shapes, Drag Placement, Node Images) =====
  function evaluateAllTrees() {
    const active = activeNotes().filter((n) => n.treeId);
    const groups = new Map();
    active.forEach((n) => {
      if (!groups.has(n.treeId)) groups.set(n.treeId, []);
      groups.get(n.treeId).push(n);
    });
    const list = [];
    groups.forEach((members, treeId) => {
      const root = members.find((m) => !m.parentNoteId) || members[0];
      if (!root) return;
      const byParent = new Map();
      members.forEach((m) => {
        const p = m.id === root.id ? null : (m.parentNoteId || root.id);
        if (!byParent.has(p)) byParent.set(p, []);
        byParent.get(p).push(m);
      });
      const depthMap = new Map([[root.id, 0]]);
      const q = [root.id];
      while (q.length) {
        const cur = q.shift();
        const d = depthMap.get(cur);
        (byParent.get(cur) || []).forEach((ch) => {
          if (!depthMap.has(ch.id)) {
            depthMap.set(ch.id, d + 1);
            q.push(ch.id);
          }
        });
      }
      const nodes = members.map((m) => ({
        note: m,
        noteId: m.id,
        title: deriveTitle(m),
        parentNoteId: m.id === root.id ? null : (m.parentNoteId || root.id),
        depth: depthMap.get(m.id) ?? 1,
        words: countWords(m.content),
        slotIndex: m.treeNodeSlot ?? -1,
        posX: m.treeNodePosX,
        posY: m.treeNodePosY,
        imageUri: m.treeNodeImageUri,
      })).sort((a, b) => a.depth - b.depth || (a.slotIndex >= 0 ? a.slotIndex : 999) - (b.slotIndex >= 0 ? b.slotIndex : 999));

      const rootWords = nodes.find((n) => n.noteId === root.id)?.words || 0;
      const totalWords = nodes.reduce((s, n) => s + n.words, 0);
      const primaryCount = nodes.filter((n) => n.depth === 1).length;
      const goal = Math.max(500, root.treeWordGoal || 500);
      let stage = "🌱 بذرة فكرة";
      let hint = `اكتب في البذرة الأساسية لتنبت شتلة، أو فرّع أغصانك مباشرة (${totalWords}/${goal} كلمة).`;
      if (totalWords >= 1000 && primaryCount >= 2) { stage = "🏆 إزهار ذهبي"; hint = "شجرة أسطورية مكتملة!"; }
      else if (totalWords >= goal && primaryCount >= 2) { stage = "🌸 إزهار فضّي"; hint = "شجرة مزهرة مكتملة — واصل إلى 1,000 كلمة للإزهار الذهبي!"; }
      else if (primaryCount >= 2) { stage = "🌳 شجرة نامية"; hint = `تبقّى ${Math.max(0, goal - totalWords)} كلمة للإزهار الكامل.`; }
      else if (rootWords >= 120) { stage = "🌿 شتلة"; hint = "فرّع غصنين رئيسيين لتتحول الشتلة إلى شجرة مورقة."; }

      list.push({
        treeId,
        rootNoteId: root.id,
        rootTitle: deriveTitle(root),
        visualStyle: root.treeVisualStyle || "ORGANIC_TREE",
        goal,
        totalWords,
        progress: Math.min(1, Math.max(0.12, totalWords / goal)),
        stage,
        hint,
        nodes,
      });
    });
    return list;
  }

  function renderForestView() {
    const trees = evaluateAllTrees();
    const switcher = $("forest-tree-switcher");
    switcher.innerHTML = "";

    if (trees.length === 0) {
      $("forest-empty").classList.remove("hidden");
      $("forest-workspace").classList.add("hidden");
      return;
    }
    $("forest-empty").classList.add("hidden");
    $("forest-workspace").classList.remove("hidden");

    if (!selectedTreeId || !trees.some((t) => t.treeId === selectedTreeId)) {
      selectedTreeId = trees[0].treeId;
    }
    const activeTree = trees.find((t) => t.treeId === selectedTreeId) || trees[0];
    if (!selectedTreeNodeId || !activeTree.nodes.some((n) => n.noteId === selectedTreeNodeId)) {
      selectedTreeNodeId = activeTree.rootNoteId;
    }

    const styleEmoji = { ORGANIC_TREE: "🌳", PIE_SUNBURST: "🥧", INVERTED_PYRAMID: "🔻", SPHERE_3D: "🌐" };
    trees.forEach((t) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = "folder-pill" + (t.treeId === activeTree.treeId ? " active" : "");
      b.textContent = `${styleEmoji[t.visualStyle] || "🌳"} ${t.rootTitle} (${t.nodes.length})`;
      b.onclick = () => { selectedTreeId = t.treeId; selectedTreeNodeId = t.rootNoteId; renderForestView(); };
      switcher.appendChild(b);
    });
    const addB = document.createElement("button");
    addB.type = "button";
    addB.className = "folder-pill";
    addB.textContent = "+ شجرة جديدة";
    addB.onclick = openPlantTreeModal;
    switcher.appendChild(addB);

    document.querySelectorAll("#forest-shape-pills [data-shape]").forEach((btn) => {
      btn.classList.toggle("active", btn.getAttribute("data-shape") === activeTree.visualStyle);
    });
    $("btn-toggle-drag-place").classList.toggle("active", isDragPlaceMode);

    $("forest-active-title").textContent = activeTree.rootTitle;
    $("forest-stage-badge").textContent = activeTree.stage;
    $("forest-progress-fill").style.width = `${Math.round(activeTree.progress * 100)}%`;
    $("forest-guidance-text").textContent = activeTree.hint;

    const selNode = activeTree.nodes.find((n) => n.noteId === selectedTreeNodeId) || activeTree.nodes[0];
    if (selNode) {
      $("forest-selected-bar").classList.remove("hidden");
      $("sel-node-title").textContent = selNode.title;
      $("sel-node-meta").textContent = `${selNode.words} كلمة · عمق ${selNode.depth}${selNode.imageUri ? " · 🖼️ صورة" : ""}`;
      $("btn-sel-clear-photo").classList.toggle("hidden", !selNode.imageUri);
    }

    const nList = $("forest-nodes-list");
    nList.innerHTML = "";
    activeTree.nodes.forEach((n) => {
      const row = document.createElement("div");
      row.className = "tree-node-row" + (n.noteId === selectedTreeNodeId ? " active" : "");
      row.style.marginInlineStart = `${Math.min(36, n.depth * 12)}px`;
      row.innerHTML = `
        <div style="min-width:0;">
          <div style="font-weight:700;font-size:13px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${n.depth === 0 ? "🌱" : "🌿"} ${escapeHtml(n.title)}</div>
          <div class="muted" style="font-size:11px;">${n.words} كلمة${n.imageUri ? " · 🖼️" : ""}</div>
        </div>
        <div class="pill-group" style="gap:4px;">
          <button class="tiny-action btn-row-open" type="button">فتح</button>
          <button class="tiny-action btn-row-branch" type="button">+</button>
        </div>
      `;
      row.onclick = (ev) => {
        if (ev.target.closest(".btn-row-open")) { openNoteInEditor(n.noteId); return; }
        if (ev.target.closest(".btn-row-branch")) { openPlaceBranchModal(activeTree, n.note); return; }
        selectedTreeNodeId = n.noteId;
        renderForestView();
      };
      nList.appendChild(row);
    });

    // Preload any node images cleanly
    activeTree.nodes.forEach((n) => {
      if (n.imageUri && !forestImageCache.has(n.imageUri)) {
        const img = new Image();
        img.crossOrigin = "anonymous";
        img.onload = () => { forestImageCache.set(n.imageUri, img); drawForestCanvas(activeTree); };
        img.src = n.imageUri;
      }
    });

    requestAnimationFrame(() => drawForestCanvas(activeTree));
  }

  function cubicPt(p0, p1, p2, p3, t) {
    const u = 1 - t, tt = t * t, uu = u * u;
    return {
      x: uu * u * p0.x + 3 * uu * t * p1.x + 3 * u * tt * p2.x + tt * t * p3.x,
      y: uu * u * p0.y + 3 * uu * t * p1.y + 3 * u * tt * p2.y + tt * t * p3.y,
    };
  }

  function drawNodeMedallion(ctx, node, x, y, r, accent, isSelected) {
    ctx.save();
    ctx.fillStyle = accent + (isSelected ? "66" : "33");
    ctx.beginPath(); ctx.arc(x, y, r * (isSelected ? 1.65 : 1.38), 0, Math.PI * 2); ctx.fill();

    const img = node.imageUri ? forestImageCache.get(node.imageUri) : null;
    if (img) {
      ctx.save();
      ctx.beginPath(); ctx.arc(x, y, r, 0, Math.PI * 2); ctx.clip();
      const s = Math.min(img.width, img.height);
      ctx.drawImage(img, (img.width - s) / 2, (img.height - s) / 2, s, s, x - r, y - r, r * 2, r * 2);
      ctx.restore();
      ctx.strokeStyle = isSelected ? "#ffffff" : accent;
      ctx.lineWidth = isSelected ? 3.2 : 2.2;
      ctx.beginPath(); ctx.arc(x, y, r, 0, Math.PI * 2); ctx.stroke();
    } else {
      const grad = ctx.createRadialGradient(x - r * 0.3, y - r * 0.3, r * 0.1, x, y, r);
      grad.addColorStop(0, "#ffffffaa");
      grad.addColorStop(0.5, accent);
      grad.addColorStop(1, accent + "bb");
      ctx.fillStyle = grad;
      ctx.beginPath(); ctx.arc(x, y, r, 0, Math.PI * 2); ctx.fill();
      ctx.strokeStyle = isSelected ? "#ffffff" : "#ffffff88";
      ctx.lineWidth = isSelected ? 3 : 1.5;
      ctx.stroke();
    }

    ctx.fillStyle = "#f4f8ff";
    ctx.font = `700 ${Math.max(11, Math.min(13.5, r * 0.62))}px "Segoe UI", Tahoma, sans-serif`;
    ctx.textAlign = "center";
    ctx.shadowColor = "rgba(4,8,20,0.85)";
    ctx.shadowBlur = 5;
    ctx.fillText(node.title.slice(0, 18), x, y + r + 15);
    ctx.restore();
  }

  function drawForestCanvas(tree) {
    const canvas = $("forest-canvas");
    if (!canvas || !tree) return;
    const rect = canvas.parentElement.getBoundingClientRect();
    const dpr = window.devicePixelRatio || 1;
    const w = Math.max(320, rect.width);
    const h = Math.max(360, rect.height);
    if (canvas.width !== Math.round(w * dpr) || canvas.height !== Math.round(h * dpr)) {
      canvas.width = Math.round(w * dpr);
      canvas.height = Math.round(h * dpr);
    }
    const ctx = canvas.getContext("2d");
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, w, h);

    const cx = w / 2, cy = h / 2;
    const hits = [];
    const root = tree.nodes.find((n) => n.noteId === tree.rootNoteId) || tree.nodes[0];

    if (tree.visualStyle === "PIE_SUNBURST") {
      const maxR = Math.min(w, h) * 0.41;
      const innerR = maxR * 0.30, midR = maxR * 0.72;
      const primaries = tree.nodes.filter((n) => n.depth === 1);
      ctx.strokeStyle = "rgba(255,255,255,0.08)";
      ctx.lineWidth = 1.4;
      ctx.beginPath(); ctx.arc(cx, cy, maxR, 0, Math.PI * 2); ctx.stroke();

      if (primaries.length === 0) {
        ctx.strokeStyle = "#7BE3FF88";
        ctx.lineWidth = 24;
        ctx.beginPath(); ctx.arc(cx, cy, (innerR + midR) / 2, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * tree.progress); ctx.stroke();
      } else {
        const totalW = primaries.reduce((s, b) => s + Math.max(25, b.words), 0);
        let a = -Math.PI / 2;
        primaries.forEach((b, i) => {
          const sweep = (Math.max(25, b.words) / totalW) * Math.PI * 2;
          const col = NODE_PALETTE[i % NODE_PALETTE.length];
          const sel = b.noteId === selectedTreeNodeId;
          const arcR = (innerR + midR) / 2;
          ctx.strokeStyle = col + (sel ? "88" : "48");
          ctx.lineWidth = (midR - innerR) * 0.88;
          ctx.beginPath(); ctx.arc(cx, cy, arcR, a + 0.02, a + sweep - 0.02); ctx.stroke();
          ctx.strokeStyle = col;
          ctx.lineWidth = sel ? 3 : 1.8;
          ctx.beginPath(); ctx.arc(cx, cy, midR, a + 0.02, a + sweep - 0.02); ctx.stroke();

          const mid = a + sweep / 2;
          let nx = cx + Math.cos(mid) * arcR, ny = cy + Math.sin(mid) * arcR;
          if (forestDragNodeId === b.noteId && forestDragPos) { nx = forestDragPos.x; ny = forestDragPos.y; }
          else if (b.posX != null && b.posY != null) { nx = b.posX * w; ny = b.posY * h; }
          drawNodeMedallion(ctx, b, nx, ny, 20, col, sel);
          hits.push({ node: b, x: nx, y: ny, r: 22 });
          a += sweep;
        });
      }
      if (root) {
        let rx = cx, ry = cy;
        if (forestDragNodeId === root.noteId && forestDragPos) { rx = forestDragPos.x; ry = forestDragPos.y; }
        drawNodeMedallion(ctx, root, rx, ry, 28, "#F5C469", root.noteId === selectedTreeNodeId);
        hits.push({ node: root, x: rx, y: ry, r: 30 });
      }
      forestHits = hits;
      return;
    }

    if (tree.visualStyle === "INVERTED_PYRAMID") {
      const topY = h * 0.11, botY = h * 0.87, halfW = Math.min(w * 0.42, 290);
      const grad = ctx.createLinearGradient(cx, topY, cx, botY);
      grad.addColorStop(0, "rgba(123,227,255,0.18)");
      grad.addColorStop(1, "rgba(245,196,105,0.24)");
      ctx.fillStyle = grad;
      ctx.beginPath(); ctx.moveTo(cx - halfW, topY); ctx.lineTo(cx + halfW, topY); ctx.lineTo(cx, botY); ctx.closePath(); ctx.fill();
      ctx.strokeStyle = "#7BE3FF99"; ctx.lineWidth = 2.2; ctx.stroke();

      const maxD = Math.max(2, ...tree.nodes.map((n) => n.depth));
      for (let t = 1; t <= maxD; t++) {
        const f = t / (maxD + 1);
        const y = botY - (botY - topY) * f;
        ctx.strokeStyle = "rgba(255,255,255,0.18)";
        ctx.lineWidth = 1.2;
        ctx.beginPath(); ctx.moveTo(cx - halfW * f, y); ctx.lineTo(cx + halfW * f, y); ctx.stroke();
      }
      const posMap = new Map();
      for (let d = 0; d <= maxD; d++) {
        const layer = tree.nodes.filter((n) => n.depth === d);
        const f = Math.min(0.9, Math.max(0.15, (d + 0.55) / (maxD + 1)));
        const yRaw = botY - (botY - topY) * f;
        const span = Math.max(28, halfW * f * 0.78);
        layer.forEach((n, idx) => {
          let x = layer.length === 1 ? cx : (cx - span) + (idx / (layer.length - 1)) * span * 2;
          let y = yRaw;
          if (forestDragNodeId === n.noteId && forestDragPos) { x = forestDragPos.x; y = forestDragPos.y; }
          else if (n.posX != null && n.posY != null) { x = n.posX * w; y = n.posY * h; }
          posMap.set(n.noteId, { x, y });
        });
      }
      tree.nodes.forEach((n) => {
        if (!n.parentNoteId) return;
        const a = posMap.get(n.noteId), b = posMap.get(n.parentNoteId);
        if (!a || !b) return;
        ctx.strokeStyle = "#7BE3FF88"; ctx.lineWidth = 2;
        ctx.beginPath(); ctx.moveTo(a.x, a.y); ctx.lineTo(b.x, b.y); ctx.stroke();
      });
      tree.nodes.forEach((n, i) => {
        const p = posMap.get(n.noteId);
        if (!p) return;
        const col = n.depth === 0 ? "#F5C469" : NODE_PALETTE[i % NODE_PALETTE.length];
        const r = n.depth === 0 ? 24 : 19;
        drawNodeMedallion(ctx, n, p.x, p.y, r, col, n.noteId === selectedTreeNodeId);
        hits.push({ node: n, x: p.x, y: p.y, r: r + 3 });
      });
      forestHits = hits;
      return;
    }

    if (tree.visualStyle === "SPHERE_3D") {
      const r = Math.min(w, h) * 0.37;
      const halo = ctx.createRadialGradient(cx - r * 0.25, cy - r * 0.25, r * 0.2, cx, cy, r * 1.25);
      halo.addColorStop(0, "rgba(123,227,255,0.28)"); halo.addColorStop(1, "transparent");
      ctx.fillStyle = halo; ctx.beginPath(); ctx.arc(cx, cy, r * 1.2, 0, Math.PI * 2); ctx.fill();
      ctx.strokeStyle = "#7BE3FF88"; ctx.lineWidth = 2; ctx.beginPath(); ctx.arc(cx, cy, r, 0, Math.PI * 2); ctx.stroke();

      const cosY = Math.cos(forestSphereYaw), sinY = Math.sin(forestSphereYaw);
      const cosP = Math.cos(forestSpherePitch), sinP = Math.sin(forestSpherePitch);
      const golden = Math.PI * (3 - Math.sqrt(5));
      const proj = tree.nodes.map((n, i) => {
        const y0 = i === 0 ? 0 : Math.max(-0.82, Math.min(0.82, 1 - ((i + 0.5) / tree.nodes.length) * 2));
        const rl = Math.sqrt(Math.max(0, 1 - y0 * y0));
        const th = i === 0 ? 0 : i * golden;
        const x0 = Math.cos(th) * rl, z0 = i === 0 ? 1 : Math.sin(th) * rl;
        const rx = x0 * cosY + z0 * sinY, rz1 = -x0 * sinY + z0 * cosY;
        const ry = y0 * cosP - rz1 * sinP, rz = y0 * sinP + rz1 * cosP;
        return { node: n, x: cx + rx * r, y: cy + ry * r, z: rz, col: i === 0 ? "#F5C469" : NODE_PALETTE[i % NODE_PALETTE.length], r: (i === 0 ? 23 : 17) * (0.7 + (rz + 1) * 0.22) };
      });
      const byId = new Map(proj.map((p) => [p.node.noteId, p]));
      proj.forEach((p) => {
        const par = p.node.parentNoteId ? byId.get(p.node.parentNoteId) : null;
        if (!par) return;
        ctx.strokeStyle = p.col + "88"; ctx.lineWidth = 2;
        ctx.beginPath(); ctx.moveTo(par.x, par.y); ctx.quadraticCurveTo((par.x + p.x) / 2, (par.y + p.y) / 2 - 16, p.x, p.y); ctx.stroke();
      });
      proj.sort((a, b) => a.z - b.z).forEach((p) => {
        drawNodeMedallion(ctx, p.node, p.x, p.y, p.r, p.col, p.node.noteId === selectedTreeNodeId);
        hits.push({ node: p.node, x: p.x, y: p.y, r: p.r + 3 });
      });
      forestHits = hits;
      return;
    }

    // Default: ORGANIC_TREE with mathematically joined Cubic Bézier trunk & multi-tier branches!
    const groundY = h * 0.86;
    const mound = ctx.createRadialGradient(cx, groundY + 10, 10, cx, groundY + 10, w * 0.42);
    mound.addColorStop(0, "rgba(52,211,153,0.28)"); mound.addColorStop(1, "transparent");
    ctx.fillStyle = mound;
    ctx.beginPath(); ctx.ellipse(cx, groundY + 8, w * 0.40, 28, 0, 0, Math.PI * 2); ctx.fill();

    const trunkH = h * (0.36 + tree.progress * 0.36);
    const p0 = { x: cx, y: groundY };
    const p1 = { x: cx - w * 0.022, y: groundY - trunkH * 0.35 };
    const p2 = { x: cx + w * 0.022, y: groundY - trunkH * 0.72 };
    const p3 = { x: cx, y: groundY - trunkH };

    for (let s = 0; s < 18; s++) {
      const a = cubicPt(p0, p1, p2, p3, s / 18);
      const b = cubicPt(p0, p1, p2, p3, (s + 1) / 18);
      ctx.strokeStyle = tree.totalWords >= 1000 ? "#F5C469" : "#BA9162";
      ctx.lineWidth = Math.max(4, 20 - (s / 18) * 12);
      ctx.lineCap = "round";
      ctx.beginPath(); ctx.moveTo(a.x, a.y); ctx.lineTo(b.x, b.y); ctx.stroke();
    }

    const posMap = new Map();
    if (root) {
      let rx = cx, ry = groundY - 8;
      if (forestDragNodeId === root.noteId && forestDragPos) { rx = forestDragPos.x; ry = forestDragPos.y; }
      else if (root.posX != null && root.posY != null) { rx = root.posX * w; ry = root.posY * h; }
      posMap.set(root.noteId, { x: rx, y: ry });
    }

    const primaries = tree.nodes.filter((n) => n.depth === 1);
    primaries.forEach((b, idx) => {
      const side = b.slotIndex === 0 ? -1 : b.slotIndex === 1 ? 1 : b.slotIndex === 2 ? 0 : (idx % 2 === 0 ? -1 : 1);
      const t = primaries.length <= 1 ? 0.74 : Math.min(0.95, 0.36 + (idx / primaries.length) * 0.58);
      const anchor = cubicPt(p0, p1, p2, p3, t);
      let tx = side === 0 ? cx : Math.max(54, Math.min(w - 54, anchor.x + side * (w * (0.21 + (idx % 3) * 0.075))));
      let ty = side === 0 ? (groundY - trunkH - h * 0.12) : Math.max(48, anchor.y - h * (0.10 + Math.floor(idx / 2) * 0.04));
      if (forestDragNodeId === b.noteId && forestDragPos) { tx = forestDragPos.x; ty = forestDragPos.y; }
      else if (b.posX != null && b.posY != null) { tx = b.posX * w; ty = b.posY * h; }
      posMap.set(b.noteId, { x: tx, y: ty });

      const col = NODE_PALETTE[idx % NODE_PALETTE.length];
      ctx.strokeStyle = col;
      ctx.lineWidth = 6;
      ctx.lineCap = "round";
      ctx.beginPath();
      ctx.moveTo(anchor.x, anchor.y);
      ctx.bezierCurveTo(anchor.x + (tx - anchor.x) * 0.35, anchor.y - 14, anchor.x + (tx - anchor.x) * 0.72, ty + 16, tx, ty);
      ctx.stroke();
    });

    // Sub-branches (depth >= 2)
    tree.nodes.filter((n) => n.depth >= 2).forEach((sub, idx) => {
      const par = posMap.get(sub.parentNoteId) || { x: cx, y: p3.y };
      const side = idx % 2 === 0 ? -1 : 1;
      let sx = Math.max(42, Math.min(w - 42, par.x + side * 78));
      let sy = Math.max(38, par.y - 62);
      if (forestDragNodeId === sub.noteId && forestDragPos) { sx = forestDragPos.x; sy = forestDragPos.y; }
      else if (sub.posX != null && sub.posY != null) { sx = sub.posX * w; sy = sub.posY * h; }
      posMap.set(sub.noteId, { x: sx, y: sy });
      const col = NODE_PALETTE[(idx + 2) % NODE_PALETTE.length];
      ctx.strokeStyle = col + "cc"; ctx.lineWidth = 3.5;
      ctx.beginPath(); ctx.moveTo(par.x, par.y); ctx.quadraticCurveTo((par.x + sx) / 2, Math.min(par.y, sy) - 10, sx, sy); ctx.stroke();
    });

    tree.nodes.forEach((n, i) => {
      const p = posMap.get(n.noteId);
      if (!p) return;
      const col = n.depth === 0 ? "#F5C469" : NODE_PALETTE[i % NODE_PALETTE.length];
      const r = n.depth === 0 ? 25 : (n.depth === 1 ? 20 : 16);
      drawNodeMedallion(ctx, n, p.x, p.y, r, col, n.noteId === selectedTreeNodeId);
      hits.push({ node: n, x: p.x, y: p.y, r: r + 3 });
    });
    forestHits = hits;
  }

  function setupForestCanvasEvents() {
    const canvas = $("forest-canvas");
    let sphereDragging = false, lx = 0, ly = 0;

    canvas.addEventListener("pointerdown", (e) => {
      const rect = canvas.getBoundingClientRect();
      const x = e.clientX - rect.left, y = e.clientY - rect.top;
      const hit = [...forestHits].reverse().find((h) => Math.hypot(x - h.x, y - h.y) <= h.r + 8);
      const trees = evaluateAllTrees();
      const active = trees.find((t) => t.treeId === selectedTreeId);
      if (!active) return;

      if (hit) {
        selectedTreeNodeId = hit.node.noteId;
        if (isDragPlaceMode && active.visualStyle !== "SPHERE_3D") {
          forestDragNodeId = hit.node.noteId;
          forestDragPos = { x, y };
          canvas.setPointerCapture(e.pointerId);
        }
        renderForestView();
        return;
      }
      if (active.visualStyle === "SPHERE_3D") {
        sphereDragging = true; lx = e.clientX; ly = e.clientY;
        canvas.setPointerCapture(e.pointerId);
      }
    });

    canvas.addEventListener("pointermove", (e) => {
      const trees = evaluateAllTrees();
      const active = trees.find((t) => t.treeId === selectedTreeId);
      if (!active) return;
      if (forestDragNodeId) {
        const rect = canvas.getBoundingClientRect();
        forestDragPos = {
          x: Math.max(24, Math.min(rect.width - 24, e.clientX - rect.left)),
          y: Math.max(24, Math.min(rect.height - 24, e.clientY - rect.top)),
        };
        drawForestCanvas(active);
      } else if (sphereDragging) {
        forestSphereYaw += (e.clientX - lx) * 0.008;
        forestSpherePitch = Math.max(-1.2, Math.min(1.2, forestSpherePitch + (e.clientY - ly) * 0.008));
        lx = e.clientX; ly = e.clientY;
        drawForestCanvas(active);
      }
    });

    canvas.addEventListener("pointerup", () => {
      if (forestDragNodeId && forestDragPos) {
        const rect = canvas.getBoundingClientRect();
        const note = activeNotes().find((n) => n.id === forestDragNodeId);
        if (note && rect.width > 1 && rect.height > 1) {
          note.treeNodePosX = Math.max(0.06, Math.min(0.94, forestDragPos.x / rect.width));
          note.treeNodePosY = Math.max(0.08, Math.min(0.92, forestDragPos.y / rect.height));
          note.updatedAtMs = Date.now();
          persistVault(false);
          toast("تم تثبيت موضع الملاحظة على الشجرة");
        }
      }
      forestDragNodeId = null;
      forestDragPos = null;
      sphereDragging = false;
    });
  }

  function openPlantTreeModal() {
    let chosenStyle = "ORGANIC_TREE";
    const freeNotes = activeNotes().filter((n) => !n.treeId).slice(0, 6);
    openModal(
      "إنشاء شجرة فكرة جديدة 🌱",
      `<input id="m-tree-title" class="glass-input" type="text" placeholder="عنوان الفكرة الأساسية..." />
       <div class="muted small-txt" style="margin-top:6px;">اختر الشكل البصري للشجرة:</div>
       <div id="m-tree-styles" class="pill-group">
         <button type="button" class="pill-btn active" data-st="ORGANIC_TREE">🌳 شجرة عضوية</button>
         <button type="button" class="pill-btn" data-st="PIE_SUNBURST">🥧 فطيرة</button>
         <button type="button" class="pill-btn" data-st="INVERTED_PYRAMID">🔻 هرم مقلوب</button>
         <button type="button" class="pill-btn" data-st="SPHERE_3D">🌐 كرة 3D</button>
       </div>
       ${freeNotes.length ? `<div class="muted small-txt" style="margin-top:8px;">أو حوّل ملاحظة موجودة لشجرة مستقلة:</div><div id="m-promote-row" class="pill-group">${freeNotes.map((n) => `<button type="button" class="pill-btn" data-promote="${n.id}">${escapeHtml(deriveTitle(n).slice(0, 18))}</button>`).join("")}</div>` : ""}`,
      [
        { label: "إلغاء", cls: "btn-glass", onClick: closeModal },
        {
          label: "زراعة الشجرة",
          cls: "btn-primary",
          onClick: () => {
            const title = ($("m-tree-title").value || "").trim() || "بذرة فكرة جديدة";
            const now = Date.now();
            const id = uuid("seed");
            vault.notes.unshift({
              id, title, content: "", folderId: selectedFolderId, tagIds: [], isFavorite: false, isPinned: false, isTrashed: false,
              timeSpentSec: 0, attachments: [], createdAtMs: now, updatedAtMs: now,
              treeId: id, parentNoteId: null, treeWordGoal: 500, treeVisualStyle: chosenStyle, treeNodeSlot: -1,
            });
            selectedTreeId = id;
            selectedTreeNodeId = id;
            persistVault(false);
            closeModal();
            switchView("forest");
            toast("تمت زراعة شجرة جديدة بنجاح!");
          },
        },
      ]
    );
    $("m-tree-styles").querySelectorAll("[data-st]").forEach((b) => {
      b.onclick = () => {
        chosenStyle = b.getAttribute("data-st");
        $("m-tree-styles").querySelectorAll("[data-st]").forEach((x) => x.classList.toggle("active", x === b));
      };
    });
    const promo = $("m-promote-row");
    if (promo) {
      promo.querySelectorAll("[data-promote]").forEach((b) => {
        b.onclick = () => {
          const nid = b.getAttribute("data-promote");
          const target = activeNotes().find((n) => n.id === nid);
          if (!target) return;
          target.treeId = target.id;
          target.parentNoteId = null;
          target.treeVisualStyle = chosenStyle;
          target.updatedAtMs = Date.now();
          selectedTreeId = target.id;
          selectedTreeNodeId = target.id;
          persistVault(false);
          closeModal();
          switchView("forest");
          toast("تم تحويل الملاحظة إلى شجرة مستقلة!");
        };
      });
    }
    $("m-tree-title").focus();
  }

  function openPlaceBranchModal(tree, parentNote) {
    let slot = -1;
    const attachable = activeNotes().filter((n) => n.id !== parentNote.id && n.treeId !== tree.treeId).slice(0, 8);
    openModal(
      `وضع ملاحظة على «${deriveTitle(parentNote).slice(0, 20)}»`,
      `<div class="muted small-txt">موضع الملاحظة على الشجرة:</div>
       <div id="m-slot-row" class="pill-group">
         <button type="button" class="pill-btn active" data-slot="-1">تلقائي</button>
         <button type="button" class="pill-btn" data-slot="0">يسار</button>
         <button type="button" class="pill-btn" data-slot="1">يمين</button>
         <button type="button" class="pill-btn" data-slot="2">القمة</button>
       </div>
       <input id="m-branch-title" class="glass-input" type="text" placeholder="عنوان غصن جديد..." style="margin-top:8px;" />
       ${attachable.length ? `<div class="muted small-txt" style="margin-top:8px;">أو ثبّت ملاحظة موجودة من خزنتك هنا:</div><div id="m-attach-list" class="folders-stack">${attachable.map((c) => `<button type="button" class="nav-item" data-att="${c.id}">🔗 ${escapeHtml(deriveTitle(c))}</button>`).join("")}</div>` : ""}`,
      [
        { label: "إلغاء", cls: "btn-glass", onClick: closeModal },
        {
          label: "إنشاء غصن جديد",
          cls: "btn-primary",
          onClick: () => {
            const title = ($("m-branch-title").value || "").trim() || "غصن فكرة جديد";
            const now = Date.now();
            const id = uuid("branch");
            vault.notes.unshift({
              id, title, content: "", folderId: parentNote.folderId, tagIds: [], isFavorite: false, isPinned: false, isTrashed: false,
              timeSpentSec: 0, attachments: [], createdAtMs: now, updatedAtMs: now,
              treeId: tree.treeId, parentNoteId: parentNote.id, treeWordGoal: parentNote.treeWordGoal || 500,
              treeVisualStyle: tree.visualStyle, treeNodeSlot: slot,
            });
            selectedTreeNodeId = id;
            persistVault(false);
            closeModal();
            renderForestView();
            toast("تم تثبيت الغصن الجديد على الشجرة");
          },
        },
      ]
    );
    $("m-slot-row").querySelectorAll("[data-slot]").forEach((b) => {
      b.onclick = () => {
        slot = parseInt(b.getAttribute("data-slot"), 10);
        $("m-slot-row").querySelectorAll("[data-slot]").forEach((x) => x.classList.toggle("active", x === b));
      };
    });
    const att = $("m-attach-list");
    if (att) {
      att.querySelectorAll("[data-att]").forEach((b) => {
        b.onclick = () => {
          const cand = activeNotes().find((n) => n.id === b.getAttribute("data-att"));
          if (!cand) return;
          cand.treeId = tree.treeId;
          cand.parentNoteId = parentNote.id;
          cand.treeNodeSlot = slot;
          cand.treeNodePosX = null;
          cand.treeNodePosY = null;
          cand.updatedAtMs = Date.now();
          selectedTreeNodeId = cand.id;
          persistVault(false);
          closeModal();
          renderForestView();
          toast("تم وضع الملاحظة على الشجرة!");
        };
      });
    }
    $("m-branch-title").focus();
  }

  // ===== 3D KNOWLEDGE PLANET =====
  let planetAnimStarted = false;
  function renderPlanetView() {
    const notes = activeNotes();
    const wp = $("planet-waypoints");
    wp.innerHTML = "";
    const linksCount = notes.reduce((s, n) => s + extractWikiLinks(n.content).length, 0);
    $("planet-meta-label").textContent = `${notes.length} عقدة معرفية · ${linksCount} رابط · اسحب للتدوير واضغط أي عقدة للفتح`;

    notes.slice(0, 18).forEach((n) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = "folder-pill" + (n.id === planetLockedNoteId ? " active" : "");
      b.textContent = deriveTitle(n).slice(0, 18);
      b.onclick = () => { planetLockedNoteId = n.id; openNoteInEditor(n.id); };
      wp.appendChild(b);
    });

    if (!planetAnimStarted) {
      planetAnimStarted = true;
      setupPlanetLoop();
    }
  }

  function setupPlanetLoop() {
    const canvas = $("planet-canvas");
    canvas.addEventListener("pointerdown", (e) => {
      const rect = canvas.getBoundingClientRect();
      const x = e.clientX - rect.left, y = e.clientY - rect.top;
      const hit = planetHits.find((h) => Math.hypot(x - h.x, y - h.y) <= h.r + 8);
      if (hit) { openNoteInEditor(hit.noteId); return; }
      planetDragging = true; planetLastX = e.clientX; planetLastY = e.clientY;
      canvas.setPointerCapture(e.pointerId);
    });
    canvas.addEventListener("pointermove", (e) => {
      if (!planetDragging) return;
      planetYaw += (e.clientX - planetLastX) * 0.008;
      planetPitch = Math.max(-1.15, Math.min(1.15, planetPitch + (e.clientY - planetLastY) * 0.008));
      planetLastX = e.clientX; planetLastY = e.clientY;
    });
    canvas.addEventListener("pointerup", () => { planetDragging = false; });

    function tick() {
      if (currentView === "planet" && vault) {
        if (!planetDragging) planetYaw += 0.0035;
        const rect = canvas.getBoundingClientRect();
        const dpr = window.devicePixelRatio || 1;
        const w = Math.max(320, rect.width), h = Math.max(360, rect.height);
        if (canvas.width !== Math.round(w * dpr) || canvas.height !== Math.round(h * dpr)) {
          canvas.width = Math.round(w * dpr); canvas.height = Math.round(h * dpr);
        }
        const ctx = canvas.getContext("2d");
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
        ctx.clearRect(0, 0, w, h);

        const cx = w / 2, cy = h / 2, r = Math.min(w, h) * 0.37;
        const halo = ctx.createRadialGradient(cx - r * 0.2, cy - r * 0.2, r * 0.2, cx, cy, r * 1.3);
        halo.addColorStop(0, "rgba(123,227,255,0.24)"); halo.addColorStop(1, "transparent");
        ctx.fillStyle = halo; ctx.beginPath(); ctx.arc(cx, cy, r * 1.25, 0, Math.PI * 2); ctx.fill();
        ctx.strokeStyle = "#7BE3FF88"; ctx.lineWidth = 2; ctx.beginPath(); ctx.arc(cx, cy, r, 0, Math.PI * 2); ctx.stroke();
        ctx.strokeStyle = "#7BE3FF28"; ctx.lineWidth = 1.1;
        ctx.beginPath(); ctx.ellipse(cx, cy, r, r * 0.36, 0, 0, Math.PI * 2); ctx.stroke();
        ctx.beginPath(); ctx.ellipse(cx, cy, r * 0.44, r, 0, 0, Math.PI * 2); ctx.stroke();

        const notes = activeNotes();
        const nCount = Math.max(1, notes.length);
        const golden = Math.PI * (3 - Math.sqrt(5));
        const cosY = Math.cos(planetYaw), sinY = Math.sin(planetYaw);
        const cosP = Math.cos(planetPitch), sinP = Math.sin(planetPitch);
        const pts = notes.map((n, i) => {
          const y0 = nCount === 1 ? 0 : Math.max(-0.82, Math.min(0.82, 1 - ((i + 0.5) / nCount) * 2));
          const rl = Math.sqrt(Math.max(0, 1 - y0 * y0));
          const th = i * golden;
          const x0 = Math.cos(th) * rl, z0 = Math.sin(th) * rl;
          const rx = x0 * cosY + z0 * sinY, rz1 = -x0 * sinY + z0 * cosY;
          const ry = y0 * cosP - rz1 * sinP, rz = y0 * sinP + rz1 * cosP;
          return { noteId: n.id, title: deriveTitle(n), x: cx + rx * r, y: cy + ry * r, z: rz, col: NODE_PALETTE[i % NODE_PALETTE.length], r: 6.5 + (rz + 1) * 3.5 };
        });

        const byTitle = new Map(pts.map((p) => [p.title.toLowerCase(), p]));
        notes.forEach((n, idx) => {
          const src = pts[idx];
          extractWikiLinks(n.content).forEach((target) => {
            const dst = byTitle.get(target.toLowerCase());
            if (!dst || dst === src) return;
            ctx.strokeStyle = "#F5C46977"; ctx.lineWidth = 1.8;
            ctx.beginPath(); ctx.moveTo(src.x, src.y); ctx.quadraticCurveTo((src.x + dst.x) / 2, (src.y + dst.y) / 2 - 20, dst.x, dst.y); ctx.stroke();
          });
        });

        const hits = [];
        pts.sort((a, b) => a.z - b.z).forEach((p) => {
          const front = p.z > -0.15;
          ctx.fillStyle = front ? p.col : p.col + "55";
          ctx.beginPath(); ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2); ctx.fill();
          if (front) {
            ctx.fillStyle = "#f4f8ff";
            ctx.font = '600 12px "Segoe UI", Tahoma, sans-serif';
            ctx.textAlign = "center";
            ctx.fillText(p.title.slice(0, 16), p.x, p.y + p.r + 14);
            hits.push({ noteId: p.noteId, x: p.x, y: p.y, r: p.r + 4 });
          }
        });
        planetHits = hits;
      }
      requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  }

  // ===== Focus Timer, Achievements, Trash, Settings =====
  function renderFocusView() {
    $("input-daily-goal").value = vault.gamification.dailyWordGoal || 500;
    $("input-focus-msg").value = vault.settings.focusCustomReturnMessage || "";
    updateFocusClock();
  }

  function updateFocusClock() {
    const m = String(Math.floor(focusRemainingSec / 60)).padStart(2, "0");
    const s = String(focusRemainingSec % 60).padStart(2, "0");
    $("focus-clock-display").textContent = `${m}:${s}`;
    $("btn-focus-start").textContent = focusRunning ? "⏸ إيقاف مؤقت" : "▶ بدء جلسة التركيز";
  }

  function renderAchievementsView() {
    const g = vault.gamification;
    const lvl = Math.floor((g.totalXp || 0) / 200) + 1;
    $("ach-level-badge").textContent = `المستوى ${lvl} · ${g.totalXp || 0} XP`;
    const unlockedCount = milestones.filter((m) => m.isUnlocked).length;
    $("ach-summary-sub").textContent = `${unlockedCount} / ${milestones.length} محطة مفتوحة · وضع هادئ بلا مقاطعة`;

    const grid = $("milestones-grid");
    grid.innerHTML = milestones.map((m) => `
      <div class="milestone-card ${m.isUnlocked ? "unlocked" : ""}">
        <div class="pane-header" style="margin-bottom:4px;">
          <strong>${m.isUnlocked ? "✅" : "🔒"} ${escapeHtml(m.def.titleAr)}</strong>
          <span class="muted small-txt">${Math.min(m.currentValue, m.def.targetValue)} / ${m.def.targetValue}</span>
        </div>
        <div class="muted small-txt" style="margin-bottom:8px;">${escapeHtml(m.def.subtitleAr)}</div>
        <div class="progress-track"><div class="progress-fill" style="width:${Math.round(m.progress * 100)}%"></div></div>
      </div>
    `).join("");
  }

  function renderTrashView() {
    const trashed = vault.notes.filter((n) => n.isTrashed);
    const list = $("trash-list");
    if (trashed.length === 0) {
      list.innerHTML = `<div class="muted small-txt" style="padding:20px;text-align:center;">سلة المحذوفات فارغة</div>`;
      return;
    }
    list.innerHTML = "";
    trashed.forEach((n) => {
      const row = document.createElement("div");
      row.className = "note-card";
      row.innerHTML = `
        <div class="note-card-top">
          <strong>${escapeHtml(deriveTitle(n))}</strong>
          <div class="pill-group">
            <button class="btn-glass small btn-restore" type="button">استعادة</button>
            <button class="btn-glass small danger btn-perm" type="button">حذف نهائي</button>
          </div>
        </div>`;
      row.querySelector(".btn-restore").onclick = () => {
        n.isTrashed = false; n.trashedAtMs = null;
        persistVault(false); renderTrashView(); toast("تمت استعادة الملاحظة");
      };
      row.querySelector(".btn-perm").onclick = () => {
        vault.notes = vault.notes.filter((x) => x.id !== n.id);
        persistVault(false); renderTrashView(); toast("تم الحذف النهائي");
      };
      list.appendChild(row);
    });
  }

  function renderSettingsView() {
    $("input-vault-name").value = vault.settings.vaultName || "خزنة موريومي";
    $("toggle-quiet-ach").checked = vault.settings.quietAchievements !== false;
    applyTheme(vault.settings.themeMode || "MORI_GLASS");
    renderPortableIntegrationCard();
  }

  function renderPortableIntegrationCard() {
    if (!integrationStatus) return;
    const s = integrationStatus;
    const badge = $("portable-mode-badge");
    badge.textContent = s.isPortableMode ? "🎒 بورتابل (MoriyumiData)" : "💻 مستخدم (%APPDATA%)";
    const dirInput = $("input-portable-dir");
    if (!dirInput.value) dirInput.value = s.defaultInstallDirectory || s.appDirectory || "";
    const anyInstalled = !!(s.hasDesktopShortcut || s.hasStartMenuShortcut || s.hasMoriFileAssociation);
    $("chk-keep-portable").checked = anyInstalled ? !!s.isPortableMode : true;
    $("chk-desktop-shortcut").checked = anyInstalled ? !!s.hasDesktopShortcut : true;
    $("chk-start-shortcut").checked = anyInstalled ? !!s.hasStartMenuShortcut : true;
    $("chk-mori-assoc").checked = anyInstalled ? !!s.hasMoriFileAssociation : true;
    const parts = [
      `مسار الخزنة الحالي: ${s.vaultDirectory}`,
      s.hasDesktopShortcut ? "✓ سطح المكتب" : "• بلا اختصار سطح مكتب",
      s.hasStartMenuShortcut ? "✓ قائمة ابدأ" : "• بلا قائمة ابدأ",
      s.hasMoriFileAssociation ? "✓ مرتبط بـ .mori" : "• غير مرتبط بـ .mori",
    ];
    $("portable-status-line").textContent = parts.join(" · ");
  }

  function openPendingLaunchFileModal(filePath) {
    const fileName = filePath.split(/[\\/]/).pop() || filePath;
    const isMd = /\.(md|txt)$/i.test(fileName);
    if (isMd) {
      invokeHost("importBackupFromPath", { path: filePath }).then((r) => {
        if (r && r.kind === "note") {
          const note = createNewNote(r.title || fileName, selectedFolderId);
          note.content = r.content || "";
          persistVault(false);
          renderNotesWorkspace();
          toast(`تم استيراد «${note.title}» من ويندوز!`);
        }
      }).catch((e) => toast(e.message));
      return;
    }
    openModal(
      `استعادة ملف موريومي: ${fileName}`,
      `<p class="muted small-txt">تم فتح ملف نسخة احتياطية مباشرة من ويندوز. أدخل كلمة مرور التشفير (أو اتركه فارغاً لملف JSON غير مشفّر):</p>
       <input id="m-launch-pass" class="glass-input" type="password" placeholder="كلمة مرور النسخة المشفّرة..." />`,
      [
        { label: "إلغاء", cls: "btn-glass", onClick: closeModal },
        {
          label: "استعادة الآن",
          cls: "btn-primary",
          onClick: async () => {
            try {
              const r = await invokeHost("importBackupFromPath", { path: filePath, passphrase: $("m-launch-pass").value || "" });
              if (r && r.snapshot) {
                vault = r.snapshot.vault;
                milestones = r.snapshot.milestones || [];
                refreshSidebarCounters();
                renderNotesWorkspace();
                closeModal();
                toast(`تمت استعادة ${r.importedNotes} ملاحظة بنجاح!`);
              }
            } catch (err) {
              toast(`تعذرت الاستعادة: ${err.message}`);
            }
          },
        },
      ]
    );
  }

  // ===== Modal Helper =====
  function openModal(title, bodyHtml, actions) {
    $("modal-title").textContent = title;
    $("modal-body").innerHTML = bodyHtml;
    const act = $("modal-actions");
    act.innerHTML = "";
    actions.forEach((a) => {
      const b = document.createElement("button");
      b.type = "button";
      b.className = a.cls || "btn-glass";
      if (a.style) b.style.cssText = a.style;
      b.textContent = a.label;
      b.onclick = a.onClick;
      act.appendChild(b);
    });
    $("modal-backdrop").classList.remove("hidden");
  }

  function closeModal() { $("modal-backdrop").classList.add("hidden"); }

  // ===== Wire All UI Events =====
  function bindEvents() {
    document.querySelectorAll(".nav-item[data-view]").forEach((btn) => {
      btn.onclick = () => switchView(btn.getAttribute("data-view"));
    });
    $("btn-new-note-top").onclick = () => createNewNote();
    $("btn-empty-new-note").onclick = () => createNewNote();
    $("btn-add-folder-sidebar").onclick = openCreateFolderModal;
    $("btn-daily-note").onclick = openDailyNote;
    $("btn-open-vault-dir").onclick = () => invokeHost("openVaultFolder");
    $("btn-cycle-theme").onclick = () => {
      const idx = (THEME_ORDER.indexOf(vault.settings.themeMode) + 1) % THEME_ORDER.length;
      applyTheme(THEME_ORDER[idx]);
      persistVault(false);
    };

    $("btn-toggle-search").onclick = () => {
      const wrap = $("search-bar-wrap");
      wrap.classList.toggle("hidden");
      if (!wrap.classList.contains("hidden")) $("notes-search-input").focus();
      else { searchQuery = ""; $("notes-search-input").value = ""; renderNotesWorkspace(); }
    };
    $("notes-search-input").addEventListener("input", (e) => { searchQuery = e.target.value; renderNotesWorkspace(); });

    $("editor-title-input").addEventListener("input", (e) => {
      const note = getActiveNote();
      if (!note) return;
      note.title = e.target.value;
      note.updatedAtMs = Date.now();
      scheduleAutoSave();
      renderNotesWorkspace();
    });
    $("editor-body-input").addEventListener("input", (e) => {
      const note = getActiveNote();
      if (!note) return;
      note.content = e.target.value;
      note.updatedAtMs = Date.now();
      updateEditorMetrics(note);
      scheduleAutoSave();
    });

    $("btn-toggle-reading").onclick = () => { isReadingMode = !isReadingMode; renderActiveEditor(); };
    $("btn-editor-folder").onclick = () => { const n = getActiveNote(); if (n) openMoveNoteFolderModal(n); };
    $("btn-editor-pin").onclick = () => { const n = getActiveNote(); if (!n) return; n.isPinned = !n.isPinned; persistVault(false); renderNotesWorkspace(); };
    $("btn-editor-fav").onclick = () => { const n = getActiveNote(); if (!n) return; n.isFavorite = !n.isFavorite; persistVault(false); renderNotesWorkspace(); };
    $("btn-editor-delete").onclick = () => { const n = getActiveNote(); if (n) confirmTrashNote(n); };
    $("btn-editor-zen").onclick = () => $("app-shell").classList.toggle("zen-mode");
    $("btn-editor-export").onclick = async () => {
      const n = getActiveNote();
      if (!n) return;
      const r = await invokeHost("exportNoteFile", { title: deriveTitle(n), content: n.content || "", ext: "md" });
      if (!r.cancelled) toast("تم تصدير الملاحظة كملف Markdown");
    };
    $("btn-import-note").onclick = async () => {
      const r = await invokeHost("importNoteFile");
      if (r && !r.cancelled) {
        const note = createNewNote(r.title || "ملاحظة مستوردة", selectedFolderId);
        note.content = r.content || "";
        persistVault(false);
        renderNotesWorkspace();
        toast(`تم استيراد «${note.title}»`);
      }
    };

    // Idea Forest buttons
    $("btn-new-tree").onclick = openPlantTreeModal;
    $("btn-forest-empty-plant").onclick = openPlantTreeModal;
    $("btn-add-root-branch").onclick = () => {
      const t = evaluateAllTrees().find((x) => x.treeId === selectedTreeId);
      const root = t ? activeNotes().find((n) => n.id === t.rootNoteId) : null;
      if (t && root) openPlaceBranchModal(t, root);
    };
    document.querySelectorAll("#forest-shape-pills [data-shape]").forEach((btn) => {
      btn.onclick = () => {
        const t = evaluateAllTrees().find((x) => x.treeId === selectedTreeId);
        const root = t ? activeNotes().find((n) => n.id === t.rootNoteId) : null;
        if (!root) return;
        root.treeVisualStyle = btn.getAttribute("data-shape");
        root.updatedAtMs = Date.now();
        persistVault(false);
        renderForestView();
      };
    });
    $("btn-toggle-drag-place").onclick = () => { isDragPlaceMode = !isDragPlaceMode; renderForestView(); };
    $("btn-reset-node-pos").onclick = () => {
      const note = activeNotes().find((n) => n.id === selectedTreeNodeId);
      if (!note) return;
      note.treeNodePosX = null; note.treeNodePosY = null;
      persistVault(false); renderForestView(); toast("تمت إعادة الموضع التلقائي للعقدة");
    };
    $("btn-sel-open").onclick = () => { if (selectedTreeNodeId) openNoteInEditor(selectedTreeNodeId); };
    $("btn-sel-branch").onclick = () => {
      const t = evaluateAllTrees().find((x) => x.treeId === selectedTreeId);
      const p = activeNotes().find((n) => n.id === selectedTreeNodeId);
      if (t && p) openPlaceBranchModal(t, p);
    };
    $("btn-sel-photo").onclick = async () => {
      const note = activeNotes().find((n) => n.id === selectedTreeNodeId);
      if (!note) return;
      const r = await invokeHost("pickImageForNode");
      if (r && !r.cancelled && r.uri) {
        note.treeNodeImageUri = r.uri;
        note.updatedAtMs = Date.now();
        persistVault(false);
        renderForestView();
        toast("تم تثبيت الصورة على العقدة بنجاح!");
      }
    };
    $("btn-sel-clear-photo").onclick = () => {
      const note = activeNotes().find((n) => n.id === selectedTreeNodeId);
      if (!note) return;
      note.treeNodeImageUri = null;
      persistVault(false);
      renderForestView();
    };
    $("btn-planet-reset").onclick = () => { planetYaw = 0.3; planetPitch = -0.18; };

    // Focus Timer
    document.querySelectorAll("[data-focus-min]").forEach((btn) => {
      btn.onclick = () => {
        const mins = parseInt(btn.getAttribute("data-focus-min"), 10);
        focusTotalSec = mins * 60;
        focusRemainingSec = focusTotalSec;
        focusRunning = false;
        clearInterval(focusInterval);
        document.querySelectorAll("[data-focus-min]").forEach((x) => x.classList.toggle("active", x === btn));
        updateFocusClock();
      };
    });
    $("btn-focus-start").onclick = () => {
      focusRunning = !focusRunning;
      clearInterval(focusInterval);
      if (focusRunning) {
        focusInterval = setInterval(() => {
          if (focusRemainingSec > 0) { focusRemainingSec--; updateFocusClock(); }
          else { focusRunning = false; clearInterval(focusInterval); updateFocusClock(); toast("🎉 انتهت جلسة التركيز بنجاح!"); }
        }, 1000);
      }
      updateFocusClock();
    };
    $("btn-focus-reset").onclick = () => { focusRunning = false; clearInterval(focusInterval); focusRemainingSec = focusTotalSec; updateFocusClock(); };
    $("btn-save-focus-settings").onclick = () => {
      vault.gamification.dailyWordGoal = Math.max(50, Math.min(20000, parseInt($("input-daily-goal").value, 10) || 500));
      vault.settings.focusCustomReturnMessage = ($("input-focus-msg").value || "").trim();
      persistVault(false);
      toast("تم حفظ هدف الكلمات اليومي");
    };

    // Trash & Settings
    $("btn-empty-trash").onclick = () => {
      vault.notes = vault.notes.filter((n) => !n.isTrashed);
      persistVault(false); renderTrashView(); toast("تم إفراغ السلة");
    };
    $("btn-save-vault-name").onclick = () => {
      vault.settings.vaultName = ($("input-vault-name").value || "").trim() || "خزنة موريومي";
      persistVault(false); renderNotesWorkspace(); toast("تم حفظ اسم الخزنة");
    };
    document.querySelectorAll("[data-theme-choice]").forEach((btn) => {
      btn.onclick = () => { applyTheme(btn.getAttribute("data-theme-choice")); persistVault(false); };
    });
    $("toggle-quiet-ach").addEventListener("change", (e) => {
      vault.settings.quietAchievements = e.target.checked;
      persistVault(false);
    });

    $("btn-export-backup").onclick = async () => {
      try {
        const r = await invokeHost("exportBackup", { passphrase: $("input-backup-pass").value || "" });
        if (!r.cancelled) toast(r.encrypted ? "تم تصدير النسخة المشفّرة AES-256-GCM بنجاح!" : "تم تصدير النسخة الاحتياطية JSON");
      } catch (err) { toast(err.message); }
    };
    $("btn-import-backup").onclick = async () => {
      try {
        const r = await invokeHost("importBackup", { passphrase: $("input-backup-pass").value || "" });
        if (!r.cancelled && r.snapshot) {
          vault = r.snapshot.vault;
          milestones = r.snapshot.milestones || [];
          refreshSidebarCounters();
          renderNotesWorkspace();
          toast(`تمت استعادة ${r.importedNotes} ملاحظة بنجاح!`);
        }
      } catch (err) { toast(`تعذرت الاستعادة: ${err.message}`); }
    };
    $("btn-export-zip").onclick = async () => {
      const r = await invokeHost("exportObsidianZip");
      if (!r.cancelled) toast("تم تصدير الخزنة كـ Obsidian ZIP بنجاح!");
    };
    $("btn-set-pin").onclick = async () => {
      try {
        const currentPin = vault.settings.securityEnabled
          ? (window.prompt("أدخل الرمز السري الحالي أولاً:") || "")
          : "";
        await invokeHost("setPin", { pin: $("input-pin-setup").value || "", currentPin });
        vault.settings.securityEnabled = true;
        $("input-pin-setup").value = "";
        toast("تم تفعيل قفل الخزنة بنجاح 🛡️");
      } catch (err) { toast(err.message); }
    };
    $("btn-disable-pin").onclick = async () => {
      try {
        const currentPin = vault.settings.securityEnabled
          ? (window.prompt("أدخل الرمز السري الحالي لإيقاف القفل:") || "")
          : "";
        await invokeHost("disablePin", { currentPin });
        vault.settings.securityEnabled = false;
        toast("تم إلغاء قفل الخزنة");
      } catch (err) { toast(err.message); }
    };

    // Portable Installer & Windows Integration
    $("btn-pick-portable-dir").onclick = async () => {
      const r = await invokeHost("pickInstallFolder");
      if (r && !r.cancelled && r.path) $("input-portable-dir").value = r.path;
    };
    $("btn-install-portable").onclick = async () => {
      try {
        const r = await invokeHost("installPortable", {
          targetDir: $("input-portable-dir").value || "",
          keepDataPortable: $("chk-keep-portable").checked,
          desktopShortcut: $("chk-desktop-shortcut").checked,
          startMenuShortcut: $("chk-start-shortcut").checked,
          registerMori: $("chk-mori-assoc").checked,
        });
        if (r && r.status) {
          integrationStatus = r.status;
          renderPortableIntegrationCard();
        }
        toast("⚡ تم التثبيت البورتابل وتكامل ويندوز بنجاح!");
      } catch (err) {
        toast(`تعذر التثبيت: ${err.message}`);
      }
    };
    $("btn-remove-integration").onclick = async () => {
      const r = await invokeHost("removeIntegration");
      if (r && r.status) {
        integrationStatus = r.status;
        renderPortableIntegrationCard();
      }
      toast("🧹 تمت إزالة الاختصارات وربط .mori مع الحفاظ على خزنتك");
    };

    // PIN Unlock
    const tryUnlock = async () => {
      try {
        const r = await invokeHost("verifyPin", { pin: $("pin-unlock-input").value || "" });
        if (r && r.valid) {
          if (r.snapshot && r.snapshot.vault) {
            vault = r.snapshot.vault;
            milestones = r.snapshot.milestones || [];
            selectedNoteId = activeNotes()[0]?.id || null;
            refreshSidebarCounters();
            renderNotesWorkspace();
          }
          $("pin-unlock-input").value = "";
          $("pin-lock-overlay").classList.add("hidden");
          $("pin-unlock-error").classList.add("hidden");
        } else {
          $("pin-unlock-error").textContent = (r && r.error) ? r.error : "الرمز السري غير صحيح";
          $("pin-unlock-error").classList.remove("hidden");
        }
      } catch (err) {
        $("pin-unlock-error").textContent = err.message || "تعذر التحقق من الرمز";
        $("pin-unlock-error").classList.remove("hidden");
      }
    };
    $("pin-unlock-btn").onclick = tryUnlock;
    $("pin-unlock-input").addEventListener("keydown", (e) => { if (e.key === "Enter") tryUnlock(); });

    // Modal backdrop dismiss & Keyboard Shortcuts
    $("modal-backdrop").addEventListener("click", (e) => { if (e.target === $("modal-backdrop")) closeModal(); });
    window.addEventListener("keydown", (e) => {
      if (e.ctrlKey && e.key.toLowerCase() === "n") { e.preventDefault(); createNewNote(); }
      if (e.ctrlKey && e.key.toLowerCase() === "k") { e.preventDefault(); $("btn-toggle-search").click(); }
      if (e.ctrlKey && e.key.toLowerCase() === "s") { e.preventDefault(); persistVault(true); toast("✓ تم الحفظ"); }
      if (e.key === "F11") { e.preventDefault(); $("app-shell").classList.toggle("zen-mode"); }
      if (e.key === "Escape") closeModal();
    });

    setupForestCanvasEvents();
  }

  // ===== Bootstrap =====
  async function init() {
    bindEvents();
    const snap = await invokeHost("loadVault");
    vault = snap.vault;
    milestones = snap.milestones || [];
    integrationStatus = snap.integration || null;
    applyTheme(vault.settings.themeMode || "MORI_GLASS");
    if (vault.settings.securityEnabled) {
      $("pin-lock-overlay").classList.remove("hidden");
      $("pin-unlock-input").focus();
    }
    selectedNoteId = activeNotes()[0]?.id || null;
    refreshSidebarCounters();
    renderNotesWorkspace();
    if (snap.launchInInstallMode) {
      switchView("settings");
      toast("اختر مجلد التثبيت البورتابل وخيارات التكامل ثم اضغط «تثبيت وتكامل الآن»");
    } else if (snap.pendingLaunchFile) {
      openPendingLaunchFileModal(snap.pendingLaunchFile);
    }
  }

  init();
})();
