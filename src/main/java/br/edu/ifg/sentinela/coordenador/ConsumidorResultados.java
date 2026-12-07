package br.edu.ifg.sentinela.coordenador;

import br.edu.ifg.sentinela.messaging.RabbitMQConfig;
import br.edu.ifg.sentinela.messaging.dto.ResultadoVerificacao;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.time.Instant;

/** Adaptador de entrada AMQP: converte JSON e encaminha o resultado à regra de negócio.
 * @RabbitListener registra um consumidor gerenciado pelo Spring, sem polling manual.
 */
@Component
@Profile("coordenador")
public class ConsumidorResultados {
    private final Coordenador coordenador;
    private final ObjectMapper json;

    /** Injeta o coordenador e o ObjectMapper configurado pelo Spring Boot. */
    public ConsumidorResultados(Coordenador coordenador, ObjectMapper json) {
        this.coordenador = coordenador;
        this.json = json;
    }

    /** Recebe texto JSON, desserializa o record e usa o horário local para validar o prazo. */
    @RabbitListener(queues = RabbitMQConfig.RESULTADOS)
    public void receber(String mensagem) throws Exception {
        var resultado = json.readValue(mensagem, ResultadoVerificacao.class);
        // ACK automático após o método terminar; duplicados são descartados.
        coordenador.aceitarResultado(resultado, Instant.now());
    }
}
