package br.edu.ifg.sentinela.worker;

import br.edu.ifg.sentinela.messaging.*;
import br.edu.ifg.sentinela.messaging.dto.TarefaVerificacao;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.time.Instant;

/** Uma implementação de sentinela, executada em duas instâncias A e B. */
@Component
@Profile("sentinela")
public class WorkerSentinela {
    private final Publicador publicador;
    private final ObjectMapper json;
    private final VerificadorHTTP verificador = new VerificadorHTTP();
    private final String id;

    public WorkerSentinela(Publicador publicador, ObjectMapper json,
                           @Value("${sentinela.id:A}") String id) {
        if (!id.equals("A") && !id.equals("B")) throw new IllegalArgumentException("Worker A ou B");
        this.publicador = publicador;
        this.json = json;
        this.id = id;
    }

    @RabbitListener(queues = "sentinela.tarefas.${sentinela.id:A}")
    public void receber(String mensagem) throws Exception {
        var tarefa = json.readValue(mensagem, TarefaVerificacao.class);
        // Tarefa antiga ou destinada a outro worker: não executar.
        if (!id.equals(tarefa.sentinelaId()) || !Instant.now().isBefore(tarefa.prazo())) return;
        var resultado = verificador.verificar(tarefa);
        if (!Instant.now().isBefore(tarefa.prazo())) return;
        // O ACK da tarefa só acontece depois de confirmar o resultado no broker.
        publicador.enviar(RabbitMQConfig.RESULTADOS, resultado);
    }
}
