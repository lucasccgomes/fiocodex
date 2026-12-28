const FONTS = [
  { family: 'Inter', style: 'Regular' },
  { family: 'Inter', style: 'Medium' },
  { family: 'Inter', style: 'Semi Bold' },
  { family: 'Inter', style: 'Bold' }
];
for (const f of FONTS) await figma.loadFontAsync(f);

const C = {
  canvas: '#0F1115',
  surface: '#171A21',
  subtle: '#222834',
  codexBg: '#1A2138',
  codexBorder: '#2E3B63',
  border: '#292F3B',
  borderStrong: '#3E4759',
  text: '#F2F4F8',
  textSec: '#A4AEBC',
  textTri: '#7A8599',
  white: '#FFFFFF',
  primary: '#6B8FFF',
  primarySoft: '#1D294A',
  linkedin: '#60A5FA',
  syncra: '#B794F4',
  syncraSoft: '#261B3D',
  dia: '#2DD4BF',
  diaSoft: '#132E2B',
  projetos: '#818CF8',
  projetosSoft: '#1F2247',
  ok: '#4ADE80',
  okBg: '#132A1C',
  okBorder: '#1F5134',
  warn: '#FBBF24',
  warnBg: '#2E220D',
  warnBorder: '#854D0E',
  err: '#F87171',
  errBg: '#33151A',
  errBorder: '#7F1D1D',
  diffRem: '#3A1820',
  diffAdd: '#143020',
  scrim: '#050608'
};

const rgb = (hex) => ({
  r: parseInt(hex.slice(1, 3), 16) / 255,
  g: parseInt(hex.slice(3, 5), 16) / 255,
  b: parseInt(hex.slice(5, 7), 16) / 255
});
const solid = (hex, opacity = 1) => [{ type: 'SOLID', color: rgb(hex), opacity }];
const shadowCard = [{ type: 'DROP_SHADOW', color: { r: 0, g: 0, b: 0, a: 0.36 }, offset: { x: 0, y: 2 }, radius: 8, spread: 0, visible: true, blendMode: 'NORMAL' }];
const shadowSheet = [{ type: 'DROP_SHADOW', color: { r: 0, g: 0, b: 0, a: 0.56 }, offset: { x: 0, y: -8 }, radius: 28, spread: 0, visible: true, blendMode: 'NORMAL' }];

const page = figma.createPage();
page.name = 'FioCodex — Modo Escuro (Dark) & Protótipo';
await figma.setCurrentPageAsync(page);

const screens = {};
const links = [];
const link = (node, destKey) => { if (node && destKey) links.push([node, destKey]); };

function txt(parent, str, opts = {}) {
  const t = figma.createText();
  t.fontName = { family: 'Inter', style: opts.style || 'Regular' };
  t.fontSize = opts.size || 14;
  if (opts.lh) t.lineHeight = { value: opts.lh, unit: 'PIXELS' };
  t.fills = solid(opts.color || C.text, opts.opacity ?? 1);
  if (opts.align) t.textAlignHorizontal = opts.align;
  if (opts.strike) t.textDecoration = 'STRIKETHROUGH';
  t.characters = str;
  parent.appendChild(t);
  if (opts.fill && parent.layoutMode !== 'NONE') {
    t.layoutSizingHorizontal = 'FILL';
    t.textAutoResize = 'HEIGHT';
  } else if (opts.w) {
    t.textAutoResize = 'HEIGHT';
    t.resize(opts.w, t.height);
  }
  return t;
}

function box(parent, opts = {}) {
  const f = figma.createFrame();
  f.name = opts.name || 'Frame';
  f.fills = opts.bg ? solid(opts.bg, opts.opacity ?? 1) : [];
  if (opts.stroke) { f.strokes = solid(opts.stroke, opts.strokeOpacity ?? 1); f.strokeWeight = opts.sw || 1; }
  if (opts.r !== undefined) f.cornerRadius = opts.r;
  if (opts.rTop !== undefined) { f.topLeftRadius = opts.rTop; f.topRightRadius = opts.rTop; f.bottomLeftRadius = 0; f.bottomRightRadius = 0; }
  if (opts.dir) {
    f.layoutMode = opts.dir;
    f.itemSpacing = opts.gap ?? 8;
    f.paddingTop = opts.pt ?? opts.py ?? opts.p ?? 0;
    f.paddingBottom = opts.pb ?? opts.py ?? opts.p ?? 0;
    f.paddingLeft = opts.pl ?? opts.px ?? opts.p ?? 0;
    f.paddingRight = opts.pr ?? opts.px ?? opts.p ?? 0;
    f.primaryAxisSizingMode = opts.pSize || 'AUTO';
    f.counterAxisSizingMode = opts.cSize || 'AUTO';
    if (opts.pAlign) f.primaryAxisAlignItems = opts.pAlign;
    if (opts.cAlign) f.counterAxisAlignItems = opts.cAlign;
  }
  if (opts.w !== undefined && opts.h !== undefined) f.resize(opts.w, opts.h);
  if (opts.effects) f.effects = opts.effects;
  if (opts.clip !== undefined) f.clipsContent = opts.clip;
  parent.appendChild(f);
  if (opts.x !== undefined) f.x = opts.x;
  if (opts.y !== undefined) f.y = opts.y;
  if (opts.fillW && parent.layoutMode !== 'NONE') f.layoutSizingHorizontal = 'FILL';
  if (opts.fillH && parent.layoutMode !== 'NONE') f.layoutSizingVertical = 'FILL';
  return f;
}

function rect(parent, w, h, bg, r = 0, x = 0, y = 0, opacity = 1) {
  const rc = figma.createRectangle();
  rc.resize(w, h);
  rc.fills = solid(bg, opacity);
  rc.cornerRadius = r;
  parent.appendChild(rc);
  rc.x = x; rc.y = y;
  return rc;
}

function dot(parent, size, bg) {
  const e = figma.createEllipse();
  e.resize(size, size);
  e.fills = solid(bg);
  parent.appendChild(e);
  return e;
}

function badge(parent, label, color, bg, border) {
  const b = box(parent, { name: 'Badge · ' + label, dir: 'HORIZONTAL', px: 8, py: 4, gap: 5, r: 999, bg, stroke: border, cAlign: 'CENTER' });
  dot(b, 6, color);
  txt(b, label, { size: 11, style: 'Medium', color, lh: 14 });
  return b;
}

function pill(parent, label, active, dest) {
  const p = box(parent, {
    name: 'Chip · ' + label, dir: 'HORIZONTAL', px: 12, py: 7, r: 999,
    bg: active ? C.primarySoft : C.surface, stroke: active ? C.primary : C.border, cAlign: 'CENTER'
  });
  txt(p, label, { size: 12, style: active ? 'Semi Bold' : 'Medium', color: active ? C.primary : C.textSec });
  link(p, dest);
  return p;
}

function button(parent, label, kind = 'primary', dest = null, disabled = false) {
  const styles = {
    primary: { bg: '#3B66F5', color: C.white },
    success: { bg: '#15803D', color: C.white },
    danger: { bg: '#DC2626', color: C.white },
    secondary: { bg: C.surface, color: C.text, stroke: C.borderStrong },
    ghostDanger: { bg: C.errBg, color: C.err, stroke: C.errBorder },
    ghost: { bg: C.subtle, color: C.textSec }
  };
  const s = disabled ? { bg: C.subtle, color: C.textTri, stroke: C.border } : (styles[kind] || styles.primary);
  const b = box(parent, {
    name: 'Botão · ' + label, dir: 'HORIZONTAL', px: 16, py: 12, r: 10,
    bg: s.bg, stroke: s.stroke, pAlign: 'CENTER', cAlign: 'CENTER', fillW: true
  });
  txt(b, label, { size: 14, style: 'Semi Bold', color: s.color, align: 'CENTER' });
  if (!disabled) link(b, dest);
  return b;
}

