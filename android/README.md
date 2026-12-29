# FioCodex Android

Aplicativo Android nativo em **Kotlin + Jetpack Compose Material 3** implementando o contrato `docs/api.md` e a identidade visual e fluxos de `design/v01.js` (temas **Claro / Warm Paper**, **Escuro / Graphite Slate** e **Automático**).

## Requisitos de build

- **Gradle local**: `9.4.1` (não há `gradle-wrapper.jar` binário no repositório; use o `gradle` 9.4.1 instalado localmente).
- **Android Gradle Plugin**: `9.2.1` (Kotlin embutido).
- **Kotlin Compose / Serialization Plugin**: `2.2.10`.
- **Android SDK**: `compileSdk = 37`, `minSdk = 28`, `targetSdk = 36`.
- **JDK**: Java 17 (compatível com JDK 17+).

## Como compilar e testar localmente

A partir da pasta `android/`:

```bash
# Executar testes unitários JVM (cliente HTTPS, regras de domínio e modo demonstrativo)
gradle testDebugUnitTest

# Compilar APK de debug
gradle assembleDebug

# Instalar em dispositivo conectado via ADB
gradle installDebug
```

## Arquitetura e recursos implementados

- **Cliente HTTP/HTTPS real (`FioCodexApiClient.kt`)**:
  - Exige `HTTPS` sem barra final, envia `Authorization: Bearer <token>` (exceto `/health` e `/v1/pair`) e nunca registra token, código de pareamento ou conteúdo privado em logs.
  - Implementa `GET /health`, `POST /v1/pair`, `GET /v1/state`, `POST /v1/items`, `POST /v1/items/{id}/messages`, `POST /v1/items/{id}/decision`, `POST /v1/categories`, `PATCH /v1/categories/{id}`, `DELETE /v1/devices/{id}`, `POST /v1/pause` e WebSocket `WSS /v1/events` com fallback por polling em primeiro plano.
  - Trata `401` (revogação/novo pareamento), `403`, `409` (conflito de versão + recarga automática), `422`, `429` e perda de conexão após envio (`UncertainOutcome`, bloqueando reenvio até consultar `/v1/state`).
- **Segurança local (`SecureSessionStore.kt`, `BiometricGate.kt`, `NotificationHelper.kt`)**:
  - Token e cache offline criptografados com chave AES-256-GCM no **Android Keystore**.
  - Pareamento via leitor de **QR Code** (CameraX + ZXing) ou JSON/manual com confirmação explícita de domínio antes de conectar.
  - Biometria local (`BiometricPrompt`) antes de decisões sensíveis (`publish`, `push`, `pr`, `deploy`, pareamento e revogação de dispositivo).
  - Notificações locais por categoria com `VISIBILITY_PRIVATE` sem expor conteúdo privado na tela bloqueada.
- **Fluxos completos (`design/v01.js`)**:
  - Central de demandas, busca e histórico auditável, categorias/subcategorias, nova demanda com seleção de IA, alertas e tema.
  - LinkedIn com subcategorias isoladas (`Syncra Web`, `Dia a Dia` e personalizadas), prévia completa com mídia HTTPS, diff entre versões, confirmação pública explícita (`public_consent = true`), revisão com comentário obrigatório, recusa e recibo auditável.
  - Projetos, conversa isolada por tarefa e gates Git independentes (`plan`, `edit`, `commit`, `push`, `pr`, `deploy`).
  - Painel de IAs e consumo (Hoje / Mês / Por projeto) sem exibir cota ou tokens desconhecidos como zero.
  - Painel de servidor, pausa de automações, tela de offline/resultado incerto e gestão de dispositivos pareados.
  - **Modo Demonstrativo separado** com dados 100% fictícios, claramente identificado por banner e isolado do servidor real.

## Cloudflare Access

O cliente usa uma WebView para o login por e-mail quando a origem protegida exige autenticação. A navegação principal fica restrita à origem e ao domínio da equipe identificada no desafio de acesso. O cliente reutiliza o cookie CF_Authorization nas chamadas HTTPS da API e na abertura do WebSocket. O aplicativo não pede a senha do e-mail. O vínculo do aparelho continua obrigatório.

