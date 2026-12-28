# Atualizações do piloto Android

O canal de distribuição é a [última versão estável](https://github.com/lucasccgomes/fiocodex/releases/latest). O aplicativo consulta o GitHub público sem enviar a sessão do FioCodex. A verificação periódica depende de rede e do agendamento do Android. Economia de bateria, fechamento forçado e falta de conexão podem atrasar a instalação.

O Android pode solicitar a permissão de instalar apps desta fonte. Nesse caso, confira o nome FioCodex, autorize apenas essa fonte e volte ao aplicativo. Mantenha as notificações ligadas para receber pedidos de confirmação. Para retirar a autorização, abra as configurações do Android e procure por **Instalar apps desconhecidos**.

O [PackageInstaller do Android](https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams#setRequireUserAction(int)) decide se exige confirmação. Uma atualização substitui o aplicativo mantendo os dados locais. Se a sessão do servidor expirar, será necessário renovar a autenticação. Não desinstale para atualizar.

## Publicação pelo responsável

1. Incremente versionCode e versionName, revise o código e atualize o histórico. Envie a main e valide os testes.
2. Use o computador de assinatura com Java 17, Android SDK, Gradle e GitHub CLI autenticado. Defina ANDROID_HOME, GRADLE (caminho do executável, se necessário) e FIO_CERT_SHA256 (impressão SHA-256 do certificado de confiança em hexadecimal minúsculo). Confira a impressão a partir do APK anterior de confiança usando apksigner verify --print-certs.
3. Execute na raiz do repositório, substituindo a versão e o arquivo de notas.

```sh
infrastructure/publish-android.sh v0.1.3 /caminho/notas.md
```

O script publica uma release com o APK assinado. Um push comum não distribui versões em desenvolvimento. A chave do piloto é a mesma chave local usada na primeira compilação de depuração, para preservar os vínculos existentes. A compilação distribuída é release, sem depuração. Proteja a chave original e mantenha cópia privada segura. Uma nova chave de depuração, mesmo com o mesmo nome, não é compatível. Antes de distribuir fora do piloto, planeje uma chave de produção dedicada e a migração de assinatura.

Nunca envie keystores, senhas, tokens ou arquivos de configuração do servidor ao repositório ou aos anexos da release.

## Instalação em andamento

O agendador pode concluir o envio do pacote enquanto o Android ainda faz a verificação. A partir da 0.1.4, há uma segunda checagem programada para 15 minutos depois. Se a versão continuar antiga e a sessão estiver aberta, o app avisa que a confirmação está pendente. O Android pode atrasar esse aviso para economizar bateria. Confira os pedidos de confirmação e o Play Protect. Mantenha as proteções ligadas. A nova versão só está confirmada quando aparecer nas informações do aplicativo no Android.

## Consulta de versões sem a API do GitHub

Desde a 0.1.6 o app lê [fiocodex-update.json](https://github.com/lucasccgomes/fiocodex/releases/latest/download/fiocodex-update.json), um anexo estático da última release. Essa consulta não usa a cota da API REST nem requer credenciais. O script publica o arquivo e o APK juntos. O manifesto tem até 4 KiB e contém a tag, o tamanho em bytes e o SHA-256 do APK.

O endereço do APK é montado pelo app a partir do repositório fixo e da versão. O app confere o tamanho e o SHA-256 para detectar arquivos corrompidos e verifica separadamente o pacote, a versão e o certificado de assinatura em relação ao app instalado. A partir da 0.1.7, falhas de rede têm espera progressiva nas novas tarefas, começando com cinco minutos. A instalação continua sujeita à verificação do Android.

## Canal híbrido a partir da 0.1.8

GitHub Releases continua sendo a origem das versões estáveis. No Compose, o serviço mirror consulta o manifesto a cada dois minutos. Valida a versão, o tamanho e o SHA-256 e troca o manifesto local só depois de concluir o download. Mantém os dois APKs mais recentes no volume updates. A API lê esse volume em modo somente leitura. Não é preciso token do GitHub.

O app pareado usa apenas o servidor configurado e o Cloudflare Access. As rotas GET `/v1/updates/latest` e GET `/v1/updates/vX.Y.Z.apk` exigem a sessão do dispositivo. O servidor envia um evento WebSocket do tipo update quando uma nova versão fica disponível. Sem conexão ativa, o Android verifica ao abrir e pelo agendamento periódico. Renove o login se a sessão do Access expirar. Uma instalação sem pareamento ainda pode consultar o GitHub diretamente.

Para pausar a entrada de novas versões no servidor, execute `docker compose exec mirror touch /releases/paused`. Para retomar, execute `docker compose exec mirror unlink /releases/paused`. A versão já distribuída continua disponível durante a pausa. Para consultar a versão servida, use `docker compose exec api cat /releases/latest.json`. Os logs de mirror mostram a versão publicada. Uma entrega do APK pela API não confirma a instalação. Confira a versão e o instalador no Android.
