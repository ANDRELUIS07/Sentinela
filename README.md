# Sentinela — MVP distribuído

Monitor HTTP acadêmico em Java 21 e Spring Boot. Uma implementação de sentinela executada como dois workers (A/B), um coordenador, RabbitMQ e um serviço de teste. Dois workers são necessários para demonstrar balanceamento entre nós e reatribuição.

## Requisitos obrigatórios
- Middleware: RabbitMQ (filas assíncronas, confirmação de publicação e consumo).
- VIM: Docker Swarm, usando docker-stack.yml.
- Balanceamento próprio: Round-Robin entre workers livres, em Java.
- Tolerância a falhas própria: timeout de 8 s e uma reatribuição ao outro worker; resultados antigos/duplicados são descartados.

## Execução rápida no Windows
Requisitos: Git, Docker Desktop em modo Linux, Java 21 e Maven (para desenvolvimento local). Abra PowerShell/terminal IntelliJ na raiz do projeto.

```powershell
git clone -b feat/mvp-4-dias https://github.com/ANDRELUIS07/Sentinela.git
cd Sentinela
docker compose up -d --build
docker compose ps
```
Se já clonou: git fetch origin, git switch feat/mvp-4-dias, git pull --ff-only.
Abra http://localhost:8080 (painel). Cadastre dois serviços com nomes diferentes e URL http://teste:8080/saude. O endereço interno é resolvido dentro dos containers; localhost dentro de um worker NÃO é o alvo.
RabbitMQ: http://localhost:15672 (sentinela / local-dev-only; credenciais somente de laboratório).
Alvo: http://localhost:8081/saude.

## Implantação obrigatória no Docker Swarm
Pare o Compose para liberar as portas. Use nó único local, rede confiável e firewall; portas do Swarm não ficam restritas ao loopback.
```powershell
docker compose down
docker build -t sentinela:local .
docker swarm init
docker stack deploy --resolve-image never -c docker-stack.yml sentinela
docker stack services sentinela
```
Se o Swarm já estiver ativo, não execute init novamente. Aguarde serviços com 1/1 réplicas, verifique logs e painel. A imagem local pressupõe nó único.

## Demonstração
1. Cadastre dois serviços apontando para http://teste:8080/saude (nomes diferentes). Espere NO_AR.
2. Observe http://localhost:8080/api/servicos/metricas: tarefasPlanejadas A/B, timeouts, reatribuicoes e resultadosAceitos.
3. Execute curl.exe -X POST http://localhost:8081/derrubar; espere FORA_DO_AR. Restaure com curl.exe -X POST http://localhost:8081/restaurar.
4. Execute docker service scale sentinela_worker-a=0. Espere timeout e reatribuição ao worker B. Confira métricas e retorno a NO_AR.
5. Restaure docker service scale sentinela_worker-a=1.
6. Encerre com docker stack rm sentinela.

## Desenvolvimento pelo IntelliJ
Importe pom.xml, SDK 21, execute Maven clean verify. Suba somente docker compose up -d rabbitmq. Crie quatro configurações Application com main br.edu.ifg.sentinela.SentinelaApplication e argumentos:
- coordenador: --spring.profiles.active=coordenador
- worker A: --spring.profiles.active=sentinela --sentinela.id=A
- worker B: --spring.profiles.active=sentinela --sentinela.id=B
- teste: --spring.profiles.active=teste --server.port=8081
Nesse modo, cadastre http://localhost:8081/saude em vez de http://teste:8080/saude. Não misture processos locais e containers nas mesmas portas.

## Limitações
Cadastro/estado em memória; sem alta disponibilidade do coordenador ou broker; sem quórum ou heartbeat. FORA_DO_AR significa falha observada de HTTP/rede pelo worker; SUSPEITO significa ausência de resultado válido. Intervalo de 5 s é mínimo entre despachos, não garantia de periodicidade sob carga. Cada worker recebe no máximo uma tarefa válida por vez; execuções antigas podem terminar após timeout e são descartadas. Sem autenticação; use apenas serviços autorizados em laboratório isolado. A reatribuição não garante execução exatamente uma vez. O grupo deve entender, revisar e validar os algoritmos, registrar resultados reais e alinhar mudança de proposta com professor.

## Documentação
[Arquitetura](docs/arquitetura.md) · [UML](docs/diagrama-classes.md) · [Plano e testes](docs/roadmap.md) · [Requisições](requisicoes.http)
