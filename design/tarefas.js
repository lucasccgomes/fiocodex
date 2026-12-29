const page = figma.currentPage;
const fonts = ['Regular', 'Medium', 'Semi Bold', 'Bold'];
await Promise.all(fonts.map((style) => figma.loadFontAsync({ family: 'Inter', style })));

const hex = (h) => ({
  r: parseInt(h.slice(1, 3), 16) / 255,
  g: parseInt(h.slice(3, 5), 16) / 255,
  b: parseInt(h.slice(5, 7), 16) / 255
});
const solid = (h, opacity = 1) => [{ type: 'SOLID', color: hex(h), opacity }];
const add = (parent, child, fillW = false) => {
  parent.appendChild(child);
  if (fillW && parent.layoutMode !== 'NONE') child.layoutSizingHorizontal = 'FILL';
  return child;
};
const frame = (name, dir = 'VERTICAL', gap = 8, pad = [0, 0], bg = null, rad = 0, stroke = null) => {
  const f = figma.createFrame();
  f.name = name;
  f.layoutMode = dir;
  f.primaryAxisSizingMode = 'AUTO';
  f.counterAxisSizingMode = 'AUTO';
  f.itemSpacing = gap;
  f.paddingTop = f.paddingBottom = pad[0];
  f.paddingLeft = f.paddingRight = pad[1];
  f.cornerRadius = rad;
  f.fills = bg ? solid(bg) : [];
  if (stroke) {
    f.strokes = solid(stroke);
    f.strokeWeight = 1;
  }
  return f;
};
const txt = (str, size = 13, style = 'Regular', color = '#1C1B1F', fillW = false) => {
  const t = figma.createText();
  t.fontName = { family: 'Inter', style };
  t.fontSize = size;
  t.characters = str;
  t.fills = solid(color);
  t.textAutoResize = fillW ? 'HEIGHT' : 'WIDTH_AND_HEIGHT';
  return t;
};
const linkTo = async (node, dest) => {
  if (!node || !dest) return;
  try {
    await node.setReactionsAsync([{
      trigger: { type: 'ON_CLICK' },
      actions: [{
        type: 'NODE',
        destinationId: dest.id,
        navigation: 'NAVIGATE',
        transition: { type: 'SMART_ANIMATE', easing: { type: 'EASE_OUT' }, duration: 0.25 },
        preserveScrollPosition: false
      }]
    }]);
  } catch (_) {}
};

const themes = [
  {
    name: 'Tema Claro',
    bg: '#FBF8FF', surf: '#F3EDF7', card: '#FFFFFF', ink: '#1D1B20', muted: '#49454F',
    pri: '#6750A4', priInk: '#FFFFFF', priBg: '#EADDFF', priBgInk: '#21005D',
    secBg: '#E8DEF8', bd: '#CAC4D0',
    exec: {
      Agendada: ['#E8DEF8', '#1D192B'],
      Concluida: ['#D8F3DC', '#1B4332'],
      Falhou: ['#F9DEDC', '#8C1D18'],
      Linux: ['#FFE8CC', '#7F3D00'],
      Vencido: ['#FFDAD6', '#690005']
    },
    aprov: {
      Aprovada: ['#E6F4EA', '#137333'],
      Pendente: ['#FEF7E0', '#8A5300'],
      PodePrecisar: ['#E8F0FE', '#174EA6'],
      Dispensada: ['#ECE6F0', '#49454F']
    }
  },
  {
    name: 'Tema Escuro',
    bg: '#141218', surf: '#1D1B20', card: '#211F26', ink: '#E6E0E9', muted: '#CAC4D0',
    pri: '#D0BCFF', priInk: '#381E72', priBg: '#4F378B', priBgInk: '#EADDFF',
    secBg: '#4A4458', bd: '#49454F',
    exec: {
      Agendada: ['#4A4458', '#E8DEF8'],
      Concluida: ['#1E4620', '#B7E4C7'],
      Falhou: ['#8C1D18', '#F9DEDC'],
      Linux: ['#663C00', '#FFDDB3'],
      Vencido: ['#690005', '#FFDAD6']
    },
    aprov: {
      Aprovada: ['#1B3B2B', '#A8DAB5'],
      Pendente: ['#4A3500', '#FDE293'],
      PodePrecisar: ['#1D3557', '#AECBFA'],
      Dispensada: ['#36343B', '#CAC4D0']
    }
  }
];

