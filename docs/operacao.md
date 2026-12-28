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

A fila inicia pausada. Registrar uma decisão não executa Git, deploy ou publicação. Os executores externos estão desabilitados no piloto. A aprovação de mídia remota fica bloqueada enquanto não houver armazenamento imutável. A atualização por WebSocket fornece somente um aviso de sincronização. O catálogo inclui modelos conhecidos sem presumir disponibilidade. Métricas de recursos refletem o ambiente visto pelo contêiner.

## Backup privado

Use pg_dump em local protegido e armazene a cópia com criptografia. Nunca envie backups ao GitHub. Teste a restauração em banco isolado e invalide sessões e códigos restaurados antes de qualquer uso. Para parar preservando os dados, execute docker compose stop.

## Medição dos provedores

O script infrastructure/codex_quota.py recebe o comando do Codex como argumentos, inicia app-server em stdio e consulta account/rateLimits/read. Apenas o estado, o percentual utilizado da janela primária e a data de renovação são enviados ao serviço local. Um timer de usuário pode executar a consulta a cada cinco minutos.

```sh
python3 infrastructure/codex_quota.py codex | docker compose exec -T api python admin.py usage Codex
```

Para quem usa o registro agregado do Antigravity, a consulta abaixo importa apenas data, chamadas e tokens do mês. A importação substitui o total por data e pode ser repetida. O OpenRouter aparece como total agregado da origem, sem rateio artificial entre modelos. O horário da fonte é local e o banco usa UTC, portanto as viradas de dia podem diferir.

```sh
python3 infrastructure/router_totals.py /caminho/usage.sqlite3 | docker compose exec -T api python admin.py router-totals
```
