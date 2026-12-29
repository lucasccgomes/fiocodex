// FioCodex — Auditoria Visual, Acessibilidade & Widget (Claro + Escuro)
// Script editável para Figma Plugin API (execução em página separada, sem dados pessoais).

const FONTS = [
  { family: 'Inter', style: 'Regular' },
  { family: 'Inter', style: 'Medium' },
  { family: 'Inter', style: 'Semi Bold' },
  { family: 'Inter', style: 'Bold' }
];
for (const f of FONTS) await figma.loadFontAsync(f);

const THEMES = [
  {
    key: 'light',
    label: 'Tema Claro · Warm Paper',
    yOffset: 0,
    isDark: false,
    shadow: [{ type: 'DROP_SHADOW', color: { r: 0.08, g: 0.09, b: 0.1, a: 0.06 }, offset: { x: 0, y: 1 }, radius: 3, spread: 0, visible: true, blendMode: 'NORMAL' }],
    C: {
      canvas: '#F7F7F5',
      surface: '#FFFFFF',
      subtle: '#F0F1EE',
      border: '#E4E6E1',
      borderStrong: '#C8CCC3',
      text: '#14171A',
      textSec: '#525A65',
      textTri: '#5C6573', // Atualizado WCAG AA (5.53:1 sobre canvas / 5.90:1 sobre surface)
      white: '#FFFFFF',
      onPrimary: '#FFFFFF',
      onError: '#FFFFFF',
      primary: '#2F5BEA',
      primaryBtn: '#2F5BEA',
      primarySoft: '#E8EEFF',
      proj: '#3730A3',
      projSoft: '#E0E7FF',
      ok: '#15803D',
      okBg: '#DCFCE7',
      okBorder: '#86EFAC',
      warn: '#B45309',
      warnBg: '#FEF3C7',
      warnBorder: '#F59E0B',
      err: '#B91C1C',
      errBg: '#FEE2E2',
      errBorder: '#FCA5A5',
      amberRing: '#F59E0B',
      amberBadge: '#D97706'
    }
  },
  {
    key: 'dark',
    label: 'Tema Escuro · Graphite Slate',
    yOffset: 1020,
    isDark: true,
    shadow: [{ type: 'DROP_SHADOW', color: { r: 0, g: 0, b: 0, a: 0.36 }, offset: { x: 0, y: 2 }, radius: 8, spread: 0, visible: true, blendMode: 'NORMAL' }],
    C: {
      canvas: '#0F1115',
      surface: '#171A21',
      subtle: '#222834',
      border: '#292F3B',
      borderStrong: '#3E4759',
      text: '#F2F4F8',
      textSec: '#A4AEBC',
      textTri: '#909BB0', // Atualizado WCAG AA (5.28:1 sobre subtle / 6.15:1 sobre surface)
      white: '#FFFFFF',
      onPrimary: '#0B132B', // Atualizado WCAG AA (6.25:1 sobre #6B8FFF)
      onError: '#2B0A0D',   // Atualizado WCAG AA (6.80:1 sobre #F87171)
      primary: '#6B8FFF',
      primaryBtn: '#3B66F5',
      primarySoft: '#1D294A',
      proj: '#818CF8',
      projSoft: '#1F2247',
      ok: '#4ADE80',
      okBg: '#132A1C',
      okBorder: '#1F5134',
      warn: '#FBBF24',
      warnBg: '#2E220D',
      warnBorder: '#854D0E',
      err: '#F87171',
      errBg: '#33151A',
      errBorder: '#7F1D1D',
      amberRing: '#F59E0B',
      amberBadge: '#D97706'
    }
  }
];

const rgb = (hex) => ({
  r: parseInt(hex.slice(1, 3), 16) / 255,
  g: parseInt(hex.slice(3, 5), 16) / 255,
  b: parseInt(hex.slice(5, 7), 16) / 255
});
const solid = (hex, opacity = 1) => [{ type: 'SOLID', color: rgb(hex), opacity }];

const page = figma.createPage();
page.name = 'FioCodex — Auditoria Visual & Acessibilidade (Claro + Escuro)';
await figma.setCurrentPageAsync(page);

