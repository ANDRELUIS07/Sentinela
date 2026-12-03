package br.edu.ifg.sentinela.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Centraliza JSON e confirmação de publicação pelo broker. */
@Component
@Profile({"coordenador", "sentinela"})
public class Publicador {
    private final RabbitTemplate rabbit;
    private final ObjectMapper json;

    public Publicador(RabbitTemplate rabbit, ObjectMapper json) {
        this.rabbit = rabbit;
        this.json = json;
    }

    public void enviar(String fila, Object dados) throws Exception {
        var confirmacao = new CorrelationData(UUID.randomUUID().toString());
        // Exchange padrão: a routing key é exatamente o nome da fila.
        rabbit.convertAndSend("", fila, json.writeValueAsString(dados), confirmacao);
        var confirm = confirmacao.getFuture().get(2, TimeUnit.SECONDS);
        if (!confirm.isAck() || confirmacao.getReturned() != null)
            throw new IllegalStateException("Publicação não confirmada: " + fila);
    }
}
