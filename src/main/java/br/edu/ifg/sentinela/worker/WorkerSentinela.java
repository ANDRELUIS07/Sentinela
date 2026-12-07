package br.edu.ifg.sentinela.worker;

import br.edu.ifg.sentinela.messaging.*;
import br.edu.ifg.sentinela.messaging.dto.TarefaVerificacao;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.time.Instant;

/** Uma implementação de sentinela, executada em dois processos A e B.
 * @Component registra o consumidor; @Profile impede sua execução no coordenador.
 * Cada instância consome sua fila exclusiva para respeitar o balanceamento em Java.
 */
@Component
@Profile("sentinela")
public class WorkerSentinela {
    private final Publicador publicador;
    private final ObjectMapper json;
    // Reutiliza o cliente HTTP por meio do verificador; não cria um por mensagem.
    private final VerificadorHTTP verificador = new VerificadorHTTP();
    private final String id;

    /** @Value obtém o ID da configuração (A por padrão); dependências são injetadas. */
    public WorkerSentinela(Publicador publicador, ObjectMapper json,
                           @Value("${sentinela.id:A}") String id) {
        if (!id.equals("A") && !id.equals("B")) throw new IllegalArgumentException("Worker A ou B");
        this.publicador = publicador;
        this.json = json;
        this.id = id;
    }

    /** Consome JSON da fila específica, valida prazo e publica o resultado.
     * Exceções são tratadas pela infraestrutura AMQP; recuperação ocorre por timeout.
     */
    @RabbitListener(queues = "sentinela.tarefas.${sentinela.id:A}")
    public void receber(String mensagem) throws Exception {
        // Converte texto em DTO tipado para acessar os campos com segurança.
        var tarefa = json.readValue(mensagem, TarefaVerificacao.class);
        // Tarefa antiga ou destinada a outro worker: não executar.
        if (!id.equals(tarefa.sentinelaId()) || !Instant.now().isBefore(tarefa.prazo())) return;
        var resultado = verificador.verificar(tarefa);
        // Uma verificação pode terminar depois do prazo: não publicar resposta obsoleta.
        if (!Instant.now().isBefore(tarefa.prazo())) return;
        // O ACK da tarefa só acontece depois de confirmar o resultado no broker.
        publicador.enviar(RabbitMQConfig.RESULTADOS, resultado);
    }
}
