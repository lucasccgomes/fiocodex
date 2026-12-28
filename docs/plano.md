# Plano do aplicativo Android

## Caminho de uma solicitação

O Codex registra uma proposta no servidor com categoria, subcategoria, título, conteúdo e ação pretendida. O celular recebe um aviso discreto e abre diretamente a versão pendente. A conversa e os anexos ficam no próprio item.

- LinkedIn → Syncra Web e Dia a Dia. Cada publicação mostra perfil, público, texto completo e imagens na ordem de publicação.
- Projetos → um espaço por projeto. Cada tarefa mostra objetivo, alterações propostas, impacto, testes e ação autorizada. Aprovar uma edição não autoriza publicar código.
- A caixa de entrada reúne pendências com filtros. O histórico mantém recusas, comentários, diferenças entre versões e comprovantes de execução.

## Regras de decisão

1. Solicitar alteração exige uma orientação. A revisão anterior fica encerrada e a nova versão exige outra decisão.
2. Recusar encerra a proposta sem executar nada. Uma retomada cria uma nova revisão.
3. A confirmação identifica destino, visibilidade, ação e versão. O servidor compara a versão e o resumo do conteúdo, incluindo anexos. Mudanças invalidam a autorização.
4. A aprovação gera uma única ordem. O aplicativo diferencia aprovação, execução, conclusão e resultado incerto. Se a conexão cair após o envio, consulta o estado registrado antes de permitir qualquer nova tentativa.
5. Sem rede, a leitura de itens em cache continua disponível. Decisões exigem conexão. Uma sessão expirada exige autenticação novamente.

## Etapas e responsabilidades

| Etapa | Responsável | Critério de saída |
| --- | --- | --- |
| Experiência e identidade | Gemini | Fluxos, componentes, textos e estados definidos |
| Arquivo Figma e validação | Codex | Protótipo navegável com aprovação, recusa, revisão e projetos |
| Contrato e serviço no servidor pessoal | Codex | API privada, banco de dados, histórico e testes de concorrência com executor simulado |
| Android | Codex | Kotlin e Jetpack Compose, caixa de entrada, detalhes, notificações e pareamento |
| Revisão de usabilidade | Gemini | Conferir fluxos com dados fictícios e propor ajustes |
| Integração e piloto | Codex | Validar em aparelho, simular perda de conexão e conferir o recibo de cada ação |

## Arquitetura proposta

O Android acessa uma API autenticada no servidor pessoal por rede privada. O serviço mantém solicitações, versões, decisões, eventos e ordens em PostgreSQL. Um adaptador do Codex cria itens e consulta decisões. O aplicativo envia decisões estruturadas, sem executar comandos arbitrários. Para LinkedIn, a execução depende do navegador autorizado no servidor e de autorização pública explícita para o conteúdo exato. Login, pausa e verificação exigem intervenção. O WhatsApp continua independente durante o piloto.

Pareamento de uso único, sessão revogável por aparelho e proteção local pelo Android Keystore. Notificações sem conteúdo privado. Segredos ficam fora do repositório e do APK. Exemplos, capturas e testes públicos usam dados fictícios.

## Testes de aceite

- Duas categorias com subcategorias de mesmo nome mantêm históricos separados.
- Um pedido de revisão de v1 gera v2 pendente. O link antigo não permite aprovar v1.
- Dois toques ou dois aparelhos concorrentes geram no máximo uma ordem.
- Uma recusa não aciona o executor. Um resultado incerto exige conferência.
- Um dispositivo revogado perde acesso. Um aviso na tela bloqueada não revela o conteúdo.
