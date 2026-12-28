# FioCodex

Projeto de um aplicativo Android para organizar solicitações do Codex por assunto e decidir o que pode ser executado no servidor pessoal.

**Fase atual** — planejamento e protótipos no Figma. O aplicativo Android e o serviço ainda não foram implementados.

## Experimente o fluxo

Abra **LinkedIn → Syncra** e escolha uma publicação. Confira a prévia, solicite uma alteração e compare as versões antes de aprovar. Em **Projetos**, abra uma tarefa para acompanhar a conversa com o Codex sem misturar os assuntos.

Cada tema inclui um guia visual, 16 telas e 93 conexões entre telas. Os dados são fictícios e as decisões são simuladas.

| Tema | Fonte editável |
| --- | --- |
| Claro | [design/claro.js](design/claro.js) |
| Escuro | [design/escuro.js](design/escuro.js) |

## Como usar os arquivos

Os scripts são corpos de função assíncrona para a ferramenta `use_figma` do MCP do Figma. Requerem acesso de edição e suporte a `createInteractionAsync`. Em um arquivo de teste, envie o conteúdo do tema escolhido como argumento `code`. Se o cliente limitar o tamanho a 50 mil caracteres, remova somente os espaços de indentação com `sed 's/^ *//' design/claro.js` ou o equivalente para o tema escuro.

Cada execução cria uma página independente e retorna os identificadores das telas. Confira se a página já existe antes de repetir a operação. Os temas são separados e não há alternância automática. O importador ignora oito ligações para a própria tela, incompatíveis com a navegação do Figma. Há recortes de texto conhecidos no guia de estilos e no gráfico da prévia da publicação v1.0.

## Próximas etapas

O [plano técnico](docs/plano.md) descreve as regras de aprovação por versão, a integração com o servidor e os testes de aceite. Credenciais e configurações de produção ficam fora do repositório.

Gemini criou os dois temas e os fluxos. Codex preparou a importação para o Figma, validou a navegação e organizou a documentação.
