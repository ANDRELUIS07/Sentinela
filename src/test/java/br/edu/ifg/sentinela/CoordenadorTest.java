package br.edu.ifg.sentinela;

import br.edu.ifg.sentinela.coordenador.Coordenador;
import br.edu.ifg.sentinela.model.EstadoServico;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CoordenadorTest {
    @Test
    void cadastraEConsultaServico() {
        var c = new Coordenador();
        var s = c.cadastrarServico("Teste", "http://localhost:8081/saude");
        assertNotNull(s.id());
        assertEquals(EstadoServico.SUSPEITO, s.estado());
        assertEquals(-1L, s.ultimaLatencia());
        assertEquals(1, c.listarServicos().size());
        assertEquals(s, c.buscarServico(s.id()).orElseThrow());
    }

    @Test
    void rejeitaUrlInvalida() {
        var c = new Coordenador();
        assertThrows(IllegalArgumentException.class, () -> c.cadastrarServico("Teste", "ftp://localhost"));
        assertTrue(c.listarServicos().isEmpty());
    }

    @Test
    void idInexistente() {
        assertTrue(new Coordenador().buscarServico(UUID.randomUUID()).isEmpty());
    }
}
