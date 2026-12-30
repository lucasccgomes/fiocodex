# Tarefas

Na tela inicial, abra **Tarefas**. A agenda usa o horário de Brasília e agrupa as ocorrências em Hoje, Próximas e Anteriores. A hora exibida é a prevista. O início efetivo depende do agendador, da conexão e da disponibilidade da sessão. As ações de decisão ficam na tela de revisão original.

Uma publicação aprovada continua agendada até o horário previsto. A reserva de uma publicação sem confirmação de resultado aparece como resultado incerto. Se houver falha, confira o motivo antes de agir. A tela não dispara execuções e não renova aprovações. A disponibilidade do Linux é inferida pelo sinal do monitor e não comprova desligamento físico.

## Integração

O estado autenticado em `/v1/state` inclui `tasks`, `scheduleOnline` e `linuxOffline`. A API associa publicações diárias pelo instante de execução, evitando listar a mesma ocorrência duas vezes. Sem a agenda do monitor, exibe apenas os registros diários disponíveis no banco. Clientes antigos podem ignorar os campos novos.

Para usar o monitor privado, monte o diretório de exportação em `/agenda` somente para leitura. Grave `tasks.json` de forma atômica a cada minuto. Inclua `updated` e `beat` em segundos Unix e a lista `tasks`. Cada entrada traz `name`, `at`, `expires`, `approval` (possible ou none) e, quando aplicável, os indicadores publication, relay, failed, done, missed e o instante running. Nunca exporte prompts, chaves ou conversas. Não publique a exportação no Git.

A janela cobre até sete dias anteriores e 32 dias a partir de hoje, conforme os registros existentes. Após quatro minutos sem atualização a API sinaliza agenda parcial. O Linux aparece indisponível após três minutos sem sinal, se o servidor ainda estiver atualizando a agenda.

O arquivo [tarefas.js](../design/tarefas.js) contém o protótipo editável do Gemini com dados fictícios para os dois temas. Execute o corpo dentro de uma função assíncrona em uma página vazia.

## Execução e resultados a partir da versão 0.2.17

Toque em qualquer cartão da agenda para conferir objetivo, ambiente, periodicidade, prazo e horários registrados em Brasília. A duração depende dos dois horários reais. A barra indica a quantidade de ocorrências concluídas no conjunto filtrado. Uma ocorrência em execução não recebe um percentual estimado. Use a busca para localizar tarefas, categorias, diagnósticos e resultados. Em Anteriores, o resumo destaca falhas e prazos perdidos. O filtro Relatórios localiza entregas com resultado ou relatório vinculado.

O botão PDF salva o resumo em um local escolhido no aparelho. Compartilhar abre o seletor do Android. Confira o conteúdo antes de compartilhá-lo. A tela de detalhes só consulta a agenda. Qualquer decisão continua na revisão original.

A API preserva os campos existentes e acrescenta metadados opcionais. Cada ocorrência tem um identificador, objetivo, categoria editorial e, quando disponíveis, início, fim, resultado, relatório e link confirmado. O monitor aceita startedAt e finishedAt em segundos Unix, recurrence, environment, occurrenceId e outcome. O vínculo reportRef identifica um aviso já existente. A agenda não transporta o histórico do chat. A janela de dados é limitada e pode ser parcial.

No monitor compatível, o encerramento done com --result recebe pela entrada padrão um resumo de até 500 caracteres. Registre somente o trabalho verificável e o próximo passo, sem material privado ou credenciais. Os encerramentos antigos continuam válidos. Relatórios e publicações mantêm seus próprios fluxos. Rotinas sem resultado detalhado mostram explicitamente essa ausência.

## Central editorial do LinkedIn na versão 0.2.18

A visão geral usa as ocorrências da agenda e vincula a prévia por identificador. Aprovação e execução são independentes. Uma publicação aprovada pode estar agendada e aparecer nos dois indicadores. A aprovação original continua sendo o único lugar para decidir. O calendário oferece semana e mês e segue o horário de Brasília. Os dias têm indicadores de revisão, programação, publicação e problemas. Use o histórico e a pesquisa para localizar o conteúdo por categoria, título, texto ou resultado.

Um cartão só recebe o estado Publicada quando há conclusão da ocorrência e resultado registrado. Sem evidência, verifique o destino antes de agir. O botão para abrir o LinkedIn depende de um link de publicação HTTPS aceito. A confirmação não dispara nova postagem. Ao reagendar, confira a nova janela e aprove a versão correspondente pelo fluxo de aprovação existente.

O modo demonstrativo usa exemplos fictícios e não publica. Os indicadores usam exclusivamente os registros disponíveis, sem estimar impressões ou engajamento da rede.

## Etapas da execução

Desde 0.2.19, o monitor pode enviar uma lista steps com até 12 registros de etapa, cada um com label e at em segundos Unix. Registre cada etapa concluída uma única vez. O detalhe e o PDF apresentam os horários disponíveis. O campo summary vem do catálogo privado do monitor. Nenhum histórico ausente é reconstruído. Uma pauta em preparação sem horário fica separada da fila agendada.

## Protótipo editorial e de execução

A página **FioCodex · Editorial e execução** no arquivo de design reúne dois fluxos editáveis, Claro e Escuro. Cada fluxo tem quatro telas do LinkedIn (central, calendário, histórico e detalhes) e quatro de Tarefas (agenda, antes, durante e depois da execução).

Os dados da demonstração são fictícios. Números de alcance e engajamento ilustram o design e não indicam integração com métricas reais. As interações do protótipo só navegam entre telas. Não executam publicações, aprovações, tarefas ou exportações.
