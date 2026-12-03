package br.edu.ifg.sentinela.coordenador;

import br.edu.ifg.sentinela.messaging.RabbitMQConfig;
import br.edu.ifg.sentinela.messaging.dto.ResultadoVerificacao;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.time.Instant;

@Component
@Profile("coordenador")
public class ConsumidorResultados {
    private final Coordenador coordenador;
    private final ObjectMapper json;

    public ConsumidorResultados(Coordenador coordenador, ObjectMapper json) {
        this.coordenador = coordenador;
        this.json = json;
    }

    @RabbitListener(queues = RabbitMQConfig.RESULTADOS)
    public void receber(String mensagem) throws Exception {
        var resultado = json.readValue(mensagem, ResultadoVerificacao.class);
        // ACK automático após o método terminar; duplicados são descartados.
        coordenador.aceitarResultado(resultado, Instant.now());
    }
}
