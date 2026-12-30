# Histórico

## 0.2.21

- Informa ao instalador a origem real do APK, confere o manifesto antes de reutilizar arquivos e volta a consultar o servidor após 15 minutos de espera. Preserva confirmações pendentes e só substitui sessões antigas por versões posteriores validadas.

## 0.2.20

- Separa falhas, publicações e autorizações. Agrupa ocorrências, mostra a análise e explica o efeito de cada pedido.
- Registra leitura, resolução manual, arquivo e reabertura fora das decisões. A API bloqueia aprovações de avisos.

## 0.2.19

- Distingue pautas em preparação de publicações agendadas. Exibe etapas registradas com horário na execução e no PDF. Os objetivos de cada instalação ficam no monitor privado.

## 0.2.18

- Central editorial com calendário semanal e mensal, busca, filtros, prévias, histórico e distinção entre aprovação, agendamento e publicação confirmada.

## 0.2.17

- Agenda com objetivos, resultados, horários reais, filtros, relatórios e exportação em PDF. Sem mudanças de horários ou decisões.

## 0.2.16

- Sete expressões no ícone pessoal, reações ao toque e ao carinho, respiração e piscadas nos dois temas. Sem widget.

## 0.2.11

- Agenda de tarefas com horários, aprovação, resultado e motivo de bloqueio. Acesso à revisão original sem executar ações pela agenda.

## 0.2.5 piloto

- Ícone nativo com cinco estados na compilação pessoal para Android 13 ou superior, nove expressões dentro do app e demonstração local. Removidos o widget e o atalho personalizado.

## 0.2.4 piloto

- Temas com melhor contraste, barras do sistema sincronizadas e navegação restaurada com sessão ativa.
- Melhorias nos controles acessíveis, no widget, nos filtros e nos estados de conexão.
- Projeto editável de auditoria para os dois temas em `design/auditoria-visual.js`.

## 0.2.3 piloto

- Nova demanda usa as categorias ativas do servidor e mantém a IA escolhida no painel de consumo. Identifica a fila manual e bloqueia provedores sem sessão ou sem cota.
- Os alertas acompanham a redução das pendências sem novo som. A demonstração usa uma imagem local.
- Novos testes de revisão, fila e notificações. O Android Lint agora roda no CI.

## 0.2.2 piloto

- Nove expressões locais no widget e na tela inicial, com reações a pendências e aprovações.

## 0.2.1 piloto

- Mascote pessoal animado, widget 1×1 e atalho com indicador de pendências. A foto fica no aparelho e não integra o APK distribuído.

## 0.2.0 piloto

- Notificações de aprovação por versão com tela bloqueada, conexão em segundo plano e pausa em Alertas & Tema.

## 0.1.9 piloto

- Avisos do servidor podem iniciar a verificação mesmo quando uma tentativa de rede anterior está em espera.

## 0.1.8 manutenção local

- O servidor passa a distribuir versões estáveis para celulares pareados e a avisar o app pelo WebSocket. O cliente mantém a validação da assinatura e não encaminha credenciais em redirecionamentos.

## 0.1.7 piloto

- O app consulta um arquivo estático na release e espaça as novas tentativas quando a rede falha.

## 0.1.6 manutenção local

- A consulta saiu da API REST do GitHub. A publicação gera o manifesto e o app verifica tamanho e SHA-256 antes de entregar o APK assinado ao Android.

## 0.1.5 piloto

- A confirmação depende da versão instalada. A entrega ao instalador é registrada como envio.

## 0.1.4 manutenção local

- O aplicativo informa a origem da versão ao Android, acompanha a sessão e avisa quando a verificação permanece pendente por 15 minutos. Uma atualização mais recente permite descartar a sessão obsoleta.

## 0.1.3 piloto

- Primeira versão distribuída pelo canal automático do GitHub. Mantém o certificado original e desativa a depuração.

## 0.1.2 piloto local

- Gemini implementou o agendamento, o download e a instalação com PackageInstaller. Codex integrou o atualizador, adicionou filtros de versão e origem, testes e o processo de publicação.

## 0.1.1 piloto

- Gemini implementou o diálogo Android do Cloudflare Access. Codex integrou a sessão ao cliente HTTP e ao WebSocket e adicionou testes de origem, redirecionamento e cookies.
- O pareamento pode continuar após o login. Uma decisão interrompida exige conferência do estado atualizado.
- A categoria de exemplo em novas instalações agora se chama Syncra Web.

## 0.1.0 em desenvolvimento

- Gemini criou os protótipos claro e escuro e implementou o cliente Android com modo demonstrativo, pareamento e decisões por versão.
- Codex validou os fluxos, integrou o Android, reforçou a validação das origens HTTPS e implementou a API, o armazenamento e as métricas.
- O modelo Flint 1.1 gratuito via OpenRouter revisou o plano de segurança. A revisão não equivale a uma auditoria de produção.
- Testes locais em PostgreSQL 17 e na JVM. A validação em aparelho e o acesso externo continuam pendentes.
- O adaptador de texto processa pedidos e revisões direcionados ao Codex. Uma resposta vira uma proposta pendente. Ações públicas permanecem separadas.
