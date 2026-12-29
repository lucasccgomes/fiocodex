# Operação do piloto

O serviço é pessoal. Dispositivos pareados compartilham os itens e podem revogar outros aparelhos. Não use como serviço multiusuário. O PostgreSQL fica em rede Docker interna. Somente o loopback do host recebe a porta HTTP. Use TLS e controle de acesso antes de conectar aparelhos externos.

## Instalação

Em um diretório privado com Docker Compose, execute na raiz do repositório.

```sh
umask 077
test -e .env || printf 'DB_PASSWORD=%s\n' "$(openssl rand -hex 32)" > .env
docker compose up -d --build
curl -fsS http://127.0.0.1:48172/health
```

O primeiro pareamento exige um terminal privado do administrador e a origem HTTPS do serviço. O comando imprime um QR descartável e um código equivalente por cinco minutos. Nunca cole o resultado em mensagens, tickets ou logs. A sessão expira em 30 dias.

```sh
docker compose exec api python admin.py pair https://app.example.org
docker compose exec api python admin.py revoke UUID_DO_APARELHO
```

## Propostas e consumo

O aplicativo cria solicitações. O operador pode devolver uma proposta pelo terminal, com o identificador do item. O texto precisa incluir a versão completa a ser aprovada. Para ações de código, informe branch e diff. O destino é obrigatório.

```sh
printf '%s' '{"action":"publish","target":"Perfil de exemplo · público","body":"Texto para revisar"}' | docker compose exec -T api python admin.py propose UUID_DO_ITEM
```

O coletor aceita uma medição por chamada. A fonte deve informar o projeto e o modelo efetivo. Omita tokens ou cota se desconhecidos. Um registro apenas com status atualiza a disponibilidade sem contar chamada. O estado do provedor expira em dez minutos.

```sh
printf '%s' '{"status":"available","project":"Exemplo","tokens":123}' | docker compose exec -T api python admin.py usage Gemini
```

## Limites

A fila inicia pausada. Registrar uma decisão não executa Git, deploy ou publicação. Os executores externos estão desabilitados no piloto. A aprovação de links externos permanece bloqueada. Use anexos privados conforme o contrato da API. A atualização por WebSocket fornece somente um aviso de sincronização. O catálogo inclui modelos conhecidos sem presumir disponibilidade. Métricas de recursos refletem o ambiente visto pelo contêiner.

## Backup privado

Use pg_dump em local protegido e armazene a cópia com criptografia. Nunca envie backups ao GitHub. Teste a restauração em banco isolado e invalide sessões e códigos restaurados antes de qualquer uso. Para parar preservando os dados, execute docker compose stop.

## Medição dos provedores

O script infrastructure/codex_quota.py recebe o comando do Codex como argumentos, inicia app-server em stdio e consulta account/rateLimits/read. Apenas o estado, o percentual utilizado da janela primária e a data de renovação são enviados ao serviço local. Um timer de usuário pode executar a consulta a cada cinco minutos.

```sh
python3 infrastructure/codex_quota.py codex | docker compose exec -T api python admin.py usage Codex
```

Para quem usa o registro agregado do Antigravity, a consulta abaixo importa apenas data, chamadas e tokens do mês. A importação substitui o total por data e pode ser repetida. O OpenRouter aparece como total agregado da origem, sem rateio artificial entre modelos. Os totais do PC seguem o dia de São Paulo.

```sh
python3 infrastructure/router_totals.py /caminho/usage.sqlite3 | docker compose exec -T api python admin.py router-totals
```

## Processar rascunhos

O adaptador infrastructure/drafts.py é executado no host, na raiz do Compose. O operador define o comando fixo do Codex. Nunca monte o socket Docker dentro da API. O adaptador usa uma sessão efêmera, sem subagentes, memória, busca web ou ferramentas de shell habilitadas. Para processar no máximo um pedido por chamada, com o CLI autenticado no host, use o comando abaixo.

```sh
python3 infrastructure/drafts.py codex
```

Um timer pode chamar o adaptador a cada 30 segundos. A fila começa pausada. Só retome quando quiser autorizar o processamento dos pedidos direcionados ao Codex. Cada pedido inclui título, categoria, subcategoria, versão e as oito últimas mensagens do próprio item. Uma solicitação de LinkedIn gera uma proposta de publicação pública no perfil pessoal. Nas demais categorias, gera um plano. O resultado exige nova decisão. Um comentário isolado fica no histórico. Use a ação de revisão para solicitar uma nova versão.

As decisões aprovadas ficam na fila de execução, sem consumidor de publicação, Git ou deploy. O adaptador não processa outras IAs. Em falha de geração, a tarefa fica incerta e não é reenviada. Se o processo for interrompido após reservar uma tarefa, o operador deve conferir o estado antes de qualquer retomada.

## Acesso externo

1. Crie uma aplicação self-hosted no Cloudflare Access para o domínio inteiro, incluindo a API e o WebSocket. Permita apenas o e-mail do titular via One-time PIN. No piloto a sessão dura 24 horas.
2. Depois de criar a política, configure um túnel dedicado para o serviço HTTP interno `api:8000` na rede de ingresso. Guarde a credencial fora do Git, legível apenas pelo usuário do serviço. Não publique a porta do banco nem abra uma porta no roteador.
3. Confira se uma requisição anônima a `/health` e a `/v1/state` vai para o login do Access. Se receber dados da API sem autenticação, desative a rota e revise a política.
4. Gere o QR em um terminal privado, conforme a seção de instalação. No Android, leia o QR e conclua o login na página do Cloudflare com o e-mail autorizado. Se o QR vencer durante a verificação, emita outro. Cada emissão invalida o código anterior.
5. Desative o Wi-Fi do aparelho e confira a sincronização. Crie um pedido de teste sem informações privadas e verifique a chegada na categoria correta. Mantenha a fila pausada se quiser apenas testar a conexão.

