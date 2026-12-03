# Plano de execução e estudo — quatro dias

Código preparado para revisão e validação pelo grupo. Não marcar testes como aprovados antes de executá-los.

| Dia | Estudo e entrega |
|---|---|
| 1 | Git, SDK 21, Maven clean verify, entender model/ e Coordenador, iniciar API e testar cadastro. |
| 2 | RabbitMQ e Docker Compose, estudar Publicador, WorkerSentinela, DTOs e observar mensagens. |
| 3 | Revisar RoundRobin e planejar/aceitarResultado; executar falhas e recuperação; validar Docker Swarm. |
| 4 | Repetir testes, coletar métricas reais, elaborar relatório e ensaiar apresentação individual. |

## Matriz de testes (preencher com evidências reais)
| Teste | Resultado esperado | Resultado observado |
|---|---|---|
| mvn clean verify | BUILD SUCCESS | Pendente |
| Dois serviços com alvo saudável | NO_AR e tarefas A/B | Pendente |
| POST /derrubar | FORA_DO_AR | Pendente |
| POST /restaurar | NO_AR | Pendente |
| Escalar worker A para 0 | timeout e reatribuição B | Pendente |
| Escalar A e B para 0 | SUSPEITO após expiração | Pendente |
| Restaurar A/B | novas verificações NO_AR | Pendente |
| Docker stack services | 5 serviços 1/1 | Pendente |

Registre métricas antes/depois, horário de falha e recuperação, logs e prints. O relatório deve distinguir observação de expectativa. Testes unitários simulam tempo, distribuição, reatribuição, deduplicação e estados; não substituem teste real no Swarm.

## Arguição
Explicar por que filas separadas são necessárias; o que acontece quando worker morre; por que não há exatamente uma execução; diferença entre indisponibilidade do alvo e timeout de worker; limitações do nó único; e diferença entre Swarm reiniciar processo e nosso algoritmo redistribuir tarefa.