const execLabels = {
  Agendada: 'Execução: Agendada',
  Concluida: 'Execução: Concluída',
  Falhou: 'Execução: Falhou',
  Linux: 'Execução: Linux indisponível',
  Vencido: 'Execução: Prazo vencido'
};
const aprovLabels = {
  Aprovada: 'Aprovação: Aprovada',
  Pendente: 'Aprovação: Pendente',
  PodePrecisar: 'Aprovação: Pode precisar',
  Dispensada: 'Aprovação: Dispensada'
};

const tasks = [
  { grp: 'Hoje', hora: '08:00', titulo: 'Backup de logs do servidor', canal: 'Automação · Rotina', exec: 'Vencido', aprov: 'Dispensada', nota: 'Janela encerrada sem execução automática.' },
  { grp: 'Hoje', hora: '09:00', titulo: 'Publicação LinkedIn — Dica de arquitetura', canal: 'LinkedIn · FioCodex', exec: 'Concluida', aprov: 'Aprovada', nota: 'Publicado no horário previsto.' },
  { grp: 'Hoje', hora: '11:30', titulo: 'Sincronizar rotina no host Linux', canal: 'Agente Linux · Fila', exec: 'Linux', aprov: 'Dispensada', nota: 'Host Linux indisponível no momento da verificação.' },
  { grp: 'Hoje', hora: '13:00', titulo: 'Publicação LinkedIn — Estudo de caso M3', canal: 'LinkedIn · FioCodex', exec: 'Falhou', aprov: 'Aprovada', nota: 'Motivo: timeout na API do LinkedIn (HTTP 504).', detailKey: 'fail' },
  { grp: 'Hoje', hora: '19:00', titulo: 'Publicação LinkedIn — Checklist semanal', canal: 'LinkedIn · FioCodex', exec: 'Agendada', aprov: 'Pendente', nota: 'Aguardando aprovação na área dedicada.', linkAprov: true, detailKey: 'pend' },
  { grp: 'Próximas', hora: 'Amanhã · 10:00', titulo: 'Relatório mensal de métricas', canal: 'Relatórios · FioCodex', exec: 'Agendada', aprov: 'PodePrecisar', nota: 'Pode precisar de validação antes do envio.', linkAprov: true },
  { grp: 'Próximas', hora: 'Qui · 15:00', titulo: 'Revisão de dependências do app', canal: 'Manutenção · Android', exec: 'Agendada', aprov: 'Dispensada', nota: 'Execução programada sem aprovação.' }
];

const existing = page.children;
let startX = 0;
if (existing.length) {
  startX = Math.max(...existing.map((n) => n.x + n.width)) + 120;
}

const created = [];
const compSets = {};

const makeCompBadge = (name, label, bg, fg) => {
  const c = figma.createComponent();
  c.name = name;
  c.layoutMode = 'HORIZONTAL';
  c.primaryAxisSizingMode = 'AUTO';
  c.counterAxisSizingMode = 'AUTO';
  c.paddingTop = c.paddingBottom = 4;
  c.paddingLeft = c.paddingRight = 10;
  c.cornerRadius = 999;
  c.fills = solid(bg);
  add(c, txt(label, 11, 'Semi Bold', fg));
  return c;
};

const compBoard = frame('FioCodex — Componentes (M3)', 'VERTICAL', 16, [24, 24], '#FFFFFF', 20, '#CAC4D0');
compBoard.x = startX;
compBoard.y = 0;
page.appendChild(compBoard);
created.push(compBoard);
add(compBoard, txt('FioCodex Android — Biblioteca de Componentes (Tarefas)', 18, 'Bold', '#1D1B20'));

