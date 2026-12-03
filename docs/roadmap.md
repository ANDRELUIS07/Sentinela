# Plano de quatro dias

## Dia 1 — Base e API
- [ ] Clonar/atualizar branch feat/mvp-4-dias, Java 21, Maven.
- [ ] Executar clean verify e serviço de teste.
- [ ] Ler EstadoServico, ServicoMonitorado, Coordenador, CadastroServicoRequest e MonitoramentoController.
- [ ] Executar os testes de cadastro e requisições HTTP.
- [ ] Exercício: implementar exclusão com teste de ID inexistente.

## Dia 2 — RabbitMQ
- [ ] Subir broker pelo Compose e conferir painel.
- [ ] Configurar fila sentinela.tarefas e fila sentinela.resultados, JSON, ACK e confirmação de publicação.
- [ ] Implementar WorkerSentinela com VerificadorHTTP e publicar resultado.
- [ ] Coordenador consumir resultado e atualizar registro.
- [ ] Testar uma tarefa manual de ponta a ponta.

## Dia 3 — Monitoramento periódico
- [ ] Agendar tarefas a cada 5 s, sem acumular tarefas por serviço.
- [ ] Validar prazo e ID da tarefa; ignorar duplicados/antigos.
- [ ] Timeout de resultado: marcar SUSPEITO, não FORA_DO_AR.
- [ ] Testar HTTP 200, 503, recuperação e worker desligado.

## Dia 4 — Implantação e entrega
- [ ] Executar coordenador, worker, broker e alvo em containers.
- [ ] Validar Swarm local se exigido, adaptar stack e imagens.
- [ ] Painel HTML simples se o fluxo estiver estável; senão demonstrar via REST.
- [ ] Registrar métricas, limitações e ensaiar demonstração.

Critério principal: cadastro → tarefa → worker → resultado → estado atualizado. Não afirmar balanceamento/quórum/failover. Priorizar integração funcional sobre interface.
