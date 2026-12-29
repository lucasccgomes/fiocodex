# Tarefas

Na tela inicial, abra **Tarefas**. A agenda usa o horário de Brasília e agrupa as ocorrências em Hoje, Próximas e Anteriores. A hora exibida é a prevista. O início efetivo depende do agendador, da conexão e da disponibilidade da sessão. As ações de decisão ficam na tela de revisão original.

Uma publicação aprovada continua agendada até o horário previsto. A reserva de uma publicação sem confirmação de resultado aparece como resultado incerto. Se houver falha, confira o motivo antes de agir. A tela não dispara execuções e não renova aprovações. A disponibilidade do Linux é inferida pelo sinal do monitor e não comprova desligamento físico.

## Integração

O estado autenticado em `/v1/state` inclui `tasks`, `scheduleOnline` e `linuxOffline`. A API associa publicações diárias pelo instante de execução, evitando listar a mesma ocorrência duas vezes. Sem a agenda do monitor, exibe apenas os registros diários disponíveis no banco. Clientes antigos podem ignorar os campos novos.

Para usar o monitor privado, monte o diretório de exportação em `/agenda` somente para leitura. Grave `tasks.json` de forma atômica a cada minuto. Inclua `updated` e `beat` em segundos Unix e a lista `tasks`. Cada entrada traz `name`, `at`, `expires`, `approval` (possible ou none) e, quando aplicável, os indicadores publication, relay, failed, done, missed e o instante running. Nunca exporte prompts, chaves ou conversas. Não publique a exportação no Git.

A janela cobre até sete dias anteriores e 32 dias a partir de hoje, conforme os registros existentes. Após quatro minutos sem atualização a API sinaliza agenda parcial. O Linux aparece indisponível após três minutos sem sinal, se o servidor ainda estiver atualizando a agenda.

O arquivo [tarefas.js](../design/tarefas.js) contém o protótipo editável do Gemini com dados fictícios para os dois temas. Execute o corpo dentro de uma função assíncrona em uma página vazia.
