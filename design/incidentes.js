const PAGE_NAME = 'FioCodex — Falhas & Autorizações (Claro + Escuro)';
const existingPage = figma.root.children.find((p) => p.name === PAGE_NAME);
if (existingPage) {
  return { created: false, duplicate: true, pageId: existingPage.id, pageName: existingPage.name };
}

await Promise.all(
  ['Regular', 'Medium', 'Semi Bold', 'Bold'].map((style) =>
    figma.loadFontAsync({ family: 'Inter', style })
  )
);

const page = figma.createPage();
page.name = PAGE_NAME;
await figma.setCurrentPageAsync(page);

const THEMES = [
  {
    key: 'claro',
    label: 'Claro · Warm Paper',
    y: 230,
    scrimOp: 0.48,
    C: {
      canvas: '#F7F7F5', surface: '#FFFFFF', subtle: '#F0F1EE',
      codexBg: '#EEF2FF', codexBd: '#D5DFFF', bd: '#E4E6E1', bdStrong: '#C8CCC3',
      text: '#14171A', sec: '#525A65', tri: '#5C6573', white: '#FFFFFF',
      pri: '#2F5BEA', priBtn: '#2F5BEA', priSoft: '#E8EEFF',
      proj: '#3730A3', projSoft: '#E0E7FF', syncra: '#6D28D9', syncraSoft: '#F3E8FF',
      ok: '#15803D', okBtn: '#15803D', okBg: '#DCFCE7', okBd: '#86EFAC',
      warn: '#B45309', warnBg: '#FEF3C7', warnBd: '#F59E0B',
      err: '#B91C1C', errBtn: '#B91C1C', errBg: '#FEE2E2', errBd: '#FCA5A5',
      scrim: '#0F1115'
    }
  },
  {
    key: 'escuro',
    label: 'Escuro · Graphite Slate',
    y: 1170,
    scrimOp: 0.72,
    C: {
      canvas: '#0F1115', surface: '#171A21', subtle: '#222834',
      codexBg: '#1A2138', codexBd: '#2E3B63', bd: '#292F3B', bdStrong: '#3E4759',
      text: '#F2F4F8', sec: '#A4AEBC', tri: '#909BB0', white: '#FFFFFF',
      pri: '#6B8FFF', priBtn: '#3B66F5', priSoft: '#1D294A',
      proj: '#818CF8', projSoft: '#1F2247', syncra: '#B794F4', syncraSoft: '#261B3D',
      ok: '#4ADE80', okBtn: '#15803D', okBg: '#132A1C', okBd: '#1F5134',
      warn: '#FBBF24', warnBg: '#2E220D', warnBd: '#854D0E',
      err: '#F87171', errBtn: '#DC2626', errBg: '#33151A', errBd: '#7F1D1D',
      scrim: '#050608'
    }
  }
];

const rgb = (h) => ({
  r: parseInt(h.slice(1, 3), 16) / 255,
  g: parseInt(h.slice(3, 5), 16) / 255,
  b: parseInt(h.slice(5, 7), 16) / 255
});
const solid = (h, op = 1) => [{ type: 'SOLID', color: rgb(h), opacity: op }];

const links = [];
const roots = [];
const allScreens = {};

function box(parent, o = {}) {
  const f = figma.createFrame();
  f.name = o.name || 'Frame';
  f.fills = o.bg ? solid(o.bg, o.op ?? 1) : [];
  if (o.bd) { f.strokes = solid(o.bd); f.strokeWeight = o.sw || 1; }
  if (o.r !== undefined) f.cornerRadius = o.r;
  if (o.rTop !== undefined) { f.topLeftRadius = f.topRightRadius = o.rTop; f.bottomLeftRadius = f.bottomRightRadius = 0; }
  if (o.dir) {
    f.layoutMode = o.dir;
    f.itemSpacing = o.gap ?? 8;
    f.paddingTop = o.pt ?? o.py ?? o.p ?? 0;
    f.paddingBottom = o.pb ?? o.py ?? o.p ?? 0;
    f.paddingLeft = o.pl ?? o.px ?? o.p ?? 0;
    f.paddingRight = o.pr ?? o.px ?? o.p ?? 0;
    f.primaryAxisSizingMode = o.pSize || 'AUTO';
    f.counterAxisSizingMode = o.cSize || 'AUTO';
    if (o.pAlign) f.primaryAxisAlignItems = o.pAlign;
    if (o.cAlign) f.counterAxisAlignItems = o.cAlign;
    if (o.wrap) f.layoutWrap = 'WRAP';
  }
  if (o.w !== undefined && o.h !== undefined) f.resize(o.w, o.h);
  if (o.clip !== undefined) f.clipsContent = o.clip;
  parent.appendChild(f);
  if (o.x !== undefined) f.x = o.x;
  if (o.y !== undefined) f.y = o.y;
  if (o.fillW && parent.layoutMode !== 'NONE') f.layoutSizingHorizontal = 'FILL';
  if (o.fillH && parent.layoutMode !== 'NONE') f.layoutSizingVertical = 'FILL';
  return f;
}

