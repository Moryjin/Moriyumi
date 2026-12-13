"use strict";
import {
  state, hooks, $, NODE_PALETTE,
  invokeHost, uuid, countWords, deriveTitle,
  toast, escapeHtml, activeNotes, persistVault, openModal, closeModal,
} from "./core.js";

let selectedTreeId = null;
let selectedTreeNodeId = null;
let isDragPlaceMode = false;
let forestDragNodeId = null;
let forestDragPos = null;
let forestHits = [];
let forestSphereYaw = 0.45;
let forestSpherePitch = -0.2;
let forestImageCache = new Map();
let forestInitialized = false;

// ===== IDEA FOREST STUDIO v6 (Multi-Tree, 4 Visual Shapes, Drag Placement, Node Images) =====
export function evaluateAllTrees() {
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

export function renderForestView() {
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
      if (ev.target.closest(".btn-row-open")) { hooks.openNoteInEditor(n.noteId); return; }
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

export function setupForestCanvasEvents() {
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

export function openPlantTreeModal() {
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
          state.vault.notes.unshift({
            id, title, content: "", folderId: state.selectedFolderId, tagIds: [], isFavorite: false, isPinned: false, isTrashed: false,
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

export function openPlaceBranchModal(tree, parentNote) {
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
          state.vault.notes.unshift({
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


export function initForestModule() {
  if (forestInitialized) return;
  forestInitialized = true;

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
  $("btn-toggle-drag-place").onclick = () => {
    isDragPlaceMode = !isDragPlaceMode;
    renderForestView();
  };
  $("btn-reset-node-pos").onclick = () => {
    const note = activeNotes().find((n) => n.id === selectedTreeNodeId);
    if (!note) return;
    note.treeNodePosX = null;
    note.treeNodePosY = null;
    persistVault(false);
    renderForestView();
    toast("تمت إعادة الموضع التلقائي للعقدة");
  };
  $("btn-sel-open").onclick = () => {
    if (selectedTreeNodeId) hooks.openNoteInEditor(selectedTreeNodeId);
  };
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

  setupForestCanvasEvents();
}
