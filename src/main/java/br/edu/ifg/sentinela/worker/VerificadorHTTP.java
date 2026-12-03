package br.edu.ifg.sentinela.worker;

import br.edu.ifg.sentinela.messaging.dto.*;
import java.net.URI;
import java.net.http.*;
import java.time.*;

/** Executa apenas a verificação HTTP; não conhece filas nem cadastro. */
public class VerificadorHTTP {
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2)).build();

    public ResultadoVerificacao verificar(TarefaVerificacao t) {
        long inicio = System.nanoTime();
        boolean ok = false;
        try {
            var req = HttpRequest.newBuilder(URI.create(t.url()))
                    .timeout(Duration.ofSeconds(2)).GET().build();
            ok = client.send(req, HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Verificação interrompida", e);
        } catch (java.io.IOException | IllegalArgumentException e) {
            // Falha HTTP/rede observada pelo worker, não falha do próprio worker.
            ok = false;
        }
        long latencia = (System.nanoTime() - inicio) / 1_000_000;
        return new ResultadoVerificacao(t.id(), t.rodadaId(), t.servicoId(),
                t.sentinelaId(), ok, latencia, Instant.now());
    }
}
