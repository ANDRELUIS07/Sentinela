# Arquitetura do MVP

```mermaid
flowchart LR
 P[Painel REST] --> C[Coordenador]
 C -->|tarefas.A| R[RabbitMQ]
 C -->|tarefas.B| R
 R --> A[Worker A]
 R --> B[Worker B]
 A --> T[Alvo HTTP]
 B --> T
 A -->|resultados| R
 B -->|resultados| R
 R --> C
```

Uma classe WorkerSentinela com duas instâncias identificadas por A e B. Uma única instância não permitiria demonstrar a distribuição entre nós nem reatribuição a outro nó. O Swarm gerencia cinco serviços (coordenador, workers A/B, broker e alvo). Não substitui nossos algoritmos.

## Decisões
RabbitMQ permite desacoplar produtor e consumidor, usar filas duráveis e confirmar mensagens. Kafka é desnecessário para tarefas independentes e histórico não exigido; chamada HTTP direta perderia o desacoplamento por fila. Docker Swarm foi escolhido por simplicidade de implantação local com stack declarativa.

Round-Robin: percorre lista fixa A/B em anel; avança índice por módulo 2, pula worker ocupado. O coordenador escolhe a fila; não usamos distribuição automática do RabbitMQ. Cada worker possui um slot de tarefa válida, impedindo backlog excessivo. Serviços elegíveis são ordenados pelo prazo, com prioridade a reatribuições.

Tolerância: tarefa com prazo 8 s. Se não houver resultado válido até o prazo, marca SUSPEITO e tenta no outro worker. Após a segunda falha, espera 5 s antes de novo ciclo. Não há detecção global do estado do worker: um desligado poderá receber novas tentativas em outros ciclos. Resultados carregam ID de tarefa, rodada, serviço e worker; só a tentativa atual é aceita. Tarefas expiradas não são executadas; TTL limita mensagens acumuladas na fila. ACK automático ocorre após processamento bem-sucedido, resultado publicado com confirmação do broker; falhas de consumo não reentram indefinidamente, o coordenador recupera por timeout.

## Estados
SUSPEITO: ainda sem verificação ou resultado expirado; NO_AR: HTTP 200; FORA_DO_AR: falha HTTP/rede observada pelo worker. Recuperação por novo HTTP 200. Sem maioria independente, não se elimina falso positivo de rede.

## Limites
Estado volátil, nó físico único, coordenador/broker sem replicação, nenhum SLA. Interface local sem autenticação. Use somente destinos autorizados. Não foi acrescentado hash consistente, banco de dados ou quórum para caber em quatro dias.