function txt(parent, str, C, o = {}) {
  const t = figma.createText();
  t.fontName = { family: 'Inter', style: o.style || 'Regular' };
  t.fontSize = o.size || 12.5;
  if (o.lh) t.lineHeight = { value: o.lh, unit: 'PIXELS' };
  t.fills = solid(o.color || C.text, o.op ?? 1);
  if (o.align) t.textAlignHorizontal = o.align;
  t.characters = str;
  parent.appendChild(t);
  if (o.fill && parent.layoutMode !== 'NONE') {
    t.layoutSizingHorizontal = 'FILL';
    t.textAutoResize = 'HEIGHT';
  }
  return t;
}

function badge(parent, label, fg, bg, bd, C) {
  const b = box(parent, { name: 'Badge · ' + label, dir: 'HORIZONTAL', px: 8, py: 3, gap: 5, r: 999, bg, bd, cAlign: 'CENTER' });
  const d = figma.createEllipse();
  d.resize(5, 5);
  d.fills = solid(fg);
  b.appendChild(d);
  txt(b, label, C, { size: 10.5, style: 'Semi Bold', color: fg });
  return b;
}

function chip(parent, label, active, C, dest, scMap) {
  const p = box(parent, {
    name: 'Chip · ' + label, dir: 'HORIZONTAL', px: 10, py: 6, r: 999,
    bg: active ? C.priSoft : C.surface, bd: active ? C.pri : C.bd, cAlign: 'CENTER'
  });
  txt(p, label, C, { size: 11, style: active ? 'Semi Bold' : 'Medium', color: active ? C.pri : C.sec });
  if (dest) links.push([p, dest, scMap]);
  return p;
}

function btn(parent, label, kind, C, dest, scMap, fillW = true) {
  const map = {
    pri: { bg: C.priBtn, fg: C.white },
    ok: { bg: C.okBtn, fg: C.white },
    err: { bg: C.errBtn, fg: C.white },
    sec: { bg: C.surface, fg: C.text, bd: C.bdStrong },
    ghostErr: { bg: C.errBg, fg: C.err, bd: C.errBd },
    ghost: { bg: C.subtle, fg: C.sec }
  };
  const s = map[kind] || map.pri;
  const b = box(parent, {
    name: 'Botão · ' + label, dir: 'HORIZONTAL', px: 12, py: 10, r: 10,
    bg: s.bg, bd: s.bd, pAlign: 'CENTER', cAlign: 'CENTER', fillW
  });
  txt(b, label, C, { size: 12, style: 'Semi Bold', color: s.fg, align: 'CENTER' });
  if (dest) links.push([b, dest, scMap]);
  return b;
}

// Cabeçalho da página (Guia de Estados & Ações)
const hdr = box(page, {
  name: '00 · Guia — Falhas, Estados & Autorizações Reais', x: 0, y: 0, w: 2590, h: 175,
  dir: 'VERTICAL', p: 24, gap: 10, r: 20, bg: '#FFFFFF', bd: '#E4E6E1', pSize: 'FIXED', cSize: 'FIXED'
});
roots.push(hdr);
const L = THEMES[0].C;
txt(hdr, 'FioCodex — Central de Falhas & Autorizações Reais por Ação (Claro + Escuro)', L, { size: 20, style: 'Bold' });
txt(hdr, 'Início separa Falhas de Autorizações e Publicações · Central agrupada por incidente · Ações com efeitos explícitos (sem retentativa automática) · Dados 100% fictícios', L, { size: 12.5, color: L.sec });
const hdrRow = box(hdr, { dir: 'HORIZONTAL', gap: 8, wrap: true, fillW: true });
badge(hdrRow, 'Aberto · Não lido', L.err, L.errBg, L.errBd, L);
badge(hdrRow, 'Em investigação', L.warn, L.warnBg, L.warnBd, L);
badge(hdrRow, 'Correção solicitada', L.proj, L.projSoft, L.codexBd, L);
badge(hdrRow, 'Lido (sem resolver)', L.sec, L.subtle, L.bd, L);
badge(hdrRow, 'Resolvido', L.ok, L.okBg, L.okBd, L);
badge(hdrRow, 'Arquivado (reabrível)', L.sec, L.subtle, L.bdStrong, L);
badge(hdrRow, 'Ações reais: Plano · Edição · Commit · Push · PR · Deploy · Publicar · Nova tentativa', L.pri, L.priSoft, L.codexBd, L);

