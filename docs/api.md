# API v1 do FioCodex

Contrato do piloto. Base HTTPS, sem barra final. JSON UTF-8. Exceto saúde e pareamento, enviar Authorization Bearer com token do aparelho. Nunca registrar o token, código ou conteúdo privado. Sem conexão, desabilitar decisões. Após perda de resposta, consultar o estado antes de permitir nova ação.

- GET /health devolve {"ok":true}.
- POST /v1/pair recebe {"code":"...","name":"Android"} e retorna {"token":"...","device_id":"...","expires_at":"ISO8601"}. QR contém {"url":"https://...","code":"..."}. Confirmar domínio antes de conectar. Código descartável gerado pelo administrador.
- GET /v1/state retorna objeto com listas items, categories, devices, models, events, messages e objeto server. Campos opcionais ausentes podem ser nulos. Todos os IDs são strings. Campos temporais em UTC ISO 8601.
- items contém id, category, subcategory, title, body, model, action, target, status, version (inteiro), digest, updated_at, previous_body, media (lista ordenada de referências fio:sha256: seguidas de 64 dígitos hexadecimais ou URLs HTTPS para visualização), branch e diff. Status request, pending, changes, rejected, approved, running, done, uncertain ou failed. Somente pending aceita decisão. Ações plan, edit, commit, push, pr, deploy, publish ou chat. Cada ação exige decisão independente.
- POST /v1/items recebe category, subcategory, title, body, model. Cria solicitação para a fila. POST /v1/items/{id}/messages recebe {"body":"..."}. messages contém id, item_id, body, author, created_at.
- POST /v1/items/{id}/decision recebe {"version":1,"digest":"...","decision":"approve","comment":"","request_id":"UUID","public_consent":false}. decision também aceita reject e revise (comentário obrigatório para revise). Para publish, exigir confirmação pública do conteúdo integral, perfil, mídia e versão e enviar public_consent true. Biometria local antes de decisão sensível. HTTP 409 exige recarregar. Após qualquer escrita bem sucedida (2xx), recarregar state.
- categories contém id, name, parent (nome da categoria principal ou string vazia), muted, archived. POST /v1/categories recebe name e parent. PATCH /v1/categories/{id} aceita name, muted e archived.
- devices contém id, name, current, expires_at. DELETE /v1/devices/{id} revoga o acesso. 401 exige novo pareamento.
- models contém name, status, calls_today, tokens_today, calls_month, tokens_month, quota_percent, reset_at, projects (lista de objetos project, calls, tokens). Não exibir cota ou tokens desconhecidos como zero.
- events contém id, item_id, kind, version, created_at. server contém paused, cpu_percent, ram_percent, disk_percent, queued, services (lista de strings). POST /v1/pause recebe {"paused":true}. WebSocket /v1/events com Bearer envia evento genérico de atualização. Alternativa por consulta periódica em primeiro plano.
- Erros usam detail. 403 indica operação proibida, 422 dados inválidos, 429 excesso de tentativas.

### Prévia privada de imagens

O operador executa `docker compose exec -T api python -B preview.py` no servidor com JSON pela entrada padrão. Informe `reference` única por envio, `title`, `body`, `subcategory`, `target` e `images` com 1 a 10 arquivos PNG ou JPEG em Base64, até 8 MiB cada. Uma referência repetida cancela a transação. O destino reservado `TESTE · Sem publicação` bloqueia aprovação, inclusive com consentimento público. O importador não publica.

GET /v1/images/{sha256} exige sessão de aparelho pareado. Os bytes ficam no banco privado e o servidor verifica o conteúdo na leitura e na aprovação. O Android confere o SHA-256 antes de exibir a imagem inteira. Cada edição precisa de uma nova revisão. O aviso na tela bloqueada não inclui as imagens. Não armazene entradas de produção no Git.

### Consumo da barra do Linux

A integração opcional em `infrastructure/panel_snapshot.py` recebe do indicador local as janelas do Codex, de Claude e Gemini, o limite diário do OpenRouter e os totais locais de chamadas e tokens. No ciclo de atualização do indicador, chame `save(codex, groups, quota, counts)` com as janelas no formato `(nome, percentual usado, "dd/mm às HH:MM")`. Claude e Opus compartilham a mesma cota. A maior porcentagem usada entre as janelas representa cada conta.

Execute o módulo local a cada minuto e encaminhe a saída por SSH para `docker compose exec -T api python -B panel.py` no servidor. Apenas números e datas agregados são transferidos. A leitura local expira após 100 segundos e a do servidor após três minutos. A medição própria do servidor volta a valer quando disponível. O dia dos totais do OpenRouter segue o horário de São Paulo. A cota da conta e os contadores locais têm abrangências diferentes. Contadores desconhecidos retornam null.

### Consumo pelo servidor

A coleta por servidor substitui o envio de cotas do painel. O campo provider identifica modelos associados ao OpenRouter. O cartão da conta recebe free_used e free_limit, respectivamente chamadas gratuitas consumidas e limite diário. São campos opcionais. A seleção de modelos continua usando a lista completa. Os totais locais são independentes dessas duas medidas.