for (const th of themes) {
  const box = frame('Componentes · ' + th.name, 'VERTICAL', 10, [16, 16], th.bg, 16, th.bd);
  add(compBoard, box);
  add(box, txt(th.name + ' — Badges de Execução, Aprovação e Link', 13, 'Semi Bold', th.ink));

  const rowE = frame('Execução', 'HORIZONTAL', 8, [0, 0]);
  add(box, rowE);
  const eMap = {};
  for (const k of Object.keys(execLabels)) {
    const c = makeCompBadge(th.name + '/Exec/' + k, execLabels[k], th.exec[k][0], th.exec[k][1]);
    add(rowE, c);
    eMap[k] = c;
  }

  const rowA = frame('Aprovação', 'HORIZONTAL', 8, [0, 0]);
  add(box, rowA);
  const aMap = {};
  for (const k of Object.keys(aprovLabels)) {
    const c = makeCompBadge(th.name + '/Aprov/' + k, aprovLabels[k], th.aprov[k][0], th.aprov[k][1]);
    add(rowA, c);
    aMap[k] = c;
  }

  const linkComp = makeCompBadge(th.name + '/Link/Aprovacoes', 'Abrir em Aprovações ↗', th.priBg, th.priBgInk);
  add(box, linkComp);
  compSets[th.name] = { exec: eMap, aprov: aMap, link: linkComp };
}

const makePhone = (name, th, x, y) => {
  const p = frame(name, 'VERTICAL', 0, [0, 0], th.bg, 28, th.bd);
  p.resize(360, 800);
  p.primaryAxisSizingMode = 'AUTO';
  p.counterAxisSizingMode = 'FIXED';
  p.clipsContent = true;
  p.x = x;
  p.y = y;
  page.appendChild(p);
  created.push(p);

  const sb = frame('StatusBar', 'HORIZONTAL', 0, [10, 20], th.bg);
  sb.primaryAxisAlignItems = 'SPACE_BETWEEN';
  add(p, sb, true);
  add(sb, txt('08:54', 12, 'Semi Bold', th.ink));
  add(sb, txt('5G  100%', 11, 'Medium', th.muted));
  return p;
};

const makeTopBar = (parent, title, subtitle, th, backLabel = null) => {
  const bar = frame('TopAppBar', 'HORIZONTAL', 10, [12, 16], th.bg);
  bar.counterAxisAlignItems = 'CENTER';
  add(parent, bar, true);
  let backBtn = null;
  if (backLabel) {
    backBtn = frame('BtnVoltar', 'HORIZONTAL', 4, [6, 10], th.surf, 999);
    add(bar, backBtn);
    add(backBtn, txt('← ' + backLabel, 12, 'Medium', th.ink));
  }
  const col = frame('Titles', 'VERTICAL', 2, [0, 0]);
  add(bar, col, true);
  add(col, txt(title, 18, 'Bold', th.ink, true), true);
  if (subtitle) add(col, txt(subtitle, 12, 'Regular', th.muted, true), true);
  return backBtn;
};

const makeNavBar = (parent, active, th) => {
  const nav = frame('NavBar M3', 'HORIZONTAL', 8, [10, 12], th.surf, 0, th.bd);
  nav.primaryAxisAlignItems = 'SPACE_BETWEEN';
  add(parent, nav, true);
  const refs = {};
  for (const item of ['Início', 'Tarefas', 'Aprovações']) {
    const isAct = item === active;
    const tab = frame('Tab/' + item, 'VERTICAL', 4, [6, 14], isAct ? th.secBg : null, 16);
    tab.counterAxisAlignItems = 'CENTER';
    add(nav, tab, true);
    add(tab, txt(item, 12, isAct ? 'Semi Bold' : 'Medium', isAct ? th.priBgInk : th.muted));
    refs[item] = tab;
  }
  return refs;
};