const W = 390, H = 844, STEP = 440;

for (const th of THEMES) {
  const C = th.C;
  const scMap = {};
  const tag = txt(page, th.label + ' — Fluxo Completo (Início → Central → Detalhe → Conversa → Relatório/Arquivados → Autorizações)', C, {
    size: 15, style: 'Bold', color: th.key === 'claro' ? '#14171A' : '#525A65'
  });
  tag.x = 0; tag.y = th.y - 28;
  roots.push(tag);

  function phone(key, title, idx, opts = {}) {
    const sc = box(page, {
      name: `${th.key.toUpperCase()} · ${title}`, x: idx * STEP, y: th.y, w: W, h: H,
      dir: opts.overlay ? undefined : 'VERTICAL', gap: 0, pSize: 'FIXED', cSize: 'FIXED',
      bg: C.canvas, r: 28, bd: C.bdStrong, clip: true
    });
    scMap[key] = sc;
    allScreens[`${th.key}_${key}`] = sc.id;
    roots.push(sc);

    const host = opts.overlay
      ? box(sc, { name: 'Fundo', x: 0, y: 0, w: W, h: H, dir: 'VERTICAL', gap: 0, pSize: 'FIXED', cSize: 'FIXED', bg: C.canvas, clip: true })
      : sc;

    const sb = box(host, { name: 'StatusBar', dir: 'HORIZONTAL', px: 18, py: 8, pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', bg: C.canvas, fillW: true });
    txt(sb, '14:20', C, { size: 11.5, style: 'Semi Bold' });
    txt(sb, 'codex.local.example · 5G · 91%', C, { size: 10.5, color: C.sec });

    const tb = box(host, { name: 'TopBar', dir: 'HORIZONTAL', px: 14, py: 8, gap: 8, pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', bg: C.canvas, fillW: true });
    const left = box(tb, { dir: 'HORIZONTAL', gap: 8, cAlign: 'CENTER', fillW: true });
    if (opts.back) {
      const bk = box(left, { name: 'Voltar', w: 34, h: 34, r: 10, bg: C.surface, bd: C.bd, dir: 'HORIZONTAL', pAlign: 'CENTER', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED' });
      txt(bk, '←', C, { size: 15, style: 'Bold' });
      links.push([bk, opts.back, scMap]);
    }
    const ts = box(left, { dir: 'VERTICAL', gap: 1, fillW: true });
    if (opts.crumb) txt(ts, opts.crumb, C, { size: 10.5, style: 'Medium', color: C.sec });
    txt(ts, opts.head || title, C, { size: opts.crumb ? 15 : 18, style: 'Bold' });
    if (opts.pill) {
      const p = badge(tb, opts.pill[0], opts.pill[1], opts.pill[2], opts.pill[3], C);
      if (opts.pill[4]) links.push([p, opts.pill[4], scMap]);
    }

    const body = box(host, { name: 'Body', dir: 'VERTICAL', px: 14, pt: 6, pb: 12, gap: 10, fillW: true, fillH: true, clip: true });

    if (opts.nav) {
      const nav = box(host, { name: 'BottomNav', dir: 'HORIZONTAL', px: 8, py: 8, gap: 4, bg: C.surface, bd: C.bd, fillW: true });
      const tabs = [
        ['home', 'Início'], ['central', 'Falhas'], ['auth', 'Autorizar'], ['relatorio', 'Relatório']
      ];
      for (const [k, l] of tabs) {
        const act = opts.nav === k;
        const it = box(nav, { name: 'Tab · ' + l, dir: 'VERTICAL', py: 6, r: 10, bg: act ? C.priSoft : null, pAlign: 'CENTER', cAlign: 'CENTER', fillW: true });
        txt(it, l, C, { size: 11, style: act ? 'Bold' : 'Medium', color: act ? C.pri : C.sec });
        links.push([it, k, scMap]);
      }
    }
    return { sc, body };
  }

  // 01 · INÍCIO (Falhas separadas das Autorizações e Publicações)
  {
    const { body } = phone('home', '01 · Início', 0, {
      head: 'FioCodex', pill: ['Servidor ativo', C.ok, C.okBg, C.okBd, 'relatorio'], nav: 'home'
    });

    const search = box(body, { dir: 'HORIZONTAL', px: 12, py: 10, r: 10, bg: C.surface, bd: C.bd, fillW: true });
    txt(search, 'Buscar incidentes, autorizações, hashes ou tarefas...', C, { size: 12, color: C.tri });

    // Bloco 1: Falhas (separado!)
    const fCard = box(body, { name: 'BlocoFalhas', dir: 'VERTICAL', p: 12, gap: 6, r: 14, bg: C.errBg, bd: C.errBd, fillW: true });
    const fTop = box(fCard, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(fTop, 'FALHAS & INCIDENTES', C, { size: 10.5, style: 'Bold', color: C.err });
    badge(fTop, '2 abertos · 1 crítico', C.err, C.surface, C.errBd, C);
    txt(fCard, 'Timeout na publicação LinkedIn (Syncra)', C, { size: 13.5, style: 'Bold', fill: true });
    txt(fCard, 'Agrupado por incidente · Nenhuma retentativa automática foi disparada.', C, { size: 11.5, color: C.sec, fill: true });
    const fFoot = box(fCard, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(fFoot, '#INC-402 · 3 ocorrências · Não lido', C, { size: 10.5, style: 'Medium', color: C.err });
    txt(fFoot, 'Abrir central →', C, { size: 11.5, style: 'Bold', color: C.err });
    links.push([fCard, 'central', scMap]);

    // Bloco 2 e 3: Autorizações vs Publicações (separadas entre si e das Falhas)
    const row = box(body, { dir: 'HORIZONTAL', gap: 8, fillW: true });
    const kAuth = box(row, { name: 'CardAutorizacoes', dir: 'VERTICAL', p: 12, gap: 4, r: 14, bg: C.surface, bd: C.bd, fillW: true });
    txt(kAuth, '2', C, { size: 22, style: 'Bold', color: C.proj });
    txt(kAuth, 'Autorizações', C, { size: 13, style: 'Bold' });
    txt(kAuth, 'Por ação: Nova tentativa · Commit', C, { size: 11, color: C.sec, fill: true });
    txt(kAuth, 'Revisar ações →', C, { size: 11, style: 'Semi Bold', color: C.pri });
    links.push([kAuth, 'auth', scMap]);

    const kPub = box(row, { name: 'CardPublicacoes', dir: 'VERTICAL', p: 12, gap: 4, r: 14, bg: C.surface, bd: C.bd, fillW: true });
    txt(kPub, '1', C, { size: 22, style: 'Bold', color: C.warn });
    txt(kPub, 'Publicações', C, { size: 13, style: 'Bold' });
    txt(kPub, 'LinkedIn › Syncra · v1.1 pronta', C, { size: 11, color: C.sec, fill: true });
    txt(kPub, 'Fila editorial →', C, { size: 11, style: 'Semi Bold', color: C.syncra });
    links.push([kPub, 'auth', scMap]);

    txt(body, 'Autorizações aguardando decisão', C, { size: 13, style: 'Bold' });
    const aItem = box(body, { dir: 'VERTICAL', p: 12, gap: 5, r: 14, bg: C.surface, bd: C.bd, fillW: true });
    const aTop = box(aItem, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(aTop, 'AUTOMAÇÕES › NOVA TENTATIVA', C, { size: 10, style: 'Bold', color: C.proj });
    badge(aTop, 'Ação: Nova tentativa', C.warn, C.warnBg, C.warnBd, C);
    txt(aItem, 'Reenviar publicação retida das 13:00', C, { size: 13, style: 'Semi Bold', fill: true });
    txt(aItem, 'v1.1 · #4c8e1b · Exige confirmação clara + biometria', C, { size: 11, color: C.sec, fill: true });
    links.push([aItem, 'auth', scMap]);

    const aPub = box(body, { dir: 'VERTICAL', p: 12, gap: 5, r: 14, bg: C.surface, bd: C.bd, fillW: true });
    const pTop = box(aPub, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(pTop, 'LINKEDIN › SYNCRA', C, { size: 10, style: 'Bold', color: C.syncra });
    badge(pTop, 'Ação: Publicar', C.pri, C.priSoft, C.codexBd, C);
    txt(aPub, 'Checklist de migração sem ruído', C, { size: 13, style: 'Semi Bold', fill: true });
    txt(aPub, 'v1.0 · #9f3a2c · Separada das falhas operacionais', C, { size: 11, color: C.sec, fill: true });
    links.push([aPub, 'auth', scMap]);
  }

  // 02 · CENTRAL DE FALHAS (Agrupada por Incidente)
  {
    const { body } = phone('central', '02 · Central de Falhas', 1, {
      crumb: 'Automações', head: 'Central de Falhas', back: 'home',
      pill: ['Relatório', C.pri, C.priSoft, C.codexBd, 'relatorio'], nav: 'central'
    });

    const flt = box(body, { dir: 'HORIZONTAL', gap: 6, wrap: true, fillW: true });
    chip(flt, 'Abertos (2)', true, C);
    chip(flt, 'Investigando (1)', false, C, 'detalhe', scMap);
    chip(flt, 'Arquivados (1)', false, C, 'relatorio', scMap);

    const note = box(body, { dir: 'VERTICAL', p: 10, gap: 3, r: 12, bg: C.subtle, bd: C.bd, fillW: true });
    txt(note, 'Ocorrências repetidas são agrupadas em um único incidente.', C, { size: 11.5, style: 'Semi Bold', fill: true });
    txt(note, 'Nenhuma ação corretiva ou nova tentativa roda sem sua autorização explícita.', C, { size: 11, color: C.sec, fill: true });

    // Incidente 1
    const inc1 = box(body, { name: 'Incidente · INC-402', dir: 'VERTICAL', p: 12, gap: 6, r: 14, bg: C.surface, bd: C.errBd, fillW: true });
    const i1Top = box(inc1, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(i1Top, '#INC-402 · LINKEDIN', C, { size: 10.5, style: 'Bold', color: C.err });
    badge(i1Top, 'Crítico · Não lido', C.err, C.errBg, C.errBd, C);
    txt(inc1, 'Timeout na publicação LinkedIn (Syncra)', C, { size: 14, style: 'Bold', fill: true });
    txt(inc1, 'Impacto: post de 13:00 retido; fila de 19:00 preservada.', C, { size: 11.5, color: C.sec, fill: true });
    const i1Foot = box(inc1, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(i1Foot, '3 ocorrências · última há 8 min', C, { size: 10.5, color: C.tri });
    txt(i1Foot, 'Abrir incidente →', C, { size: 11.5, style: 'Bold', color: C.pri });
    links.push([inc1, 'detalhe', scMap]);

    // Incidente 2
    const inc2 = box(body, { name: 'Incidente · INC-398', dir: 'VERTICAL', p: 12, gap: 6, r: 14, bg: C.surface, bd: C.bd, fillW: true });
    const i2Top = box(inc2, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(i2Top, '#INC-398 · HOST LINUX', C, { size: 10.5, style: 'Bold', color: C.warn });
    badge(i2Top, 'Em investigação', C.warn, C.warnBg, C.warnBd, C);
    txt(inc2, 'Agente Linux indisponível na rotina de backup', C, { size: 14, style: 'Bold', fill: true });
    txt(inc2, 'Impacto: backup de logs adiado; servidor principal ativo.', C, { size: 11.5, color: C.sec, fill: true });
    const i2Foot = box(inc2, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(i2Foot, '2 ocorrências · Lido (sem resolver)', C, { size: 10.5, color: C.tri });
    txt(i2Foot, 'Acompanhar →', C, { size: 11.5, style: 'Bold', color: C.pri });
    links.push([inc2, 'detalhe', scMap]);

    // Atalho Arquivados
    const arch = box(body, { dir: 'HORIZONTAL', p: 12, r: 12, bg: C.surface, bd: C.bd, pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(arch, 'Arquivados (1) · #INC-390 (DNS)', C, { size: 12, style: 'Semi Bold', color: C.sec });
    txt(arch, 'Ver / Reabrir →', C, { size: 11.5, style: 'Bold', color: C.pri });
    links.push([arch, 'relatorio', scMap]);
  }

  // 03 · DETALHE DO INCIDENTE (Histórico, Impacto, Estados, Ações com efeitos explícitos)
  {
    const { body } = phone('detalhe', '03 · Detalhe do Incidente', 2, {
      crumb: 'Falhas › #INC-402', head: 'Timeout LinkedIn', back: 'central',
      pill: ['Aberto', C.err, C.errBg, C.errBd]
    });

    // Trilha de estados
    const stRow = box(body, { dir: 'HORIZONTAL', gap: 5, wrap: true, fillW: true });
    badge(stRow, '● Aberto', C.err, C.errBg, C.errBd, C);
    badge(stRow, 'Não lido', C.warn, C.warnBg, C.warnBd, C);
    badge(stRow, '3 ocorrências', C.sec, C.subtle, C.bd, C);

    // Impacto
    const imp = box(body, { dir: 'VERTICAL', p: 10, gap: 4, r: 12, bg: C.warnBg, bd: C.warnBd, fillW: true });
    txt(imp, 'IMPACTO OPERACIONAL', C, { size: 10, style: 'Bold', color: C.warn });
    txt(imp, 'Publicação das 13:00 (Syncra) não enviada (HTTP 504). Nenhuma duplicata gerada; agenda das 19:00 segue intacta.', C, { size: 11.5, fill: true });

    // Histórico
    const hist = box(body, { dir: 'VERTICAL', p: 10, gap: 4, r: 12, bg: C.surface, bd: C.bd, fillW: true });
    txt(hist, 'HISTÓRICO DO INCIDENTE', C, { size: 10, style: 'Bold', color: C.sec });
    for (const ev of [
      '13:00 · Tentativa 1 falhou — HTTP 504 Gateway Timeout',
      '13:02 · Tentativa 2 falhou — limite de 15s atingido',
      '13:05 · 3ª ocorrência agrupada em #INC-402',
      '13:12 · Codex salvou resumo de erro (sem ação externa)'
    ]) txt(hist, ev, C, { size: 11, color: C.sec, fill: true });

    // Ações com efeitos explícitos
    txt(body, 'Ações (efeito explícito)', C, { size: 12, style: 'Bold' });
    const actions = [
      ['Investigar com Codex', 'Abre diagnóstico privado. Não altera código nem publica.', 'pri', 'conversa'],
      ['Solicitar correção', 'Envia ajuste à fila técnica. Exige autorização antes de aplicar.', 'sec', 'auth'],
      ['Solicitar nova tentativa', 'Registra pedido manual. Não executa automaticamente.', 'sec', 'auth'],
      ['Conversar sobre o incidente', 'Abre thread privada. Comentários não autorizam execução.', 'sec', 'conversa'],
      ['Marcar como lido (sem resolver)', 'Remove destaque de não lido mantendo o incidente aberto.', 'ghost', 'central']
    ];
    for (const [ttl, eff, kind, dst] of actions) {
      const ac = box(body, { name: 'Ação · ' + ttl, dir: 'VERTICAL', px: 10, py: 7, gap: 2, r: 10, bg: kind === 'pri' ? C.priSoft : C.surface, bd: kind === 'pri' ? C.pri : C.bd, fillW: true });
      txt(ac, ttl, C, { size: 11.5, style: 'Bold', color: kind === 'pri' ? C.pri : C.text });
      txt(ac, eff, C, { size: 10.5, color: C.sec, fill: true });
      links.push([ac, dst, scMap]);
    }

    const foot = box(body, { dir: 'HORIZONTAL', gap: 8, fillW: true });
    btn(foot, 'Relatório', 'sec', C, 'relatorio', scMap);
    btn(foot, 'Arquivar', 'ghostErr', C, 'relatorio', scMap);
  }

  // 04 · CONVERSA DO INCIDENTE (Thread privada com Codex)
  {
    const { body } = phone('conversa', '04 · Conversa do Incidente', 3, {
      crumb: 'Incidente #INC-402', head: 'Conversar com Codex', back: 'detalhe',
      pill: ['Privado', C.proj, C.projSoft, C.codexBd]
    });

    const guard = box(body, { dir: 'VERTICAL', p: 10, gap: 3, r: 12, bg: C.codexBg, bd: C.codexBd, fillW: true });
    txt(guard, 'SEM EXECUÇÃO AUTOMÁTICA', C, { size: 10, style: 'Bold', color: C.proj });
    txt(guard, 'Mensagens aqui apenas investigam a falha. Publicar ou retentar exige autorização dedicada.', C, { size: 11.5, color: C.sec, fill: true });

    const m1 = box(body, { dir: 'VERTICAL', p: 11, gap: 4, r: 12, bg: C.surface, bd: C.bd, fillW: true });
    txt(m1, 'Você · 13:15', C, { size: 10.5, style: 'Semi Bold', color: C.sec });
    txt(m1, 'Codex, verifique se o post chegou a ser criado no LinkedIn antes do erro 504.', C, { size: 12, fill: true });

    const m2 = box(body, { dir: 'VERTICAL', p: 11, gap: 5, r: 12, bg: C.codexBg, bd: C.codexBd, fillW: true });
    txt(m2, 'Codex · diagnóstico privado · 13:16', C, { size: 10.5, style: 'Bold', color: C.proj });
    txt(m2, 'Conferido: nenhuma publicação criada no destino. O timeout ocorreu no upload do anexo (1,8 MB). Sugiro solicitar nova tentativa manual após autorização.', C, { size: 12, fill: true });
    badge(m2, 'Nenhuma publicação autorizada', C.ok, C.okBg, C.okBd, C);

    const quick = box(body, { dir: 'HORIZONTAL', gap: 6, wrap: true, fillW: true });
    chip(quick, 'Gerar pedido de correção', false, C, 'auth', scMap);
    chip(quick, 'Solicitar nova tentativa', true, C, 'auth', scMap);

    const comp = box(body, { dir: 'HORIZONTAL', px: 10, py: 8, gap: 8, r: 12, bg: C.surface, bd: C.bd, cAlign: 'CENTER', fillW: true });
    txt(comp, 'Escrever pergunta privada ao Codex...', C, { size: 12, color: C.tri, fill: true });
    const snd = box(comp, { w: 34, h: 32, r: 8, bg: C.priBtn, dir: 'HORIZONTAL', pAlign: 'CENTER', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED' });
    txt(snd, '↑', C, { size: 14, style: 'Bold', color: C.white });
    links.push([snd, 'detalhe', scMap]);
  }

  // 05 · RELATÓRIO, ARQUIVAR & REABRIR
  {
    const { body } = phone('relatorio', '05 · Relatório & Arquivados', 4, {
      crumb: 'Central de Falhas', head: 'Relatório & Arquivo', back: 'central',
      pill: ['7 dias', C.pri, C.priSoft, C.codexBd], nav: 'relatorio'
    });

    const kpis = box(body, { dir: 'HORIZONTAL', gap: 8, fillW: true });
    for (const [n, l, col] of [['5', 'Incidentes', C.text], ['2', 'Abertos', C.err], ['80%', 'Sem impacto', C.ok]]) {
      const k = box(kpis, { dir: 'VERTICAL', p: 10, gap: 2, r: 12, bg: C.surface, bd: C.bd, cAlign: 'CENTER', fillW: true });
      txt(k, n, C, { size: 18, style: 'Bold', color: col });
      txt(k, l, C, { size: 10.5, color: C.sec });
    }

    const rep = box(body, { dir: 'VERTICAL', p: 12, gap: 6, r: 14, bg: C.surface, bd: C.bd, fillW: true });
    txt(rep, 'CAUSAS FREQUENTES (PERÍODO)', C, { size: 10.5, style: 'Bold', color: C.sec });
    txt(rep, '• 3× Timeout HTTP 504 (LinkedIn API)', C, { size: 12, fill: true });
    txt(rep, '• 1× Host Linux offline na janela de backup', C, { size: 12, fill: true });
    txt(rep, '• 1× Falha temporária de DNS no coletor', C, { size: 12, fill: true });
    btn(rep, 'Exportar resumo do relatório (texto)', 'sec', C, 'central', scMap);

    txt(body, 'Incidentes arquivados', C, { size: 13, style: 'Bold' });
    const ar1 = box(body, { dir: 'VERTICAL', p: 12, gap: 6, r: 14, bg: C.surface, bd: C.bd, fillW: true });
    const arTop = box(ar1, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(arTop, '#INC-390 · COLETOR', C, { size: 10.5, style: 'Bold', color: C.sec });
    badge(arTop, 'Arquivado', C.sec, C.subtle, C.bdStrong, C);
    txt(ar1, 'Falha temporária de DNS no coletor', C, { size: 13.5, style: 'Bold', fill: true });
    txt(ar1, 'Arquivado em 27/12 19:20 · Motivo: estabilizado sem perdas.', C, { size: 11, color: C.sec, fill: true });
    txt(ar1, 'Reabrir devolve o incidente para Abertos na Central.', C, { size: 10.5, color: C.tri, fill: true });
    btn(ar1, 'Reabrir incidente #INC-390', 'pri', C, 'central', scMap);
  }

  // 06 · AUTORIZAÇÕES REAIS POR AÇÃO (PT-BR) + CONFIRMAÇÃO CLARA
  {
    const { sc, body } = phone('auth', '06 · Autorizações por Ação', 5, {
      crumb: 'Decisão Independente', head: 'Autorizações', back: 'home',
      pill: ['2 pendentes', C.warn, C.warnBg, C.warnBd], overlay: true
    });

    // Fundo com catálogo de ações reais em português
    const cat = box(body, { dir: 'VERTICAL', p: 10, gap: 6, r: 12, bg: C.surface, bd: C.bd, fillW: true });
    txt(cat, 'CADA AÇÃO EXIGE AUTORIZAÇÃO INDEPENDENTE', C, { size: 10, style: 'Bold', color: C.sec });
    const actsRow = box(cat, { dir: 'HORIZONTAL', gap: 5, wrap: true, fillW: true });
    for (const a of ['Plano', 'Edição', 'Commit', 'Push', 'Pull Request', 'Deploy', 'Publicar', 'Nova tentativa']) {
      badge(actsRow, a, a === 'Nova tentativa' ? C.pri : C.sec, a === 'Nova tentativa' ? C.priSoft : C.subtle, C.bd, C);
    }

    // Scrim + BottomSheet de Confirmação Clara
    const scrim = figma.createRectangle();
    scrim.name = 'Scrim';
    scrim.resize(W, H);
    scrim.fills = solid(C.scrim, th.scrimOp);
    sc.appendChild(scrim);

    const sh = box(sc, {
      name: 'BottomSheet · Confirmação Clara', x: 0, y: H - 565, w: W, h: 565,
      dir: 'VERTICAL', px: 18, pt: 12, pb: 22, gap: 10, rTop: 24, bg: C.surface,
      pSize: 'FIXED', cSize: 'FIXED'
    });
    const hWrap = box(sh, { dir: 'HORIZONTAL', pAlign: 'CENTER', fillW: true });
    const handle = figma.createRectangle();
    handle.resize(40, 4); handle.cornerRadius = 2; handle.fills = solid(C.bdStrong);
    hWrap.appendChild(handle);

    txt(sh, 'Confirmar autorização: Nova tentativa', C, { size: 16.5, style: 'Bold', fill: true });
    txt(sh, 'Aprovação válida apenas para esta ação e versão exata. Nenhuma outra ação será liberada.', C, { size: 11.5, color: C.sec, fill: true });

    const warn = box(sh, { dir: 'VERTICAL', p: 10, gap: 4, r: 12, bg: C.warnBg, bd: C.warnBd, fillW: true });
    txt(warn, 'AÇÃO REAL · EXECUÇÃO ÚNICA', C, { size: 10, style: 'Bold', color: C.warn });
    txt(warn, 'Executa 1 nova tentativa de envio para LinkedIn › Syncra (incidente #INC-402). Não altera texto nem libera publicações futuras.', C, { size: 11.5, fill: true });

    const sum = box(sh, { dir: 'VERTICAL', p: 10, gap: 4, r: 12, bg: C.subtle, bd: C.bd, fillW: true });
    txt(sum, 'Ação: Nova tentativa (fora da janela original)', C, { size: 11.5, style: 'Bold', color: C.pri });
    txt(sum, 'Versão exata: v1.1 · Hash #4c8e1b · 1 anexo validado', C, { size: 11.5, style: 'Semi Bold' });
    txt(sum, 'Origem: #INC-402 · Solicitado manualmente às 13:18', C, { size: 11, color: C.sec });

    const chk = box(sh, { dir: 'HORIZONTAL', p: 10, gap: 8, r: 12, bg: C.okBg, bd: C.okBd, cAlign: 'CENTER', fillW: true });
    txt(chk, '☑', C, { size: 15, style: 'Bold', color: C.ok });
    txt(chk, 'Revisei a ação, o destino e o hash #4c8e1b e autorizo esta execução única com biometria.', C, { size: 11.5, style: 'Semi Bold', fill: true });

    btn(sh, 'Confirmar autorização (Nova tentativa)', 'ok', C, 'home', scMap);
    btn(sh, 'Recusar solicitação', 'ghostErr', C, 'detalhe', scMap);
    btn(sh, 'Voltar sem autorizar', 'ghost', C, 'detalhe', scMap);
  }
}

let interactionCount = 0;
for (const [node, destKey, scMap] of links) {
  const dest = scMap[destKey];
  if (!node || !dest) continue;
  let root = node;
  while (root.parent && root.parent.id !== page.id) root = root.parent;
  if (root.id === dest.id) continue;
  try {
    await node.setReactionsAsync([{
      trigger: { type: 'ON_CLICK' },
      actions: [{
        type: 'NODE',
        destinationId: dest.id,
        navigation: 'NAVIGATE',
        transition: { type: 'SMART_ANIMATE', easing: { type: 'EASE_OUT' }, duration: 0.22 },
        preserveScrollPosition: false
      }]
    }]);
    interactionCount++;
  } catch (_) {}
}

figma.viewport.scrollAndZoomIntoView(roots);

return {
  created: true,
  duplicate: false,
  pageId: page.id,
  pageName: page.name,
  screenCount: Object.keys(allScreens).length,
  interactionCount,
  screens: allScreens
};
