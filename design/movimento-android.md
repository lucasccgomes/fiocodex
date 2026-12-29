# Movimento no Android

Especificação da implementação em Compose para as telas claras e escuras. O conteúdo e a ordem das ações permanecem iguais.

| Componente | Comportamento |
| --- | --- |
| Início | Uma rede de 20 nós envolve a mascote num espaço de 100 dp. Os sinais cruzam as conexões em 4 segundos. Com pendências, o percurso leva 2,4 segundos. |
| Mascote | Um toque emite uma onda de 780 ms e inclina a mascote em até 5 graus. O gesto não altera decisões, atalhos ou aprovações. |
| Abas | O ícone ativo sobe 1,5 dp e cresce 13% com uma mola. O fundo muda em 210 ms. |
| Navegação | Entrada com deslocamento de 1/36 da altura em 245 ms e opacidade em 185 ms. Saída em 150 ms com redução de 1,4%. |
| Botões | Enquanto pressionado, o botão encolhe visualmente para 96,5% com retorno elástico. |
| IAs e servidor | A barra alcança o percentual em 560 ms. Dados ausentes não geram barras. Os números continuam legíveis durante a animação. |

A rede combina a cor primária e o violeta do tema com verde-azulado no claro e ciano no escuro. A geometria fica em cache e apenas a camada de desenho acompanha a fase. No modo de movimento reduzido do Android, a rede é estática e os indicadores assumem o valor final. O retrato pessoal continua fora da distribuição pública.

## 0.2.16 · Mascote nos temas claro e escuro

Na tela inicial, o retrato de 64 dp respira em ciclos de 3,7 s ou 2,52 s com pendências. A piscada dura cerca de 130 ms. O toque alterna entre surpresa com lambida e aceno curioso. Segurar faz surgir dois corações por 1,25 s. A animação de aprovação é local e não executa ações. Com animações desativadas, o retrato fica estático.

Na versão pessoal para Android 13 ou posterior, o ícone nativo acena das 6h às 10h, fica curioso das 14h às 18h e dorme das 22h às 6h. Nos demais horários fica alegre. A fila, a pausa do servidor, as falhas pendentes na subcategoria Falhas e as decisões sensíveis têm prioridade sobre o relógio. Uma aprovação gera celebração por um minuto. O serviço de alertas reavalia o horário local sem acordar o telefone. O sistema pode adiar a mudança. O launcher exibe imagens fixas e pode manter uma imagem em cache.

Em Alertas & Tema, o teste exibe cada uma das sete expressões por nove segundos e restaura o estado calculado. Somente as entradas de lançamento mudam. A atividade principal permanece independente.
