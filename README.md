# FioCodex

Aplicativo pessoal Android para organizar solicitações por projeto, revisar publicações e autorizar uma ação por vez. Em desenvolvimento, sem lançamento de produção.
## Falhas e avisos

Consulte o [guia de incidentes](docs/incidentes.md) para analisar falhas e organizar avisos separadamente das autorizações.


## Tarefas

Na tela inicial, abra a [agenda](docs/tarefas.md) para acompanhar horários, aprovações e resultados.

## Design v0.1

O [design do Gemini](design/v01.js) reúne 37 telas por tema. Os dois temas foram importados e auditados pelo Codex. O fluxo de revisão separa Syncra Web, Dia a Dia e tarefas técnicas. O painel de consumo diferencia indisponibilidade de cota e ausência de dados.

A auditoria encontrou 207 conexões por tema e todas as telas acessíveis. Há 13 possíveis cortes de texto em cada tema, pelo menos nove no guia. Validar escalonamento e rolagem no Android. Os protótipos simulam ações e usam dados fictícios.

O arquivo é o corpo de uma função assíncrona para a ferramenta use_figma. Para importar em um arquivo de teste, reserve duas páginas livres e compacte o código se necessário. Os arquivos claro.js e escuro.js são os protótipos iniciais de 16 telas.

## Desenvolvimento

- [Plano e responsabilidades](docs/plano.md)
- [Contrato HTTP para Android e servidor](docs/api.md)

Credenciais e configurações de produção ficam fora do repositório.

## Backend do piloto

[Instalação e operação](docs/operacao.md) · [Contrato](docs/api.md) · [Testes](backend/tests/test_api.py)

O piloto oferece pareamento temporário, revogação de aparelhos, categorias, mensagens, revisão por versão, fila persistente, consumo por modelo e avisos por WebSocket. A API atua em conta única. As ordens ficam registradas para processamento. O piloto ainda não publica automaticamente nem executa alterações no GitHub.

Para testar, use Python 3.12 e PostgreSQL 17 em um banco isolado chamado fio_test. Defina as variáveis libpq no ambiente e execute a partir de backend.

```sh
pip install -r requirements.txt httpx==0.28.1
PGDATABASE=fio_test python -m unittest discover -v
```

## Android

A partir da 0.1.8, celulares pareados recebem atualizações pelo servidor. O servidor sincroniza as versões estáveis do GitHub e avisa o app quando há uma nova versão.

Consulte as [atualizações do piloto](docs/atualizacoes.md). O canal estável distribui APKs assinados nas [releases](https://github.com/lucasccgomes/fiocodex/releases/latest).

O [cliente Android](android/README.md) usa Kotlin e Jetpack Compose. Para experimentar o fluxo sem servidor, selecione **Abrir modo demonstrativo** na tela de pareamento. Os dados dessa sessão são simulados. O tema segue o sistema ou pode ser fixado em claro ou escuro.

O APK de depuração exige Android 9 ou superior. Compile no diretório android com Java 17, Gradle 9.4.1 e a plataforma Android 37.

```sh
gradle :app:testDebugUnitTest :app:assembleDebug
```

A partir da versão 0.1.1, o aplicativo reconhece o desafio do Cloudflare Access antes de parear. Veja o [guia de acesso externo](docs/operacao.md#acesso-externo).

Desde a 0.2.0, os alertas de aprovação usam um serviço visível no Android. Consulte as [condições para receber alertas com o app fechado](android/README.md#aprovações-em-segundo-plano).

## Revisão semanal de uso

Use Python 3.9 ou superior e configure o acesso SSH e o destino privado na cópia local. Substitua os exemplos abaixo pelos valores da instalação. O caminho remoto é relativo à pasta do usuário SSH.

```sh
git config --local fiocodex.reportHost ALIAS_SSH
git config --local fiocodex.remoteDir apps/fiocodex
git config --local fiocodex.reportDir "$HOME/.local/share/fiocodex/reports"
python3 infrastructure/weekly.py
```

O coletor exige uma pasta fora do repositório. Consulta apenas dados agregados do FioCodex, da segunda ao domingo anterior em America/Sao_Paulo. Acrescente `--preview` para a semana em andamento. Pendências refletem o momento da consulta. Ausência de medição não equivale a consumo zero.

## Privacidade das contribuições

Use dados fictícios em exemplos, capturas e testes. Revise os arquivos, o histórico a enviar e os anexos antes de publicar. Mantenha relatórios, conversas, credenciais, identificadores de dispositivos e configurações de instalações privadas fora do Git, das issues, dos logs públicos e das releases.

### Falhas de automação e reagendamento

Em **Automações → Falhas**, aprovar o aviso confirma a leitura. Um comentário cria uma análise interna do Codex. Comentários idênticos no mesmo aviso são deduplicados. Escrever “nova tentativa” ou “reagendar” pede a revisão da ocorrência. Mencionar Gemini sinaliza o pedido de colaboração, sujeito à disponibilidade e à autorização direta no chat. Nenhuma dessas mensagens autoriza uma ação pública.

O monitor privado consulta a fila de análises, confere a origem e tenta iniciar o atendimento quando a sessão local está disponível. O diagnóstico volta ao aviso. “Cancelar” interrompe pedidos pendentes desse aviso. Se o servidor estiver pausado, não há retirada da fila. As análises não executam diretamente publicações, comandos de comentários nem chamadas a outras IAs.

Uma publicação diária aprovada que perdeu o horário pode receber um novo pedido de consentimento. O servidor confere o texto, os anexos, a situação anterior e a janela de trinta minutos. Um envio reservado, concluído ou de resultado incerto impede essa recuperação. A agenda identifica a publicação recuperada após confirmação. Não há repetição automática de uma publicação.

O operador privado usa `failure_reviews.py` por entrada padrão autenticada no host. As operações são `list`, `claim`, `read` e `finish`. O histórico do chat, as configurações do monitor e as credenciais ficam fora do repositório.
