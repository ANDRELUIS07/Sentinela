package br.edu.ifg.sentinela.coordenador;

import br.edu.ifg.sentinela.messaging.*;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.Instant;

/** Dispara o planejamento a cada segundo; cada serviço tem intervalo mínimo de 5 s. */
@Component
@Profile("coordenador")
public class AgendadorVerificacao {
    private static final Logger log = LoggerFactory.getLogger(AgendadorVerificacao.class);
    private final Coordenador coordenador;
    private final Publicador publicador;

    public AgendadorVerificacao(Coordenador coordenador, Publicador publicador) {
        this.coordenador = coordenador;
        this.publicador = publicador;
    }

    @Scheduled(fixedDelay = 1000)
    public void enviarTarefas() {
        for (var tarefa : coordenador.planejar(Instant.now())) {
            try {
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