O pareamento interrompido pelo desafio fica em memória. Após a renovação da sessão de um aparelho já vinculado, o app busca o estado atual sem reenviar decisões. Consulte o [roteiro do piloto](../docs/operacao.md#acesso-externo).

## Aprovações em segundo plano

Abra o app pareado e permita notificações. O serviço usa uma conexão WebSocket com o servidor e uma notificação permanente. Para interromper, toque em Pausar. Para retomar, use Alertas & Tema. Na tela bloqueada o aviso omite o conteúdo do pedido e não há botão para aprovar. O servidor filtra categorias silenciadas ou arquivadas antes de enviar identificadores e versões.

Remover a tarefa dos recentes mantém o serviço no Android compatível. Forçar parada, reiniciar o aparelho, perder a sessão do Cloudflare ou restrições de bateria podem interromper a entrega. Reabra o aplicativo e renove o login quando solicitado. O sistema pode atrasar alertas durante o repouso profundo. O serviço usa rede e bateria e não depende de Firebase.

## Ícone nativo e mascote

A edição pública usa a marca do projeto. A foto selecionada em Alertas & Tema é usada somente dentro do app. O widget e o atalho personalizado foram removidos na versão 0.2.5.

Para a edição pessoal use Android 13 ou superior, uma grade PNG quadrada de 3×3 expressões e uma pasta privada fora do repositório. Defina GRADLE e ANDROID_HOME e execute a partir da raiz do projeto com o código revisado já commitado.

```sh
infrastructure/personal-android.sh /caminho/grade.png /caminho/privado
```

A ordem das poses é normal, piscada, curiosidade, celebração, atenção, sono, surpresa, lambida e aceno. O processo gera uma cópia isolada a partir de HEAD e usa a assinatura do piloto. O APK pessoal contém os desenhos e deve permanecer privado. O atualizador da edição pessoal rejeita pacotes sem os ícones nativos. Para cada versão futura, gere também o APK pessoal. O arquivo público sozinho não preserva os desenhos.

O launcher exibe uma expressão por vez. A aprovação confirmada gera uma celebração de um minuto. Nos demais casos a prioridade é pausa das automações, ação sensível ou incerta, pendência comum e fila livre. A sincronização completa ocorre quando o aplicativo recebe o estado da fila. Em segundo plano os alertas sinalizam entrada ou saída de pendências. A demonstração em Alertas & Tema percorre cinco estados fictícios e retorna ao estado real, sem enviar decisões. A posição na tela inicial depende do launcher.

O [design do ícone nativo](../design/icone-android.js) substitui a especificação anterior do widget. O script usa nove referências locais de imagem, sem incluir a arte pessoal.

## Verificação de qualidade

Execute `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` no diretório Android. Teste com uma instalação separada e dados de demonstração. Valide os temas claro e escuro, incluindo as duas etapas de Git, e confirme a seleção de IA ao abrir Nova demanda pelo painel de consumo. Uma categoria criada no servidor deve aparecer sem edição do aplicativo. Remova ou arquive uma categoria selecionada e confirme que o envio fica bloqueado até a escolha de outra opção válida.

No servidor do piloto, somente o Codex processa rascunhos automaticamente. A fila das demais IAs requer tratamento manual. Modelos sem sessão ou com cota esgotada não podem ser selecionados. Ao reduzir a fila de aprovações, um aviso já visível deve atualizar a contagem silenciosamente. Se o aviso tiver sido dispensado, somente uma nova pendência deve fazê-lo reaparecer.

## Auditoria visual

A entrega em [design/auditoria-visual.js](../design/auditoria-visual.js) cria uma página separada com cinco quadros por tema. O script é uma referência editável e não confirma a sincronização na nuvem. Verifique o contraste de barras, a troca de tema, a restauração de rotas e a mascote com animações reduzidas. A revisão de navegação no piloto cobre 19 rotas e as duas etapas de Git.

A validação da atualização deve distinguir detecção da versão, download, envio ao instalador e instalação confirmada pelo número de versão. Uma instalação por USB não comprova atualização automática. O Android pode exigir a verificação do desenvolvedor mesmo com assinatura válida.

### Atualização em segundo plano (0.2.12)

O serviço de alertas consulta a versão ao conectar ou reconectar e trata o evento `update` separado das aprovações. O evento só aciona a consulta para uma versão mais nova. A origem continua sendo o servidor pareado. O APK precisa corresponder ao código da versão anunciado quando disponível, além das verificações de assinatura e integridade.

O WorkManager mantém uma verificação de reserva com intervalo de uma hora, sujeita às restrições do Android. Após a substituição do pacote, o app agenda a verificação novamente e tenta restaurar os alertas se o usuário os deixou ativos. O Android pode exigir confirmação ou recusar a instalação. Não desative o Play Protect. A versão instalada e o instalador devem ser conferidos no aparelho.

Desde a versão 0.2.13, verificações coincidentes aguardam a conclusão da consulta anterior e conferem a sessão de instalação antes de agir. A espera local não consome tentativas de rede.

### Estabilidade da mascote e das atualizações

Na edição pessoal, cada atalho da mascote abre uma atividade transitória sem interface. A tela real pertence sempre a MainActivity. Assim o Android pode desativar o atalho anterior sem encerrar a tarefa em uso. Para validar, abra o app pelo ícone, inicie **Testar cinco expressões** e confira que a mesma tela continua aberta durante o minuto inteiro.

O atualizador pode consultar e baixar versões enquanto o app está aberto. A entrega de uma nova sessão de instalação ao Android aguarda a saída das telas e uma margem de 30 segundos. Uma instalação já entregue ao sistema pode terminar depois de uma reabertura. Os builds privados devem usar o preparador atualizado no servidor.
