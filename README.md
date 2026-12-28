# FioCodex

Aplicativo pessoal Android para organizar solicitações por projeto, revisar publicações e autorizar uma ação por vez. Em desenvolvimento, sem lançamento de produção.

## Design v0.1

O [design do Gemini](design/v01.js) reúne 37 telas por tema. Os dois temas foram importados e auditados pelo Codex. O fluxo de revisão separa Syncra, Dia a Dia e tarefas técnicas. O painel de consumo diferencia indisponibilidade de cota e ausência de dados.

A auditoria encontrou 207 conexões por tema e todas as telas acessíveis. Há 13 possíveis cortes de texto em cada tema, pelo menos nove no guia. Validar escalonamento e rolagem no Android. Os protótipos simulam ações e usam dados fictícios.

O arquivo é o corpo de uma função assíncrona para a ferramenta use_figma. Para importar em um arquivo de teste, reserve duas páginas livres e compacte o código se necessário. Os arquivos claro.js e escuro.js são os protótipos iniciais de 16 telas.

## Desenvolvimento

- [Plano e responsabilidades](docs/plano.md)
- [Contrato HTTP para Android e servidor](docs/api.md)

Credenciais e configurações de produção ficam fora do repositório.
