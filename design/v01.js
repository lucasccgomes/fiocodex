await figma.loadFontAsync({ family: 'Inter', style: 'Regular' });
await figma.loadFontAsync({ family: 'Inter', style: 'Bold' });

const PALETTES = {
  light: {
    name: 'FioCodex v0.1 — Claro (Light)',
    sub: 'Modo Claro (Warm Paper) · Android 412×915 · 37 Telas · Dados 100% Fictícios',
    canvas: '#F7F7F5', surface: '#FFFFFF', subtle: '#F0F1EE',
    codexBg: '#EEF2FF', codexBorder: '#D5DFFF',
    border: '#E4E6E1', borderStrong: '#C8CCC3',
    text: '#14171A', textSec: '#525A65', textTri: '#7E8794', white: '#FFFFFF',
    primary: '#2F5BEA', primaryBtn: '#2F5BEA', primarySoft: '#E8EEFF',
    linkedin: '#0A66C2', linkedinAv: '#0A66C2',
    syncra: '#6D28D9', syncraSoft: '#F3E8FF', syncraBorder: '#D8B4FE',
    dia: '#0F766E', diaSoft: '#CCFBF1', diaBorder: '#99F6E4',
    proj: '#3730A3', projSoft: '#E0E7FF',
    ok: '#15803D', okBtn: '#15803D', okBg: '#DCFCE7', okBorder: '#86EFAC',
    warn: '#B45309', warnBg: '#FEF3C7', warnBorder: '#F59E0B',
    err: '#B91C1C', errBtn: '#B91C1C', errBg: '#FEE2E2', errBorder: '#FCA5A5',
    diffRem: '#FFE4E6', diffAdd: '#DCFCE7',
    scrim: '#0F1115', scrimOp: 0.48, gestOp: 0.22,
    shCard: 0.06, shSheet: 0.18
  },
  dark: {
    name: 'FioCodex v0.1 — Escuro (Dark)',
    sub: 'Modo Escuro (Graphite Slate) · Android 412×915 · 37 Telas · Dados 100% Fictícios',
    canvas: '#0F1115', surface: '#171A21', subtle: '#222834',
    codexBg: '#1A2138', codexBorder: '#2E3B63',
    border: '#292F3B', borderStrong: '#3E4759',
    text: '#F2F4F8', textSec: '#A4AEBC', textTri: '#7A8599', white: '#FFFFFF',
    primary: '#6B8FFF', primaryBtn: '#3B66F5', primarySoft: '#1D294A',
    linkedin: '#60A5FA', linkedinAv: '#0A66C2',
    syncra: '#B794F4', syncraSoft: '#261B3D', syncraBorder: '#4C3378',
    dia: '#2DD4BF', diaSoft: '#132E2B', diaBorder: '#1E4E48',
    proj: '#818CF8', projSoft: '#1F2247',
    ok: '#4ADE80', okBtn: '#15803D', okBg: '#132A1C', okBorder: '#1F5134',
    warn: '#FBBF24', warnBg: '#2E220D', warnBorder: '#854D0E',
    err: '#F87171', errBtn: '#DC2626', errBg: '#33151A', errBorder: '#7F1D1D',
    diffRem: '#3A1820', diffAdd: '#143020',
    scrim: '#050608', scrimOp: 0.72, gestOp: 0.34,
    shCard: 0.36, shSheet: 0.56
  }
};

const rgb = (h) => ({ r: parseInt(h.slice(1, 3), 16) / 255, g: parseInt(h.slice(3, 5), 16) / 255, b: parseInt(h.slice(5, 7), 16) / 255 });
const solid = (h, o = 1) => [{ type: 'SOLID', color: rgb(h), opacity: o }];

