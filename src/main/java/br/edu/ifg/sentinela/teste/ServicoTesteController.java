package br.edu.ifg.sentinela.teste;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.concurrent.atomic.AtomicBoolean;
/** Simulador controlado de disponibilidade, isolado no perfil teste.
 * Permite reproduzir falha HTTP e recuperação sem depender de sistemas externos.
 */
@RestController
@Profile("teste")
public class ServicoTesteController {
    // AtomicBoolean permite compartilhar o estado entre threads HTTP.
    private final AtomicBoolean ativo = new AtomicBoolean(true);
    /** Retorna HTTP 200 ou 503 conforme o estado simulado. */
    @GetMapping("/saude")
    public ResponseEntity<String> saude() {
        return ResponseEntity.status(ativo.get() ? 200 : 503)
                .body(ativo.get() ? "OK" : "INDISPONIVEL");
    }
    /** Simula indisponibilidade sem desligar o processo. */
    @PostMapping("/derrubar")
    public void derrubar() { ativo.set(false); }
    /** Restaura a resposta saudável para a próxima verificação. */
    @PostMapping("/restaurar")
    public void restaurar() { ativo.set(true); }
}
