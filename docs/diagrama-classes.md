# Diagrama de classes

```mermaid
classDiagram
class Coordenador {
 -Map servicos
 -Map pendentes
 -Map repetir
 -Map proxima
 +cadastrarServico(nome,urlSaude)
 +listarServicos()
 +buscarServico(id)
 +removerServico(id)
 +planejar(agora)
 +aceitarResultado(resultado,agora)
 +metricas()
}
class RoundRobin {
 -int proximo
 +escolher(livres)
}
class MonitoramentoController {
 +cadastrar(dados)
 +listar()
 +consultar(id)
 +remover(id)
 +metricas()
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
class CadastroServicoRequest
class AgendadorVerificacao {
 +enviarTarefas()
}
class Publicador {
 +enviar(fila,dados)
}
class RabbitMQConfig {
 +tarefasA()
 +tarefasB()
 +resultados()
}
class ConsumidorResultados {
 +receber(mensagem)
}
class WorkerSentinela {
 +receber(mensagem)
}
class VerificadorHTTP {
 +verificar(tarefa)
}
class TarefaVerificacao {
 +UUID id
 +UUID rodadaId
 +UUID servicoId
 +String sentinelaId
 +String url
 +Instant prazo
}
class ResultadoVerificacao {
 +UUID tarefaId
 +UUID rodadaId
 +UUID servicoId
 +String sentinelaId
 +boolean sucesso
 +long latencia
 +Instant horario
}
MonitoramentoController --> Coordenador
MonitoramentoController ..> CadastroServicoRequest
Coordenador --> RoundRobin
Coordenador --> ServicoMonitorado
ServicoMonitorado --> EstadoServico
Coordenador ..> TarefaVerificacao
Coordenador ..> ResultadoVerificacao
AgendadorVerificacao --> Coordenador
AgendadorVerificacao --> Publicador
ConsumidorResultados --> Coordenador
WorkerSentinela --> VerificadorHTTP
WorkerSentinela --> Publicador
WorkerSentinela ..> TarefaVerificacao
WorkerSentinela ..> ResultadoVerificacao
Publicador ..> RabbitMQConfig
```

Coordenador concentra regras e estado. Agendador dispara tarefas e ConsumidorResultados recebe respostas. Publicador centraliza serialização e confirmação RabbitMQ. WorkerSentinela executa a mesma lógica em A/B. VerificadorHTTP não conhece mensageria. ServicoTesteController, isolado pelo perfil teste, simula falha e recuperação. DTOs são records imutáveis. As dependências de rede ficam fora do bloqueio synchronized do coordenador.
