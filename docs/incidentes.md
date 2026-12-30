# Falhas e avisos

Na tela inicial, abra **Falhas e avisos**. Selecione um problema e confira data, impacto e ocorrências. A lista agrupa falhas por categoria, subcategoria e título exato entre os 200 itens recentes da API. Os horários usam Brasília. Cada ação vale só para a ocorrência selecionada. Uma nova falha aparece aberta mesmo que a anterior esteja arquivada.

- **Investigar com Codex** pede um diagnóstico pelo canal de análise.
- **Solicitar correção** pede uma proposta. **Solicitar nova tentativa** pede uma avaliação de prazo e segurança. Enviar o pedido não autoriza intervenção nem publicação.
- **Conversar** permite acrescentar contexto. Comentários de falhas ativas entram na fila de análise. O monitor depende de uma sessão disponível. O relatório aparece quando a análise termina e a resposta está no histórico recente.
- **Marcar como lido** retira o aviso da contagem de não lidos. O problema permanece aberto.
- **Marcar como resolvido** registra uma confirmação manual. Verifique a solução antes de confirmar.
- **Arquivar** guarda o registro. **Reabrir** restaura o item sem repetir a tarefa nem renovar prazos.

## Integração

O estado expõe o indicador de aviso pela origem da entrega, data original, leitura, arquivo, resolução e fase da análise. A API autenticada aceita POST em `/v1/items/{id}/notice/{operation}` com read, archive, resolve ou reopen. A tabela notice_state é independente das decisões. A rota de decisão rejeita avisos com HTTP 409. Atualize a API antes do Android. Sem a nova API, o cliente identifica o formato legado e desabilita mudanças de organização.

Publicações e autorizações têm filtros próprios. As confirmações exibem a ação e a versão. Os pedidos de análise não mudam a agenda. O protótipo editável do Gemini em [design/incidentes.js](../design/incidentes.js) usa dados ilustrativos. No aplicativo, o relatório fica no detalhe da ocorrência e os estados dependem das evidências disponíveis.
