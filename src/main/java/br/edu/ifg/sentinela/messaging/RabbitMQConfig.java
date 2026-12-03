package br.edu.ifg.sentinela.messaging;

import org.springframework.context.annotation.*;
import org.springframework.amqp.core.*;

// Topologia do MVP: um único worker, portanto uma fila de tarefas basta.
// Filas duráveis sobrevivem ao reinício do broker quando seu volume é preservado.
@Configuration
@Profile({"coordenador", "sentinela"})
public class RabbitMQConfig {
    public static final String TAREFAS = "sentinela.tarefas";
    public static final String RESULTADOS = "sentinela.resultados";

    // A exchange padrão do RabbitMQ encaminha mensagens pelo nome da fila.
    @Bean
    Queue tarefas() { return new Queue(TAREFAS, true); }

    @Bean
    Queue resultados() { return new Queue(RESULTADOS, true); }

    // Próxima etapa: conversão JSON, publicação confirmada e consumo com ACK.
}
