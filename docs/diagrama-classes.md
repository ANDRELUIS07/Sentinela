# Diagrama de classes do MVP

```mermaid
classDiagram
class Coordenador {
 -Map servicos
 +cadastrarServico(nome,urlSaude)
 +listarServicos()
 +buscarServico(id)
}
class MonitoramentoController {
 +cadastrar(dados)
 +listar()
 +consultar(id)
}
class CadastroServicoRequest {
 +String nome
 +String urlSaude
}
class ServicoMonitorado {
 +UUID id
 +String nome
 +String urlSaude
 +EstadoServico estado
 +long ultimaLatencia
}
class EstadoServico {
 <<enumeration>>
 SUSPEITO
 NO_AR
 FORA_DO_AR
}
class VerificadorHTTP {
 +verificar(tarefa)
}
class RabbitMQConfig
class TarefaVerificacao
class ResultadoVerificacao
class WorkerSentinela
class AgendadorVerificacao
MonitoramentoController --> Coordenador
MonitoramentoController ..> CadastroServicoRequest
Coordenador --> ServicoMonitorado
ServicoMonitorado --> EstadoServico
AgendadorVerificacao --> Coordenador
AgendadorVerificacao ..> TarefaVerificacao
WorkerSentinela --> VerificadorHTTP
WorkerSentinela ..> TarefaVerificacao
WorkerSentinela ..> ResultadoVerificacao
WorkerSentinela ..> RabbitMQConfig
```

WorkerSentinela e AgendadorVerificacao são planejados. Os DTOs existentes mantêm identificadores de tarefa e rodada para rastreabilidade; não serão usados para quórum. O cadastro não executa HTTP diretamente: isso é responsabilidade do worker.
