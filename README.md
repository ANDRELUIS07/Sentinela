# Sentinela — MVP de quatro dias

Monitor de disponibilidade HTTP com um coordenador e uma sentinela (worker), comunicando-se por RabbitMQ. Java 21, Spring Boot, Docker.

## Escopo
- Cadastrar, listar e consultar serviços.
- Verificar HTTP a cada 5 segundos, medir latência e atualizar estado.
- Enviar tarefas e resultados por duas filas RabbitMQ.
- Demonstrar falha e recuperação com o serviço de teste.
- Painel simples, se houver tempo.

Sem balanceamento, quórum, múltiplas sentinelas ou failover. A ausência da sentinela não prova que o serviço caiu. Dados em memória; reiniciar o coordenador perde o cadastro. A proposta acadêmica original permanece na main; a redução precisa ser acordada com o professor.

## Situação
Dia 1: cadastro REST em memória e testes iniciais. Dias 2–4: integração, agendamento e demonstração ainda pendentes. Não há promessa de funcionamento integral antes da validação.

## Início no IntelliJ
```bash
git fetch origin
git switch feat/mvp-4-dias
mvn clean verify
docker compose up -d rabbitmq
```
Se a branch ainda não existe localmente: git switch --track origin/feat/mvp-4-dias.
Execute SentinelaApplication com --spring.profiles.active=coordenador. API local: http://localhost:8080/api/servicos.
Em outra configuração execute com --spring.profiles.active=teste --server.port=8081. GET /saude, POST /derrubar e POST /restaurar.
Use somente serviços de laboratório autorizados; não exponha a API publicamente.

## Documentação
- [Arquitetura](docs/arquitetura.md)
- [Classes](docs/diagrama-classes.md)
- [Plano de quatro dias](docs/roadmap.md)
- [Exercícios HTTP](requisicoes.http)
