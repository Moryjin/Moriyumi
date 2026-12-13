"use strict";
import {
  state, hooks, $, THEME_ORDER,
  invokeHost, deriveTitle, toast, activeNotes, getActiveNote,
  applyTheme, persistVault, scheduleAutoSave, closeModal,
} from "./js/core.js";
import {
  refreshSidebarCounters, renderNotesWorkspace, openNoteInEditor,
  renderActiveEditor, updateEditorMetrics, createNewNote, openDailyNote,
  confirmTrashNote, openCreateFolderModal, openMoveNoteFolderModal,
} from "./js/notes-workspace.js";

// Lazy-loaded module handles (loaded only when user opens secondary views!)
let forestModulePromise = null;
let toolsModulePromise = null;
let searchDebounceTimer = null;

async function ensureForestModule() {
  if (!forestModulePromise) {
    forestModulePromise = import("./js/forest-studio.js").then((mod) => {
      mod.initForestModule();
      return mod;
    });
  }
  return forestModulePromise;
}

async function ensureToolsModule() {
  if (!toolsModulePromise) {
    toolsModulePromise = import("./js/planet-and-tools.js").then((mod) => {
      mod.initToolsModule();
      return mod;
    });
  }
  return toolsModulePromise;
}

async function switchView(viewName) {
  state.currentView = viewName;
  document.querySelectorAll(".view").forEach((v) => v.classList.remove("active"));
  const target = $(`view-${viewName}`);
  if (target) target.classList.add("active");
  document.querySelectorAll(".nav-item[data-view]").forEach((b) => {
    b.classList.toggle("active", b.getAttribute("data-view") === viewName);
  });

  if (viewName === "forest") {
    const mod = await ensureForestModule();
    mod.renderForestView();
    return;
  }
  if (viewName === "planet" || viewName === "achievements" || viewName === "trash" || viewName === "settings" || viewName === "focus") {
    const mod = await ensureToolsModule();
    if (viewName === "planet") mod.renderPlanetView();
    if (viewName === "achievements") {
      if (state.vault.gamification.unseenAchievementsCount > 0) {
        state.vault.gamification.unseenAchievementsCount = 0;
        persistVault(false);
      }
      mod.renderAchievementsView();
    }
    if (viewName === "trash") mod.renderTrashView();
    if (viewName === "settings") mod.renderSettingsView();
    if (viewName === "focus") mod.renderFocusView();
  }
}

hooks.refreshSidebarCounters = refreshSidebarCounters;
hooks.renderNotesWorkspace = renderNotesWorkspace;
hooks.openNoteInEditor = openNoteInEditor;
hooks.switchView = switchView;
hooks.createNewNote = createNewNote;

function bindCoreEvents() {
  document.querySelectorAll(".nav-item[data-view]").forEach((btn) => {
    btn.onclick = () => { void switchView(btn.getAttribute("data-view")); };
  });
  $("btn-new-note-top").onclick = () => createNewNote();
  $("btn-empty-new-note").onclick = () => createNewNote();
  $("btn-add-folder-sidebar").onclick = openCreateFolderModal;
  $("btn-daily-note").onclick = openDailyNote;
  $("btn-open-vault-dir").onclick = () => invokeHost("openVaultFolder");
  $("btn-cycle-theme").onclick = () => {
    const idx = (THEME_ORDER.indexOf(state.vault.settings.themeMode) + 1) % THEME_ORDER.length;
    applyTheme(THEME_ORDER[idx]);
    persistVault(false);
  };

  $("btn-toggle-search").onclick = () => {
    const wrap = $("search-bar-wrap");
    wrap.classList.toggle("hidden");
    if (!wrap.classList.contains("hidden")) {
      $("notes-search-input").focus();
    } else {
      clearTimeout(searchDebounceTimer);
      state.searchQuery = "";
      state.notesRenderLimit = 80;
      $("notes-search-input").value = "";
      renderNotesWorkspace();
    }
  };
  // 250ms search debounce avoids re-rendering DOM on every keystroke
  $("notes-search-input").addEventListener("input", (e) => {
    const nextQ = e.target.value;
    clearTimeout(searchDebounceTimer);
    searchDebounceTimer = setTimeout(() => {
      state.searchQuery = nextQ;
      state.notesRenderLimit = 80;
      renderNotesWorkspace();
    }, 250);
  });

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

  $("btn-toggle-reading").onclick = () => { state.isReadingMode = !state.isReadingMode; renderActiveEditor(); };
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
      const note = createNewNote(r.title || "ملاحظة مستوردة", state.selectedFolderId);
      note.content = r.content || "";
      persistVault(false);
      renderNotesWorkspace();
      toast(`تم استيراد «${note.title}»`);
    }
  };

  // PIN Unlock
  const tryUnlock = async () => {
    try {
      const r = await invokeHost("verifyPin", { pin: $("pin-unlock-input").value || "" });
      if (r && r.valid) {
        if (r.snapshot && r.snapshot.vault) {
          state.vault = r.snapshot.vault;
          state.milestones = r.snapshot.milestones || [];
          state.selectedNoteId = activeNotes()[0]?.id || null;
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

  $("modal-backdrop").addEventListener("click", (e) => { if (e.target === $("modal-backdrop")) closeModal(); });
  window.addEventListener("keydown", (e) => {
    if (e.ctrlKey && e.key.toLowerCase() === "n") { e.preventDefault(); createNewNote(); }
    if (e.ctrlKey && e.key.toLowerCase() === "k") { e.preventDefault(); $("btn-toggle-search").click(); }
    if (e.ctrlKey && e.key.toLowerCase() === "s") { e.preventDefault(); persistVault(true); toast("✓ تم الحفظ"); }
    if (e.key === "F11") { e.preventDefault(); $("app-shell").classList.toggle("zen-mode"); }
    if (e.key === "Escape") closeModal();
  });
}

async function init() {
  bindCoreEvents();
  const snap = await invokeHost("loadVault");
  state.vault = snap.vault;
  state.milestones = snap.milestones || [];
  state.integrationStatus = snap.integration || null;
  applyTheme(state.vault.settings.themeMode || "MORI_GLASS");
  if (state.vault.settings.securityEnabled) {
    $("pin-lock-overlay").classList.remove("hidden");
    $("pin-unlock-input").focus();
  }
  state.selectedNoteId = activeNotes()[0]?.id || null;
  refreshSidebarCounters();
  renderNotesWorkspace();
  if (snap.launchInInstallMode) {
    await switchView("settings");
    toast("اختر مجلد التثبيت المحمول وخيارات التكامل ثم اضغط «تثبيت وتكامل الآن»");
  } else if (snap.pendingLaunchFile) {
    const mod = await ensureToolsModule();
    mod.openPendingLaunchFileModal(snap.pendingLaunchFile);
  }
}

init();
