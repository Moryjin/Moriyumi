"use strict";
import {
  state, hooks, $, FOLDER_SWATCHES,
  invokeHost, uuid, countWords, deriveTitle, extractWikiLinks,
  toast, escapeHtml, activeNotes, getActiveNote,
  persistVault, openModal, closeModal,
} from "./core.js";

// ===== Sidebar & Folders =====
export function refreshSidebarCounters() {
  if (!state.vault) return;
  const notes = activeNotes();
  const trashed = state.vault.notes.filter((n) => n.isTrashed);
  const totalWords = notes.reduce((s, n) => s + countWords(n.content), 0);
  const trees = evaluateAllTrees();

  $("sidebar-state.vault-name").textContent = state.vault.settings.vaultName || "خزنة موريومي";
  $("stat-notes").textContent = String(notes.length);
  $("stat-words").textContent = String(totalWords);
  $("stat-streak").textContent = String(state.vault.gamification.currentStreak || 0);
  $("badge-notes-count").textContent = String(notes.length);
  $("badge-trees-count").textContent = String(trees.length);
  $("badge-trash-count").textContent = String(trashed.length);

  const unseen = state.vault.gamification.unseenAchievementsCount || 0;
  const ub = $("badge-unseen-ach");
  ub.textContent = `+${unseen}`;
  ub.classList.toggle("hidden", unseen <= 0);

  // Sidebar folder items
  const sList = $("sidebar-folders-list");
  sList.innerHTML = "";
  const allBtn = document.createElement("button");
  allBtn.type = "button";
  allBtn.className = "nav-item" + (state.selectedFolderId === null && state.currentView === "notes" ? " active" : "");
  allBtn.innerHTML = `<span class="nav-ico">📚</span><span>الكل</span><span class="nav-badge">${notes.length}</span>`;
  allBtn.onclick = () => { state.selectedFolderId = null; hooks.switchView("notes"); renderNotesWorkspace(); };
  sList.appendChild(allBtn);

  state.vault.folders.forEach((f) => {
    const cnt = notes.filter((n) => n.folderId === f.id).length;
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "nav-item" + (state.selectedFolderId === f.id ? " active" : "");
    btn.innerHTML = `<span class="folder-dot" style="background:${f.colorHex || "#7BE3FF"}"></span><span>${escapeHtml(f.name)}</span><span class="nav-badge">${cnt}</span>`;
    btn.onclick = () => { state.selectedFolderId = state.selectedFolderId === f.id ? null : f.id; hooks.switchView("notes"); renderNotesWorkspace(); };
    btn.oncontextmenu = (ev) => { ev.preventDefault(); openFolderManageModal(f); };
    sList.appendChild(btn);
  });
}

