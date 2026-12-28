# API v1 do FioCodex

Contrato do piloto. Base HTTPS, sem barra final. JSON UTF-8. Exceto saúde e pareamento, enviar Authorization Bearer com token do aparelho. Nunca registrar o token, código ou conteúdo privado. Sem conexão, desabilitar decisões. Após perda de resposta, consultar o estado antes de permitir nova ação.

- GET /health devolve {"ok":true}.
- POST /v1/pair recebe {"code":"...","name":"Android"} e retorna {"token":"...","device_id":"...","expires_at":"ISO8601"}. QR contém {"url":"https://...","code":"..."}. Confirmar domínio antes de conectar. Código descartável gerado pelo administrador.
- GET /v1/state retorna objeto com listas items, categories, devices, models, events, messages e objeto server. Campos opcionais ausentes podem ser nulos. Todos os IDs são strings. Campos temporais em UTC ISO 8601.
- items contém id, category, subcategory, title, body, model, action, target, status, version (inteiro), digest, updated_at, previous_body, media (lista de URLs HTTPS), branch e diff. Status request, pending, changes, rejected, approved, running, done, uncertain ou failed. Somente pending aceita decisão. Ações plan, edit, commit, push, pr, deploy, publish ou chat. Cada ação exige decisão independente.
- POST /v1/items recebe category, subcategory, title, body, model. Cria solicitação para a fila. POST /v1/items/{id}/messages recebe {"body":"..."}. messages contém id, item_id, body, author, created_at.
- POST /v1/items/{id}/decision recebe {"version":1,"digest":"...","decision":"approve","comment":"","request_id":"UUID","public_consent":false}. decision também aceita reject e revise (comentário obrigatório para revise). Para publish, exigir confirmação pública do conteúdo integral, perfil, mídia e versão e enviar public_consent true. Biometria local antes de decisão sensível. HTTP 409 exige recarregar. Após qualquer escrita bem sucedida (2xx), recarregar state.
- categories contém id, name, parent (nome da categoria principal ou string vazia), muted, archived. POST /v1/categories recebe name e parent. PATCH /v1/categories/{id} aceita name, muted e archived.
- devices contém id, name, current, expires_at. DELETE /v1/devices/{id} revoga o acesso. 401 exige novo pareamento.
- models contém name, status, calls_today, tokens_today, calls_month, tokens_month, quota_percent, reset_at, projects (lista de objetos project, calls, tokens). Não exibir cota ou tokens desconhecidos como zero.
- events contém id, item_id, kind, version, created_at. server contém paused, cpu_percent, ram_percent, disk_percent, queued, services (lista de strings). POST /v1/pause recebe {"paused":true}. WebSocket /v1/events com Bearer envia evento genérico de atualização. Alternativa por consulta periódica em primeiro plano.
- Erros usam detail. 403 indica operação proibida, 422 dados inválidos, 429 excesso de tentativas.