let rowY = 420;
for (const th of themes) {
  const comps = compSets[th.name];
  const lbl = txt(th.name + ' — Fluxo Material 3 (Home → Tarefas → Detalhe → Aprovações)', 16, 'Bold', th.name === 'Tema Claro' ? '#1D1B20' : '#49454F');
  lbl.x = startX;
  lbl.y = rowY - 32;
  page.appendChild(lbl);
  created.push(lbl);

  const scrHome = makePhone(th.name + ' / 01 Home (M3)', th, startX, rowY);
  const scrTasks = makePhone(th.name + ' / 02 Tarefas (Hoje e Próximas)', th, startX + 400, rowY);
  const scrDetFail = makePhone(th.name + ' / 03 Detalhe (Falhou · 13h)', th, startX + 800, rowY);
  const scrDetPend = makePhone(th.name + ' / 04 Detalhe (Pendente · 19h)', th, startX + 1200, rowY);
  const scrAprov = makePhone(th.name + ' / 05 Área de Aprovações', th, startX + 1600, rowY);

  // --- 01 HOME ---
  makeTopBar(scrHome, 'FioCodex', 'Android · Visão geral', th);
  const homeBody = frame('HomeBody', 'VERTICAL', 14, [12, 16]);
  add(scrHome, homeBody, true);

  const entryCard = frame('CardEntradaTarefas', 'VERTICAL', 10, [16, 16], th.card, 20, th.bd);
  add(homeBody, entryCard, true);
  add(entryCard, txt('Tarefas', 16, 'Bold', th.ink, true), true);
  add(entryCard, txt('5 tarefas hoje · 2 próximas · 3 LinkedIn (09h, 13h, 19h)', 12, 'Regular', th.muted, true), true);
  const homePills = frame('ResumoPills', 'HORIZONTAL', 6, [0, 0]);
  homePills.layoutWrap = 'WRAP';
  add(entryCard, homePills, true);
  add(homePills, comps.exec.Falhou.createInstance());
  add(homePills, comps.exec.Linux.createInstance());
  add(homePills, comps.aprov.Pendente.createInstance());
  const ctaHome = frame('BtnAbrirTarefas', 'HORIZONTAL', 6, [10, 14], th.pri, 999);
  add(entryCard, ctaHome);
  add(ctaHome, txt('Abrir agenda de tarefas →', 12, 'Semi Bold', th.priInk));

  const aprovHomeCard = frame('CardEntradaAprovacoes', 'VERTICAL', 8, [16, 16], th.surf, 20, th.bd);
  add(homeBody, aprovHomeCard, true);
  add(aprovHomeCard, txt('Área de Aprovações', 15, 'Semi Bold', th.ink, true), true);
  add(aprovHomeCard, txt('1 pendente hoje · 1 pode precisar amanhã. Toda aprovação acontece apenas aqui.', 12, 'Regular', th.muted, true), true);
  add(aprovHomeCard, comps.link.createInstance());

  const homeNav = makeNavBar(scrHome, 'Início', th);

  // --- 02 TAREFAS ---
  const tasksBack = makeTopBar(scrTasks, 'Tarefas', 'Hoje e próximas em ordem', th, 'Início');
  const tasksBody = frame('TasksBody', 'VERTICAL', 10, [8, 16]);
  add(scrTasks, tasksBody, true);

  const infoBanner = frame('AvisoAprovacao', 'VERTICAL', 4, [10, 12], th.surf, 14, th.bd);
  add(tasksBody, infoBanner, true);
  add(infoBanner, txt('Aprovação fora da agenda', 12, 'Semi Bold', th.ink, true), true);
  add(infoBanner, txt('Use o link do item para revisar na Área de Aprovações. Nunca aprove direto na agenda.', 11, 'Regular', th.muted, true), true);

  const taskCardRefs = [];
  const taskLinkRefs = [];
  for (const grp of ['Hoje', 'Próximas']) {
    add(tasksBody, txt(grp, 13, 'Bold', th.pri, true), true);
    for (const item of tasks.filter((x) => x.grp === grp)) {
      const card = frame('Tarefa/' + item.hora, 'VERTICAL', 8, [12, 12], th.card, 16, th.bd);
      add(tasksBody, card, true);

      const head = frame('Head', 'HORIZONTAL', 8, [0, 0]);
      head.primaryAxisAlignItems = 'SPACE_BETWEEN';
      add(card, head, true);
      add(head, txt(item.hora, 12, 'Bold', th.pri));
      add(head, txt(item.canal, 11, 'Medium', th.muted));

      add(card, txt(item.titulo, 13, 'Semi Bold', th.ink, true), true);

      const badges = frame('Badges', 'HORIZONTAL', 6, [0, 0]);
      badges.layoutWrap = 'WRAP';
      add(card, badges, true);
      add(badges, comps.exec[item.exec].createInstance());
      add(badges, comps.aprov[item.aprov].createInstance());

      add(card, txt(item.nota, 11, 'Regular', th.muted, true), true);

      if (item.linkAprov) {
        const lNode = comps.link.createInstance();
        add(card, lNode);
        taskLinkRefs.push(lNode);
      }
      taskCardRefs.push({ card, dest: item.detailKey === 'fail' ? scrDetFail : scrDetPend });
    }
  }
  const tasksNav = makeNavBar(scrTasks, 'Tarefas', th);

  // --- 03 DETALHE (FALHOU · 13H) ---
  const detFailBack = makeTopBar(scrDetFail, 'Detalhe da tarefa', 'Hoje · 13:00 · LinkedIn', th, 'Tarefas');
  const dfBody = frame('DetFailBody', 'VERTICAL', 12, [12, 16]);
  add(scrDetFail, dfBody, true);
  add(dfBody, txt('Publicação LinkedIn — Estudo de caso M3', 16, 'Bold', th.ink, true), true);

  const dfExec = frame('CardExecucao', 'VERTICAL', 8, [14, 14], th.card, 16, th.bd);
  add(dfBody, dfExec, true);
  add(dfExec, txt('Status de Execução', 12, 'Semi Bold', th.muted));
  add(dfExec, comps.exec.Falhou.createInstance());
  add(dfExec, txt('Motivo: timeout na API do LinkedIn (HTTP 504) após 3 tentativas automáticas.', 12, 'Regular', th.ink, true), true);

  const dfAprov = frame('CardAprovacao', 'VERTICAL', 8, [14, 14], th.card, 16, th.bd);
  add(dfBody, dfAprov, true);
  add(dfAprov, txt('Status de Aprovação', 12, 'Semi Bold', th.muted));
  add(dfAprov, comps.aprov.Aprovada.createInstance());
  add(dfAprov, txt('Aprovada previamente na Área de Aprovações. Nenhuma ação de aprovação disponível na agenda.', 12, 'Regular', th.muted, true), true);

  // --- 04 DETALHE (PENDENTE · 19H) ---
  const detPendBack = makeTopBar(scrDetPend, 'Detalhe da tarefa', 'Hoje · 19:00 · LinkedIn', th, 'Tarefas');
  const dpBody = frame('DetPendBody', 'VERTICAL', 12, [12, 16]);
  add(scrDetPend, dpBody, true);
  add(dpBody, txt('Publicação LinkedIn — Checklist semanal', 16, 'Bold', th.ink, true), true);

  const dpExec = frame('CardExecucao', 'VERTICAL', 8, [14, 14], th.card, 16, th.bd);
  add(dpBody, dpExec, true);
  add(dpExec, txt('Status de Execução', 12, 'Semi Bold', th.muted));
  add(dpExec, comps.exec.Agendada.createInstance());
  add(dpExec, txt('Agendada para hoje às 19:00. Publicação condicionada à liberação na área dedicada.', 12, 'Regular', th.ink, true), true);

  const dpAprov = frame('CardAprovacao', 'VERTICAL', 8, [14, 14], th.card, 16, th.bd);
  add(dpBody, dpAprov, true);
  add(dpAprov, txt('Status de Aprovação', 12, 'Semi Bold', th.muted));
  add(dpAprov, comps.aprov.Pendente.createInstance());
  add(dpAprov, txt('A aprovação acontece na Área de Aprovações, por link — nunca direto na agenda.', 12, 'Regular', th.muted, true), true);
  const dpLinkBtn = frame('BtnIrAprovacoes', 'HORIZONTAL', 6, [10, 14], th.pri, 999);
  add(dpAprov, dpLinkBtn);
  add(dpLinkBtn, txt('Abrir em Aprovações ↗', 12, 'Semi Bold', th.priInk));

  // --- 05 ÁREA DE APROVAÇÕES ---
  const aprovBack = makeTopBar(scrAprov, 'Área de Aprovações', 'Destino dos links da agenda', th, 'Tarefas');
  const apBody = frame('AprovBody', 'VERTICAL', 12, [12, 16]);
  add(scrAprov, apBody, true);

  const apCard1 = frame('ItemAprovacao1', 'VERTICAL', 10, [14, 14], th.card, 16, th.bd);
  add(apBody, apCard1, true);
  add(apCard1, txt('Hoje · 19:00 · LinkedIn', 11, 'Bold', th.pri));
  add(apCard1, txt('Publicação LinkedIn — Checklist semanal', 14, 'Semi Bold', th.ink, true), true);
  add(apCard1, comps.aprov.Pendente.createInstance());
  const apActions = frame('AcoesAprovacao', 'HORIZONTAL', 8, [0, 0]);
  add(apCard1, apActions, true);
  const btnRev = frame('BtnAjuste', 'HORIZONTAL', 4, [8, 12], th.surf, 999, th.bd);
  add(apActions, btnRev);
  add(btnRev, txt('Solicitar ajuste', 12, 'Medium', th.ink));
  const btnOk = frame('BtnAprovar', 'HORIZONTAL', 4, [8, 12], th.pri, 999);
  add(apActions, btnOk);
  add(btnOk, txt('Aprovar', 12, 'Semi Bold', th.priInk));

  const apCard2 = frame('ItemAprovacao2', 'VERTICAL', 8, [14, 14], th.card, 16, th.bd);
  add(apBody, apCard2, true);
  add(apCard2, txt('Amanhã · 10:00 · Relatórios', 11, 'Bold', th.pri));
  add(apCard2, txt('Relatório mensal de métricas', 14, 'Semi Bold', th.ink, true), true);
  add(apCard2, comps.aprov.PodePrecisar.createInstance());
  add(apCard2, txt('Revisão opcional antes do disparo automático.', 12, 'Regular', th.muted, true), true);

  const aprovNav = makeNavBar(scrAprov, 'Aprovações', th);

  // --- INTERAÇÕES (setReactionsAsync) ---
  await linkTo(entryCard, scrTasks);
  await linkTo(aprovHomeCard, scrAprov);
  await linkTo(homeNav['Tarefas'], scrTasks);
  await linkTo(homeNav['Aprovações'], scrAprov);

  await linkTo(tasksBack, scrHome);
  await linkTo(tasksNav['Início'], scrHome);
  await linkTo(tasksNav['Aprovações'], scrAprov);
  for (const r of taskCardRefs) await linkTo(r.card, r.dest);
  for (const l of taskLinkRefs) await linkTo(l, scrAprov);

  await linkTo(detFailBack, scrTasks);
  await linkTo(detPendBack, scrTasks);
  await linkTo(dpLinkBtn, scrAprov);

  await linkTo(aprovBack, scrTasks);
  await linkTo(aprovNav['Início'], scrHome);
  await linkTo(aprovNav['Tarefas'], scrTasks);

  rowY += 1280;
}

figma.viewport.scrollAndZoomIntoView(created);
