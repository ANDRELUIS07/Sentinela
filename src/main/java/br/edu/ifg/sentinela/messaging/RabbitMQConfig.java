package br.edu.ifg.sentinela.messaging;

import org.springframework.context.annotation.*;
import org.springframework.amqp.core.*;

// Filas separadas garantem que o algoritmo Java escolha o destino, não o broker.
@Configuration
@Profile({"coordenador", "sentinela"})
public class RabbitMQConfig {
    public static final String TAREFAS = "sentinela.tarefas.";
    public static final String RESULTADOS = "sentinela.resultados";

    // TTL impede acúmulo indefinido de tarefas de um worker desligado.
    @Bean
    Queue tarefasA() { return QueueBuilder.durable(TAREFAS + "A").ttl(8000).build(); }
    @Bean
    Queue tarefasB() { return QueueBuilder.durable(TAREFAS + "B").ttl(8000).build(); }
    @Bean
    Queue resultados() { return QueueBuilder.durable(RESULTADOS).build(); }
}
