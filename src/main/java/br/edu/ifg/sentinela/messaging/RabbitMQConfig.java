package br.edu.ifg.sentinela.messaging;

import org.springframework.context.annotation.*;
import org.springframework.amqp.core.*;

/** Declara a topologia AMQP nos perfis coordenador e sentinela.
 * @Configuration contém definições @Bean, gerenciadas pelo Spring.
 * Filas separadas garantem que o Java escolha o destino, não o broker.
 * A exchange padrão usa o nome da fila como routing key.
 */
@Configuration
@Profile({"coordenador", "sentinela"})
public class RabbitMQConfig {
    // Constantes evitam divergências de nomes entre produtores e consumidores.
    public static final String TAREFAS = "sentinela.tarefas.";
    public static final String RESULTADOS = "sentinela.resultados";

    // TTL impede acúmulo indefinido de tarefas de um worker desligado.
    /** Fila durável A; TTL de 8000 ms limita tarefas antigas aguardando consumo. */
    @Bean
    Queue tarefasA() { return QueueBuilder.durable(TAREFAS + "A").ttl(8000).build(); }
    /** Fila durável B, com a mesma política de expiração. */
    @Bean
    Queue tarefasB() { return QueueBuilder.durable(TAREFAS + "B").ttl(8000).build(); }
    /** Fila compartilhada de respostas; a validação de IDs ocorre no coordenador. */
    @Bean
    Queue resultados() { return QueueBuilder.durable(RESULTADOS).build(); }
}
