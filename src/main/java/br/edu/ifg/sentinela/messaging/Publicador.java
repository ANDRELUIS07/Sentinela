package br.edu.ifg.sentinela.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Centraliza serialização JSON e publicação confirmada no RabbitMQ.
 * Reutilizado por coordenador e workers, evitando duplicar código de infraestrutura.
 * Confirmação do broker não garante que o consumidor tenha processado a mensagem.
 */
@Component
@Profile({"coordenador", "sentinela"})
public class Publicador {
    private final RabbitTemplate rabbit;
    private final ObjectMapper json;

    /** Injeta RabbitTemplate para AMQP e ObjectMapper para transformar objetos em JSON. */
    public Publicador(RabbitTemplate rabbit, ObjectMapper json) {
        this.rabbit = rabbit;
        this.json = json;
    }

    /** Publica na fila indicada e aguarda confirmação por até 2 s.
     * @param fila routing key da exchange padrão
     * @param dados objeto a serializar em JSON
     * @throws Exception se houver erro de serialização, conexão, confirmação ou roteamento
     */
    public void enviar(String fila, Object dados) throws Exception {
        // Identificador correlaciona a publicação à resposta assíncrona do broker.
        var confirmacao = new CorrelationData(UUID.randomUUID().toString());
        // Exchange padrão: a routing key é exatamente o nome da fila.
        rabbit.convertAndSend("", fila, json.writeValueAsString(dados), confirmacao);
        var confirm = confirmacao.getFuture().get(2, TimeUnit.SECONDS);
        // NACK ou mensagem devolvida (sem rota) indica publicação não confirmada.
        if (!confirm.isAck() || confirmacao.getReturned() != null)
            throw new IllegalStateException("Publicação não confirmada: " + fila);
    }
}
