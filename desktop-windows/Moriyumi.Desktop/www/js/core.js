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

export function invokeHost(action, payload = {}) {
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
  const vault = raw
    ? JSON.parse(raw)
    : {
        version: 6,
        settings: { themeMode: "MORI_GLASS", vaultName: "خزنة فاليث", quietAchievements: true },
        notes: [],
        folders: [],
        tags: [],
        diagrams: [],
        gamification: { dailyWordGoal: 500, unlockedMilestones: [], dailyWordsHistory: {} },
      };
  if (action === "loadVault") return { vault, milestones: [], vaultDir: "localStorage" };
  if (action === "saveVault") {
    localStorage.setItem("moriyumi_win_fallback", JSON.stringify(payload));
    return { saved: true, milestones: [] };
  }
  return { cancelled: true };
}

// ===== Shared Reactive App State =====
export const state = {
  vault: null,
  milestones: [],
  integrationStatus: null,
  currentView: "notes",
  selectedFolderId: null,
  selectedNoteId: null,
  isReadingMode: false,
  searchQuery: "",
  saveTimer: null,
  lastSavedWordCount: 0,
  notesRenderLimit: 80,
};

// Hook registry avoids circular ES module imports between core, notes, forest, and tools
export const hooks = {
  refreshSidebarCounters: () => {},
  renderNotesWorkspace: () => {},
  openNoteInEditor: () => {},
  switchView: () => {},
  createNewNote: () => null,
};

export const THEME_ORDER = ["MORI_GLASS", "DARK", "OBSIDIAN_VIOLET", "LIGHT", "AMOLED"];
export const THEME_LABELS = {
  MORI_GLASS: "موري غلاس",
  DARK: "حبر العنبر",
  OBSIDIAN_VIOLET: "أوبسيديان",
  LIGHT: "ورقي",
  AMOLED: "AMOLED",
};
export const NODE_PALETTE = ["#A78BFA", "#7BE3FF", "#F5C469", "#66E6B0", "#FF8EA1", "#60A5FA", "#34D399"];
export const FOLDER_SWATCHES = ["#A78BFA", "#7BE3FF", "#F5C469", "#66E6B0", "#FF8EA1", "#60A5FA"];

export const $ = (id) => document.getElementById(id);

export function uuid(prefix) {
  return `${prefix}-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;
}

export function countWords(text) {
  const clean = (text || "").trim();
  if (!clean) return 0;
  return clean.split(/\s+/).filter(Boolean).length;
}

export function deriveTitle(note) {
  const t = (note.title || "").trim();
  if (t) return t;
  const first = (note.content || "")
    .split("\n")
    .map((l) => l.trim().replace(/^[#>*\-\s]+/, ""))
    .find(Boolean);
  return first ? first.slice(0, 64) : "ملاحظة جديدة";
}

export function extractWikiLinks(text) {
  const out = [];
  const rx = /\[\[([^\]\n]+)\]\]/g;
  let m;
  while ((m = rx.exec(text || "")) !== null) {
    out.push(m[1].split("|")[0].trim());
  }
  return out;
}

export function toast(msg) {
  const el = $("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(el._t);
  el._t = setTimeout(() => el.classList.add("hidden"), 2600);
}

export function escapeHtml(s) {
  return (s || "").replace(/[&<>"']/g, (ch) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[ch]));
}

export function activeNotes() {
  return (state.vault?.notes || []).filter((n) => !n.isTrashed);
}

export function getActiveNote() {
  return activeNotes().find((n) => n.id === state.selectedNoteId) || null;
}

export function applyTheme(mode) {
  const safe = THEME_ORDER.includes(mode) ? mode : "MORI_GLASS";
  document.documentElement.setAttribute("data-theme", safe);
  if (state.vault) state.vault.settings.themeMode = safe;
  const cycleBtn = $("btn-cycle-theme");
  if (cycleBtn) cycleBtn.textContent = THEME_LABELS[safe] || "موري غلاس";
  document.querySelectorAll("[data-theme-choice]").forEach((b) => {
    b.classList.toggle("active", b.getAttribute("data-theme-choice") === safe);
  });
}

export async function persistVault(showBadge = true) {
  if (!state.vault) return;
  const res = await invokeHost("saveVault", state.vault);
  if (res && Array.isArray(res.milestones)) state.milestones = res.milestones;
  if (showBadge) {
    const b = $("save-status-badge");
    if (b) b.textContent = "✓ محفوظ تلقائياً";
  }
  hooks.refreshSidebarCounters();
}

export function scheduleAutoSave() {
  const b = $("save-status-badge");
  if (b) b.textContent = "جارٍ الحفظ...";
  clearTimeout(state.saveTimer);
  state.saveTimer = setTimeout(async () => {
    const note = getActiveNote();
    if (note) {
      const wc = countWords(note.title + " " + note.content);
      const delta = Math.max(0, wc - state.lastSavedWordCount);
      state.lastSavedWordCount = wc;
      await persistVault(true);
      if (delta > 0) {
        const r = await invokeHost("recordWords", { delta });
        if (r && r.gamification) {
          state.vault.gamification = r.gamification;
          state.milestones = r.milestones || state.milestones;
          hooks.refreshSidebarCounters();
          if (r.unlockedMilestone && !state.vault.settings.quietAchievements) {
            toast(`إنجاز جديد: ${r.unlockedMilestone.titleAr}`);
          }
        }
      }
    } else {
      await persistVault(true);
    }
  }, 450);
}

export function openModal(title, bodyHtml, actions) {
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

export function closeModal() {
  $("modal-backdrop").classList.add("hidden");
}