// ===== Notes & First-Class Folder Rail =====
export function renderNotesWorkspace() {
  if (!state.vault) return;
  const notes = activeNotes();
  const folderById = new Map(state.vault.folders.map((f) => [f.id, f]));

  const activeFld = state.selectedFolderId ? folderById.get(state.selectedFolderId) : null;
  $("active-folder-heading").textContent = activeFld ? activeFld.name : (state.vault.settings.vaultName || "كل الملاحظات");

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
  rail.appendChild(mkPill(`الكل (${notes.length})`, state.selectedFolderId === null, null, () => {
    state.selectedFolderId = null;
    renderNotesWorkspace();
    refreshSidebarCounters();
  }));
  state.vault.folders.forEach((f) => {
    const cnt = notes.filter((n) => n.folderId === f.id).length;
    const pill = mkPill(`${f.name} (${cnt})`, state.selectedFolderId === f.id, f.colorHex, () => {
      state.selectedFolderId = state.selectedFolderId === f.id ? null : f.id;
      renderNotesWorkspace();
      refreshSidebarCounters();
    });
    pill.oncontextmenu = (e) => { e.preventDefault(); openFolderManageModal(f); };
    rail.appendChild(pill);
  });
  rail.appendChild(mkPill("+ مجلد", false, null, () => openCreateFolderModal()));

  // Filter notes
  const q = state.searchQuery.trim().toLowerCase();
  const filtered = notes.filter((n) => {
    if (state.selectedFolderId && n.folderId !== state.selectedFolderId) return false;
    if (q && !(n.title || "").toLowerCase().includes(q) && !(n.content || "").toLowerCase().includes(q)) return false;
    return true;
  }).sort((a, b) => (b.isPinned ? 1 : 0) - (a.isPinned ? 1 : 0) || (b.updatedAtMs || 0) - (a.updatedAtMs || 0));

  $("filtered-count-label").textContent = `${filtered.length} ملاحظة`;

  const feed = $("notes-feed");
  feed.innerHTML = "";
  if (filtered.length === 0) {
    feed.innerHTML = `<div class="muted small-txt" style="text-align:center;padding:24px 8px;">لا توجد ملاحظات هنا بعد — اضغط «+» للكتابة فوراً</div>`;
  } else {
    const visibleSlice = filtered.slice(0, state.notesRenderLimit);
    visibleSlice.forEach((n) => {
      const fld = n.folderId ? folderById.get(n.folderId) : null;
      const card = document.createElement("div");
      card.className = "note-card" + (n.id === state.selectedNoteId ? " active" : "");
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
    if (filtered.length > visibleSlice.length) {
      const moreBtn = document.createElement("button");
      moreBtn.type = "button";
      moreBtn.className = "btn-glass small";
      moreBtn.style.cssText = "width:100%;margin-top:8px;";
      moreBtn.textContent = `عرض المزيد (${filtered.length - visibleSlice.length} ملاحظة إضافية)`;
      moreBtn.onclick = () => {
        state.notesRenderLimit += 80;
        renderNotesWorkspace();
      };
      feed.appendChild(moreBtn);
    }
  }

  renderActiveEditor();
}

export function openNoteInEditor(noteId) {
  state.selectedNoteId = noteId;
  state.isReadingMode = false;
  hooks.switchView("notes");
  renderNotesWorkspace();
  const note = getActiveNote();
  if (note) {
    state.lastSavedWordCount = countWords(note.title + " " + note.content);
    $("editor-body-input").focus();
  }
}

export function renderActiveEditor() {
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

  const fld = state.vault.folders.find((f) => f.id === note.folderId);
  $("btn-editor-folder").textContent = fld ? `📁 ${fld.name}` : "📁 بدون مجلد";
  $("btn-editor-pin").style.borderColor = note.isPinned ? "var(--primary)" : "";
  $("btn-editor-fav").style.borderColor = note.isFavorite ? "var(--secondary)" : "";
  $("btn-toggle-reading").textContent = state.isReadingMode ? "✏️ تحرير" : "👁️ قراءة";

  const readEl = $("editor-reading-view");
  if (state.isReadingMode) {
    bodyEl.classList.add("hidden");
    readEl.classList.remove("hidden");
    renderReadingHtml(note.content || "", readEl);
  } else {
    readEl.classList.add("hidden");
    bodyEl.classList.remove("hidden");
  }

  updateEditorMetrics(note);
}

export function renderReadingHtml(content, container) {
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
      else createNewNote(targetTitle, state.selectedFolderId);
    };
  });
}

export function updateEditorMetrics(note) {
  const wc = countWords(note.content);
  const mins = Math.max(1, Math.ceil(wc / 180));
  const links = extractWikiLinks(note.content).length;
  $("editor-word-count").textContent = `${wc} كلمة`;
  $("editor-read-time").textContent = `${mins} د قراءة`;
  $("editor-links-count").textContent = `${links} رابط`;
}

export function createNewNote(initialTitle = "", folderId = state.selectedFolderId) {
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
  state.vault.notes.unshift(note);
  persistVault(false);
  openNoteInEditor(note.id);
  return note;
}

export function openDailyNote() {
  const today = new Date().toISOString().slice(0, 10);
  const title = `يوميات ${today}`;
  const existing = activeNotes().find((n) => (n.title || "").trim() === title);
  if (existing) { openNoteInEditor(existing.id); return; }
  createNewNote(title, state.selectedFolderId);
}

export function confirmTrashNote(note) {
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
          if (state.selectedNoteId === note.id) state.selectedNoteId = activeNotes()[0]?.id || null;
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
export function openCreateFolderModal() {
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
          state.vault.folders.push({ id: uuid("folder"), name, colorHex: chosenColor, createdAtMs: Date.now() });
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

export function openFolderManageModal(folder) {
  openModal(
    `إدارة المجلد: ${folder.name}`,
    `<input id="m-rename-fld" class="glass-input" type="text" value="${escapeHtml(folder.name)}" />
     <p class="muted small-txt">حذف المجلد لا يحذف الملاحظات — تبقى محفوظة بأمان داخل «الكل».</p>`,
    [
      {
        label: "حذف المجلد",
        cls: "btn-glass danger",
        onClick: async () => {
          if (state.selectedFolderId === folder.id) state.selectedFolderId = null;
          const snap = await invokeHost("deleteFolder", { folderId: folder.id });
          if (snap && snap.vault) state.vault = snap.vault;
          else {
            state.vault.folders = state.vault.folders.filter((x) => x.id !== folder.id);
            state.vault.notes.forEach((n) => { if (n.folderId === folder.id) n.folderId = null; });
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

export function openMoveNoteFolderModal(note) {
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

