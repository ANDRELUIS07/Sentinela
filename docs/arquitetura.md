# Arquitetura reduzida

```mermaid
flowchart LR
 P[Cliente ou painel] --> C[Coordenador]
 C -->|tarefas| R[RabbitMQ]
 R --> W[Sentinela única]
 W -->|GET /saude| T[Serviço de teste]
 W -->|resultados| R
 R --> C
```

Um mesmo projeto Java em três perfis: coordenador, sentinela e teste. Coordenador recebe cadastro, guarda estado e agenda tarefas. Worker recebe tarefas e verifica HTTP. RabbitMQ desacopla processos; não é um balanceador de nossa aplicação. O serviço de teste simula HTTP 200/503.

Estados: SUSPEITO antes da primeira verificação, NO_AR após HTTP 200, FORA_DO_AR após falha HTTP observada pela sentinela. Falha de comunicação com a sentinela deve marcar informação desatualizada, não indisponibilidade comprovada do alvo. Não há confirmação independente.

Dia 1: API em memória. Dia 2: filas duráveis, JSON, produtor/consumidor e retorno. Dia 3: agendamento de 5 s, identificação de tarefas, descarte de resultados antigos e timeout. Dia 4: Docker/Swarm local, testes e painel opcional. ACK e publisher confirms devem ser integrados antes de alegar confiabilidade. Sem autenticação; ambiente local autorizado apenas.