function txt(parent, str, C, opts = {}) {
  const t = figma.createText();
  t.fontName = { family: 'Inter', style: opts.style || 'Regular' };
  t.fontSize = opts.size || 13;
  if (opts.lh) t.lineHeight = { value: opts.lh, unit: 'PIXELS' };
  t.fills = solid(opts.color || C.text, opts.opacity ?? 1);
  if (opts.align) t.textAlignHorizontal = opts.align;
  t.characters = str;
  parent.appendChild(t);
  if (opts.fill && parent.layoutMode !== 'NONE') {
    t.layoutSizingHorizontal = 'FILL';
    t.textAutoResize = 'HEIGHT';
  }
  return t;
}

function box(parent, opts = {}) {
  const f = figma.createFrame();
  f.name = opts.name || 'Frame';
  f.fills = opts.bg ? solid(opts.bg, opts.opacity ?? 1) : [];
  if (opts.stroke) {
    f.strokes = solid(opts.stroke, opts.strokeOpacity ?? 1);
    f.strokeWeight = opts.sw || 1;
  }
  if (opts.r !== undefined) f.cornerRadius = opts.r;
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

function badge(parent, label, fg, bg, border, C) {
  const b = box(parent, {
    name: `Badge · ${label}`,
    dir: 'HORIZONTAL',
    px: 10,
    py: 5,
    gap: 5,
    r: 999,
    bg,
    stroke: border,
    cAlign: 'CENTER'
  });
  const dot = figma.createEllipse();
  dot.resize(6, 6);
  dot.fills = solid(fg);
  b.appendChild(dot);
  txt(b, label, C, { size: 11, style: 'Bold', color: fg });
  return b;
}

function button(parent, label, style, C, disabled = false) {
  let bg = C.primaryBtn;
  let fg = C.white;
  let stroke = null;
  if (disabled) {
    bg = C.subtle;
    fg = C.textTri;
    stroke = C.border;
  } else if (style === 'secondary') {
    bg = C.surface;
    fg = C.text;
    stroke = C.borderStrong;
  } else if (style === 'ghostDanger') {
    bg = C.errBg;
    fg = C.err;
    stroke = C.errBorder;
  } else if (style === 'success') {
    bg = '#15803D';
    fg = C.white;
  }
  const btn = box(parent, {
    name: `Button 48dp · ${label}`,
    dir: 'HORIZONTAL',
    px: 14,
    py: 13,
    r: 10,
    bg,
    stroke,
    pAlign: 'CENTER',
    cAlign: 'CENTER',
    fillW: true
  });
  txt(btn, label, C, { size: 13, style: 'Bold', color: fg });
  return btn;
}

function createPhoneFrame(name, x, y, theme, topConfig) {
  const { C, isDark } = theme;
  const screen = box(page, {
    name: `${theme.label} · ${name}`,
    w: 390,
    h: 844,
    x,
    y,
    dir: 'VERTICAL',
    gap: 0,
    pSize: 'FIXED',
    cSize: 'FIXED',
    bg: C.canvas,
    r: 28,
    stroke: C.borderStrong,
    clip: true
  });

  // Status bar sincronizada com o tema (isAppearanceLightStatusBars = !useDark)
  const statusBar = box(screen, {
    name: isDark ? 'StatusBar (Ícones Claros)' : 'StatusBar (Ícones Escuros)',
    dir: 'HORIZONTAL',
    px: 20,
    py: 10,
    pAlign: 'SPACE_BETWEEN',
    cAlign: 'CENTER',
    bg: C.canvas,
    fillW: true
  });
  txt(statusBar, '09:41', C, { size: 12, style: 'Semi Bold', color: C.text });
  txt(statusBar, isDark ? '5G · 92% (Claro)' : '5G · 92% (Escuro)', C, { size: 11, style: 'Medium', color: C.textSec });

  // FioTopBar com alvo tátil >= 48dp
  const topBar = box(screen, {
    name: 'FioTopBar',
    dir: 'HORIZONTAL',
    px: 14,
    py: 10,
    gap: 10,
    pAlign: 'SPACE_BETWEEN',
    cAlign: 'CENTER',
    bg: C.canvas,
    fillW: true
  });
  const left = box(topBar, { dir: 'HORIZONTAL', gap: 10, cAlign: 'CENTER', fillW: true });
  if (topConfig.hasBack) {
    const back = box(left, {
      name: 'BackButton (48dp touch / 40dp visual)',
      w: 40,
      h: 40,
      r: 10,
      bg: C.surface,
      stroke: C.border,
      dir: 'HORIZONTAL',
      pAlign: 'CENTER',
      cAlign: 'CENTER',
      pSize: 'FIXED',
      cSize: 'FIXED'
    });
    txt(back, '←', C, { size: 16, style: 'Bold', color: C.text });
  }
  const titleCol = box(left, { dir: 'VERTICAL', gap: 2, fillW: true });
  if (topConfig.crumb) {
    txt(titleCol, topConfig.crumb, C, { size: 10.5, style: 'Medium', color: C.textSec });
  }
  txt(titleCol, topConfig.title, C, { size: topConfig.crumb ? 16 : 19, style: 'Bold', color: C.text });
  if (topConfig.pill) {
    badge(topBar, topConfig.pill.label, topConfig.pill.fg, topConfig.pill.bg, topConfig.pill.border, C);
  }

  const body = box(screen, {
    name: 'Body',
    dir: 'VERTICAL',
    px: 14,
    py: 10,
    gap: 10,
    fillW: true,
    fillH: true
  });

  if (topConfig.bottomTab) {
    const nav = box(screen, {
      name: 'FioBottomBar (48dp minHeight · Role.Tab)',
      dir: 'HORIZONTAL',
      px: 8,
      py: 6,
      gap: 4,
      bg: C.surface,
      stroke: C.border,
      fillW: true
    });
    const tabs = ['Início', 'LinkedIn', 'Projetos', 'IAs', 'Servidor'];
    for (const tab of tabs) {
      const active = tab === topConfig.bottomTab;
      const item = box(nav, {
        name: `Tab · ${tab}`,
        dir: 'VERTICAL',
        py: 10,
        px: 4,
        gap: 2,
        r: 10,
        bg: active ? C.primarySoft : null,
        pAlign: 'CENTER',
        cAlign: 'CENTER',
        fillW: true
      });
      txt(item, tab, C, {
        size: 10.5,
        style: active ? 'Bold' : 'Medium',
        color: active ? C.primary : C.textSec
      });
    }
  }

  return { screen, body };
}

const STEP_X = 430;
const createdFrames = [];

for (const theme of THEMES) {
  const { C, yOffset, shadow } = theme;

  // Cabeçalho da linha do tema
  const header = box(page, {
    name: `Seção · ${theme.label}`,
    x: 0,
    y: yOffset - 56,
    dir: 'HORIZONTAL',
    gap: 12,
    cAlign: 'CENTER'
  });
  txt(header, theme.label, C, { size: 22, style: 'Bold', color: theme.isDark ? '#14171A' : '#14171A' });

  // 1 · Tokens WCAG AA & Acessibilidade 48dp
  {
    const { screen, body } = createPhoneFrame('01 · Tokens WCAG AA & 48dp', 0, yOffset, theme, {
      crumb: 'Auditoria',
      title: 'Contraste & Alvos 48dp',
      hasBack: true,
      pill: { label: 'WCAG AA', fg: C.ok, bg: C.okBg, border: C.okBorder }
    });
    createdFrames.push(screen.id);

    const card1 = box(body, { dir: 'VERTICAL', p: 13, gap: 8, r: 14, bg: C.surface, stroke: C.border, effects: shadow, fillW: true });
    txt(card1, 'CONTRATE DE TEXTO TERCIÁRIO (textTri)', C, { size: 10.5, style: 'Bold', color: C.primary });
    txt(card1, `textTri atualizado: ${C.textTri}`, C, { size: 13, style: 'Bold', color: C.text });
    txt(card1, 'Metadados, hashes e placeholders agora atingem contraste >= 5.2:1 em ambos os temas.', C, { size: 12, color: C.textTri, lh: 17, fill: true });

    const card2 = box(body, { dir: 'VERTICAL', p: 13, gap: 8, r: 14, bg: C.surface, stroke: C.border, effects: shadow, fillW: true });
    txt(card2, 'MATERIAL3 COLOR SCHEME (onPrimary / onError)', C, { size: 10.5, style: 'Bold', color: C.primary });
    const row = box(card2, { dir: 'HORIZONTAL', gap: 8, fillW: true });
    const sw1 = box(row, { dir: 'VERTICAL', p: 10, gap: 2, r: 10, bg: C.primary, fillW: true });
    txt(sw1, 'onPrimary', C, { size: 12, style: 'Bold', color: C.onPrimary });
    txt(sw1, C.onPrimary, C, { size: 10.5, color: C.onPrimary });
    const sw2 = box(row, { dir: 'VERTICAL', p: 10, gap: 2, r: 10, bg: C.err, fillW: true });
    txt(sw2, 'onError', C, { size: 12, style: 'Bold', color: C.onError });
    txt(sw2, C.onError, C, { size: 10.5, color: C.onError });

    const card3 = box(body, { dir: 'VERTICAL', p: 13, gap: 8, r: 14, bg: C.surface, stroke: C.border, effects: shadow, fillW: true });
    txt(card3, 'CHECKBOX ÚNICO (Modifier.toggleable)', C, { size: 10.5, style: 'Bold', color: C.ok });
    const checkBoxRow = box(card3, { dir: 'HORIZONTAL', p: 10, gap: 8, r: 10, bg: C.okBg, stroke: C.okBorder, cAlign: 'CENTER', fillW: true });
    const cb = box(checkBoxRow, { w: 20, h: 20, r: 4, bg: C.primary, dir: 'HORIZONTAL', pAlign: 'CENTER', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED' });
    txt(cb, '✓', C, { size: 12, style: 'Bold', color: C.onPrimary });
    txt(checkBoxRow, 'Foco único no TalkBack sem duplo anúncio de checkbox.', C, { size: 12, style: 'Semi Bold', color: C.text, lh: 16, fill: true });

    button(body, 'FioButton · Altura mínima 48dp', 'primary', C);
    button(body, 'Ação secundária acessível', 'secondary', C);
  }

  // 2 · Home (Espaçamento Mascote + Busca 48dp)
  {
    const { screen, body } = createPhoneFrame('02 · Home · Mascote & Busca', STEP_X, yOffset, theme, {
      title: 'FioCodex',
      pill: { label: 'Codex ativo', fg: C.ok, bg: C.okBg },
      bottomTab: 'Início'
    });
    createdFrames.push(screen.id);

    const mascotWrap = box(body, { name: 'AnimatedPersonalIcon (gap 10dp)', dir: 'HORIZONTAL', pAlign: 'CENTER', cAlign: 'CENTER', fillW: true });
    const mascot = box(mascotWrap, {
      w: 64,
      h: 64,
      r: 999,
      bg: C.primarySoft,
      stroke: C.amberRing,
      sw: 3,
      dir: 'HORIZONTAL',
      pAlign: 'CENTER',
      cAlign: 'CENTER',
      pSize: 'FIXED',
      cSize: 'FIXED'
    });
    txt(mascot, 'FC', C, { size: 18, style: 'Bold', color: C.primary });

    const search = box(body, {
      name: 'SearchBar 48dp (Role.Button)',
      dir: 'HORIZONTAL',
      px: 12,
      py: 14,
      r: 10,
      bg: C.surface,
      stroke: C.border,
      pAlign: 'SPACE_BETWEEN',
      cAlign: 'CENTER',
      fillW: true
    });
    txt(search, 'Buscar demandas, hashes, tarefas...', C, { size: 12.5, color: C.textTri });
    txt(search, '⌕', C, { size: 15, color: C.textSec });

    const kpis = box(body, { dir: 'HORIZONTAL', gap: 10, fillW: true });
    const k1 = box(kpis, { dir: 'VERTICAL', p: 13, gap: 4, r: 14, bg: C.surface, stroke: C.border, effects: shadow, fillW: true });
    txt(k1, '2', C, { size: 24, style: 'Bold', color: C.warn });
    txt(k1, 'Para aprovar', C, { size: 13, style: 'Bold', color: C.text });
    txt(k1, 'Syncra Web & Dia a Dia', C, { size: 11, color: C.textSec });

    const k2 = box(kpis, { dir: 'VERTICAL', p: 13, gap: 4, r: 14, bg: C.surface, stroke: C.border, effects: shadow, fillW: true });
    txt(k2, '1', C, { size: 24, style: 'Bold', color: C.proj });
    txt(k2, 'Gates Git', C, { size: 13, style: 'Bold', color: C.text });
    txt(k2, 'Plano · Commit · PR', C, { size: 11, color: C.textSec });

    const secRow = box(body, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(secRow, 'Aguardando sua decisão', C, { size: 14, style: 'Bold', color: C.text });
    txt(secRow, 'Atualizar', C, { size: 12, style: 'Bold', color: C.primary });

    const itemCard = box(body, { dir: 'VERTICAL', p: 13, gap: 6, r: 14, bg: C.surface, stroke: C.border, effects: shadow, fillW: true });
    const rTop = box(itemCard, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(rTop, 'LINKEDIN › SYNCRA WEB', C, { size: 10.5, style: 'Bold', color: C.primary });
    badge(rTop, 'v2 Pendente', C.warn, C.warnBg, null, C);
    txt(itemCard, 'Lançamento de auditoria de acessibilidade', C, { size: 14, style: 'Bold', color: C.text, fill: true });
    txt(itemCard, 'v2 · #a1b2c3 · ação: publish', C, { size: 11, color: C.textTri });
  }

  // 3 · Resiliência (Conexão Estável verde vs Offline vermelho)
  {
    const { screen, body } = createPhoneFrame('03 · Resiliência · Estados Corrigidos', STEP_X * 2, yOffset, theme, {
      crumb: 'Resiliência',
      title: 'Offline & Incerto',
      hasBack: true,
      pill: { label: 'OK', fg: C.ok, bg: C.okBg }
    });
    createdFrames.push(screen.id);

    const uncZero = box(body, { dir: 'VERTICAL', p: 13, gap: 8, r: 14, bg: C.surface, stroke: C.border, effects: shadow, fillW: true });
    txt(uncZero, 'RESULTADO INCERTO (0)', C, { size: 11, style: 'Bold', color: C.textSec });
    txt(uncZero, 'Nenhuma ação com resultado incerto no momento. Caso a conexão caia após um envio, o reenvio automático é bloqueado até consultar o servidor.', C, { size: 12, color: C.text, lh: 17, fill: true });
    button(uncZero, 'Consultar status real no servidor', 'primary', C);

    const onlineCard = box(body, { dir: 'VERTICAL', p: 13, gap: 8, r: 14, bg: C.okBg, stroke: C.okBorder, fillW: true });
    txt(onlineCard, 'CONEXÃO ESTÁVEL (CORRIGIDO)', C, { size: 11, style: 'Bold', color: C.ok });
    txt(onlineCard, 'Comunicação ativa com codex.local.example. Antes exibia fundo vermelho de erro mesmo online.', C, { size: 12, color: C.text, lh: 17, fill: true });
    button(onlineCard, 'Verificar conexão agora', 'secondary', C);

    const offlineCard = box(body, { dir: 'VERTICAL', p: 13, gap: 8, r: 14, bg: C.errBg, stroke: C.errBorder, fillW: true });
    txt(offlineCard, 'MODO OFFLINE ATIVO (EXEMPLO)', C, { size: 11, style: 'Bold', color: C.err });
    txt(offlineCard, 'Sem rede, o cache local permanece legível e decisões sensíveis ficam bloqueadas.', C, { size: 12, color: C.text, lh: 17, fill: true });
  }

  // 4 · Projetos (0% real) & Categorias (Renomeação Inline)
  {
    const { screen, body } = createPhoneFrame('04 · Projetos 0% & Categorias Inline', STEP_X * 3, yOffset, theme, {
      crumb: 'Organização',
      title: 'Projetos & Categorias',
      hasBack: true,
      pill: { label: 'Inline', fg: C.primary, bg: C.primarySoft }
    });
    createdFrames.push(screen.id);

    const projCard = box(body, { dir: 'VERTICAL', p: 13, gap: 8, r: 14, bg: C.surface, stroke: C.border, effects: shadow, fillW: true });
    const pTop = box(projCard, { dir: 'HORIZONTAL', pAlign: 'SPACE_BETWEEN', cAlign: 'CENTER', fillW: true });
    txt(pTop, 'FioCodex Android', C, { size: 15, style: 'Bold', color: C.text });
    badge(pTop, 'Estável', C.proj, C.projSoft, null, C);
    // Barra 0% genuinamente vazia
    box(projCard, { name: 'ProgressBar 0% (Vazia)', w: 334, h: 6, r: 999, bg: C.subtle, fillW: true });
    txt(projCard, '0/3 concluídas · 0 gates Git pendentes', C, { size: 12, color: C.textSec });
    txt(projCard, 'branch: main', C, { size: 11, color: C.textTri });

    const catRename = box(body, { dir: 'VERTICAL', p: 13, gap: 8, r: 14, bg: C.surface, stroke: C.primary, effects: shadow, fillW: true });
    txt(catRename, 'SUBCATEGORIA DE LINKEDIN · RENOMEAR INLINE', C, { size: 10, style: 'Bold', color: C.textSec });
    txt(catRename, 'Syncra Web', C, { size: 15, style: 'Bold', color: C.text });
    const field = box(catRename, { dir: 'HORIZONTAL', px: 12, py: 11, r: 10, bg: C.subtle, stroke: C.borderStrong, fillW: true });
    txt(field, 'Syncra Web', C, { size: 13, color: C.text });
    const acts = box(catRename, { dir: 'HORIZONTAL', gap: 8, fillW: true });
    button(acts, 'Salvar nome', 'primary', C);
    button(acts, 'Cancelar', 'secondary', C);
  }

  // 5 · Widget Mascote 1x1 & Movimento Reduzido
  {
    const { screen, body } = createPhoneFrame('05 · Widget 1×1 & Animações', STEP_X * 4, yOffset, theme, {
      crumb: 'Widget & Motion',
      title: 'Mascote 1×1 Seguro',
      hasBack: true,
      pill: { label: '80px IPC OK', fg: C.ok, bg: C.okBg }
    });
    createdFrames.push(screen.id);

    const wCard = box(body, { dir: 'VERTICAL', p: 14, gap: 12, r: 14, bg: C.surface, stroke: C.border, effects: shadow, fillW: true });
    txt(wCard, 'ESTADOS DO WIDGET (26 FRAMES <= 665 KB)', C, { size: 10.5, style: 'Bold', color: C.primary });
    const wRow = box(wCard, { dir: 'HORIZONTAL', gap: 16, pAlign: 'CENTER', cAlign: 'CENTER', fillW: true });

    const wNormal = box(wRow, { dir: 'VERTICAL', gap: 6, cAlign: 'CENTER' });
    const wNormCircle = box(wNormal, { w: 68, h: 68, r: 999, bg: C.subtle, stroke: C.borderStrong, sw: 2, dir: 'HORIZONTAL', pAlign: 'CENTER', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED' });
    txt(wNormCircle, 'FC', C, { size: 18, style: 'Bold', color: C.text });
    txt(wNormal, 'Em dia', C, { size: 11.5, style: 'Semi Bold', color: C.textSec });

    const wPending = box(wRow, { dir: 'VERTICAL', gap: 6, cAlign: 'CENTER' });
    const wPendCircle = box(wPending, { w: 68, h: 68, r: 999, bg: C.warnBg, stroke: C.amberRing, sw: 4, dir: 'HORIZONTAL', pAlign: 'CENTER', cAlign: 'CENTER', pSize: 'FIXED', cSize: 'FIXED' });
    txt(wPendCircle, 'FC •', C, { size: 18, style: 'Bold', color: C.warn });
    txt(wPending, 'Com pendência', C, { size: 11.5, style: 'Semi Bold', color: C.warn });

    txt(wCard, '• Escala uniforme 80×80 px evita TransactionTooLargeException no Binder IPC.\n• Respeita ValueAnimator.areAnimatorsEnabled() (quadro estático sem movimento).\n• ContentDescription dinâmico para TalkBack.', C, { size: 12, color: C.textSec, lh: 18, fill: true });
  }
}

figma.viewport.scrollAndZoomIntoView(page.children);

return {
  pageId: page.id,
  pageName: page.name,
  themeCount: THEMES.length,
  frameCount: createdFrames.length,
  frames: createdFrames
};
