package br.edu.ifg.sentinela;

import br.edu.ifg.sentinela.coordenador.*;
import br.edu.ifg.sentinela.messaging.dto.*;
import br.edu.ifg.sentinela.model.EstadoServico;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Testes unitários determinísticos: exercitam regras sem Spring, Docker ou RabbitMQ. */
class CoordenadorTest {
    private static final Instant AGORA = Instant.parse("2026-01-01T12:00:00Z");

    // O relógio é fornecido ao algoritmo: os testes não precisam de Thread.sleep.
    /** Verifica ciclo de vida do cadastro e estado inicial sem medição. */
    @Test
    void cadastraConsultaRemove() {
        var c = new Coordenador();
        var s = c.cadastrarServico("Teste", "http://teste:8080/saude");
        assertEquals(EstadoServico.SUSPEITO, s.estado());
        assertEquals(-1L, s.ultimaLatencia());
        assertEquals(s, c.buscarServico(s.id()).orElseThrow());
        assertTrue(c.removerServico(s.id()));
        assertFalse(c.removerServico(s.id()));
        assertTrue(c.listarServicos().isEmpty());
    }

    /** Garante que protocolos fora de HTTP(S) não sejam aceitos. */
    @Test
    void rejeitaUrlInvalida() {
        var c = new Coordenador();
        assertThrows(IllegalArgumentException.class, () -> c.cadastrarServico("Teste", "ftp://localhost"));
    }

    /** Exercita alternância, exclusão de ocupado e ausência de candidatos. */
    @Test
    void roundRobinAlternaEPulaOcupado() {
        var rr = new RoundRobin();
        var ambos = Set.of("A", "B");
        assertEquals("A", rr.escolher(ambos).orElseThrow());
        assertEquals("B", rr.escolher(ambos).orElseThrow());
        assertEquals("B", rr.escolher(Set.of("B")).orElseThrow());
        assertTrue(rr.escolher(Set.of()).isEmpty());
    }

    /** Três serviços para dois slots: o terceiro aguarda um novo ciclo. */
    @Test
    void limitaUmaTarefaPorWorker() {
        var c = new Coordenador();
        for (int i = 0; i < 3; i++) c.cadastrarServico("S" + i, "http://teste:8080/saude");
        var tarefas = c.planejar(AGORA);
        assertEquals(2, tarefas.size());
        assertEquals(Set.of("A", "B"), Set.of(tarefas.get(0).sentinelaId(), tarefas.get(1).sentinelaId()));
        assertTrue(c.planejar(AGORA.plusSeconds(1)).isEmpty());
    }

    /** Avança o relógio artificialmente, verifica outro destino e rejeita duplicados. */
    @Test
    void timeoutReatribuiEIgnoraResultadoAntigo() {
        var c = new Coordenador();
        var s = c.cadastrarServico("Teste", "http://teste:8080/saude");
        var original = c.planejar(AGORA).getFirst();
        var nova = c.planejar(AGORA.plusSeconds(8)).getFirst();
        assertNotEquals(original.id(), nova.id());
        assertNotEquals(original.sentinelaId(), nova.sentinelaId());
        assertEquals(EstadoServico.SUSPEITO, c.buscarServico(s.id()).orElseThrow().estado());
        assertFalse(c.aceitarResultado(resultado(original, true), AGORA.plusSeconds(9)));
        assertTrue(c.aceitarResultado(resultado(nova, true), AGORA.plusSeconds(9)));
        assertFalse(c.aceitarResultado(resultado(nova, false), AGORA.plusSeconds(10)));
        assertEquals(EstadoServico.NO_AR, c.buscarServico(s.id()).orElseThrow().estado());
        assertEquals(1L, c.metricas().get("reatribuicoes"));
    }

    /** Após duas expirações, aguarda cinco segundos e mantém o estado SUSPEITO. */
    @Test
    void duasFalhasDeWorkerNaoProvamQuedaDoAlvo() {
        var c = new Coordenador();
        var s = c.cadastrarServico("Teste", "http://teste:8080/saude");
        c.planejar(AGORA);
        c.planejar(AGORA.plusSeconds(8));
        assertTrue(c.planejar(AGORA.plusSeconds(16)).isEmpty());
        assertEquals(EstadoServico.SUSPEITO, c.buscarServico(s.id()).orElseThrow().estado());
        assertEquals(2L, c.metricas().get("timeouts"));
        assertEquals(1, c.planejar(AGORA.plusSeconds(21)).size());
    }

    /** Resposta negativa muda estado para FORA_DO_AR; novo sucesso restaura NO_AR. */
    @Test
    void quedaERecuperacaoDoServico() {
        var c = new Coordenador();
        var s = c.cadastrarServico("Teste", "http://teste:8080/saude");
        var t = c.planejar(AGORA).getFirst();
        assertTrue(c.aceitarResultado(resultado(t, false), AGORA.plusSeconds(1)));
        assertEquals(EstadoServico.FORA_DO_AR, c.buscarServico(s.id()).orElseThrow().estado());
        var nova = c.planejar(AGORA.plusSeconds(5)).getFirst();
        assertTrue(c.aceitarResultado(resultado(nova, true), AGORA.plusSeconds(6)));
        assertEquals(EstadoServico.NO_AR, c.buscarServico(s.id()).orElseThrow().estado());
    }

    /** Fábrica de resultados sintéticos, preservando os identificadores da tarefa. */
    private ResultadoVerificacao resultado(TarefaVerificacao t, boolean sucesso) {
        return new ResultadoVerificacao(t.id(), t.rodadaId(), t.servicoId(),
                t.sentinelaId(), sucesso, 20, AGORA);
    }
}
