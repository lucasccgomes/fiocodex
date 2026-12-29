(async () => {
  // Usa `hashes[0..8]` já definido no escopo ou substitua pelos 9 imageHash locais no Figma:
  // [0:normal, 1:piscada, 2:curiosa, 3:celebrando, 4:atenta, 5:dormindo, 6:surpresa, 7:lambida, 8:aceno]
  const H = (typeof hashes !== 'undefined' && Array.isArray(hashes) && hashes.length >= 9)
    ? hashes
    : Array(9).fill('');

  await Promise.all(['Regular', 'Medium', 'Bold'].map(style =>
    figma.loadFontAsync({ family: 'Inter', style })
  ));

  const EXPRESSIONS = [
    { idx: 0, name: 'Normal',     use: 'Estado base em repouso',                  launcher: true },
    { idx: 1, name: 'Piscada',    use: 'Sinal leve de presença no app',           launcher: false },
    { idx: 2, name: 'Curiosa',    use: 'Exploração e leitura de contexto',        launcher: false },
    { idx: 3, name: 'Celebrando', use: 'Aprovação confirmada e conclusão',        launcher: true },
    { idx: 4, name: 'Atenta',     use: 'Pendências aguardando revisão',           launcher: true },
    { idx: 5, name: 'Dormindo',   use: 'Pausa, repouso ou modo silencioso',       launcher: true },
    { idx: 6, name: 'Surpresa',   use: 'Pedido de ação sensível ou incerta',      launcher: true },
    { idx: 7, name: 'Lambida',    use: 'Micro-feedback descontraído no app',      launcher: false },
    { idx: 8, name: 'Aceno',      use: 'Boas-vindas e retorno ao app',            launcher: false }
  ];

  const LAUNCHER_STATES = [
    { title: 'Normal',                    idx: 0, tone: 'neutral', desc: 'Repouso padrão; sem pendências ativas.' },
    { title: 'Pendências',                idx: 4, tone: 'amber',   desc: 'Itens aguardando revisão ou resposta.' },
    { title: 'Pausa',                     idx: 5, tone: 'slate',   desc: 'Execução pausada ou modo silencioso.' },
    { title: 'Ação sensível ou incerta',  idx: 6, tone: 'danger',  desc: 'Exige confirmação explícita antes de agir.' },
    { title: 'Aprovação confirmada',      idx: 3, tone: 'success', desc: 'Confirmado; volta ao normal sem loop.' }
  ];

  const THEMES = [
    {
      name: 'FioCodex — Tema Claro', dark: false, x: 0,
      bg: '#F6F7F9', card: '#FFFFFF', surface: '#ECEFF4', border: '#DDE2EA',
      text: '#111827', muted: '#4B5563', accentBg: '#EEF2FF', accentFg: '#4338CA',
      tones: {
        neutral: ['#EEF2FF', '#4338CA'], amber: ['#FEF3C7', '#B45309'],
        slate: ['#E2E8F0', '#334155'],   danger: ['#FEE2E2', '#B91C1C'],
        success: ['#DCFCE7', '#15803D']
      }
    },
    {
      name: 'FioCodex — Tema Escuro', dark: true, x: 1160,
      bg: '#0D1117', card: '#161B22', surface: '#1F2630', border: '#2B3440',
      text: '#F3F4F6', muted: '#9CA3AF', accentBg: '#1E1B4B', accentFg: '#A5B4FC',
      tones: {
        neutral: ['#1E1B4B', '#A5B4FC'], amber: ['#451A03', '#FCD34D'],
        slate: ['#1E293B', '#CBD5E1'],   danger: ['#450A0A', '#FCA5A5'],
        success: ['#052E16', '#86EFAC']
      }
    }
  ];

  const rgb = hex => ({
    r: parseInt(hex.slice(1, 3), 16) / 255,
    g: parseInt(hex.slice(3, 5), 16) / 255,
    b: parseInt(hex.slice(5, 7), 16) / 255
  });
  const solid = (hex, opacity = 1) => [{ type: 'SOLID', color: rgb(hex), opacity }];

  const mkFrame = (name, mode, gap = 0, pad = 0, bg = null, border = null, radius = 0) => {
    const f = figma.createFrame();
    f.name = name;
    f.layoutMode = mode;
    f.primaryAxisSizingMode = 'AUTO';
    f.counterAxisSizingMode = 'AUTO';
    f.itemSpacing = gap;
    f.paddingTop = f.paddingBottom = Array.isArray(pad) ? pad[0] : pad;
    f.paddingLeft = f.paddingRight = Array.isArray(pad) ? pad[1] : pad;
    f.fills = bg ? solid(bg) : [];
    if (border) { f.strokes = solid(border); f.strokeWeight = 1; }
    if (radius) f.cornerRadius = radius;
    return f;
  };

  const mkText = (str, size, style, color, wrap = false) => {
    const t = figma.createText();
    t.fontName = { family: 'Inter', style };
    t.fontSize = size;
    t.characters = str;
    t.fills = solid(color);
    if (wrap) t.textAutoResize = 'HEIGHT';
    return t;
  };

  const mkPill = (label, bg, fg) => {
    const p = mkFrame(label, 'HORIZONTAL', 0, [4, 10], bg, null, 999);
    p.appendChild(mkText(label, 11, 'Medium', fg));
    return p;
  };

  const mkIcon = (idx, size, radius, theme) => {
    const r = figma.createRectangle();
    r.name = `Ícone #${idx} (${EXPRESSIONS[idx].name})`;
    r.resize(size, size);
    r.cornerRadius = radius;
    r.fills = H[idx]
      ? [{ type: 'IMAGE', imageHash: H[idx], scaleMode: 'FILL' }]
      : solid(theme.accentBg);
    r.strokes = solid(theme.border, theme.dark ? 0.6 : 0.8);
    r.strokeWeight = 1;
    r.effects = [{
      type: 'DROP_SHADOW',
      color: { r: 0, g: 0, b: 0, a: theme.dark ? 0.45 : 0.14 },
      offset: { x: 0, y: 6 }, radius: 14, spread: 0, visible: true, blendMode: 'NORMAL'
    }];
    return r;
  };

  const buildBoard = theme => {
    const board = mkFrame(theme.name, 'VERTICAL', 28, 40, theme.bg, theme.border, 28);
    board.counterAxisSizingMode = 'FIXED';
    board.resize(1080, 100);
    board.x = theme.x;

    // Cabeçalho
    const header = mkFrame('Cabeçalho', 'VERTICAL', 12, 0);
    board.appendChild(header);
    header.layoutSizingHorizontal = 'FILL';

    const topRow = mkFrame('Identificação', 'HORIZONTAL', 8, 0);
    topRow.appendChild(mkPill('FIOCODEX · ANDROID', theme.accentBg, theme.accentFg));
    topRow.appendChild(mkPill(theme.dark ? 'Tema Escuro' : 'Tema Claro', theme.surface, theme.muted));
    header.appendChild(topRow);

    const h1 = mkText('Ícone Oficial Android & Expressões', 28, 'Bold', theme.text, true);
    header.appendChild(h1);
    h1.layoutSizingHorizontal = 'FILL';

    const sub = mkText(
      'Widget e atalho removidos. A tela inicial comunica estados exclusivamente pela troca discreta de expressão do próprio ícone oficial Android, sem animação contínua no launcher.',
      14, 'Regular', theme.muted, true
    );
    header.appendChild(sub);
    sub.layoutSizingHorizontal = 'FILL';

    const rules = mkFrame('Diretrizes', 'HORIZONTAL', 8, 0);
    ['Sem widget', 'Sem atalho', 'Troca discreta no ícone oficial', 'Sem animação contínua no launcher']
      .forEach(txt => rules.appendChild(mkPill(txt, theme.card, theme.text)));
    header.appendChild(rules);

    // Seção 1: 5 estados do launcher
    const sec1 = mkFrame('Estados no Launcher (5)', 'VERTICAL', 14, 0);
    board.appendChild(sec1);
    sec1.layoutSizingHorizontal = 'FILL';
    sec1.appendChild(mkText('Estados do Launcher — Ícone Oficial Android (5)', 18, 'Bold', theme.text));
    sec1.appendChild(mkText('Trocas estáticas orientadas a evento. Nenhuma animação contínua na tela inicial.', 13, 'Regular', theme.muted));

    const launcherRow = mkFrame('Grade Launcher', 'HORIZONTAL', 14, 0);
    sec1.appendChild(launcherRow);
    launcherRow.layoutSizingHorizontal = 'FILL';

    for (const st of LAUNCHER_STATES) {
      const exp = EXPRESSIONS[st.idx];
      const [pillBg, pillFg] = theme.tones[st.tone];
      const card = mkFrame(`Launcher · ${st.title}`, 'VERTICAL', 12, 16, theme.card, theme.border, 18);
      launcherRow.appendChild(card);
      card.layoutSizingHorizontal = 'FILL';

      const preview = mkFrame('Preview Android', 'VERTICAL', 8, [16, 12], theme.surface, null, 14);
      preview.counterAxisAlignItems = 'CENTER';
      card.appendChild(preview);
      preview.layoutSizingHorizontal = 'FILL';
      preview.appendChild(mkIcon(st.idx, 72, 18, theme));
      preview.appendChild(mkText('FioCodex', 12, 'Medium', theme.text));

      const stTitle = mkText(st.title, 14, 'Bold', theme.text, true);
      card.appendChild(stTitle);
      stTitle.layoutSizingHorizontal = 'FILL';

      card.appendChild(mkPill(`#${st.idx} · ${exp.name.toLowerCase()}`, pillBg, pillFg));

      const stDesc = mkText(st.desc, 12, 'Regular', theme.muted, true);
      card.appendChild(stDesc);
      stDesc.layoutSizingHorizontal = 'FILL';
    }

    // Seção 2: 9 expressões no app
    const sec2 = mkFrame('Expressões no App (9)', 'VERTICAL', 14, 0);
    board.appendChild(sec2);
    sec2.layoutSizingHorizontal = 'FILL';
    sec2.appendChild(mkText('Expressões no App (9 · hashes[0..8])', 18, 'Bold', theme.text));
    sec2.appendChild(mkText('Conjunto completo em uso dentro do app. As 5 marcadas também aparecem como estados discretos no launcher.', 13, 'Regular', theme.muted));

    for (let r = 0; r < 3; r++) {
      const row = mkFrame(`Linha ${r + 1}`, 'HORIZONTAL', 14, 0);
      sec2.appendChild(row);
      row.layoutSizingHorizontal = 'FILL';

      for (const exp of EXPRESSIONS.slice(r * 3, r * 3 + 3)) {
        const card = mkFrame(`Expressão #${exp.idx} · ${exp.name}`, 'HORIZONTAL', 14, 16, theme.card, theme.border, 16);
        card.counterAxisAlignItems = 'CENTER';
        row.appendChild(card);
        card.layoutSizingHorizontal = 'FILL';

        card.appendChild(mkIcon(exp.idx, 56, 14, theme));

        const info = mkFrame('Detalhes', 'VERTICAL', 6, 0);
        card.appendChild(info);
        info.layoutSizingHorizontal = 'FILL';

        const meta = mkFrame('Topo', 'HORIZONTAL', 8, 0);
        meta.counterAxisAlignItems = 'CENTER';
        meta.appendChild(mkText(`#${exp.idx} ${exp.name}`, 14, 'Bold', theme.text));
        meta.appendChild(mkPill(
          exp.launcher ? 'Launcher + App' : 'Somente no App',
          exp.launcher ? theme.accentBg : theme.surface,
          exp.launcher ? theme.accentFg : theme.muted
        ));
        info.appendChild(meta);

        const desc = mkText(exp.use, 12, 'Regular', theme.muted, true);
        info.appendChild(desc);
        desc.layoutSizingHorizontal = 'FILL';
      }
    }

    return board;
  };

  const page = figma.createPage();
  page.name = 'FioCodex — Ícone Android & Expressões';
  if (figma.setCurrentPageAsync) await figma.setCurrentPageAsync(page);
  else figma.currentPage = page;

  const boards = THEMES.map(buildBoard);
  boards.forEach(b => page.appendChild(b));
  figma.viewport.scrollAndZoomIntoView(boards);
  figma.notify('FioCodex criado em página separada (Claro e Escuro).');
})();