function createScreen(key, name, x, y, opts = {}) {
  const sc = figma.createFrame();
  sc.name = name;
  sc.resize(412, 915);
  sc.x = x; sc.y = y;
  sc.cornerRadius = 28;
  sc.fills = solid(C.canvas);
  sc.strokes = solid(C.borderStrong);
  sc.strokeWeight = 1;
  sc.clipsContent = true;
  page.appendChild(sc);
  screens[key] = sc;

  const sb = box(sc, { name: 'StatusBar', w: 412, h: 32, x: 0, y: 0, dir: 'HORIZONTAL', px: 20, pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED', bg: opts.barBg || C.canvas });
  txt(sb, '18:42', { size: 12, style: 'Semi Bold', color: C.text });
  txt(sb, 'codex.local.example · 5G · 92%', { size: 11, style: 'Medium', color: C.textSec });

  const tb = box(sc, { name: 'TopAppBar', w: 412, h: 56, x: 0, y: 32, dir: 'HORIZONTAL', px: 16, gap: 10, pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED', bg: opts.barBg || C.canvas });
  const left = box(tb, { name: 'Left', dir: 'HORIZONTAL', gap: 10, cAlign: 'CENTER' });
  if (opts.backTo) {
    const bk = box(left, { name: 'Voltar', w: 36, h: 36, r: 10, bg: C.surface, stroke: C.border, dir: 'HORIZONTAL', pAlign: 'CENTER', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED' });
    txt(bk, '←', { size: 16, style: 'Bold', color: C.text });
    link(bk, opts.backTo);
  }
  const titles = box(left, { name: 'TitleStack', dir: 'VERTICAL', gap: 1 });
  if (opts.crumb) txt(titles, opts.crumb, { size: 11, style: 'Medium', color: C.textSec });
  txt(titles, opts.title || name, { size: opts.crumb ? 16 : 20, style: 'Bold', color: C.text });

  if (opts.statusPill) {
    const sp = opts.statusPill;
    const p = badge(tb, sp.label, sp.color, sp.bg, sp.border);
    link(p, sp.dest);
  }

  const contentH = opts.bottomNav ? 747 : (opts.dock ? 707 : (opts.composer ? 755 : 803));
  const body = box(sc, { name: 'Body', w: 412, h: contentH, x: 0, y: 88, dir: 'VERTICAL', px: 16, pt: 8, pb: 16, gap: 12, pSize: 'FIXED', cSize: 'FIXED', clip: true });

  if (opts.bottomNav) {
    const nav = box(sc, { name: 'BottomNavBar', w: 412, h: 80, x: 0, y: 835, dir: 'HORIZONTAL', px: 12, pt: 8, pb: 18, gap: 6, pSize: 'FIXED', cSize: 'FIXED', bg: C.surface, stroke: C.border, cAlign: 'CENTER' });
    const tabs = [
      { k: 'home', l: 'Início', i: '⌂' },
      { k: 'linkedin', l: 'LinkedIn', i: 'in' },
      { k: 'projetos', l: 'Projetos', i: '⌘' },
      { k: 'estados', l: 'Servidor', i: '◉' }
    ];
    for (const tab of tabs) {
      const act = opts.bottomNav === tab.k;
      const it = box(nav, { name: 'Tab · ' + tab.l, dir: 'VERTICAL', py: 6, gap: 3, r: 12, bg: act ? C.primarySoft : C.surface, pAlign: 'CENTER', cAlign: 'CENTER', fillW: true });
      txt(it, tab.i, { size: 14, style: 'Bold', color: act ? C.primary : C.textSec });
      txt(it, tab.l, { size: 11, style: act ? 'Semi Bold' : 'Medium', color: act ? C.primary : C.textSec });
      link(it, tab.k);
    }
  }

  const gesture = rect(sc, 108, 4, C.text, 2, 152, 905, 0.34);
  gesture.name = 'GestureBar';
  return { sc, body };
}

function demandCard(parent, d) {
  const c = box(parent, { name: 'Card · ' + d.title, dir: 'VERTICAL', p: 14, gap: 8, r: 16, bg: C.surface, stroke: C.border, fillW: true, effects: shadowCard });
  const top = box(c, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
  txt(top, d.cat, { size: 11, style: 'Semi Bold', color: d.catColor || C.textSec });
  badge(top, d.status, d.stColor, d.stBg);
  txt(c, d.title, { size: 15, style: 'Semi Bold', color: C.text, lh: 20, fill: true });
  if (d.excerpt) txt(c, d.excerpt, { size: 13, color: C.textSec, lh: 18, fill: true });
  const foot = box(c, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
  txt(foot, d.meta, { size: 11, style: 'Medium', color: C.textTri });
  if (d.cta) txt(foot, d.cta, { size: 12, style: 'Semi Bold', color: C.primary });
  link(c, d.dest);
  return c;
}

function linkedInPreview(parent, version, bodyText, showMedia = true, locked = false) {
  const card = box(parent, { name: 'LinkedInPreview · ' + version, dir: 'VERTICAL', p: 14, gap: 10, r: 16, bg: C.surface, stroke: locked ? C.okBorder : C.border, fillW: true, effects: shadowCard });
  const head = box(card, { dir: 'HORIZONTAL', gap: 10, cAlign: 'CENTER', fillW: true });
  const av = box(head, { w: 40, h: 40, r: 999, bg: '#0A66C2', dir: 'HORIZONTAL', pAlign: 'CENTER', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED' });
  txt(av, 'RM', { size: 14, style: 'Bold', color: C.white });
  const author = box(head, { dir: 'VERTICAL', gap: 1, fillW: true });
  txt(author, 'Rafael Mendes', { size: 14, style: 'Semi Bold', color: C.text });
  txt(author, 'Engenheiro de Produto · Syncra · Público', { size: 11, color: C.textSec, fill: true });
  if (locked) badge(head, 'Congelado', C.ok, C.okBg);
  txt(card, bodyText, { size: 13.5, color: C.text, lh: 20, fill: true });
  if (showMedia) {
    const media = box(card, { name: 'AnexoSyncra', dir: 'VERTICAL', p: 14, gap: 6, r: 12, bg: C.syncraSoft, stroke: '#4C3378', fillW: true });
    txt(media, 'SYNCRA · VISÃO DE PRODUTO', { size: 10, style: 'Bold', color: C.syncra });
    txt(media, 'Menos ruído em chats. Mais fluxo por demanda.', { size: 15, style: 'Bold', color: C.text, lh: 20, fill: true });
    const bars = box(media, { dir: 'HORIZONTAL', gap: 8, cAlign: 'MAX', pt: 4 });
    rect(bars, 46, 34, C.borderStrong, 4);
    rect(bars, 46, 22, C.syncra, 4, 0, 0, 0.55);
    rect(bars, 46, 12, C.syncra, 4);
    txt(bars, '-52% mensagens dispersas (exemplo)', { size: 11, style: 'Medium', color: C.syncra });
  }
  const foot = box(card, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', pt: 6, fillW: true });
  txt(foot, 'Gostei   ·   Comentar   ·   Compartilhar', { size: 11, style: 'Medium', color: C.textTri });
  txt(foot, version, { size: 11, style: 'Semi Bold', color: C.textSec });
  return card;
}

function versionStrip(parent, ver, hash, note) {
  const s = box(parent, { name: 'VersionHashStrip', dir: 'HORIZONTAL', px: 12, py: 9, r: 10, bg: C.subtle, stroke: C.border, pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
  txt(s, ver + '  ·  Hash ' + hash, { size: 11, style: 'Semi Bold', color: C.text });
  txt(s, note, { size: 11, color: C.textSec });
  return s;
}

function approvalDock(sc, ver, approveDest, changeDest, rejectDest) {
  const d = box(sc, { name: 'ActionDockApproval', w: 412, h: 120, x: 0, y: 795, dir: 'VERTICAL', px: 16, pt: 12, pb: 18, gap: 8, pSize: 'FIXED', cSize: 'FIXED', bg: C.surface, stroke: C.border, effects: shadowSheet });
  button(d, 'Aprovar versão ' + ver, 'primary', approveDest);
  const row = box(d, { dir: 'HORIZONTAL', gap: 10, fillW: true });
  button(row, 'Solicitar alteração', 'secondary', changeDest);
  button(row, 'Recusar', 'ghostDanger', rejectDest);
  return d;
}

function sheetOverlay(sc, height, title, subtitle) {
  rect(sc, 412, 915, C.scrim, 0, 0, 0, 0.72).name = 'Scrim';
  const sh = box(sc, { name: 'BottomSheet', w: 412, h: height, x: 0, y: 915 - height, dir: 'VERTICAL', px: 20, pt: 12, pb: 26, gap: 12, rTop: 24, bg: C.surface, pSize: 'FIXED', cSize: 'FIXED', effects: shadowSheet });
  const hWrap = box(sh, { dir: 'HORIZONTAL', pAlign: 'CENTER', fillW: true });
  rect(hWrap, 40, 4, C.borderStrong, 2);
  txt(sh, title, { size: 18, style: 'Bold', color: C.text, fill: true });
  if (subtitle) txt(sh, subtitle, { size: 13, color: C.textSec, lh: 18, fill: true });
  return sh;
}

// =====================================================================
// 00 · IDENTIDADE, TOKENS & COMPONENTES
// =====================================================================
const ds = figma.createFrame();
ds.name = '00 · Identidade, Tokens & Componentes — FioCodex (Dark)';
ds.resize(1852, 460);
ds.x = 0; ds.y = 0;
ds.cornerRadius = 24;
ds.fills = solid(C.surface);
ds.strokes = solid(C.border);
ds.layoutMode = 'VERTICAL';
ds.paddingTop = 28; ds.paddingBottom = 28; ds.paddingLeft = 32; ds.paddingRight = 32;
ds.itemSpacing = 20;
page.appendChild(ds);

const dsHead = box(ds, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
const brand = box(dsHead, { dir: 'HORIZONTAL', gap: 14, cAlign: 'CENTER' });
const logo = box(brand, { w: 48, h: 48, r: 14, bg: '#3B66F5', dir: 'HORIZONTAL', pAlign: 'CENTER', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED' });
txt(logo, 'FC', { size: 18, style: 'Bold', color: C.white });
const bTxt = box(brand, { dir: 'VERTICAL', gap: 2 });
txt(bTxt, 'FioCodex — App Android Pessoal de Interação com Codex', { size: 22, style: 'Bold', color: C.text });
txt(bTxt, 'Modo Escuro (Graphite Slate) · Android 412×915 · Categorias LinkedIn (Syncra, Dia a Dia) & Projetos · Dados 100% Fictícios', { size: 13, color: C.textSec });
badge(dsHead, 'Servidor: codex.local.example', C.ok, C.okBg, C.okBorder);

const dsCols = box(ds, { dir: 'HORIZONTAL', gap: 28, fillW: true });

// Coluna Tokens
const colTok = box(dsCols, { dir: 'VERTICAL', gap: 10, fillW: true });
txt(colTok, 'PALETA SEMÂNTICA (DARK MODE)', { size: 11, style: 'Bold', color: C.textSec });
const swRow = box(colTok, { dir: 'HORIZONTAL', gap: 10 });
const swatches = [
  ['Canvas', C.canvas], ['Surface', C.surface], ['Primary', C.primary],
  ['Syncra', C.syncra], ['Dia a Dia', C.dia], ['Projetos', C.projetos],
  ['Aprovado', C.ok], ['Revisão', C.warn], ['Recusa', C.err]
];
for (const [nm, hx] of swatches) {
  const sw = box(swRow, { dir: 'VERTICAL', gap: 4, cAlign: 'CENTER' });
  const sq = box(sw, { w: 54, h: 40, r: 10, bg: hx, stroke: C.border, pSize: 'FIXED', cSize: 'FIXED' });
  txt(sw, nm, { size: 10, style: 'Semi Bold', color: C.text });
  txt(sw, hx, { size: 9, color: C.textTri });
}

// Coluna Tipografia
const colTyp = box(dsCols, { dir: 'VERTICAL', gap: 6, w: 340, pSize: 'AUTO', cSize: 'FIXED' });
txt(colTyp, 'ESCALA TIPOGRÁFICA (INTER)', { size: 11, style: 'Bold', color: C.textSec });
txt(colTyp, 'Display Title · 20px Bold', { size: 20, style: 'Bold', color: C.text });
txt(colTyp, 'Heading H2 · 15px Semi Bold', { size: 15, style: 'Semi Bold', color: C.text });
txt(colTyp, 'Body Editorial · 13.5px Regular (prévia LinkedIn)', { size: 13.5, color: C.textSec });
txt(colTyp, 'Meta Versão · v1.1 · Hash #4c8e1b · 11px Medium', { size: 11, style: 'Medium', color: C.textTri });

// Coluna Estados & Badges
const colSt = box(dsCols, { dir: 'VERTICAL', gap: 8, w: 460, pSize: 'AUTO', cSize: 'FIXED' });
txt(colSt, 'BADGES DE ESTADO & CONTROLES', { size: 11, style: 'Bold', color: C.textSec });
const bRow1 = box(colSt, { dir: 'HORIZONTAL', gap: 8 });
badge(bRow1, 'Aguardando aprovação', C.warn, C.warnBg);
badge(bRow1, 'Em revisão pelo Codex', C.projetos, C.projetosSoft);
badge(bRow1, 'Nova versão v1.1', C.primary, C.primarySoft);
const bRow2 = box(colSt, { dir: 'HORIZONTAL', gap: 8 });
badge(bRow2, 'Aprovado · Público', C.ok, C.okBg);
badge(bRow2, 'Recusado', C.err, C.errBg);
badge(bRow2, 'Servidor offline', C.err, C.errBg, C.errBorder);
const bRow3 = box(colSt, { dir: 'HORIZONTAL', gap: 8, fillW: true });
button(bRow3, 'Aprovar versão', 'primary');
button(bRow3, 'Solicitar alteração', 'secondary');
button(bRow3, 'Recusar', 'ghostDanger');

// =====================================================================
// TRILHA 1 (y = 540) — INÍCIO & CATEGORIAS LINKEDIN
// =====================================================================
const Y1 = 540, Y2 = 1540, Y3 = 2540, STEP = 468;

// 01 · INÍCIO
{
  const { body } = createScreen('home', '01 · Início (Central de Demandas)', 0, Y1, {
    title: 'FioCodex',
    statusPill: { label: 'Codex ativo', color: C.ok, bg: C.okBg, border: C.okBorder, dest: 'estados' },
    bottomNav: 'home'
  });

  const kpis = box(body, { dir: 'HORIZONTAL', gap: 12, fillW: true });
  const k1 = box(kpis, { dir: 'VERTICAL', p: 14, gap: 4, r: 16, bg: C.surface, stroke: C.border, fillW: true, effects: shadowCard });
  txt(k1, '2', { size: 24, style: 'Bold', color: C.warn });
  txt(k1, 'Para aprovar', { size: 13, style: 'Semi Bold', color: C.text });
  txt(k1, 'LinkedIn · Syncra & Dia a Dia', { size: 11, color: C.textSec, fill: true });
  link(k1, 'linkedin');

  const k2 = box(kpis, { dir: 'VERTICAL', p: 14, gap: 4, r: 16, bg: C.surface, stroke: C.border, fillW: true, effects: shadowCard });
  txt(k2, '4', { size: 24, style: 'Bold', color: C.projetos });
  txt(k2, 'Tarefas ativas', { size: 13, style: 'Semi Bold', color: C.text });
  txt(k2, '1 retorno do Codex pronto', { size: 11, color: C.textSec, fill: true });
  link(k2, 'projetos');

  txt(body, 'Aguardando sua decisão', { size: 15, style: 'Bold', color: C.text });

  demandCard(body, {
    cat: 'LINKEDIN › SYNCRA', catColor: C.syncra,
    status: 'Aguardando aprovação', stColor: C.warn, stBg: C.warnBg,
    title: 'Sincronização em tempo real sem ruído',
    excerpt: 'Muitas equipes ainda perdem horas copiando status entre planilhas e mensagens...',
    meta: 'v1.0 · #9f3a2c · há 12 min · 1 imagem', cta: 'Revisar →', dest: 'previewV1'
  });

  demandCard(body, {
    cat: 'LINKEDIN › DIA A DIA', catColor: C.dia,
    status: 'Nova versão v1.1', stColor: C.primary, stBg: C.primarySoft,
    title: 'Por que tirei demandas técnicas do WhatsApp',
    excerpt: 'Separar ideias de conteúdo e tarefas de código reduziu erros de contexto...',
    meta: 'v1.1 · #7b2d90 · há 38 min · Texto', cta: 'Comparar →', dest: 'diaADia'
  });

  txt(body, 'Espaços organizados', { size: 15, style: 'Bold', color: C.text });
  const spaces = box(body, { dir: 'VERTICAL', p: 12, gap: 10, r: 16, bg: C.surface, stroke: C.border, fillW: true });
  const rows = [
    ['LinkedIn', 'Syncra (2) · Dia a Dia (2)', C.linkedin, 'linkedin'],
    ['Projetos', 'FioCodex Android · Motor Syncra · Infra', C.projetos, 'projetos'],
    ['Servidor & Estados', 'Fila local · Logs · Modo offline', C.textSec, 'estados']
  ];
  for (const [t, s, col, dst] of rows) {
    const r = box(spaces, { dir: 'HORIZONTAL', py: 6, px: 8, r: 10, bg: C.subtle, pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    const l = box(r, { dir: 'VERTICAL', gap: 1 });
    txt(l, t, { size: 14, style: 'Semi Bold', color: col });
    txt(l, s, { size: 11, color: C.textSec });
    txt(r, '›', { size: 18, style: 'Bold', color: C.textTri });
    link(r, dst);
  }
}

// 02 · LINKEDIN (CATEGORIAS E SUBCATEGORIAS)
{
  const { body } = createScreen('linkedin', '02 · LinkedIn (Subcategorias)', STEP, Y1, {
    title: 'LinkedIn',
    statusPill: { label: '2 pendentes', color: C.warn, bg: C.warnBg, dest: 'syncra' },
    bottomNav: 'linkedin'
  });

  const chips = box(body, { dir: 'HORIZONTAL', gap: 8 });
  pill(chips, 'Todas (4)', true, 'linkedin');
  pill(chips, 'Syncra (2)', false, 'syncra');
  pill(chips, 'Dia a Dia (2)', false, 'diaADia');

  txt(body, 'Subcategorias editoriais', { size: 15, style: 'Bold', color: C.text });

  const subSyncra = box(body, { dir: 'VERTICAL', p: 14, gap: 6, r: 16, bg: C.surface, stroke: C.syncra, fillW: true, effects: shadowCard });
  const sTop = box(subSyncra, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
  txt(sTop, 'Syncra', { size: 16, style: 'Bold', color: C.syncra });
  badge(sTop, '1 para aprovar', C.warn, C.warnBg);
  txt(subSyncra, 'Posts de produto, novidades técnicas e casos práticos da Syncra.', { size: 13, color: C.textSec, lh: 18, fill: true });
  txt(subSyncra, 'Abrir fila da Syncra →', { size: 12, style: 'Semi Bold', color: C.primary });
  link(subSyncra, 'syncra');

  const subDia = box(body, { dir: 'VERTICAL', p: 14, gap: 6, r: 16, bg: C.surface, stroke: C.dia, fillW: true, effects: shadowCard });
  const dTop = box(subDia, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
  txt(dTop, 'Dia a Dia', { size: 16, style: 'Bold', color: C.dia });
  badge(dTop, '1 nova versão v1.1', C.primary, C.primarySoft);
  txt(subDia, 'Bastidores de engenharia, aprendizados pessoais e rotina com Codex.', { size: 13, color: C.textSec, lh: 18, fill: true });
  txt(subDia, 'Abrir fila Dia a Dia →', { size: 12, style: 'Semi Bold', color: C.primary });
  link(subDia, 'diaADia');

  txt(body, 'Últimas entregas do Codex', { size: 15, style: 'Bold', color: C.text });
  demandCard(body, {
    cat: 'LINKEDIN › SYNCRA', catColor: C.syncra,
    status: 'Aguardando aprovação', stColor: C.warn, stBg: C.warnBg,
    title: 'Sincronização em tempo real sem ruído',
    meta: 'v1.0 · #9f3a2c · Perfil Público', cta: 'Abrir prévia →', dest: 'previewV1'
  });
  demandCard(body, {
    cat: 'LINKEDIN › DIA A DIA', catColor: C.dia,
    status: 'Nova versão v1.1', stColor: C.primary, stBg: C.primarySoft,
    title: 'Por que tirei demandas técnicas do WhatsApp',
    meta: 'v1.1 · Revisado após feedback', cta: 'Ver diff →', dest: 'novaAprovacao'
  });
}

// 03 · LINKEDIN > SYNCRA
{
  const { body } = createScreen('syncra', '03 · LinkedIn > Syncra', STEP * 2, Y1, {
    crumb: 'LinkedIn', title: 'Syncra', backTo: 'linkedin',
    statusPill: { label: 'Subcategoria', color: C.syncra, bg: C.syncraSoft },
    bottomNav: 'linkedin'
  });

  const flt = box(body, { dir: 'HORIZONTAL', gap: 6 });
  pill(flt, 'Todos (4)', true, 'syncra');
  pill(flt, 'Aprovar (1)', false, 'previewV1');
  pill(flt, 'Revisão (1)', false, 'revisando');

  demandCard(body, {
    cat: 'PAUTA #14 · VERSÃO v1.0', catColor: C.syncra,
    status: 'Aguardando aprovação', stColor: C.warn, stBg: C.warnBg,
    title: 'Sincronização em tempo real sem ruído',
    excerpt: 'Preparado pelo Codex com card visual 16:9. Requer aprovação explícita.',
    meta: 'Hash #9f3a2c · Público', cta: 'Revisar v1.0 →', dest: 'previewV1'
  });

  demandCard(body, {
    cat: 'PAUTA #15 · EM AJUSTE', catColor: C.projetos,
    status: 'Em revisão pelo Codex', stColor: C.projetos, stBg: C.projetosSoft,
    title: 'Checklist de migração para times pequenos',
    excerpt: 'Alteração solicitada há 5 min: incluir exemplo prático de onboarding.',
    meta: 'Gerando v1.1 no servidor...', cta: 'Acompanhar →', dest: 'revisando'
  });

  demandCard(body, {
    cat: 'PAUTA #12 · PUBLICAÇÃO', catColor: C.ok,
    status: 'Aprovado · Público', stColor: C.ok, stBg: C.okBg,
    title: 'Como reduzimos 40% do retrabalho semanal',
    meta: 'v1.1 · #4c8e1b · Agendado Qui 09:00', cta: 'Auditoria →', dest: 'posAprovacao'
  });

  demandCard(body, {
    cat: 'PAUTA #11 · ARQUIVADO', catColor: C.err,
    status: 'Recusado', stColor: C.err, stBg: C.errBg,
    title: 'Comparativo genérico de ferramentas',
    meta: 'v1.0 · Motivo: Tom promocional excessivo', cta: 'Ver estado →', dest: 'estados'
  });
}

// 04 · LINKEDIN > DIA A DIA
{
  const { body } = createScreen('diaADia', '04 · LinkedIn > Dia a Dia', STEP * 3, Y1, {
    crumb: 'LinkedIn', title: 'Dia a Dia', backTo: 'linkedin',
    statusPill: { label: 'Subcategoria', color: C.dia, bg: C.diaSoft },
    bottomNav: 'linkedin'
  });

  const info = box(body, { dir: 'VERTICAL', p: 12, gap: 4, r: 12, bg: C.diaSoft, fillW: true });
  txt(info, 'Linha editorial pessoal', { size: 12, style: 'Bold', color: C.dia });
  txt(info, 'Textos curtos em primeira pessoa sobre bastidores, organização e uso do Codex no servidor.', { size: 12, color: C.text, lh: 17, fill: true });

  demandCard(body, {
    cat: 'PAUTA #19 · REVISADA', catColor: C.dia,
    status: 'Nova versão v1.1', stColor: C.primary, stBg: C.primarySoft,
    title: 'Por que tirei demandas técnicas do WhatsApp',
    excerpt: 'Codex encurtou a abertura e removeu jargões conforme seu pedido anterior.',
    meta: 'v1.1 · #7b2d90 · Pronta para nova aprovação', cta: 'Comparar →', dest: 'novaAprovacao'
  });

  demandCard(body, {
    cat: 'PAUTA #20 · RASCUNHO', catColor: C.textSec,
    status: 'Aguardando aprovação', stColor: C.warn, stBg: C.warnBg,
    title: 'Aprovação por hash antes de publicar no LinkedIn',
    excerpt: 'Como um passo simples de confirmação evita postar rascunho desatualizado.',
    meta: 'v1.0 · #2e9a11 · Somente texto', cta: 'Abrir prévia →', dest: 'previewV1'
  });

  demandCard(body, {
    cat: 'PAUTA #17 · CONCLUÍDO', catColor: C.ok,
    status: 'Aprovado · Público', stColor: C.ok, stBg: C.okBg,
    title: 'Rotina de 15 minutos revisando entregas do servidor',
    meta: 'v1.0 · Publicado em 26/12 às 08:30', cta: 'Auditoria →', dest: 'posAprovacao'
  });
}

// =====================================================================
// TRILHA 2 (y = 1540) — PRÉVIA, APROVAÇÃO EXATA, RECUSA, ALTERAÇÃO, DIFF
// =====================================================================
const postV1 =
  'Muitas equipes ainda perdem horas copiando status entre planilhas, mensagens e quadros de tarefas.\n\n' +
  'Na Syncra, testamos uma abordagem simples: cada atualização de tarefa dispara apenas o resumo necessário no canal certo, sem ruído.\n\n' +
  'Em 3 semanas de uso interno, cortamos reuniões de alinhamento pela metade.\n\n' +
  'Como vocês evitam ruído operacional hoje?\n#Syncra #ProdutoDigital #Produtividade';

// 05 · PRÉVIA DA PUBLICAÇÃO (v1.0)
{
  const { sc, body } = createScreen('previewV1', '05 · Prévia da Publicação (v1.0)', 0, Y2, {
    crumb: 'LinkedIn › Syncra', title: 'Prévia da publicação', backTo: 'syncra',
    statusPill: { label: 'v1.0', color: C.warn, bg: C.warnBg },
    dock: true
  });

  const ctx = box(body, { dir: 'VERTICAL', p: 10, gap: 2, r: 10, bg: C.codexBg, stroke: C.codexBorder, fillW: true });
  txt(ctx, 'Preparado pelo Codex · Pauta #14', { size: 11, style: 'Bold', color: C.projetos });
  txt(ctx, 'Leitura estimada: 35s · 418 caracteres · Nenhuma publicação automática sem sua aprovação.', { size: 11.5, color: C.textSec, lh: 16, fill: true });

  versionStrip(body, 'Versão v1.0', '#9f3a2c', 'Congelada p/ revisão');
  linkedInPreview(body, 'v1.0', postV1, true, false);
  approvalDock(sc, 'v1.0', 'confirmarV1', 'solicitarAlteracao', 'recusarV1');
}

// 06 · CONFIRMAÇÃO PÚBLICA DA VERSÃO EXATA (v1.0)
{
  const { sc, body } = createScreen('confirmarV1', '06 · Confirmação Pública (Versão Exata v1.0)', STEP, Y2, {
    crumb: 'LinkedIn › Syncra', title: 'Prévia da publicação', backTo: 'previewV1',
    statusPill: { label: 'v1.0', color: C.warn, bg: C.warnBg }
  });
  versionStrip(body, 'Versão v1.0', '#9f3a2c', 'Congelada');
  linkedInPreview(body, 'v1.0', postV1, false, false);

  const sh = sheetOverlay(sc, 560, 'Confirmar aprovação pública', 'Verifique a versão exata antes de autorizar o servidor Codex.');
  const warnBox = box(sh, { dir: 'VERTICAL', p: 12, gap: 4, r: 12, bg: C.warnBg, stroke: C.warnBorder, fillW: true });
  txt(warnBox, 'ATENÇÃO: AÇÃO PÚBLICA', { size: 11, style: 'Bold', color: C.warn });
  txt(warnBox, 'Esta aprovação autoriza a publicação no seu perfil público do LinkedIn somente se o hash da versão bater exatamente.', { size: 12, color: C.text, lh: 17, fill: true });

  const frozen = box(sh, { dir: 'VERTICAL', p: 12, gap: 4, r: 12, bg: C.subtle, stroke: C.border, fillW: true });
  txt(frozen, 'LinkedIn › Syncra · Perfil Público', { size: 12, style: 'Semi Bold', color: C.syncra });
  txt(frozen, 'Versão exata: v1.0 · Hash #9f3a2c', { size: 12, style: 'Bold', color: C.text });
  txt(frozen, '"Muitas equipes ainda perdem horas copiando status..." (+ 1 imagem)', { size: 12, color: C.textSec, fill: true });

  const sched = box(sh, { dir: 'HORIZONTAL', p: 10, r: 10, bg: C.primarySoft, stroke: C.primary, pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
  txt(sched, '● Agendar próximo horário ideal', { size: 12, style: 'Semi Bold', color: C.primary });
  txt(sched, 'Amanhã, 09:00', { size: 12, style: 'Medium', color: C.text });

  const chk = box(sh, { dir: 'HORIZONTAL', p: 10, gap: 10, r: 10, bg: C.okBg, stroke: C.okBorder, cAlign: 'CENTER', fillW: true });
  txt(chk, '☑', { size: 16, style: 'Bold', color: C.ok });
  txt(chk, 'Confirmo que revisei o texto e a imagem exatos da versão v1.0 para publicação pública.', { size: 12, style: 'Medium', color: C.text, lh: 16, fill: true });

  button(sh, 'Confirmar publicação da v1.0', 'success', 'posAprovacao');
  button(sh, 'Voltar à prévia', 'ghost', 'previewV1');
}

// 07 · RECUSAR PUBLICAÇÃO (v1.0)
{
  const { sc, body } = createScreen('recusarV1', '07 · Recusar Publicação (v1.0)', STEP * 2, Y2, {
    crumb: 'LinkedIn › Syncra', title: 'Prévia da publicação', backTo: 'previewV1',
    statusPill: { label: 'v1.0', color: C.err, bg: C.errBg }
  });
  versionStrip(body, 'Versão v1.0', '#9f3a2c', 'Em análise');
  linkedInPreview(body, 'v1.0', postV1, false, false);

  const sh = sheetOverlay(sc, 470, 'Recusar versão v1.0', 'O conteúdo não será publicado e ficará registrado como recusado no histórico.');
  txt(sh, 'Motivo principal', { size: 12, style: 'Semi Bold', color: C.textSec });
  const r1 = box(sh, { dir: 'HORIZONTAL', gap: 8 });
  pill(r1, 'Tom fora da marca', true);
  pill(r1, 'Tema repetido', false);
  const r2 = box(sh, { dir: 'HORIZONTAL', gap: 8 });
  pill(r2, 'Informação imprecisa', false);
  pill(r2, 'Não publicar agora', false);

  const note = box(sh, { dir: 'VERTICAL', p: 12, r: 12, bg: C.subtle, stroke: C.borderStrong, fillW: true });
  txt(note, 'Observação opcional para o Codex:', { size: 11, style: 'Semi Bold', color: C.textSec });
  txt(note, 'Abertura soou comercial demais. Prefiro foco técnico real de rotina.', { size: 13, color: C.text, lh: 18, fill: true });

  const tog = box(sh, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
  txt(tog, 'Arquivar pauta definitivamente', { size: 13, style: 'Medium', color: C.text });
  badge(tog, 'Ativo', C.err, C.errBg);

  button(sh, 'Confirmar recusa da v1.0', 'danger', 'syncra');
  button(sh, 'Cancelar', 'ghost', 'previewV1');
}

// 08 · SOLICITAR ALTERAÇÃO AO CODEX (v1.0 → v1.1)
{
  const { sc, body } = createScreen('solicitarAlteracao', '08 · Solicitar Alteração (v1.0 → v1.1)', STEP * 3, Y2, {
    crumb: 'LinkedIn › Syncra', title: 'Prévia da publicação', backTo: 'previewV1',
    statusPill: { label: 'v1.0', color: C.warn, bg: C.warnBg }
  });
  versionStrip(body, 'Versão v1.0', '#9f3a2c', 'Base do ajuste');
  linkedInPreview(body, 'v1.0', postV1, false, false);

  const sh = sheetOverlay(sc, 530, 'Solicitar alteração ao Codex', 'O Codex criará uma nova versão v1.1 que exigirá nova aprovação.');
  txt(sh, 'Atalhos de ajuste', { size: 12, style: 'Semi Bold', color: C.textSec });
  const c1 = box(sh, { dir: 'HORIZONTAL', gap: 8 });
  pill(c1, 'Mais direto', true);
  pill(c1, 'Tom pessoal', true);
  pill(c1, 'Trocar CTA', true);

  const inp = box(sh, { dir: 'VERTICAL', p: 12, gap: 6, r: 12, bg: C.subtle, stroke: C.primary, fillW: true });
  txt(inp, 'Instrução para o Codex', { size: 11, style: 'Bold', color: C.primary });
  txt(inp, 'Deixe o primeiro parágrafo mais direto, troque "planilhas" por "chats misturados" e encerre perguntando como o leitor separa tarefas técnicas de conteúdo.', { size: 13, color: C.text, lh: 19, fill: true });

  const keep = box(sh, { dir: 'HORIZONTAL', p: 10, r: 10, bg: C.surface, stroke: C.border, pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
  txt(keep, 'Manter imagem anexa da Syncra', { size: 12.5, style: 'Medium', color: C.text });
  badge(keep, 'Sim', C.ok, C.okBg);

  button(sh, 'Enviar ajuste para o Codex', 'primary', 'revisando');
  button(sh, 'Cancelar', 'ghost', 'previewV1');
}

// =====================================================================
// TRILHA 3 (y = 2540) — REVISÃO, NOVA APROVAÇÃO, PÓS-APROVAÇÃO & PROJETOS
// =====================================================================

// 09 · CODEX REVISANDO (v1.1 EM ANDAMENTO)
{
  const { body } = createScreen('revisando', '09 · Codex Revisando (Gerando v1.1)', 0, Y3, {
    crumb: 'LinkedIn › Syncra', title: 'Revisão em andamento', backTo: 'syncra',
    statusPill: { label: 'Processando', color: C.warn, bg: C.warnBg }
  });

  const banner = box(body, { dir: 'VERTICAL', p: 14, gap: 6, r: 14, bg: C.warnBg, stroke: C.warnBorder, fillW: true });
  txt(banner, 'Codex está gerando a versão v1.1 no servidor', { size: 14, style: 'Bold', color: C.warn });
  txt(banner, 'A aprovação da v1.0 foi suspensa automaticamente até você conferir a nova versão.', { size: 12, color: C.text, lh: 17, fill: true });

  const req = box(body, { dir: 'VERTICAL', p: 14, gap: 6, r: 14, bg: C.surface, stroke: C.border, fillW: true });
  txt(req, 'SEU PEDIDO ENVIADO ÀS 18:32', { size: 11, style: 'Bold', color: C.textSec });
  txt(req, '"Deixe o primeiro parágrafo mais direto, troque planilhas por chats misturados e ajuste o fechamento."', { size: 13, color: C.text, lh: 18, fill: true });

  const sk = box(body, { dir: 'VERTICAL', p: 16, gap: 10, r: 16, bg: C.surface, stroke: C.border, fillW: true });
  txt(sk, 'Prévia v1.1 sendo preparada...', { size: 12, style: 'Semi Bold', color: C.textTri });
  rect(sk, 340, 14, C.subtle, 6);
  rect(sk, 300, 14, C.subtle, 6);
  rect(sk, 320, 14, C.subtle, 6);
  rect(sk, 220, 14, C.subtle, 6);
  rect(sk, 340, 110, C.subtle, 10);

  button(body, 'Abrir versão v1.1 pronta (simular retorno)', 'primary', 'novaAprovacao');
  button(body, 'Continuar navegando no Início', 'secondary', 'home');
}

// 10 · NOVA APROVAÇÃO (v1.1 COM DIFF)
{
  const { sc, body } = createScreen('novaAprovacao', '10 · Nova Aprovação (v1.1 com Diff)', STEP, Y3, {
    crumb: 'LinkedIn › Syncra', title: 'Revisar nova versão', backTo: 'syncra',
    statusPill: { label: 'v1.1 Nova', color: C.primary, bg: C.primarySoft },
    dock: true
  });

  const note = box(body, { dir: 'VERTICAL', p: 10, gap: 3, r: 10, bg: C.codexBg, stroke: C.codexBorder, fillW: true });
  txt(note, 'Codex aplicou seu ajuste (v1.0 → v1.1)', { size: 12, style: 'Bold', color: C.projetos });
  txt(note, 'Abertura encurtada, termo "chats misturados" aplicado e novo fechamento. Nova aprovação obrigatória.', { size: 11.5, color: C.textSec, lh: 16, fill: true });

  const seg = box(body, { dir: 'HORIZONTAL', p: 4, gap: 4, r: 10, bg: C.subtle, fillW: true });
  const s1 = box(seg, { dir: 'HORIZONTAL', py: 7, r: 8, bg: C.subtle, pAlign: 'CENTER', fillW: true });
  txt(s1, 'Prévia v1.1', { size: 12, style: 'Medium', color: C.textSec });
  const s2 = box(seg, { dir: 'HORIZONTAL', py: 7, r: 8, bg: C.surface, stroke: C.border, pAlign: 'CENTER', fillW: true });
  txt(s2, 'Comparar v1.0 → v1.1', { size: 12, style: 'Semi Bold', color: C.primary });

  versionStrip(body, 'Versão v1.1', '#4c8e1b', 'Substitui #9f3a2c');

  const diff = box(body, { name: 'DiffBlock', dir: 'VERTICAL', p: 14, gap: 8, r: 16, bg: C.surface, stroke: C.border, fillW: true, effects: shadowCard });
  txt(diff, 'ALTERAÇÕES NA ABERTURA', { size: 10, style: 'Bold', color: C.textSec });
  const rem1 = box(diff, { dir: 'VERTICAL', p: 8, r: 8, bg: C.diffRem, fillW: true });
  txt(rem1, '- Muitas equipes ainda perdem horas copiando status entre planilhas, mensagens e quadros de tarefas.', { size: 12.5, color: C.err, lh: 17, strike: true, fill: true });
  const add1 = box(diff, { dir: 'VERTICAL', p: 8, r: 8, bg: C.diffAdd, fillW: true });
  txt(add1, '+ Perder decisões importantes no meio de chats misturados custa caro no fim da semana.', { size: 12.5, style: 'Medium', color: C.ok, lh: 17, fill: true });

  txt(diff, 'TRECHO MANTIDO', { size: 10, style: 'Bold', color: C.textSec });
  txt(diff, 'Na Syncra, testamos uma abordagem simples: cada atualização dispara apenas o resumo necessário no canal certo, sem ruído.', { size: 12.5, color: C.textSec, lh: 17, fill: true });

  txt(diff, 'ALTERAÇÃO NO FECHAMENTO', { size: 10, style: 'Bold', color: C.textSec });
  const rem2 = box(diff, { dir: 'VERTICAL', p: 8, r: 8, bg: C.diffRem, fillW: true });
  txt(rem2, '- Como vocês evitam ruído operacional hoje?', { size: 12.5, color: C.err, strike: true, fill: true });
  const add2 = box(diff, { dir: 'VERTICAL', p: 8, r: 8, bg: C.diffAdd, fillW: true });
  txt(add2, '+ Como você separa tarefas técnicas de ideias de conteúdo na sua rotina?', { size: 12.5, style: 'Medium', color: C.ok, lh: 17, fill: true });

  approvalDock(sc, 'v1.1', 'confirmarV11', 'solicitarAlteracao', 'recusarV1');
}

// 11 · CONFIRMAÇÃO PÚBLICA DA VERSÃO EXATA (v1.1)
{
  const { sc, body } = createScreen('confirmarV11', '11 · Confirmação Pública (Versão Exata v1.1)', STEP * 2, Y3, {
    crumb: 'LinkedIn › Syncra', title: 'Revisar nova versão', backTo: 'novaAprovacao',
    statusPill: { label: 'v1.1', color: C.primary, bg: C.primarySoft }
  });
  versionStrip(body, 'Versão v1.1', '#4c8e1b', 'Pronta p/ confirmar');

  const sh = sheetOverlay(sc, 560, 'Confirmar nova aprovação (v1.1)', 'Você está aprovando a versão revisada v1.1 para publicação pública.');
  const warnBox = box(sh, { dir: 'VERTICAL', p: 12, gap: 4, r: 12, bg: C.warnBg, stroke: C.warnBorder, fillW: true });
  txt(warnBox, 'PUBLICAÇÃO PÚBLICA EXATA', { size: 11, style: 'Bold', color: C.warn });
  txt(warnBox, 'O servidor publicará exclusivamente o hash #4c8e1b (v1.1). A versão v1.0 foi descartada.', { size: 12, color: C.text, lh: 17, fill: true });

  const frozen = box(sh, { dir: 'VERTICAL', p: 12, gap: 4, r: 12, bg: C.subtle, stroke: C.border, fillW: true });
  txt(frozen, 'LinkedIn › Syncra · Perfil Público', { size: 12, style: 'Semi Bold', color: C.syncra });
  txt(frozen, 'Versão exata: v1.1 · Hash #4c8e1b', { size: 12, style: 'Bold', color: C.text });
  txt(frozen, '"Perder decisões importantes no meio de chats misturados..." (+ 1 imagem)', { size: 12, color: C.textSec, fill: true });

  const sched = box(sh, { dir: 'HORIZONTAL', p: 10, r: 10, bg: C.primarySoft, stroke: C.primary, pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
  txt(sched, '● Agendar publicação', { size: 12, style: 'Semi Bold', color: C.primary });
  txt(sched, '29/12 às 09:00', { size: 12, style: 'Medium', color: C.text });

  const chk = box(sh, { dir: 'HORIZONTAL', p: 10, gap: 10, r: 10, bg: C.okBg, stroke: C.okBorder, cAlign: 'CENTER', fillW: true });
  txt(chk, '☑', { size: 16, style: 'Bold', color: C.ok });
  txt(chk, 'Revisei o comparativo da v1.1 e autorizo a publicação pública desta versão exata.', { size: 12, style: 'Medium', color: C.text, lh: 16, fill: true });

  button(sh, 'Confirmar publicação da v1.1', 'success', 'posAprovacao');
  button(sh, 'Voltar ao comparativo', 'ghost', 'novaAprovacao');
}

// 12 · PÓS-APROVAÇÃO & AUDITORIA (v1.1)
{
  const { body } = createScreen('posAprovacao', '12 · Pós-Aprovação & Auditoria (v1.1)', STEP * 3, Y3, {
    crumb: 'LinkedIn › Syncra', title: 'Publicação aprovada', backTo: 'syncra',
    statusPill: { label: 'Aprovado · Público', color: C.ok, bg: C.okBg, border: C.okBorder }
  });

  const okCard = box(body, { dir: 'VERTICAL', p: 14, gap: 6, r: 16, bg: C.okBg, stroke: C.okBorder, fillW: true });
  txt(okCard, '✓ Versão v1.1 aprovada para publicação pública', { size: 15, style: 'Bold', color: C.ok });
  txt(okCard, 'Hash #4c8e1b · Aprovado em 28/12 às 18:45 · Agendado: 29/12 09:00', { size: 11.5, style: 'Medium', color: C.text, fill: true });

  const postV11 =
    'Perder decisões importantes no meio de chats misturados custa caro no fim da semana.\n\n' +
    'Na Syncra, testamos uma abordagem simples: cada atualização dispara apenas o resumo necessário no canal certo, sem ruído.\n\n' +
    'Como você separa tarefas técnicas de ideias de conteúdo na sua rotina?\n#Syncra #ProdutoDigital';
  linkedInPreview(body, 'v1.1 · #4c8e1b', postV11, false, true);

  const audit = box(body, { dir: 'VERTICAL', p: 14, gap: 8, r: 16, bg: C.surface, stroke: C.border, fillW: true });
  txt(audit, 'TRILHA DE AUDITORIA', { size: 11, style: 'Bold', color: C.textSec });
  const evs = [
    '18:10 · Codex gerou v1.0 (#9f3a2c)',
    '18:32 · Você solicitou alteração (chats misturados + CTA)',
    '18:34 · Codex gerou v1.1 (#4c8e1b)',
    '18:45 · Você confirmou aprovação pública da v1.1'
  ];
  for (const e of evs) txt(audit, e, { size: 12, color: C.text, fill: true });

  const actions = box(body, { dir: 'HORIZONTAL', gap: 10, fillW: true });
  button(actions, 'Voltar para Syncra', 'primary', 'syncra');
  button(actions, 'Ir para Início', 'secondary', 'home');
}

// =====================================================================
// TRILHA 4 (y = 3540) — PROJETOS, TAREFAS, THREAD CODEX & ESTADOS
// =====================================================================
const Y4 = 3540;

// 13 · PROJETOS (LISTA)
{
  const { body } = createScreen('projetos', '13 · Projetos (Lista Ativa)', 0, Y4, {
    title: 'Projetos',
    statusPill: { label: 'Codex ativo', color: C.ok, bg: C.okBg, dest: 'estados' },
    bottomNav: 'projetos'
  });

  const search = box(body, { dir: 'HORIZONTAL', px: 12, py: 10, r: 10, bg: C.surface, stroke: C.border, fillW: true });
  txt(search, 'Buscar projeto, tarefa ou branch...', { size: 13, color: C.textTri });

  const projs = [
    { name: 'FioCodex Android', tag: 'App Pessoal', pct: 230, stat: '5/8 tarefas · 1 aguardando validação', log: 'codex: contrato de hash pronto há 14 min', dest: 'projetoDetalhe' },
    { name: 'Motor Editorial Syncra', tag: 'Automação', pct: 140, stat: '2/5 tarefas · 1 bloqueada', log: 'codex: validou schema de rascunhos 16:20', dest: 'projetoDetalhe' },
    { name: 'Infra Pessoal', tag: 'Servidor', pct: 300, stat: '9/10 tarefas · rotina estável', log: 'codex: check diário sem alertas', dest: 'estados' }
  ];
  for (const pr of projs) {
    const c = box(body, { dir: 'VERTICAL', p: 14, gap: 8, r: 16, bg: C.surface, stroke: C.border, fillW: true, effects: shadowCard });
    const h = box(c, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(h, pr.name, { size: 16, style: 'Bold', color: C.text });
    badge(h, pr.tag, C.projetos, C.projetosSoft);
    const bar = box(c, { w: 348, h: 6, r: 999, bg: C.subtle, pSize: 'FIXED', cSize: 'FIXED', clip: true });
    rect(bar, pr.pct, 6, C.projetos, 999);
    txt(c, pr.stat, { size: 12.5, style: 'Medium', color: C.textSec });
    txt(c, pr.log, { size: 11, style: 'Medium', color: C.textTri });
    link(c, pr.dest);
  }
}

// 14 · DETALHE DO PROJETO > TAREFAS
{
  const { body } = createScreen('projetoDetalhe', '14 · Projeto > FioCodex Android', STEP, Y4, {
    crumb: 'Projetos', title: 'FioCodex Android', backTo: 'projetos',
    statusPill: { label: 'repo-exemplo', color: C.projetos, bg: C.projetosSoft },
    bottomNav: 'projetos'
  });

  const tabs = box(body, { dir: 'HORIZONTAL', gap: 8 });
  pill(tabs, 'Tarefas (8)', true, 'projetoDetalhe');
  pill(tabs, 'Entregas (2)', false, 'tarefaThread');
  pill(tabs, 'Logs', false, 'estados');

  const tasks = [
    { ico: '●', t: 'Definir payload de aprovação de versão exata', b: 'Codex respondeu', bc: C.primary, bb: C.primarySoft, sub: '2 arquivos sugeridos · pronto para validação', dest: 'tarefaThread' },
    { ico: '◐', t: 'Notificações separadas por categoria', b: 'Codex executando', bc: C.warn, bb: C.warnBg, sub: 'Estimativa: 2 min no servidor', dest: 'tarefaThread' },
    { ico: '○', t: 'Fila local quando servidor estiver offline', b: 'Na fila', bc: C.textSec, bb: C.subtle, sub: 'Aguardando priorização', dest: 'estados' },
    { ico: '✓', t: 'Taxonomia LinkedIn (Syncra, Dia a Dia) e Projetos', b: 'Concluída', bc: C.ok, bb: C.okBg, sub: 'Validado ontem às 21:15', dest: 'projetoDetalhe' }
  ];
  for (const tk of tasks) {
    const r = box(body, { dir: 'VERTICAL', p: 13, gap: 6, r: 14, bg: C.surface, stroke: C.border, fillW: true, effects: shadowCard });
    const top = box(r, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(top, tk.ico + '  ' + tk.t, { size: 13.5, style: 'Semi Bold', color: C.text, fill: true });
    const bot = box(r, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(bot, tk.sub, { size: 11.5, color: C.textSec });
    badge(bot, tk.b, tk.bc, tk.bb);
    link(r, tk.dest);
  }
}

// 15 · THREAD DA TAREFA #12 (INTERAÇÃO COM CODEX)
{
  const { sc, body } = createScreen('tarefaThread', '15 · Thread da Tarefa #12 (Codex)', STEP * 2, Y4, {
    crumb: 'FioCodex Android', title: 'Tarefa #12', backTo: 'projetoDetalhe',
    statusPill: { label: 'Validação', color: C.primary, bg: C.primarySoft },
    composer: true
  });

  const head = box(body, { dir: 'VERTICAL', p: 12, gap: 3, r: 12, bg: C.subtle, stroke: C.border, fillW: true });
  txt(head, 'Definir payload de aprovação de versão exata', { size: 13.5, style: 'Semi Bold', color: C.text, fill: true });
  txt(head, 'Branch: feat/approval-hash · Escopo isolado da tarefa', { size: 11, color: C.textSec });

  const uMsg = box(body, { dir: 'VERTICAL', p: 12, gap: 4, r: 14, bg: C.surface, stroke: C.border, fillW: true });
  txt(uMsg, 'Você · 18:18', { size: 11, style: 'Semi Bold', color: C.textSec });
  txt(uMsg, 'Codex, estruture o contrato garantindo que o servidor só publique se o content_sha256 bater com a versão aprovada.', { size: 13, color: C.text, lh: 18, fill: true });

  const cMsg = box(body, { dir: 'VERTICAL', p: 12, gap: 8, r: 14, bg: C.codexBg, stroke: C.codexBorder, fillW: true });
  txt(cMsg, 'Codex · servidor · 18:20', { size: 11, style: 'Bold', color: C.projetos });
  txt(cMsg, 'Contrato preparado com version_id, content_sha256 e approved_at. Qualquer alteração de texto invalida a aprovação anterior automaticamente.', { size: 13, color: C.text, lh: 18, fill: true });

  const files = box(cMsg, { dir: 'VERTICAL', p: 10, gap: 4, r: 10, bg: C.surface, stroke: C.border, fillW: true });
  txt(files, 'docs/approval-contract.md   (+42 -0)', { size: 11.5, style: 'Semi Bold', color: C.text });
  txt(files, 'schemas/approval.json       (+28 -0)', { size: 11.5, style: 'Semi Bold', color: C.text });

  const acts = box(cMsg, { dir: 'HORIZONTAL', gap: 8, fillW: true });
  button(acts, 'Aprovar entrega', 'success', 'projetoDetalhe');
  button(acts, 'Pedir ajuste', 'secondary', 'solicitarAlteracao');

  const comp = box(sc, { name: 'Composer', w: 412, h: 72, x: 0, y: 843, dir: 'HORIZONTAL', px: 16, py: 12, gap: 10, pSize: 'FIXED', cSize: 'FIXED', bg: C.surface, stroke: C.border, cAlign: 'CENTER' });
  const field = box(comp, { dir: 'HORIZONTAL', px: 12, py: 10, r: 10, bg: C.subtle, fillW: true });
  txt(field, 'Responder ao Codex nesta tarefa...', { size: 13, color: C.textTri });
  const send = box(comp, { w: 44, h: 40, r: 10, bg: '#3B66F5', dir: 'HORIZONTAL', pAlign: 'CENTER', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED' });
  txt(send, '↑', { size: 16, style: 'Bold', color: C.white });
  link(send, 'projetoDetalhe');
}

// 16 · ESTADOS ESPECIAIS (OFFLINE, VAZIO E TRAVA DE SEGURANÇA)
{
  const { body } = createScreen('estados', '16 · Estados (Offline · Vazio · Trava)', STEP * 3, Y4, {
    crumb: 'Servidor Codex', title: 'Estados & Resiliência', backTo: 'home',
    statusPill: { label: 'Servidor offline', color: C.err, bg: C.errBg, border: C.errBorder },
    bottomNav: 'estados'
  });

  const off = box(body, { dir: 'VERTICAL', p: 14, gap: 6, r: 14, bg: C.errBg, stroke: C.errBorder, fillW: true });
  txt(off, 'Sem conexão com codex.local.example', { size: 14, style: 'Bold', color: C.err });
  txt(off, 'Última sincronização há 6 min. Publicações públicas ficam bloqueadas até validar o hash no servidor.', { size: 12, color: C.text, lh: 17, fill: true });
  button(off, 'Aprovar publicação pública (bloqueado offline)', 'primary', null, true);
  button(off, 'Tentar reconectar agora', 'secondary', 'home');

  const empty = box(body, { dir: 'VERTICAL', p: 16, gap: 8, r: 16, bg: C.surface, stroke: C.border, cAlign: 'CENTER', fillW: true });
  badge(empty, 'Estado Vazio · LinkedIn › Artigos', C.textSec, C.subtle);
  txt(empty, 'Nenhum rascunho em Artigos', { size: 15, style: 'Bold', color: C.text, align: 'CENTER' });
  txt(empty, 'Peça ao Codex para preparar a primeira pauta longa desta subcategoria.', { size: 12.5, color: C.textSec, align: 'CENTER', lh: 18, fill: true });
  button(empty, 'Solicitar primeira pauta', 'primary', 'syncra');

  const queue = box(body, { dir: 'VERTICAL', p: 14, gap: 4, r: 14, bg: C.surface, stroke: C.border, fillW: true });
  txt(queue, 'FILA LOCAL OFFLINE (1 ITEM)', { size: 11, style: 'Bold', color: C.textSec });
  txt(queue, 'Nota salva em Caixa Rápida — será enviada ao Codex assim que a conexão voltar.', { size: 12, color: C.text, lh: 17, fill: true });
}

// =====================================================================
// CONEXÕES DO PROTÓTIPO INTERATIVO (createInteractionAsync)
// =====================================================================
let interactionCount = 0;
for (const [origin, destKey] of links) {
  const dest = screens[destKey];
  let source = origin;
  while (source.parent && source.parent.id !== page.id) source = source.parent;
  if (dest && dest.id !== source.id) {
    interactionCount++;
    await origin.createInteractionAsync({
      trigger: { type: 'ON_CLICK' },
      actions: [{ type: 'NAVIGATE_TO', destinationId: dest.id, transition: { type: 'INSTANT' } }]
    });
  }
}

const screenIds = {};
for (const k in screens) screenIds[k] = screens[k].id;

return {
  pageId: page.id,
  pageName: page.name,
  designSystemId: ds.id,
  screenCount: Object.keys(screenIds).length,
  interactionCount,
  screens: screenIds
};