A sessão do Access e o vínculo do aparelho expiram separadamente. Ao renovar o login, atualize o item e confira o histórico antes de decidir novamente. Em caso de perda do aparelho, revogue o vínculo na API e encerre a sessão no Access.

### Medição independente do computador

Instale o CLI do Antigravity como `~/.local/lib/fiocodex-meter/agy` e autentique-o no servidor com `login --no-browser`. Coloque `infrastructure/server_meter.py` ao lado do executável. Guarde a chave em `~/.config/fiocodex-meter/openrouter.key` com permissão 0600, fora do Git. Copie as unidades fiocodex-meter de infrastructure para o systemd do usuário e ajuste o diretório do Compose. Ative o timer com `systemctl --user enable --now fiocodex-meter.timer`. Mantenha o timer do Codex. Desative o envio das cotas pelo computador para evitar que uma coleta sobrescreva a outra.

A cada minuto o servidor consulta apenas o uso do Antigravity e o limite diário de modelos gratuitos do OpenRouter. A chave fica no servidor e a API recebe apenas valores agregados. O aplicativo agrupa os modelos do OpenRouter na tela de consumo sem duplicar a cota. As opções individuais continuam disponíveis em novas solicitações. Os totais de chamadas e tokens registrados no PC podem ser importados separadamente via router-totals. Nenhum token local é estimado a partir da cota da conta.

### Caixa de decisões e conversa direta

Inicialize as categorias com `echo '{"op":"setup","project":"Diário de projetos"}' | docker compose exec -T api python -B delivery.py`. Configure FIO_HOST no computador do operador com o destino SSH e instale infrastructure/inbox.py como comando local. A entrada e a saída são JSON. Mantenha nomes de projetos privados, arquivos de prévia, prompts, agendamentos e credenciais fora do Git.

- `send REF` recebe kind, title, body e a lista images de caminhos absolutos. O tipo daily usa LI-AAAA-MM-DD-HH para os horários 09, 13 e 19 de São Paulo. A aprovação deve chegar antes do horário e a execução tem tolerância de 30 minutos. O tipo project vence em 24 horas. profile e reminder registram decisões de planejamento. test não aceita aprovação.
- `list TIPO` e `status REF` consultam a fila. Um ajuste exige nova versão com previous igual ao digest anterior. Comentários não aprovam. A mensagem CANCELAR na conversa do item interrompe uma entrega ainda não reservada.
- `read REF DIGEST` entrega dados da versão aprovada e verifica os anexos. Confira o destino, o texto e todas as imagens antes de prosseguir. `reserve REF DIGEST` bloqueia uma segunda tentativa e marca o resultado como incerto até a confirmação. `complete REF DIGEST --result TEXTO` registra o resultado confirmado. Nenhum desses comandos publica conteúdo.
- As rotinas do operador que consultam o navegador e o projeto precisam estar online. O serviço de rascunhos no servidor processa as conversas da categoria Conversas com o modelo Codex e mantém até oito mensagens de contexto. Não usa ferramentas nem executa pedidos externos. Abra Projetos, Codex e a conversa desejada para continuar.

### Pedidos originados em chats

O comando de operador em infrastructure/inbox.py aceita FIO_SCOPED=1 e usa CODEX_THREAD_ID do chat atual para separar referências. Use list para consultar pendências da conversa. O envio exige project, title, target e body. O tipo approval é privado e aceita imagens. O tipo publication exige consentimento público. Mantenha a referência estável durante ajustes e verifique a versão antes da reserva. O agrupamento por conversa evita confundir referências e não substitui o controle de acesso do operador SSH. A consulta não acorda chats inativos.

### Retomada após aprovação

Para pedidos globais enviados em modo FIO_SCOPED, o cliente guarda localmente a referência, o ID da conversa e o digest em ~/.local/state/fiocodex/resume. O servidor recebe a referência com prefixo derivado do ID. Ele não recebe o histórico da conversa. Não copie o diretório de sessões para o servidor.

Depois da aprovação, o serviço de rascunhos pode adiantar texto e análise com título, categoria, destino e texto aprovado. O resultado aparece nas mensagens do item e em server_output na leitura autorizada. Essa etapa não dispõe de ferramentas, arquivos locais ou execução externa. Ela não consome a reserva da ação. A fila não altera as entregas com agendamento próprio.

No Linux, instale inbox.py e resume.py em ~/.local/lib/fiocodex-inbox. O serviço usa Python 3.11 ou superior, websockets e o socket Unix do Codex App Server. Configure FIO_HOST e FIO_CODEX (caminho do executável) em ~/.config/fiocodex-resume.env. Instale fiocodex-resume.timer, fiocodex-resume.service e fiocodex-local-daemon.service no systemd do usuário. Ative o timer de retomada. A sessão do usuário, o SSH e a conta do Codex precisam estar disponíveis.

O timer consulta a fila a cada 45 segundos e aguarda a conclusão do turno anterior. Chats interrompidos ou arquivados não são retomados. Uma entrega já reservada, cancelada, vencida ou invalidada fica bloqueada. Se o processamento remoto travar, o cliente pode assumir a etapa local depois de seis minutos de processamento ou oito minutos de espera. A marca de retomada antecede o envio ao chat. Em caso de desconexão nesse intervalo, confira o chat e os eventos antes de intervir. Uma tentativa incerta nunca é reenviada automaticamente. A reserva da ação continua separada da retomada.