async function buildTheme(C) {
  const page = figma.createPage();
  page.name = C.name;
  await figma.setCurrentPageAsync(page);

  const shCard = [{ type: 'DROP_SHADOW', color: { r: 0, g: 0, b: 0, a: C.shCard }, offset: { x: 0, y: 2 }, radius: 6, spread: 0, visible: true, blendMode: 'NORMAL' }];
  const shSheet = [{ type: 'DROP_SHADOW', color: { r: 0, g: 0, b: 0, a: C.shSheet }, offset: { x: 0, y: -6 }, radius: 22, spread: 0, visible: true, blendMode: 'NORMAL' }];

  const screens = {};
  const links = [];
  let curKey = null;
  const link = (node, dest) => { if (node && dest && curKey && dest !== curKey) links.push([node, curKey, dest]); };

  function txt(p, str, o = {}) {
    const t = figma.createText();
    t.fontName = { family: 'Inter', style: o.b ? 'Bold' : 'Regular' };
    t.fontSize = o.s || 13;
    if (o.lh) t.lineHeight = { value: o.lh, unit: 'PIXELS' };
    t.fills = solid(o.c || C.text, o.op ?? 1);
    if (o.al) t.textAlignHorizontal = o.al;
    if (o.st) t.textDecoration = 'STRIKETHROUGH';
    t.characters = str;
    p.appendChild(t);
    if (o.fill && p.layoutMode !== 'NONE') { t.layoutSizingHorizontal = 'FILL'; t.textAutoResize = 'HEIGHT'; }
    return t;
  }

  function box(p, o = {}) {
    const f = figma.createFrame();
    f.name = o.n || 'Frame';
    f.fills = o.bg ? solid(o.bg, o.op ?? 1) : [];
    if (o.bd) { f.strokes = solid(o.bd, o.bdOp ?? 1); f.strokeWeight = o.sw || 1; }
    if (o.r !== undefined) f.cornerRadius = o.r;
    if (o.rT !== undefined) { f.topLeftRadius = o.rT; f.topRightRadius = o.rT; f.bottomLeftRadius = 0; f.bottomRightRadius = 0; }
    if (o.dir) {
      f.layoutMode = o.dir;
      f.itemSpacing = o.g ?? 8;
      f.paddingTop = o.pt ?? o.py ?? o.p ?? 0;
      f.paddingBottom = o.pb ?? o.py ?? o.p ?? 0;
      f.paddingLeft = o.pl ?? o.px ?? o.p ?? 0;
      f.paddingRight = o.pr ?? o.px ?? o.p ?? 0;
      f.primaryAxisSizingMode = o.pS || 'AUTO';
      f.counterAxisSizingMode = o.cS || 'AUTO';
      if (o.pA) f.primaryAxisAlignItems = o.pA;
      if (o.cA) f.counterAxisAlignItems = o.cA;
    }
    if (o.w !== undefined && o.h !== undefined) f.resize(o.w, o.h);
    if (o.ef) f.effects = o.ef;
    if (o.clip !== undefined) f.clipsContent = o.clip;
    p.appendChild(f);
    if (o.x !== undefined) f.x = o.x;
    if (o.y !== undefined) f.y = o.y;
    if (o.fw && p.layoutMode !== 'NONE') f.layoutSizingHorizontal = 'FILL';
    return f;
  }

  function rc(p, w, h, bg, r = 0, x = 0, y = 0, op = 1) {
    const e = figma.createRectangle();
    e.resize(w, h); e.fills = solid(bg, op); e.cornerRadius = r;
    p.appendChild(e); e.x = x; e.y = y; return e;
  }

  function badge(p, lbl, c, bg, bd, dest) {
    const b = box(p, { n: 'Badge ' + lbl, dir: 'HORIZONTAL', px: 8, py: 3, g: 5, r: 999, bg, bd, cA: 'CENTER' });
    const d = figma.createEllipse(); d.resize(6, 6); d.fills = solid(c); b.appendChild(d);
    txt(b, lbl, { s: 10.5, b: true, c, lh: 14 });
    link(b, dest); return b;
  }

  function chip(p, lbl, act, dest) {
    const b = box(p, { n: 'Chip ' + lbl, dir: 'HORIZONTAL', px: 10, py: 6, r: 999, bg: act ? C.primarySoft : C.surface, bd: act ? C.primary : C.border, cA: 'CENTER' });
    txt(b, lbl, { s: 11.5, b: act, c: act ? C.primary : C.textSec });
    link(b, dest); return b;
  }

  function btn(p, lbl, kind = 'primary', dest = null, dis = false) {
    const m = {
      primary: { bg: C.primaryBtn, c: C.white },
      success: { bg: C.okBtn, c: C.white },
      danger: { bg: C.errBtn, c: C.white },
      secondary: { bg: C.surface, c: C.text, bd: C.borderStrong },
      ghostDanger: { bg: C.errBg, c: C.err, bd: C.errBorder },
      ghost: { bg: C.subtle, c: C.textSec }
    };
    const st = dis ? { bg: C.subtle, c: C.textTri, bd: C.border } : (m[kind] || m.primary);
    const b = box(p, { n: 'Btn ' + lbl, dir: 'HORIZONTAL', px: 12, py: 10, r: 10, bg: st.bg, bd: st.bd, pA: 'CENTER', cA: 'CENTER', fw: true });
    txt(b, lbl, { s: 13, b: true, c: st.c, al: 'CENTER' });
    if (!dis) link(b, dest);
    return b;
  }

  function scr(key, name, col, row, o = {}) {
    curKey = key;
    const sc = figma.createFrame();
    sc.name = name; sc.resize(412, 915);
    sc.x = col * 460; sc.y = 460 + row * 980;
    sc.cornerRadius = 28; sc.fills = solid(C.canvas);
    sc.strokes = solid(C.borderStrong); sc.strokeWeight = 1; sc.clipsContent = true;
    page.appendChild(sc);
    screens[key] = sc;

    const sb = box(sc, { n: 'StatusBar', w: 412, h: 30, x: 0, y: 0, dir: 'HORIZONTAL', px: 18, pA: 'SPACE_BETWEEN', cA: 'CENTER', pS: 'FIXED', cS: 'FIXED', bg: C.canvas });
    txt(sb, '18:44', { s: 11, b: true });
    txt(sb, 'codex.local.example · 5G · 92%', { s: 10.5, c: C.textSec });

    const tb = box(sc, { n: 'TopBar', w: 412, h: 54, x: 0, y: 30, dir: 'HORIZONTAL', px: 14, g: 8, pA: 'SPACE_BETWEEN', cA: 'CENTER', pS: 'FIXED', cS: 'FIXED', bg: C.canvas });
    const lt = box(tb, { dir: 'HORIZONTAL', g: 8, cA: 'CENTER' });
    if (o.back) {
      const bk = box(lt, { n: 'Voltar', w: 34, h: 34, r: 10, bg: C.surface, bd: C.border, dir: 'HORIZONTAL', pA: 'CENTER', cA: 'CENTER', pS: 'FIXED', cS: 'FIXED' });
      txt(bk, '←', { s: 15, b: true });
      link(bk, o.back);
    }
    const ts = box(lt, { dir: 'VERTICAL', g: 1 });
    if (o.crumb) txt(ts, o.crumb, { s: 10.5, c: C.textSec });
    txt(ts, o.title || name, { s: o.crumb ? 15 : 18, b: true });
    if (o.pill) badge(tb, o.pill[0], o.pill[1], o.pill[2], o.pill[3], o.pill[4]);

    const bodyH = o.nav ? 757 : (o.dock ? 717 : (o.comp ? 763 : 815));
    const body = box(sc, { n: 'Body', w: 412, h: bodyH, x: 0, y: 84, dir: 'VERTICAL', px: 14, pt: 6, pb: 14, g: 10, pS: 'FIXED', cS: 'FIXED', clip: true });

    if (o.nav) {
      const nav = box(sc, { n: 'BottomNav', w: 412, h: 74, x: 0, y: 841, dir: 'HORIZONTAL', px: 10, pt: 6, pb: 16, g: 4, pS: 'FIXED', cS: 'FIXED', bg: C.surface, bd: C.border, cA: 'CENTER' });
      const tabs = [['home', 'Início', '⌂'], ['linkedin', 'LinkedIn', 'in'], ['projetos', 'Projetos', '⌘'], ['iasConsumo', 'IAs', '✦'], ['servidor', 'Servidor', '◉']];
      for (const [k, l, i] of tabs) {
        const act = o.nav === k;
        const it = box(nav, { n: 'Tab ' + l, dir: 'VERTICAL', py: 5, g: 2, r: 10, bg: act ? C.primarySoft : C.surface, pA: 'CENTER', cA: 'CENTER', fw: true });
        txt(it, i, { s: 13, b: true, c: act ? C.primary : C.textSec });
        txt(it, l, { s: 10, b: act, c: act ? C.primary : C.textSec });
        link(it, k);
      }
    }
    rc(sc, 108, 4, C.text, 2, 152, 905, C.gestOp).name = 'GestureBar';
    return { sc, body };
  }

  function card(p, d) {
    const c = box(p, { n: 'Card ' + d.t, dir: 'VERTICAL', p: 12, g: 6, r: 14, bg: C.surface, bd: d.bd || C.border, fw: true, ef: shCard });
    const top = box(c, { dir: 'HORIZONTAL', pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true });
    txt(top, d.cat, { s: 10.5, b: true, c: d.cc || C.textSec });
    if (d.st) badge(top, d.st, d.sc, d.sb);
    txt(c, d.t, { s: 14, b: true, lh: 19, fill: true });
    if (d.ex) txt(c, d.ex, { s: 12, c: C.textSec, lh: 17, fill: true });
    if (d.meta || d.cta) {
      const f = box(c, { dir: 'HORIZONTAL', pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true });
      txt(f, d.meta || '', { s: 10.5, c: C.textTri });
      if (d.cta) txt(f, d.cta, { s: 11.5, b: true, c: C.primary });
    }
    link(c, d.dest); return c;
  }

  function postPreview(p, o) {
    const c = box(p, { n: 'PostPreview ' + o.ver, dir: 'VERTICAL', p: 12, g: 8, r: 14, bg: C.surface, bd: o.locked ? C.okBorder : C.border, fw: true, ef: shCard });
    const hd = box(c, { dir: 'HORIZONTAL', g: 9, cA: 'CENTER', fw: true });
    const av = box(hd, { w: 36, h: 36, r: 999, bg: C.linkedinAv, dir: 'HORIZONTAL', pA: 'CENTER', cA: 'CENTER', pS: 'FIXED', cS: 'FIXED' });
    txt(av, 'RM', { s: 12, b: true, c: C.white });
    const au = box(hd, { dir: 'VERTICAL', g: 1, fw: true });
    txt(au, 'Rafael Mendes · Perfil Pessoal', { s: 13, b: true });
    txt(au, o.sub + ' · Visibilidade: Público', { s: 10.5, c: C.textSec, fill: true });
    if (o.locked) badge(hd, 'Congelado', C.ok, C.okBg);
    txt(c, o.body, { s: 12.5, lh: 18, fill: true });
    if (o.media) {
      const m = box(c, { n: 'MidiaAnexa', dir: 'VERTICAL', p: 11, g: 5, r: 10, bg: o.mBg, bd: o.mBd, fw: true });
      txt(m, o.mTag, { s: 9.5, b: true, c: o.mCol });
      txt(m, o.mTitle, { s: 13.5, b: true, lh: 18, fill: true });
      const br = box(m, { dir: 'HORIZONTAL', g: 6, cA: 'MAX', pt: 2 });
      rc(br, 38, 24, C.borderStrong, 3); rc(br, 38, 16, o.mCol, 3, 0, 0, 0.6); rc(br, 38, 10, o.mCol, 3);
      txt(br, o.mFoot, { s: 10, b: true, c: o.mCol });
    }
    const ft = box(c, { dir: 'HORIZONTAL', pA: 'SPACE_BETWEEN', pt: 3, fw: true });
    txt(ft, 'Gostei · Comentar · Compartilhar', { s: 10.5, c: C.textTri });
    txt(ft, o.ver + ' · ' + o.hash, { s: 10.5, b: true, c: C.textSec });
    return c;
  }

  function verStrip(p, ver, hash, note) {
    const s = box(p, { dir: 'HORIZONTAL', px: 11, py: 8, r: 10, bg: C.subtle, bd: C.border, pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true });
    txt(s, ver + ' · Hash ' + hash, { s: 11, b: true });
    txt(s, note, { s: 10.5, c: C.textSec });
    return s;
  }

  function dock3(sc, primaryLbl, okDest, adjLbl, adjDest, rejDest) {
    const d = box(sc, { n: 'ActionDock', w: 412, h: 114, x: 0, y: 801, dir: 'VERTICAL', px: 14, pt: 10, pb: 16, g: 8, pS: 'FIXED', cS: 'FIXED', bg: C.surface, bd: C.border, ef: shSheet });
    btn(d, primaryLbl, 'primary', okDest);
    const r = box(d, { dir: 'HORIZONTAL', g: 8, fw: true });
    btn(r, adjLbl, 'secondary', adjDest);
    btn(r, 'Recusar', 'ghostDanger', rejDest);
  }

  function sheet(sc, h, title, sub) {
    rc(sc, 412, 915, C.scrim, 0, 0, 0, C.scrimOp).name = 'Scrim';
    const sh = box(sc, { n: 'BottomSheet', w: 412, h, x: 0, y: 915 - h, dir: 'VERTICAL', px: 18, pt: 10, pb: 22, g: 10, rT: 24, bg: C.surface, pS: 'FIXED', cS: 'FIXED', ef: shSheet });
    const hw = box(sh, { dir: 'HORIZONTAL', pA: 'CENTER', fw: true });
    rc(hw, 38, 4, C.borderStrong, 2);
    txt(sh, title, { s: 17, b: true, fill: true });
    if (sub) txt(sh, sub, { s: 12, c: C.textSec, lh: 17, fill: true });
    return sh;
  }

  function makeConfirm(key, name, col, row, o) {
    const { sc, body } = scr(key, name, col, row, { crumb: o.crumb, title: 'Prévia', back: o.back, pill: [o.ver, C.warn, C.warnBg] });
    verStrip(body, 'Versão ' + o.ver, o.hash, 'Congelada');
    const sh = sheet(sc, 540, 'Confirmar publicação pública (' + o.ver + ')', 'Apenas a versão exata abaixo será autorizada no servidor.');
    const w = box(sh, { dir: 'VERTICAL', p: 11, g: 3, r: 10, bg: C.warnBg, bd: C.warnBorder, fw: true });
    txt(w, 'CONFIRMAÇÃO PÚBLICA EXPLÍCITA', { s: 10.5, b: true, c: C.warn });
    txt(w, 'Destino: Perfil Público no LinkedIn. O servidor só publica se o content_sha256 for exatamente ' + o.hash + '.', { s: 11.5, lh: 16, fill: true });
    const fr = box(sh, { dir: 'VERTICAL', p: 11, g: 3, r: 10, bg: C.subtle, bd: C.border, fw: true });
    txt(fr, o.crumb + ' · Visibilidade: Público', { s: 11.5, b: true, c: o.domCol });
    txt(fr, 'Versão exata: ' + o.ver + ' · Hash ' + o.hash, { s: 12, b: true });
    txt(fr, o.excerpt, { s: 11.5, c: C.textSec, fill: true });
    const ag = box(sh, { dir: 'HORIZONTAL', p: 10, r: 10, bg: C.primarySoft, bd: C.primary, pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true });
    txt(ag, '● Agendar publicação', { s: 12, b: true, c: C.primary });
    txt(ag, o.when, { s: 11.5, b: true });
    const ck = box(sh, { dir: 'HORIZONTAL', p: 10, g: 8, r: 10, bg: C.okBg, bd: C.okBorder, cA: 'CENTER', fw: true });
    txt(ck, '☑', { s: 15, b: true, c: C.ok });
    txt(ck, 'Revisei texto, mídia, perfil e visibilidade da ' + o.ver + ' (' + o.hash + ') com biometria.', { s: 11.5, b: true, lh: 15, fill: true });
    btn(sh, 'Confirmar publicação da ' + o.ver, 'success', o.okDest);
    btn(sh, 'Voltar para ' + o.ver, 'ghost', o.back);
  }

  function makeReceipt(key, name, col, row, o) {
    const { body } = scr(key, name, col, row, { crumb: o.crumb, title: 'Recibo ' + o.ver, back: o.listDest, pill: ['Aprovado · ' + o.ver, C.ok, C.okBg, C.okBorder] });
    const ok = box(body, { dir: 'VERTICAL', p: 12, g: 4, r: 14, bg: C.okBg, bd: C.okBorder, fw: true });
    txt(ok, '✓ Versão ' + o.ver + ' aprovada para publicação pública', { s: 14, b: true, c: C.ok, fill: true });
    txt(ok, 'Hash ' + o.hash + ' · Biometria validada · Agendado: ' + o.when, { s: 11, b: true, fill: true });
    postPreview(body, { ver: o.ver, hash: o.hash, sub: o.sub, body: o.body, locked: true, media: false });
    const au = box(body, { dir: 'VERTICAL', p: 12, g: 5, r: 14, bg: C.surface, bd: C.border, fw: true });
    txt(au, 'AUDITORIA DA VERSÃO ' + o.ver, { s: 10.5, b: true, c: C.textSec });
    for (const ev of o.events) txt(au, ev, { s: 11.5, lh: 16, fill: true });
    const r = box(body, { dir: 'HORIZONTAL', g: 8, fw: true });
    btn(r, 'Voltar à fila', 'primary', o.listDest);
    btn(r, 'Ver histórico', 'secondary', 'buscaHist');
  }

  function makeReject(key, name, col, row, o) {
    const { sc, body } = scr(key, name, col, row, { crumb: o.crumb, title: 'Recusar ' + o.ver, back: o.back, pill: [o.ver, C.err, C.errBg] });
    verStrip(body, 'Versão ' + o.ver, o.hash, 'Recusa explícita');
    const sh = sheet(sc, 470, 'Recusar versão ' + o.ver + ' (' + o.hash + ')', 'A versão não será publicada e ficará registrada no histórico.');
    const r1 = box(sh, { dir: 'HORIZONTAL', g: 6 }); chip(r1, 'Tom fora da marca', true); chip(r1, 'Tema repetido', false);
    const r2 = box(sh, { dir: 'HORIZONTAL', g: 6 }); chip(r2, 'Dado impreciso', false); chip(r2, 'Adiar pauta', false);
    const nt = box(sh, { dir: 'VERTICAL', p: 11, g: 4, r: 10, bg: C.subtle, bd: C.borderStrong, fw: true });
    txt(nt, 'Motivo registrado para ' + o.ver + ':', { s: 10.5, b: true, c: C.textSec });
    txt(nt, o.reason, { s: 12, lh: 17, fill: true });
    const ar = box(sh, { dir: 'HORIZONTAL', pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true });
    txt(ar, 'Arquivar pauta definitivamente', { s: 12.5, b: true });
    badge(ar, 'Ativo', C.err, C.errBg);
    btn(sh, 'Confirmar recusa da ' + o.ver, 'danger', o.okDest);
    btn(sh, 'Cancelar (voltar à ' + o.ver + ')', 'ghost', o.back);
  }

  function makeAdjust(key, name, col, row, o) {
    const { sc, body } = scr(key, name, col, row, { crumb: o.crumb, title: 'Alterar ' + o.ver, back: o.back, pill: [o.ver, C.warn, C.warnBg] });
    verStrip(body, 'Base: ' + o.ver, o.hash, 'Gera ' + o.nextVer);
    const sh = sheet(sc, 510, 'Solicitar alteração (' + o.ver + ' → ' + o.nextVer + ')', 'O Codex criará a ' + o.nextVer + ' e exigirá nova aprovação.');
    const c1 = box(sh, { dir: 'HORIZONTAL', g: 6 }); chip(c1, 'Mais direto', true); chip(c1, 'Tom pessoal', true); chip(c1, 'Ajustar CTA', true);
    const inp = box(sh, { dir: 'VERTICAL', p: 11, g: 4, r: 10, bg: C.subtle, bd: C.primary, fw: true });
    txt(inp, 'Instrução para o Codex (' + o.ver + ' → ' + o.nextVer + ')', { s: 10.5, b: true, c: C.primary });
    txt(inp, o.prompt, { s: 12, lh: 17, fill: true });
    const kp = box(sh, { dir: 'HORIZONTAL', p: 10, r: 10, bg: C.surface, bd: C.border, pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true });
    txt(kp, 'Manter mídia anexa atual', { s: 12, b: true });
    badge(kp, 'Sim', C.ok, C.okBg);
    btn(sh, 'Enviar ajuste para gerar ' + o.nextVer, 'primary', o.sendDest);
    btn(sh, 'Cancelar (voltar à ' + o.ver + ')', 'ghost', o.back);
  }

  // ===================================================================
  // 00 · GUIA VISUAL, TOKENS & COMPONENTES
  // ===================================================================
  const ds = box(page, { n: '00 · Guia Visual, Tokens & Componentes — ' + C.name, w: 2740, h: 400, x: 0, y: 0, dir: 'VERTICAL', px: 28, py: 24, g: 18, r: 22, bg: C.surface, bd: C.border, pS: 'FIXED', cS: 'FIXED' });
  const dsh = box(ds, { dir: 'HORIZONTAL', pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true });
  const br = box(dsh, { dir: 'HORIZONTAL', g: 12, cA: 'CENTER' });
  const lg = box(br, { w: 46, h: 46, r: 14, bg: C.primaryBtn, dir: 'HORIZONTAL', pA: 'CENTER', cA: 'CENTER', pS: 'FIXED', cS: 'FIXED' });
  txt(lg, 'FC', { s: 18, b: true, c: C.white });
  const bt = box(br, { dir: 'VERTICAL', g: 2 });
  txt(bt, C.name + ' — Especificação Completa & Protótipo', { s: 22, b: true });
  txt(bt, C.sub, { s: 13, c: C.textSec });
  badge(dsh, 'Servidor: codex.local.example · Biometria Ativa', C.ok, C.okBg, C.okBorder);

  const dsc = box(ds, { dir: 'HORIZONTAL', g: 28, fw: true });
  const c1 = box(dsc, { dir: 'VERTICAL', g: 8, fw: true });
  txt(c1, 'TOKENS DE COR', { s: 11, b: true, c: C.textSec });
  const swr = box(c1, { dir: 'HORIZONTAL', g: 8 });
  for (const [nm, hx] of [['Canvas', C.canvas], ['Surface', C.surface], ['Subtle', C.subtle], ['Primary', C.primary], ['Syncra', C.syncra], ['Dia', C.dia], ['Projetos', C.proj], ['OK', C.ok], ['Warn', C.warn], ['Err', C.err]]) {
    const sw = box(swr, { dir: 'VERTICAL', g: 3, cA: 'CENTER' });
    box(sw, { w: 54, h: 36, r: 8, bg: hx, bd: C.border, pS: 'FIXED', cS: 'FIXED' });
    txt(sw, nm, { s: 10, b: true });
    txt(sw, hx, { s: 9, c: C.textTri });
  }
  const c2 = box(dsc, { dir: 'VERTICAL', g: 5, w: 380, pS: 'AUTO', cS: 'FIXED' });
  txt(c2, 'TIPOGRAFIA (INTER REGULAR & BOLD)', { s: 11, b: true, c: C.textSec });
  txt(c2, 'Título de Tela · 18px Bold', { s: 18, b: true });
  txt(c2, 'Título de Card · 14px Bold', { s: 14, b: true });
  txt(c2, 'Corpo Editorial · 12.5px Regular (LinkedIn & Chat)', { s: 12.5, c: C.textSec });
  txt(c2, 'Metadados & Hash · v1.1 · #4c8e1b · 10.5px', { s: 10.5, c: C.textTri });

  const c3 = box(dsc, { dir: 'VERTICAL', g: 8, w: 560, pS: 'AUTO', cS: 'FIXED' });
  txt(c3, 'COMPONENTES & ESTADOS AUDITADOS', { s: 11, b: true, c: C.textSec });
  const rA = box(c3, { dir: 'HORIZONTAL', g: 6 });
  badge(rA, 'Aguardando aprovação', C.warn, C.warnBg);
  badge(rA, 'Nova versão v1.1', C.primary, C.primarySoft);
  badge(rA, 'Aprovado · Público', C.ok, C.okBg);
  badge(rA, 'Resultado incerto', C.err, C.errBg);
  const rB = box(c3, { dir: 'HORIZONTAL', g: 8, fw: true });
  btn(rB, 'Aprovar versão exata', 'primary');
  btn(rB, 'Solicitar alteração', 'secondary');
  btn(rB, 'Recusar', 'ghostDanger');

  // ===================================================================
  // TRILHA 0 — INÍCIO, BUSCA/HISTÓRICO, CATEGORIAS, NOVA DEMANDA, NOTIF
  // ===================================================================
  {
    const { body } = scr('home', '01 · Início (Central de Demandas)', 0, 0, {
      title: 'FioCodex', pill: ['Codex ativo', C.ok, C.okBg, C.okBorder, 'servidor'], nav: 'home'
    });
    const sr = box(body, { dir: 'HORIZONTAL', px: 12, py: 9, r: 10, bg: C.surface, bd: C.border, pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true });
    txt(sr, 'Buscar demandas, hashes, tarefas ou histórico...', { s: 12, c: C.textTri });
    txt(sr, '⌕', { s: 14, b: true, c: C.textSec });
    link(sr, 'buscaHist');

    const kpis = box(body, { dir: 'HORIZONTAL', g: 10, fw: true });
    const k1 = box(kpis, { dir: 'VERTICAL', p: 11, g: 2, r: 14, bg: C.surface, bd: C.border, fw: true, ef: shCard });
    txt(k1, '2', { s: 22, b: true, c: C.warn }); txt(k1, 'Para aprovar', { s: 12.5, b: true }); txt(k1, 'Syncra & Dia a Dia', { s: 10.5, c: C.textSec }); link(k1, 'linkedin');
    const k2 = box(kpis, { dir: 'VERTICAL', p: 11, g: 2, r: 14, bg: C.surface, bd: C.border, fw: true, ef: shCard });
    txt(k2, '3', { s: 22, b: true, c: C.proj }); txt(k2, 'Gates Git', { s: 12.5, b: true }); txt(k2, 'Plano · Commit · PR', { s: 10.5, c: C.textSec }); link(k2, 'gitAprovacao');

    txt(body, 'Aguardando sua decisão', { s: 13.5, b: true });
    card(body, { cat: 'LINKEDIN › SYNCRA', cc: C.syncra, st: 'v1.0 Pendente', sc: C.warn, sb: C.warnBg, t: 'Sincronização em tempo real sem ruído', meta: 'v1.0 · #9f3a2c · 1 imagem', cta: 'Revisar v1.0 →', dest: 'syncraV10' });
    card(body, { cat: 'LINKEDIN › DIA A DIA', cc: C.dia, st: 'v1.1 Revisada', sc: C.primary, sb: C.primarySoft, t: 'Por que tirei demandas técnicas do WhatsApp', meta: 'v1.1 · #7b2d90 · Com mídia', cta: 'Ver Dia a Dia →', dest: 'diaV11' });

    txt(body, 'Atalhos rápidos', { s: 13.5, b: true });
    const q1 = box(body, { dir: 'HORIZONTAL', g: 8, fw: true });
    btn(q1, '+ Nova demanda', 'primary', 'novaDemanda');
    btn(q1, 'Categorias', 'secondary', 'gerenciarCat');
    const q2 = box(body, { dir: 'HORIZONTAL', g: 8, fw: true });
    btn(q2, 'Notificações', 'secondary', 'notifCat');
    btn(q2, 'QR & Biometria', 'secondary', 'pareamento');
  }

  {
    const { body } = scr('buscaHist', '02 · Busca & Histórico Auditável', 1, 0, {
      crumb: 'Central', title: 'Busca & Histórico', back: 'home', pill: ['Auditoria', C.primary, C.primarySoft], nav: 'home'
    });
    const inp = box(body, { dir: 'HORIZONTAL', px: 12, py: 9, r: 10, bg: C.surface, bd: C.primary, pA: 'SPACE_BETWEEN', fw: true });
    txt(inp, 'Filtro: "Syncra" ou "#4c8e1b"', { s: 12, b: true });
    txt(inp, 'Limpar', { s: 11, b: true, c: C.primary });
    const fl = box(body, { dir: 'HORIZONTAL', g: 6 });
    chip(fl, 'Tudo', true); chip(fl, 'Aprovados', false, 'reciboV11'); chip(fl, 'Recusados', false, 'reciboRecusa'); chip(fl, 'Git', false, 'gitAprovacao');
    card(body, { cat: 'LINKEDIN › SYNCRA · 18:45', cc: C.ok, st: 'Aprovado v1.1', sc: C.ok, sb: C.okBg, t: 'Sincronização sem chats misturados', meta: 'Hash #4c8e1b · Recibo confirmado', cta: 'Abrir recibo →', dest: 'reciboV11' });
    card(body, { cat: 'LINKEDIN › DIA A DIA · 17:40', cc: C.dia, st: 'Aprovado v1.1', sc: C.ok, sb: C.okBg, t: 'Por que tirei demandas técnicas do WhatsApp', meta: 'Hash #7b2d90 · Recibo Dia a Dia', cta: 'Abrir recibo →', dest: 'reciboDia' });
    card(body, { cat: 'LINKEDIN › SYNCRA · 16:10', cc: C.err, st: 'Recusado v1.1', sc: C.err, sb: C.errBg, t: 'Comparativo genérico de ferramentas', meta: 'Motivo: Tom promocional · Arquivado', cta: 'Ver recusa →', dest: 'reciboRecusa' });
    card(body, { cat: 'PROJETOS › FIOCODEX · 15:20', cc: C.proj, st: 'Commit OK', sc: C.proj, sb: C.projSoft, t: 'feat/approval-hash — contrato de hash', meta: 'Codex · 2 arquivos validados', cta: 'Ver Git →', dest: 'gitAprovacao' });
  }

  {
    const { body } = scr('gerenciarCat', '03 · Gerenciar Categorias & Subcategorias', 2, 0, {
      crumb: 'Organização', title: 'Categorias', back: 'home', pill: ['3 ativas', C.primary, C.primarySoft], nav: 'home'
    });
    txt(body, 'Separe frentes sem misturar no WhatsApp. Cada subcategoria possui fila, IA padrão e notificações próprias.', { s: 12, c: C.textSec, lh: 17, fill: true });
    card(body, { cat: 'CATEGORIA · LINKEDIN', cc: C.linkedin, st: '3 subcategorias', sc: C.linkedin, sb: C.primarySoft, t: 'Syncra · Dia a Dia · Artigos', ex: 'Aprovação pública obrigatória com hash exato e biometria.', meta: 'IA padrão: Codex', cta: 'Abrir LinkedIn →', dest: 'linkedin' });
    card(body, { cat: 'CATEGORIA · PROJETOS', cc: C.proj, st: '3 repositórios', sc: C.proj, sb: C.projSoft, t: 'FioCodex Android · Motor Syncra · Infra', ex: 'Gates Git separados: plano, edição, commit, push, PR e deploy.', meta: 'IA padrão: Codex', cta: 'Abrir Projetos →', dest: 'projetos' });
    card(body, { cat: 'CATEGORIA · CAIXA RÁPIDA', cc: C.textSec, st: 'Triagem', sc: C.warn, sb: C.warnBg, t: 'Ideias soltas aguardando classificação', ex: 'Nunca executa ações públicas nem Git antes de mover para uma categoria.', meta: '3 notas locais', cta: 'Nova demanda →', dest: 'novaDemanda' });
    btn(body, '+ Criar nova categoria ou subcategoria', 'primary', 'novaDemanda');
    btn(body, 'Configurar notificações por categoria', 'secondary', 'notifCat');
  }

  {
    const { body } = scr('novaDemanda', '04 · Nova Demanda (Escolha de IA)', 3, 0, {
      crumb: 'Criar', title: 'Nova demanda', back: 'home', pill: ['Rascunho', C.primary, C.primarySoft]
    });
    txt(body, '1. Categoria e subcategoria', { s: 12, b: true, c: C.textSec });
    const c1r = box(body, { dir: 'HORIZONTAL', g: 6 });
    chip(c1r, 'LinkedIn › Syncra', true); chip(c1r, 'Dia a Dia', false, 'diaADia'); chip(c1r, 'Projetos', false, 'projetos');
    txt(body, '2. Escolha a IA executora', { s: 12, b: true, c: C.textSec });
    const ias = [
      ['Codex (Servidor)', 'Ativo · Ideal p/ Syncra & Código', C.ok, C.okBg, true],
      ['Gemini', 'Ativo · Revisão rápida e síntese', C.primary, C.primarySoft, false],
      ['OpenRouter (:free)', 'Ativo · Modelos gratuitos p/ rascunho', C.dia, C.diaSoft, false],
      ['Claude / Opus', 'Conta indisponível (sem sessão)', C.err, C.errBg, false]
    ];
    for (const [n, d, c, bg, sel] of ias) {
      const r = box(body, { dir: 'HORIZONTAL', p: 10, r: 12, bg: sel ? C.primarySoft : C.surface, bd: sel ? C.primary : C.border, pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true });
      const l = box(r, { dir: 'VERTICAL', g: 1 });
      txt(l, (sel ? '● ' : '○ ') + n, { s: 12.5, b: true });
      txt(l, d, { s: 10.5, c: C.textSec });
      badge(r, sel ? 'Selecionada' : (c === C.err ? 'Indisponível' : 'Pronta'), c, bg);
      link(r, 'iasConsumo');
    }
    const pr = box(body, { dir: 'VERTICAL', p: 11, g: 4, r: 12, bg: C.surface, bd: C.borderStrong, fw: true });
    txt(pr, '3. Briefing da demanda', { s: 10.5, b: true, c: C.textSec });
    txt(pr, 'Preparar post curto para Syncra explicando como separar fluxos reduz ruído operacional. Incluir card 16:9.', { s: 12, lh: 17, fill: true });
    btn(body, 'Enviar demanda ao Codex', 'primary', 'syncraV10');
    btn(body, 'Ver consumo e status das IAs', 'secondary', 'iasConsumo');
  }

  {
    const { body } = scr('notifCat', '05 · Notificações por Categoria', 4, 0, {
      crumb: 'Preferências', title: 'Notificações', back: 'home', pill: ['Personalizado', C.ok, C.okBg], nav: 'home'
    });
    txt(body, 'Canais Android independentes para não misturar alertas editoriais com eventos críticos do servidor.', { s: 12, c: C.textSec, lh: 17, fill: true });
    const ns = [
      ['LinkedIn › Syncra', 'Aprovação pendente e nova versão pronta', 'Som suave', C.syncra, C.syncraSoft, 'syncra'],
      ['LinkedIn › Dia a Dia', 'Resumo diário às 18:00 (sem urgência)', 'Silencioso', C.dia, C.diaSoft, 'diaADia'],
      ['Projetos · Gates Git', 'Commit, Push, PR e Deploy aguardando ok', 'Alta prioridade', C.proj, C.projSoft, 'gitAprovacao'],
      ['IAs · Limites & Conta', 'Alertas de limite local ou conta offline', 'Banner + som', C.warn, C.warnBg, 'iasConsumo'],
      ['Servidor & Resiliência', 'Queda de serviço ou resultado incerto', 'Crítico', C.err, C.errBg, 'estadosResil']
    ];
    for (const [t, s, st, c, bg, dst] of ns) {
      const r = box(body, { dir: 'HORIZONTAL', p: 12, r: 14, bg: C.surface, bd: C.border, pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true, ef: shCard });
      const l = box(r, { dir: 'VERTICAL', g: 2, fw: true });
      txt(l, t, { s: 13, b: true }); txt(l, s, { s: 11, c: C.textSec, fill: true });
      badge(r, st, c, bg);
      link(r, dst);
    }
    btn(body, 'Pausar automações temporariamente', 'secondary', 'pausaAuto');
  }

  // ===================================================================
  // TRILHA 1 — LINKEDIN & FLUXO SYNCRA v1.0 (ISOLADO)
  // ===================================================================
  const syncraTextV10 =
    'Muitas equipes ainda perdem horas copiando status entre planilhas, mensagens e quadros de tarefas.\n\n' +
    'Na Syncra, cada atualização dispara apenas o resumo certo no canal certo, sem ruído.\n\n' +
    'Como vocês evitam ruído operacional hoje?\n#Syncra #ProdutoDigital';

  {
    const { body } = scr('linkedin', '06 · LinkedIn (Subcategorias)', 0, 1, {
      title: 'LinkedIn', pill: ['2 pendentes', C.warn, C.warnBg, null, 'syncra'], nav: 'linkedin'
    });
    const ch = box(body, { dir: 'HORIZONTAL', g: 6 });
    chip(ch, 'Todas (4)', true); chip(ch, 'Syncra (2)', false, 'syncra'); chip(ch, 'Dia a Dia (2)', false, 'diaADia');
    card(body, { cat: 'SUBCATEGORIA · PRODUTO', cc: C.syncra, bd: C.syncra, st: '1 p/ aprovar', sc: C.warn, sb: C.warnBg, t: 'Syncra', ex: 'Posts de produto, lançamentos e casos práticos. Fluxo independente.', meta: 'v1.0 pendente · v1.1 pronta', cta: 'Abrir Syncra →', dest: 'syncra' });
    card(body, { cat: 'SUBCATEGORIA · PESSOAL', cc: C.dia, bd: C.dia, st: '1 v1.1 pronta', sc: C.primary, sb: C.primarySoft, t: 'Dia a Dia', ex: 'Bastidores de engenharia e rotina com Codex. Fluxo independente.', meta: 'v1.1 revisada · nunca mistura com Syncra', cta: 'Abrir Dia a Dia →', dest: 'diaADia' });
    txt(body, 'Acesso direto às prévias', { s: 13, b: true });
    card(body, { cat: 'SYNCRA · v1.0', cc: C.syncra, st: 'Aguardando', sc: C.warn, sb: C.warnBg, t: 'Sincronização em tempo real sem ruído', meta: 'Hash #9f3a2c', cta: 'Prévia Syncra →', dest: 'syncraV10' });
    card(body, { cat: 'DIA A DIA · v1.1', cc: C.dia, st: 'Revisada', sc: C.primary, sb: C.primarySoft, t: 'Por que tirei demandas técnicas do WhatsApp', meta: 'Hash #7b2d90', cta: 'Prévia Dia a Dia →', dest: 'diaV11' });
  }

  {
    const { body } = scr('syncra', '07 · LinkedIn > Syncra', 1, 1, {
      crumb: 'LinkedIn', title: 'Syncra', back: 'linkedin', pill: ['Subcategoria', C.syncra, C.syncraSoft], nav: 'linkedin'
    });
    const fl = box(body, { dir: 'HORIZONTAL', g: 6 });
    chip(fl, 'Fila (4)', true); chip(fl, 'v1.0', false, 'syncraV10'); chip(fl, 'v1.1', false, 'syncraV11'); chip(fl, '+ Novo', false, 'novaDemanda');
    card(body, { cat: 'PAUTA #14 · v1.0', cc: C.syncra, st: 'Aguardando', sc: C.warn, sb: C.warnBg, t: 'Sincronização em tempo real sem ruído', ex: 'Prévia v1.0 com mídia 16:9 pronta para aprovação pública.', meta: 'Hash #9f3a2c · Perfil Público', cta: 'Abrir v1.0 →', dest: 'syncraV10' });
    card(body, { cat: 'PAUTA #14 · v1.1', cc: C.primary, st: 'Nova v1.1', sc: C.primary, sb: C.primarySoft, t: 'Sincronização sem chats misturados (v1.1)', ex: 'Revisão aplicada pelo Codex com comparativo de diff.', meta: 'Hash #4c8e1b · Nova aprovação', cta: 'Ver Diff v1.1 →', dest: 'syncraV11' });
    card(body, { cat: 'PAUTA #15 · CODEX', cc: C.proj, st: 'Revisando', sc: C.proj, sb: C.projSoft, t: 'Checklist de migração para times pequenos', meta: 'Gerando v1.1 no servidor...', cta: 'Acompanhar →', dest: 'revisandoV11' });
    card(body, { cat: 'PAUTA #12 · RECIBO', cc: C.ok, st: 'Aprovado v1.1', sc: C.ok, sb: C.okBg, t: 'Como reduzimos 40% do retrabalho', meta: 'Hash #4c8e1b · Agendado 09:00', cta: 'Ver recibo →', dest: 'reciboV11' });
  }

  {
    const { sc, body } = scr('syncraV10', '08 · Syncra · Prévia v1.0', 2, 1, {
      crumb: 'LinkedIn › Syncra', title: 'Prévia v1.0', back: 'syncra', pill: ['v1.0', C.warn, C.warnBg], dock: true
    });
    verStrip(body, 'Versão v1.0', '#9f3a2c', 'Perfil Público · Congelada');
    postPreview(body, {
      ver: 'v1.0', hash: '#9f3a2c', sub: 'Eng. de Produto · Syncra', body: syncraTextV10,
      media: true, mBg: C.syncraSoft, mBd: C.syncraBorder, mCol: C.syncra,
      mTag: 'SYNCRA · MÍDIA ANEXA (16:9)', mTitle: 'Menos ruído operacional. Mais fluxo.', mFoot: '-52% mensagens dispersas'
    });
    dock3(sc, 'Aprovar versão exata v1.0', 'confirmarV10', 'Solicitar alteração', 'ajustarV10', 'recusarV10');
  }

  makeConfirm('confirmarV10', '09 · Syncra · Aprovação Pública v1.0', 3, 1, {
    crumb: 'LinkedIn › Syncra', ver: 'v1.0', hash: '#9f3a2c', domCol: C.syncra,
    excerpt: '"Muitas equipes ainda perdem horas copiando status..." (+ card Syncra 16:9)',
    when: '29/12 às 09:00', back: 'syncraV10', okDest: 'reciboV10'
  });

  makeReceipt('reciboV10', '10 · Syncra · Recibo v1.0 Aprovada', 4, 1, {
    crumb: 'LinkedIn › Syncra', ver: 'v1.0', hash: '#9f3a2c', sub: 'Eng. de Produto · Syncra',
    body: syncraTextV10, when: '29/12 às 09:00', listDest: 'syncra',
    events: ['18:10 · Codex gerou v1.0 (#9f3a2c)', '18:24 · Biometria validada no Android', '18:25 · Aprovação pública exata da v1.0 confirmada']
  });

  makeReject('recusarV10', '11 · Syncra · Recusar v1.0', 5, 1, {
    crumb: 'LinkedIn › Syncra', ver: 'v1.0', hash: '#9f3a2c',
    reason: 'Abertura da v1.0 soou comercial demais para a audiência técnica.',
    back: 'syncraV10', okDest: 'reciboRecusa'
  });

  // ===================================================================
  // TRILHA 2 — SYNCRA AJUSTE → REVISÃO → NOVA APROVAÇÃO v1.1 (SEM VOLTAR A v1.0)
  // ===================================================================
  makeAdjust('ajustarV10', '12 · Syncra · Solicitar Alteração v1.0 → v1.1', 0, 2, {
    crumb: 'LinkedIn › Syncra', ver: 'v1.0', nextVer: 'v1.1', hash: '#9f3a2c',
    prompt: 'Deixe a abertura mais direta, troque "planilhas" por "chats misturados" e encerre perguntando como o leitor separa código de conteúdo.',
    back: 'syncraV10', sendDest: 'revisandoV11'
  });

  {
    const { body } = scr('revisandoV11', '13 · Syncra · Codex Revisando v1.1', 1, 2, {
      crumb: 'LinkedIn › Syncra', title: 'Revisão v1.1', back: 'syncra', pill: ['Processando', C.warn, C.warnBg]
    });
    const bn = box(body, { dir: 'VERTICAL', p: 12, g: 4, r: 12, bg: C.warnBg, bd: C.warnBorder, fw: true });
    txt(bn, 'Codex está gerando a nova versão v1.1', { s: 13.5, b: true, c: C.warn });
    txt(bn, 'A versão anterior foi suspensa automaticamente. Nenhuma publicação ocorre sem nova aprovação.', { s: 11.5, lh: 16, fill: true });
    const sk = box(body, { dir: 'VERTICAL', p: 14, g: 9, r: 14, bg: C.surface, bd: C.border, fw: true });
    txt(sk, 'Aplicando feedback na Pauta #14...', { s: 12, b: true, c: C.textTri });
    rc(sk, 340, 12, C.subtle, 5); rc(sk, 300, 12, C.subtle, 5); rc(sk, 320, 12, C.subtle, 5); rc(sk, 340, 96, C.subtle, 8);
    btn(body, 'Abrir v1.1 pronta com comparativo', 'primary', 'syncraV11');
    btn(body, 'Voltar para Syncra', 'secondary', 'syncra');
  }

  const syncraTextV11 =
    'Perder decisões importantes no meio de chats misturados custa caro no fim da semana.\n\n' +
    'Na Syncra, cada atualização dispara apenas o resumo certo no canal certo, sem ruído.\n\n' +
    'Como você separa tarefas técnicas de ideias de conteúdo na sua rotina?\n#Syncra #ProdutoDigital';

  {
    const { sc, body } = scr('syncraV11', '14 · Syncra · Nova Aprovação v1.1 + Diff', 2, 2, {
      crumb: 'LinkedIn › Syncra', title: 'Nova aprovação v1.1', back: 'syncra', pill: ['v1.1 Nova', C.primary, C.primarySoft], dock: true
    });
    verStrip(body, 'Versão v1.1', '#4c8e1b', 'Substitui v1.0 (#9f3a2c)');
    const df = box(body, { n: 'DiffBlock', dir: 'VERTICAL', p: 11, g: 5, r: 12, bg: C.surface, bd: C.border, fw: true });
    txt(df, 'DIFF v1.0 → v1.1 (PERFIL PÚBLICO · SYNCRA)', { s: 10, b: true, c: C.textSec });
    const rm = box(df, { dir: 'VERTICAL', p: 6, r: 6, bg: C.diffRem, fw: true });
    txt(rm, '- Muitas equipes ainda perdem horas copiando status entre planilhas...', { s: 11, c: C.err, st: true, fill: true });
    const ad = box(df, { dir: 'VERTICAL', p: 6, r: 6, bg: C.diffAdd, fw: true });
    txt(ad, '+ Perder decisões importantes no meio de chats misturados custa caro.', { s: 11, b: true, c: C.ok, fill: true });
    postPreview(body, {
      ver: 'v1.1', hash: '#4c8e1b', sub: 'Eng. de Produto · Syncra', body: syncraTextV11,
      media: true, mBg: C.syncraSoft, mBd: C.syncraBorder, mCol: C.syncra,
      mTag: 'SYNCRA · MÍDIA MANTIDA (16:9)', mTitle: 'Menos ruído. Mais fluxo por demanda.', mFoot: 'v1.1 · pronta p/ aprovação'
    });
    dock3(sc, 'Aprovar versão exata v1.1', 'confirmarV11', 'Novo ajuste v1.1', 'ajustarV11', 'recusarV11');
  }

  makeConfirm('confirmarV11', '15 · Syncra · Aprovação Pública v1.1', 3, 2, {
    crumb: 'LinkedIn › Syncra', ver: 'v1.1', hash: '#4c8e1b', domCol: C.syncra,
    excerpt: '"Perder decisões importantes no meio de chats misturados..." (+ mídia Syncra)',
    when: '29/12 às 09:00', back: 'syncraV11', okDest: 'reciboV11'
  });

  makeReceipt('reciboV11', '16 · Syncra · Recibo v1.1 Aprovada', 4, 2, {
    crumb: 'LinkedIn › Syncra', ver: 'v1.1', hash: '#4c8e1b', sub: 'Eng. de Produto · Syncra',
    body: syncraTextV11, when: '29/12 às 09:00', listDest: 'syncra',
    events: ['18:10 · Codex gerou v1.0 (#9f3a2c)', '18:32 · Ajuste solicitado (chats misturados + CTA)', '18:34 · Codex gerou v1.1 (#4c8e1b)', '18:45 · Aprovação pública exata da v1.1 confirmada']
  });

  makeAdjust('ajustarV11', '17 · Syncra · Novo Ajuste v1.1 → v1.2', 5, 2, {
    crumb: 'LinkedIn › Syncra', ver: 'v1.1', nextVer: 'v1.2', hash: '#4c8e1b',
    prompt: 'Mantenha a abertura da v1.1 e acrescente uma frase curta sobre aprovação por hash antes de publicar.',
    back: 'syncraV11', sendDest: 'revisandoV11'
  });

  // ===================================================================
  // TRILHA 3 — RECUSA v1.1, RECIBO RECUSA & FLUXO ISOLADO DIA A DIA
  // ===================================================================
  makeReject('recusarV11', '18 · Syncra · Recusar v1.1', 0, 3, {
    crumb: 'LinkedIn › Syncra', ver: 'v1.1', hash: '#4c8e1b',
    reason: 'Mesmo após ajuste na v1.1, prefiro segurar este tema para a próxima sprint.',
    back: 'syncraV11', okDest: 'reciboRecusa'
  });

  {
    const { body } = scr('reciboRecusa', '19 · Recibo de Recusa & Arquivamento', 1, 3, {
      crumb: 'Auditoria Editorial', title: 'Recibo de recusa', back: 'linkedin', pill: ['Recusado', C.err, C.errBg, C.errBorder]
    });
    const er = box(body, { dir: 'VERTICAL', p: 13, g: 4, r: 14, bg: C.errBg, bd: C.errBorder, fw: true });
    txt(er, '✕ Publicação recusada e removida da fila', { s: 14, b: true, c: C.err });
    txt(er, 'Nenhuma versão será enviada ao LinkedIn. Registro preservado para orientar o Codex.', { s: 12, lh: 17, fill: true });
    card(body, { cat: 'REGISTRO AUDITÁVEL', cc: C.textSec, t: 'Motivo registrado no servidor', ex: 'Tom fora da marca / adiado pelo autor. Versão bloqueada contra agendamento acidental.', meta: 'Evento salvo em 28/12 às 18:46' });
    btn(body, 'Criar nova pauta do zero', 'primary', 'novaDemanda');
    btn(body, 'Voltar para LinkedIn', 'secondary', 'linkedin');
  }

  const diaTextV11 =
    'Misturar revisão de texto com tarefas de código no WhatsApp me fazia perder o fio da meada todo dia.\n\n' +
    'Separei tudo por categoria, versão e aprovação explícita antes de publicar.\n\n' +
    'Qual hábito mais reduziu ruído na sua semana?\n#RotinaTech #DiaADia';

  {
    const { body } = scr('diaADia', '20 · LinkedIn > Dia a Dia', 2, 3, {
      crumb: 'LinkedIn', title: 'Dia a Dia', back: 'linkedin', pill: ['Subcategoria', C.dia, C.diaSoft], nav: 'linkedin'
    });
    const inf = box(body, { dir: 'VERTICAL', p: 11, g: 3, r: 12, bg: C.diaSoft, bd: C.diaBorder, fw: true });
    txt(inf, 'Fluxo exclusivo Dia a Dia', { s: 12, b: true, c: C.dia });
    txt(inf, 'Textos pessoais e bastidores. Prévias, ajustes e recibos isolados da fila Syncra.', { s: 11.5, lh: 16, fill: true });
    card(body, { cat: 'DIA A DIA · PAUTA #19 · v1.1', cc: C.dia, st: 'Nova v1.1', sc: C.primary, sb: C.primarySoft, t: 'Por que tirei demandas técnicas do WhatsApp', ex: 'Versão v1.1 com diff e mídia própria de Dia a Dia.', meta: 'Hash #7b2d90 · Perfil Público', cta: 'Abrir Dia a Dia v1.1 →', dest: 'diaV11' });
    card(body, { cat: 'DIA A DIA · PAUTA #17 · RECIBO', cc: C.ok, st: 'Aprovado v1.1', sc: C.ok, sb: C.okBg, t: 'Rotina de 15 min revisando entregas do servidor', meta: 'Hash #7b2d90 · Recibo Dia a Dia', cta: 'Ver recibo →', dest: 'reciboDia' });
    btn(body, '+ Nova pauta em Dia a Dia', 'primary', 'novaDemanda');
  }

  {
    const { sc, body } = scr('diaV11', '21 · Dia a Dia · Prévia v1.1 + Diff', 3, 3, {
      crumb: 'LinkedIn › Dia a Dia', title: 'Prévia Dia a Dia v1.1', back: 'diaADia', pill: ['v1.1', C.dia, C.diaSoft], dock: true
    });
    verStrip(body, 'Versão v1.1', '#7b2d90', 'Dia a Dia · Público');
    const df = box(body, { dir: 'VERTICAL', p: 10, g: 4, r: 12, bg: C.surface, bd: C.border, fw: true });
    txt(df, 'DIFF v1.0 → v1.1 (DIA A DIA)', { s: 10, b: true, c: C.dia });
    const ad = box(df, { dir: 'VERTICAL', p: 6, r: 6, bg: C.diffAdd, fw: true });
    txt(ad, '+ Abertura simplificada em 1ª pessoa sem jargão técnico.', { s: 11, b: true, c: C.ok, fill: true });
    postPreview(body, {
      ver: 'v1.1', hash: '#7b2d90', sub: 'Bastidores & Engenharia · Dia a Dia', body: diaTextV11,
      media: true, mBg: C.diaSoft, mBd: C.diaBorder, mCol: C.dia,
      mTag: 'DIA A DIA · CARD VISUAL (16:9)', mTitle: '1 canal por demanda. Zero chat misturado.', mFoot: 'Rotina pessoal · exemplo'
    });
    dock3(sc, 'Aprovar Dia a Dia v1.1', 'confirmarDia', 'Ajustar Dia a Dia', 'ajustarDia', 'recusarDia');
  }

  makeConfirm('confirmarDia', '22 · Dia a Dia · Aprovação Pública v1.1', 4, 3, {
    crumb: 'LinkedIn › Dia a Dia', ver: 'v1.1', hash: '#7b2d90', domCol: C.dia,
    excerpt: '"Misturar revisão de texto com tarefas de código no WhatsApp..." (+ card Dia a Dia)',
    when: '30/12 às 08:30', back: 'diaV11', okDest: 'reciboDia'
  });

  makeReceipt('reciboDia', '23 · Dia a Dia · Recibo v1.1 Aprovada', 5, 3, {
    crumb: 'LinkedIn › Dia a Dia', ver: 'v1.1', hash: '#7b2d90', sub: 'Bastidores & Engenharia · Dia a Dia',
    body: diaTextV11, when: '30/12 às 08:30', listDest: 'diaADia',
    events: ['17:12 · Codex gerou Dia a Dia v1.0', '17:30 · Revisão pessoal aplicada → v1.1 (#7b2d90)', '17:40 · Aprovação pública exata de Dia a Dia confirmada']
  });

  // ===================================================================
  // TRILHA 4 — AJUSTE/RECUSA DIA A DIA + PROJETOS & APROVAÇÕES GIT
  // ===================================================================
  makeAdjust('ajustarDia', '24 · Dia a Dia · Solicitar Alteração v1.1 → v1.2', 0, 4, {
    crumb: 'LinkedIn › Dia a Dia', ver: 'v1.1', nextVer: 'v1.2', hash: '#7b2d90',
    prompt: 'Deixe o tom ainda mais conversacional e mencione que o fluxo roda no servidor pessoal.',
    back: 'diaV11', sendDest: 'diaADia'
  });

  makeReject('recusarDia', '25 · Dia a Dia · Recusar v1.1', 1, 4, {
    crumb: 'LinkedIn › Dia a Dia', ver: 'v1.1', hash: '#7b2d90',
    reason: 'Vou reescrever este relato pessoal depois de concluir os testes do app.',
    back: 'diaV11', okDest: 'reciboRecusa'
  });

  {
    const { body } = scr('projetos', '26 · Projetos (Lista Ativa)', 2, 4, {
      title: 'Projetos', pill: ['3 repos', C.proj, C.projSoft], nav: 'projetos'
    });
    const ps = [
      ['FioCodex Android', 'App Pessoal', 240, '5/8 tarefas · 2 gates Git pendentes', 'branch: feat/approval-hash', 'projetoDetalhe'],
      ['Motor Editorial Syncra', 'Automação', 150, '2/5 tarefas · schema validado', 'branch: feat/hash-guard', 'projetoDetalhe'],
      ['Infra Pessoal', 'Servidor', 300, '9/10 tarefas · backups ativos', 'host: codex.local.example', 'servidor']
    ];
    for (const [nm, tg, pw, st, lg, dst] of ps) {
      const c = box(body, { dir: 'VERTICAL', p: 12, g: 7, r: 14, bg: C.surface, bd: C.border, fw: true, ef: shCard });
      const h = box(c, { dir: 'HORIZONTAL', pA: 'SPACE_BETWEEN', cA: 'CENTER', fw: true });
      txt(h, nm, { s: 15, b: true }); badge(h, tg, C.proj, C.projSoft);
      const b = box(c, { w: 356, h: 6, r: 999, bg: C.subtle, pS: 'FIXED', cS: 'FIXED', clip: true });
      rc(b, pw, 6, C.proj, 999);
      txt(c, st, { s: 12, c: C.textSec }); txt(c, lg, { s: 11, c: C.textTri });
      link(c, dst);
    }
    btn(body, 'Abrir fila de aprovações Git', 'primary', 'gitAprovacao');
  }

  {
    const { body } = scr('projetoDetalhe', '27 · Projeto > FioCodex Android', 3, 4, {
      crumb: 'Projetos', title: 'FioCodex Android', back: 'projetos', pill: ['repo-exemplo', C.proj, C.projSoft], nav: 'projetos'
    });
    const tb = box(body, { dir: 'HORIZONTAL', g: 6 });
    chip(tb, 'Tarefas (8)', true); chip(tb, 'Git Plano/Commit', false, 'gitAprovacao'); chip(tb, 'Push/PR/Deploy', false, 'gitRelease');
    card(body, { cat: 'TAREFA #12 · feat/approval-hash', cc: C.proj, st: 'Codex respondeu', sc: C.primary, sb: C.primarySoft, t: 'Validar content_sha256 antes de publicar', ex: '2 arquivos propostos. Requer aprovação separada de plano e edição.', meta: 'Conversa isolada da tarefa', cta: 'Abrir conversa →', dest: 'tarefaThread' });
    card(body, { cat: 'TAREFA #13 · GIT GATE', cc: C.warn, st: 'Aguardando PR', sc: C.warn, sb: C.warnBg, t: 'Abrir PR #48 e liberar deploy staging', ex: 'Commit aprovado. Push, PR e Deploy aguardam confirmação individual.', meta: 'Branch: feat/approval-hash', cta: 'Abrir gates →', dest: 'gitRelease' });
    card(body, { cat: 'TAREFA #14 · RESILIÊNCIA', cc: C.err, st: 'Em análise', sc: C.err, sb: C.errBg, t: 'Tratar timeout sem reenvio duplicado', meta: 'Ver tela de resultado incerto', cta: 'Ver estado →', dest: 'estadosResil' });
  }

  {
    const { sc, body } = scr('tarefaThread', '28 · Conversa da Tarefa #12 (Codex)', 4, 4, {
      crumb: 'FioCodex Android', title: 'Tarefa #12', back: 'projetoDetalhe', pill: ['Validação', C.primary, C.primarySoft], comp: true
    });
    const hd = box(body, { dir: 'VERTICAL', p: 10, g: 2, r: 10, bg: C.subtle, bd: C.border, fw: true });
    txt(hd, 'Validar content_sha256 antes de publicar', { s: 13, b: true, fill: true });
    txt(hd, 'Branch: feat/approval-hash · Conversa técnica isolada', { s: 10.5, c: C.textSec });
    const um = box(body, { dir: 'VERTICAL', p: 11, g: 3, r: 12, bg: C.surface, bd: C.border, fw: true });
    txt(um, 'Você · 18:18', { s: 10.5, b: true, c: C.textSec });
    txt(um, 'Codex, garanta que o servidor bloqueie publicação se o hash divergir e mantenha os gates Git separados.', { s: 12, lh: 17, fill: true });
    const cm = box(body, { dir: 'VERTICAL', p: 11, g: 7, r: 12, bg: C.codexBg, bd: C.codexBorder, fw: true });
    txt(cm, 'Codex · servidor · 18:20', { s: 10.5, b: true, c: C.proj });
    txt(cm, 'Plano e patch prontos. Nenhuma edição ou commit foi executado ainda — aguardo sua aprovação nos gates Git.', { s: 12, lh: 17, fill: true });
    const fl = box(cm, { dir: 'VERTICAL', p: 9, g: 3, r: 8, bg: C.surface, bd: C.border, fw: true });
    txt(fl, 'src/approval/hashGuard.kt  (+42 -4)', { s: 11, b: true });
    txt(fl, 'schemas/approval.json      (+28 -0)', { s: 11, b: true });
    const ac = box(cm, { dir: 'HORIZONTAL', g: 8, fw: true });
    btn(ac, 'Revisar gates Git', 'success', 'gitAprovacao');
    btn(ac, 'Pedir ajuste técnico', 'secondary', 'ajusteTecnico');

    const cp = box(sc, { n: 'Composer', w: 412, h: 68, x: 0, y: 847, dir: 'HORIZONTAL', px: 14, py: 10, g: 8, pS: 'FIXED', cS: 'FIXED', bg: C.surface, bd: C.border, cA: 'CENTER' });
    const fd = box(cp, { dir: 'HORIZONTAL', px: 10, py: 9, r: 10, bg: C.subtle, fw: true });
    txt(fd, 'Responder ao Codex nesta tarefa...', { s: 12, c: C.textTri });
    const sn = box(cp, { w: 40, h: 38, r: 10, bg: C.primaryBtn, dir: 'HORIZONTAL', pA: 'CENTER', cA: 'CENTER', pS: 'FIXED', cS: 'FIXED' });
    txt(sn, '↑', { s: 15, b: true, c: C.white }); link(sn, 'gitAprovacao');
  }

  {
    const { body } = scr('ajusteTecnico', '29 · Ajuste Técnico (Tarefa #12)', 5, 4, {
      crumb: 'FioCodex Android › #12', title: 'Ajuste técnico', back: 'tarefaThread', pill: ['Código', C.proj, C.projSoft]
    });
    const inf = box(body, { dir: 'VERTICAL', p: 11, g: 3, r: 12, bg: C.codexBg, bd: C.codexBorder, fw: true });
    txt(inf, 'Escopo estritamente técnico (nunca altera posts)', { s: 12, b: true, c: C.proj });
    txt(inf, 'Branch: feat/approval-hash · Arquivos: hashGuard.kt, approval.json', { s: 11, c: C.textSec, fill: true });
    const ch = box(body, { dir: 'HORIZONTAL', g: 6 });
    chip(ch, 'Cobrir testes', true); chip(ch, 'Sem quebrar API', true); chip(ch, 'Log detalhado', false);
    const pr = box(body, { dir: 'VERTICAL', p: 12, g: 4, r: 12, bg: C.surface, bd: C.primary, fw: true });
    txt(pr, 'Instrução técnica ao Codex', { s: 10.5, b: true, c: C.primary });
    txt(pr, 'Retorne erro explícito HASH_MISMATCH com os dois hashes e adicione teste unitário para tentativa de reenvio após timeout.', { s: 12.5, lh: 18, fill: true });
    btn(body, 'Enviar ajuste técnico ao Codex', 'primary', 'tarefaThread');
    btn(body, 'Voltar à conversa da tarefa', 'secondary', 'tarefaThread');
  }

  // ===================================================================
  // TRILHA 5 — GATES GIT SEPARADOS, IAS & CONSUMO, SERVIDOR, SEGURANÇA
  // ===================================================================
  {
    const { body } = scr('gitAprovacao', '30 · Aprovações Git (Plano · Edição · Commit)', 0, 5, {
      crumb: 'FioCodex Android', title: 'Gates Git (1/2)', back: 'tarefaThread', pill: ['feat/approval-hash', C.proj, C.projSoft]
    });
    const df = box(body, { dir: 'VERTICAL', p: 10, g: 4, r: 12, bg: C.surface, bd: C.border, fw: true });
    txt(df, 'DIFF · src/approval/hashGuard.kt (+42 -4)', { s: 10.5, b: true, c: C.proj });
    const d1 = box(df, { dir: 'VERTICAL', p: 6, r: 6, bg: C.diffRem, fw: true });
    txt(d1, '- fun publish(id: String) = api.send(id)', { s: 11, c: C.err, st: true, fill: true });
    const d2 = box(df, { dir: 'VERTICAL', p: 6, r: 6, bg: C.diffAdd, fw: true });
    txt(d2, '+ fun publish(id: String, sha256: String) = api.sendVerified(id, sha256)', { s: 11, b: true, c: C.ok, fill: true });

    card(body, { cat: 'GATE 1 · PLANO', cc: C.ok, st: 'Aprovado', sc: C.ok, sb: C.okBg, t: 'Plano técnico de validação de hash', meta: 'Aprovado às 18:21 · 2 arquivos no escopo' });
    card(body, { cat: 'GATE 2 · EDIÇÃO LOCAL', cc: C.warn, st: 'Aguardando', sc: C.warn, sb: C.warnBg, t: 'Aplicar patch nos 2 arquivos locais', meta: 'Somente workspace local · sem commit' });
    card(body, { cat: 'GATE 3 · COMMIT', cc: C.textSec, st: 'Bloqueado', sc: C.textSec, sb: C.subtle, t: 'Commit: feat(approval): validar sha256 exato', meta: 'Libera após aprovar Gate 2 (Edição)' });
    btn(body, 'Aprovar Edição e avançar para Commit', 'success', 'gitRelease');
    btn(body, 'Pedir ajuste técnico antes', 'secondary', 'ajusteTecnico');
  }

  {
    const { body } = scr('gitRelease', '31 · Aprovações Git (Push · PR · Deploy)', 1, 5, {
      crumb: 'FioCodex Android', title: 'Gates Git (2/2)', back: 'gitAprovacao', pill: ['Biometria', C.warn, C.warnBg]
    });
    const br = box(body, { dir: 'VERTICAL', p: 10, g: 2, r: 12, bg: C.subtle, bd: C.border, fw: true });
    txt(br, 'Branch: feat/approval-hash → main · Commit #8c12f9', { s: 11.5, b: true });
    txt(br, 'Cada etapa remota exige confirmação individual separada.', { s: 11, c: C.textSec });
    card(body, { cat: 'GATE 4 · PUSH REMOTO', cc: C.warn, st: 'Aguardando', sc: C.warn, sb: C.warnBg, t: 'git push origin feat/approval-hash', meta: '1 commit · +70 -4 · nenhum segredo detectado' });
    card(body, { cat: 'GATE 5 · PULL REQUEST', cc: C.proj, st: 'Separado', sc: C.proj, sb: C.projSoft, t: 'Abrir PR #48 em repo-exemplo/fiocodex', meta: 'Requer revisão humana · sem auto-merge' });
    card(body, { cat: 'GATE 6 · DEPLOY', cc: C.err, st: 'Trava dupla', sc: C.err, sb: C.errBg, t: 'Deploy staging (codex.local.example)', meta: 'Produção bloqueada · exige biometria extra' });
    btn(body, 'Aprovar apenas Push da branch', 'primary', 'projetoDetalhe');
    btn(body, 'Voltar a Plano · Edição · Commit', 'secondary', 'gitAprovacao');
  }

  {
    const { body } = scr('iasConsumo', '32 · IAs & Consumo (Multi-Provedor)', 2, 5, {
      title: 'IAs & Consumo', pill: ['Alertas locais', C.warn, C.warnBg], nav: 'iasConsumo'
    });
    const fl = box(body, { dir: 'HORIZONTAL', g: 6 });
    chip(fl, 'Hoje', true); chip(fl, 'Mês', false); chip(fl, 'Por projeto', false);
    const al = box(body, { dir: 'VERTICAL', p: 10, g: 2, r: 12, bg: C.warnBg, bd: C.warnBorder, fw: true });
    txt(al, 'Transparência de cota: sem números inventados', { s: 11.5, b: true, c: C.warn });
    txt(al, 'Quando o provedor não expõe saldo via API, exibimos apenas tokens medidos localmente e seu teto pessoal.', { s: 11, lh: 15, fill: true });
    const provs = [
      ['Codex (Servidor)', 'Ativo', C.ok, C.okBg, 'Hoje: 42.1k tokens · Mês: 610k · Cota oficial: não informada pela API'],
      ['Gemini', 'Alerta 78%', C.warn, C.warnBg, 'Hoje: 18.4k tokens · Teto diário pessoal: 24k · Projeto Syncra'],
      ['Claude / Opus', 'Conta indisponível', C.err, C.errBg, 'Sem sessão autenticada (não é falta de cota) · Reconectar conta'],
      ['OpenRouter (:free)', 'Cota atingida', C.warn, C.warnBg, 'Modelos gratuitos (Llama/Mistral :free) · Limite rpm atingido; aguarde']
    ];
    for (const [nm, st, sc, sb, d] of provs) {
      card(body, { cat: 'PROVEDOR DE IA', cc: C.textSec, st, sc, sb, t: nm, ex: d, dest: 'novaDemanda' });
    }
  }

  {
    const { body } = scr('servidor', '33 · Servidor (CPU · RAM · Disco · Serviços)', 3, 5, {
      title: 'Servidor', pill: ['Online', C.ok, C.okBg, C.okBorder], nav: 'servidor'
    });
    const mt = box(body, { dir: 'HORIZONTAL', g: 8, fw: true });
    for (const [lb, vl, col] of [['CPU', '34%', C.ok], ['RAM', '6.2/16G', C.primary], ['DISCO', '142/500G', C.warn]]) {
      const m = box(mt, { dir: 'VERTICAL', p: 10, g: 2, r: 12, bg: C.surface, bd: C.border, cA: 'CENTER', fw: true, ef: shCard });
      txt(m, lb, { s: 10, b: true, c: C.textSec }); txt(m, vl, { s: 15, b: true, c: col });
    }
    card(body, { cat: 'SERVIÇOS · codex.local.example', cc: C.textSec, st: '3 ativos', sc: C.ok, sb: C.okBg, t: 'codex-daemon · git-runner · queue-worker', ex: 'Uptime 14d 06h · Fila atual: 2 jobs em processamento.', meta: 'Último heartbeat há 12s' });
    const a1 = box(body, { dir: 'HORIZONTAL', g: 8, fw: true });
    btn(a1, 'Pausar automações', 'secondary', 'pausaAuto');
    btn(a1, 'Offline / Incerto', 'secondary', 'estadosResil');
    const a2 = box(body, { dir: 'HORIZONTAL', g: 8, fw: true });
    btn(a2, 'Pareamento QR', 'secondary', 'pareamento');
    btn(a2, 'Revogar disp.', 'ghostDanger', 'revogarDisp');
  }

  {
    const { body } = scr('pausaAuto', '34 · Pausa de Automações & Fila', 4, 5, {
      crumb: 'Servidor', title: 'Pausa de automações', back: 'servidor', pill: ['Controle', C.warn, C.warnBg]
    });
    const ms = box(body, { dir: 'VERTICAL', p: 12, g: 4, r: 14, bg: C.warnBg, bd: C.warnBorder, fw: true });
    txt(ms, 'Interruptor mestre de pausa', { s: 14, b: true, c: C.warn });
    txt(ms, 'Congela novos agendamentos públicos e execuções em fila sem perder rascunhos salvos.', { s: 12, lh: 17, fill: true });
    card(body, { cat: 'AUTOMAÇÃO · LINKEDIN', cc: C.syncra, st: 'Pausada', sc: C.warn, sb: C.warnBg, t: 'Envio agendado de posts aprovados', meta: '1 post retido aguardando retomada' });
    card(body, { cat: 'AUTOMAÇÃO · PROJETOS', cc: C.proj, st: 'Ativa', sc: C.ok, sb: C.okBg, t: 'Execução de rascunhos e análises locais', meta: 'Nunca faz push ou deploy sem gate' });
    card(body, { cat: 'FILA RETIDA', cc: C.textSec, st: '2 itens', sc: C.primary, sb: C.primarySoft, t: '1 revisão Syncra · 1 resumo diário', meta: 'Ordem preservada no servidor' });
    btn(body, 'Retomar todas as automações', 'primary', 'servidor');
    btn(body, 'Ver estados offline e resultado incerto', 'secondary', 'estadosResil');
  }

  {
    const { body } = scr('estadosResil', '35 · Offline & Resultado Incerto', 5, 5, {
      crumb: 'Resiliência', title: 'Offline & Incerto', back: 'servidor', pill: ['Sem conexão', C.err, C.errBg, C.errBorder]
    });
    const unc = box(body, { dir: 'VERTICAL', p: 12, g: 5, r: 14, bg: C.warnBg, bd: C.warnBorder, fw: true });
    txt(unc, 'RESULTADO INCERTO (TIMEOUT APÓS ENVIO)', { s: 11, b: true, c: C.warn });
    txt(unc, 'A aprovação v1.1 (#4c8e1b) foi enviada, mas a conexão caiu antes do recibo. Não reenvie automaticamente para evitar duplicidade.', { s: 12, lh: 17, fill: true });
    btn(unc, 'Consultar status real no servidor', 'primary', 'reciboV11');
    btn(unc, 'Reenvio automático bloqueado', 'secondary', null, true);

    const off = box(body, { dir: 'VERTICAL', p: 12, g: 5, r: 14, bg: C.errBg, bd: C.errBorder, fw: true });
    txt(off, 'MODO OFFLINE · codex.local.example', { s: 11, b: true, c: C.err });
    txt(off, 'Publicações públicas e gates Git ficam bloqueados offline. Notas na Caixa Rápida continuam salvas na fila local.', { s: 12, lh: 17, fill: true });
    btn(off, 'Tentar reconectar ao servidor', 'secondary', 'servidor');
  }

  // ===================================================================
  // TRILHA 6 — SEGURANÇA: PAREAMENTO QR + BIOMETRIA & REVOGAR DISPOSITIVO
  // ===================================================================
  {
    const { body } = scr('pareamento', '36 · Pareamento QR & Biometria', 0, 6, {
      crumb: 'Segurança', title: 'Pareamento & Biometria', back: 'servidor', pill: ['TLS Local', C.ok, C.okBg, C.okBorder]
    });
    const qrBox = box(body, { dir: 'VERTICAL', p: 14, g: 8, r: 16, bg: C.surface, bd: C.border, cA: 'CENTER', fw: true, ef: shCard });
    txt(qrBox, 'Escaneie o QR no terminal do servidor', { s: 13.5, b: true, al: 'CENTER' });
    const qr = box(qrBox, { w: 124, h: 124, r: 12, bg: C.white, bd: C.borderStrong, pS: 'FIXED', cS: 'FIXED' });
    for (const [x, y, w, h] of [[12,12,32,32],[80,12,32,32],[12,80,32,32],[54,18,14,14],[52,52,20,20],[84,54,24,14],[56,84,22,22],[92,88,18,18]]) rc(qr, w, h, '#14171A', 2, x, y);
    txt(qrBox, 'Host: codex.local.example · Código: 482-917', { s: 11.5, b: true, c: C.textSec });
    card(body, { cat: 'BIOMETRIA ANDROID', cc: C.ok, st: 'Obrigatória', sc: C.ok, sb: C.okBg, t: 'Digital / Rosto para ações críticas', ex: 'Exigida em aprovações públicas do LinkedIn, Push, PR, Deploy e revogação.', meta: 'Chave armazenada no Android Keystore' });
    btn(body, 'Concluir pareamento com biometria', 'success', 'home');
    btn(body, 'Gerenciar e revogar dispositivos', 'secondary', 'revogarDisp');
  }

  {
    const { body } = scr('revogarDisp', '37 · Dispositivos & Revogar Acesso', 1, 6, {
      crumb: 'Segurança', title: 'Dispositivos pareados', back: 'pareamento', pill: ['2 ativos', C.primary, C.primarySoft]
    });
    txt(body, 'Revogar um dispositivo invalida imediatamente sua chave no servidor e encerra a sessão.', { s: 12, c: C.textSec, lh: 17, fill: true });
    card(body, { cat: 'ESTE DISPOSITIVO', cc: C.ok, st: 'Atual', sc: C.ok, sb: C.okBg, t: 'Pixel 8 Pessoal · Android 15', ex: 'Biometria ativa · Pareado em 10/12 · Último uso agora.', meta: 'ID fictício: dev-android-01' });
    const old = card(body, { cat: 'OUTRO DISPOSITIVO', cc: C.warn, st: 'Inativo 9d', sc: C.warn, sb: C.warnBg, t: 'Tablet Reserva · Android 14', ex: 'Última sincronização em 19/12 às 22:14.', meta: 'ID fictício: dev-tablet-02' });
    btn(old, 'Revogar acesso deste dispositivo', 'danger', 'pareamento');
    btn(body, 'Parear novo dispositivo via QR', 'primary', 'pareamento');
    btn(body, 'Voltar ao Servidor', 'secondary', 'servidor');
  }

  let interactionCount = 0;
  for (const [origin, srcKey, dstKey] of links) {
    const dest = screens[dstKey];
    if (dest && srcKey !== dstKey) {
      await origin.createInteractionAsync({
        trigger: { type: 'ON_CLICK' },
        actions: [{ type: 'NAVIGATE_TO', destinationId: dest.id, transition: { type: 'INSTANT' } }]
      });
      interactionCount++;
    }
  }

  const screenIds = {};
  for (const k in screens) screenIds[k] = screens[k].id;
  return {
    pageId: page.id,
    pageName: page.name,
    guideId: ds.id,
    homeId: screens.home.id,
    screenCount: Object.keys(screenIds).length,
    interactionCount,
    screens: screenIds
  };
}

const light = await buildTheme(PALETTES.light);
const dark = await buildTheme(PALETTES.dark);

return { version: '0.1', light, dark };
