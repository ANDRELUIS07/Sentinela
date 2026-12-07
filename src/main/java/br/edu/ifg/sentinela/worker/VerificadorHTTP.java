package br.edu.ifg.sentinela.worker;

import br.edu.ifg.sentinela.messaging.dto.*;
import java.net.URI;
import java.net.http.*;
import java.time.*;

/** Executa apenas a verificação HTTP; não conhece filas nem cadastro.
 * Usa HttpClient da biblioteca padrão para evitar dependências extras.
 * O critério do MVP é HTTP 200; outros códigos ou falhas de rede indicam insucesso.
 */
public class VerificadorHTTP {
    // Cliente reutilizável; timeout de conexão evita espera ilimitada.
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2)).build();

    /** Executa GET com limite de 2 s e devolve resultado correlacionado à tarefa.
     * @param t tarefa com URL, IDs e destino
     * @return observação HTTP com duração em ms
     */
    public ResultadoVerificacao verificar(TarefaVerificacao t) {
        // Relógio monotônico para duração; não depende de ajustes do relógio civil.
        long inicio = System.nanoTime();
        boolean ok = false;
        try {
            var req = HttpRequest.newBuilder(URI.create(t.url()))
                    .timeout(Duration.ofSeconds(2)).GET().build();
            // Descarta corpo: só o status HTTP interessa ao monitoramento.
            ok = client.send(req, HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
        } catch (InterruptedException e) {
            // Preserva o sinal de interrupção; não confunde cancelamento com falha do alvo.
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Verificação interrompida", e);
        } catch (java.io.IOException | IllegalArgumentException e) {
            // Falha HTTP/rede observada pelo worker, não falha do próprio worker.
            ok = false;
        }
        // Converte nanossegundos em milissegundos; Instant registra o horário civil.
        long latencia = (System.nanoTime() - inicio) / 1_000_000;
        return new ResultadoVerificacao(t.id(), t.rodadaId(), t.servicoId(),
                t.sentinelaId(), ok, latencia, Instant.now());
    }
}
