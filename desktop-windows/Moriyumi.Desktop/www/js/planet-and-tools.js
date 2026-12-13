"use strict";
import {
  state, hooks, $, NODE_PALETTE,
  invokeHost, deriveTitle, extractWikiLinks,
  toast, escapeHtml, activeNotes, applyTheme, persistVault, openModal, closeModal,
} from "./core.js";

let planetYaw = 0.3;
let planetPitch = -0.18;
let planetDragging = false;
let planetLastX = 0;
let planetLastY = 0;
let planetLockedNoteId = null;
let planetHits = [];

let focusTotalSec = 25 * 60;
let focusRemainingSec = 25 * 60;
let focusRunning = false;
let focusInterval = null;
let toolsInitialized = false;

// ===== 3D KNOWLEDGE PLANET =====
let planetAnimStarted = false;
export function renderPlanetView() {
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
    b.onclick = () => { planetLockedNoteId = n.id; hooks.openNoteInEditor(n.id); };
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
    if (hit) { hooks.openNoteInEditor(hit.noteId); return; }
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
    if (state.currentView === "planet" && state.vault) {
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
export function renderFocusView() {
  $("input-daily-goal").value = state.vault.gamification.dailyWordGoal || 500;
  $("input-focus-msg").value = state.vault.settings.focusCustomReturnMessage || "";
  updateFocusClock();
}

export function updateFocusClock() {
  const m = String(Math.floor(focusRemainingSec / 60)).padStart(2, "0");
  const s = String(focusRemainingSec % 60).padStart(2, "0");
  $("focus-clock-display").textContent = `${m}:${s}`;
  $("btn-focus-start").textContent = focusRunning ? "⏸ إيقاف مؤقت" : "▶ بدء جلسة التركيز";
}

export function renderAchievementsView() {
  const g = state.vault.gamification;
  const lvl = Math.floor((g.totalXp || 0) / 200) + 1;
  $("ach-level-badge").textContent = `المستوى ${lvl} · ${g.totalXp || 0} XP`;
  const unlockedCount = state.milestones.filter((m) => m.isUnlocked).length;
  $("ach-summary-sub").textContent = `${unlockedCount} / ${state.milestones.length} محطة مفتوحة · وضع هادئ بلا مقاطعة`;

  const grid = $("state.milestones-grid");
  grid.innerHTML = state.milestones.map((m) => `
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

export function renderTrashView() {
  const trashed = state.vault.notes.filter((n) => n.isTrashed);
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
      state.vault.notes = state.vault.notes.filter((x) => x.id !== n.id);
      persistVault(false); renderTrashView(); toast("تم الحذف النهائي");
    };
    list.appendChild(row);
  });
}

export function renderSettingsView() {
  $("input-state.vault-name").value = state.vault.settings.vaultName || "خزنة موريومي";
  $("toggle-quiet-ach").checked = state.vault.settings.quietAchievements !== false;
  applyTheme(state.vault.settings.themeMode || "MORI_GLASS");
  renderPortableIntegrationCard();
}

export function renderPortableIntegrationCard() {
  if (!state.integrationStatus) return;
  const s = state.integrationStatus;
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

export function openPendingLaunchFileModal(filePath) {
  const fileName = filePath.split(/[\\/]/).pop() || filePath;
  const isMd = /\.(md|txt)$/i.test(fileName);
  if (isMd) {
    invokeHost("importBackupFromPath", { path: filePath }).then((r) => {
      if (r && r.kind === "note") {
        const note = hooks.createNewNote(r.title || fileName, state.selectedFolderId);
        note.content = r.content || "";
        persistVault(false);
        hooks.renderNotesWorkspace();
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
              state.vault = r.snapshot.vault;
              state.milestones = r.snapshot.milestones || [];
              hooks.refreshSidebarCounters();
              hooks.renderNotesWorkspace();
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


export function initToolsModule() {
  if (toolsInitialized) return;
  toolsInitialized = true;

  $("btn-planet-reset").onclick = () => {
    planetYaw = 0.3;
    planetPitch = -0.18;
  };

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
        if (focusRemainingSec > 0) {
          focusRemainingSec--;
          updateFocusClock();
        } else {
          focusRunning = false;
          clearInterval(focusInterval);
          updateFocusClock();
          toast("انتهت جلسة التركيز بنجاح!");
        }
      }, 1000);
    }
    updateFocusClock();
  };
  $("btn-focus-reset").onclick = () => {
    focusRunning = false;
    clearInterval(focusInterval);
    focusRemainingSec = focusTotalSec;
    updateFocusClock();
  };
  $("btn-save-focus-settings").onclick = () => {
    state.vault.gamification.dailyWordGoal = Math.max(50, Math.min(20000, parseInt($("input-daily-goal").value, 10) || 500));
    state.vault.settings.focusCustomReturnMessage = ($("input-focus-msg").value || "").trim();
    persistVault(false);
    toast("تم حفظ هدف الكلمات اليومي");
  };

  $("btn-empty-trash").onclick = () => {
    state.vault.notes = state.vault.notes.filter((n) => !n.isTrashed);
    persistVault(false);
    renderTrashView();
    toast("تم إفراغ السلة");
  };
  $("btn-save-vault-name").onclick = () => {
    state.vault.settings.vaultName = ($("input-vault-name").value || "").trim() || "خزنة فاليث";
    persistVault(false);
    hooks.renderNotesWorkspace();
    toast("تم حفظ اسم الخزنة");
  };
  document.querySelectorAll("[data-theme-choice]").forEach((btn) => {
    btn.onclick = () => {
      applyTheme(btn.getAttribute("data-theme-choice"));
      persistVault(false);
    };
  });
  $("toggle-quiet-ach").addEventListener("change", (e) => {
    state.vault.settings.quietAchievements = e.target.checked;
    persistVault(false);
  });

  $("btn-export-backup").onclick = async () => {
    try {
      const r = await invokeHost("exportBackup", { passphrase: $("input-backup-pass").value || "" });
      if (!r.cancelled) toast(r.encrypted ? "تم تصدير النسخة المشفّرة بنجاح!" : "تم تصدير النسخة الاحتياطية JSON");
    } catch (err) {
      toast(err.message);
    }
  };
  $("btn-import-backup").onclick = async () => {
    try {
      const r = await invokeHost("importBackup", { passphrase: $("input-backup-pass").value || "" });
      if (!r.cancelled && r.snapshot) {
        state.vault = r.snapshot.vault;
        state.milestones = r.snapshot.milestones || [];
        hooks.refreshSidebarCounters();
        hooks.renderNotesWorkspace();
        toast(`تمت استعادة ${r.importedNotes} ملاحظة بنجاح!`);
      }
    } catch (err) {
      toast(`تعذرت الاستعادة: ${err.message}`);
    }
  };
  $("btn-export-zip").onclick = async () => {
    const r = await invokeHost("exportObsidianZip");
    if (!r.cancelled) toast("تم تصدير الخزنة كـ Markdown ZIP بنجاح!");
  };
  $("btn-set-pin").onclick = async () => {
    try {
      const currentPin = state.vault.settings.securityEnabled
        ? (window.prompt("أدخل الرمز السري الحالي أولاً:") || "")
        : "";
      await invokeHost("setPin", { pin: $("input-pin-setup").value || "", currentPin });
      state.vault.settings.securityEnabled = true;
      $("input-pin-setup").value = "";
      toast("تم تفعيل قفل الخزنة بنجاح");
    } catch (err) {
      toast(err.message);
    }
  };
  $("btn-disable-pin").onclick = async () => {
    try {
      const currentPin = state.vault.settings.securityEnabled
        ? (window.prompt("أدخل الرمز السري الحالي لإيقاف القفل:") || "")
        : "";
      await invokeHost("disablePin", { currentPin });
      state.vault.settings.securityEnabled = false;
      toast("تم إلغاء قفل الخزنة");
    } catch (err) {
      toast(err.message);
    }
  };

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
        state.integrationStatus = r.status;
        renderPortableIntegrationCard();
      }
      toast("تم التثبيت المحمول وتكامل ويندوز بنجاح!");
    } catch (err) {
      toast(`تعذر التثبيت: ${err.message}`);
    }
  };
  $("btn-remove-integration").onclick = async () => {
    const r = await invokeHost("removeIntegration");
    if (r && r.status) {
      state.integrationStatus = r.status;
      renderPortableIntegrationCard();
    }
    toast("تمت إزالة الاختصارات وربط .mori مع الحفاظ على خزنتك");
  };
}
