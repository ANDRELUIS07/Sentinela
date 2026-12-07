package br.edu.ifg.sentinela.coordenador;

import br.edu.ifg.sentinela.messaging.*;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.Instant;

/**
 * Adaptador de tempo: dispara o planejamento e publica tarefas fora do bloqueio do coordenador.
 * @Component registra o objeto no Spring; @Profile limita a execução ao coordenador.
 * A regra dos 5 s reside no coordenador, não no agendador.
 */
@Component
@Profile("coordenador")
public class AgendadorVerificacao {
    private static final Logger log = LoggerFactory.getLogger(AgendadorVerificacao.class);
    private final Coordenador coordenador;
    private final Publicador publicador;

    /** Recebe a regra de negócio e o adaptador de comunicação por injeção de dependência. */
    public AgendadorVerificacao(Coordenador coordenador, Publicador publicador) {
        this.coordenador = coordenador;
        this.publicador = publicador;
    }

    /** fixedDelay espera 1 s após o fim da execução anterior, evitando ciclos sobrepostos deste método. */
    @Scheduled(fixedDelay = 1000)
    public void enviarTarefas() {
        for (var tarefa : coordenador.planejar(Instant.now())) {
            try {
                // A escolha do destino já foi feita em Java; a fila é específica do worker.
                publicador.enviar(RabbitMQConfig.TAREFAS + tarefa.sentinelaId(), tarefa);
                log.info("Tarefa {} enviada ao worker {}", tarefa.id(), tarefa.sentinelaId());
            } catch (Exception e) {
                // Não sabemos se a publicação chegou. O prazo e o ID permitem
                // reatribuir sem aceitar resultados antigos ou duplicados.
                log.warn("Falha ao publicar {}; aguardando timeout", tarefa.id(), e);
            }
        }
    }
}
