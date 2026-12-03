package br.edu.ifg.sentinela.coordenador;

import br.edu.ifg.sentinela.model.*;
import br.edu.ifg.sentinela.messaging.dto.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import java.net.URI;
import java.time.Instant;
import java.util.*;

/**
 * Mantém o cadastro e controla as tarefas em andamento.
 * synchronized protege decisões que alteram vários mapas de uma só vez.
 * Nenhuma operação de rede é executada dentro destes métodos.
 */
@Service
@Profile("coordenador")
public class Coordenador {
    private final Map<UUID, ServicoMonitorado> servicos = new LinkedHashMap<>();
    private final Map<UUID, Instant> proxima = new HashMap<>();
    private final Map<UUID, Pendente> pendentes = new HashMap<>();
    private final Map<UUID, String> repetir = new HashMap<>();
    private final RoundRobin balanceador = new RoundRobin();
    private final Map<String, Long> envios = new LinkedHashMap<>(Map.of("A", 0L, "B", 0L));
    private long timeouts, reatribuicoes, resultadosAceitos;

    // Cada serviço tem no máximo uma tarefa válida em andamento.
    private record Pendente(TarefaVerificacao tarefa, int tentativa) {}

    public synchronized ServicoMonitorado cadastrarServico(String nome, String urlSaude) {
        if (nome == null || nome.isBlank() || urlSaude == null || urlSaude.isBlank())
            throw new IllegalArgumentException("Nome e URL são obrigatórios.");
        URI uri = URI.create(urlSaude.trim());
        if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null || uri.getUserInfo() != null)
            throw new IllegalArgumentException("URL HTTP ou HTTPS inválida.");
        var s = new ServicoMonitorado(UUID.randomUUID(), nome.trim(), uri.toString(),
                EstadoServico.SUSPEITO, -1L);
        servicos.put(s.id(), s);
        proxima.put(s.id(), Instant.EPOCH); // primeira verificação imediatamente elegível
        return s;
    }

    public synchronized List<ServicoMonitorado> listarServicos() {
        return List.copyOf(servicos.values());
    }

    public synchronized Optional<ServicoMonitorado> buscarServico(UUID id) {
        return Optional.ofNullable(servicos.get(id));
    }

    public synchronized boolean removerServico(UUID id) {
        pendentes.remove(id);
        repetir.remove(id);
        proxima.remove(id);
        return servicos.remove(id) != null;
    }

    /**
     * Algoritmo próprio de tolerância a falhas:
     * prazo expirado -> SUSPEITO -> uma tentativa no outro worker.
     * Se ambas falharem, aguarda o próximo ciclo. Não confunde ausência de
     * resposta do worker com HTTP 503 do serviço monitorado.
     */
    public synchronized List<TarefaVerificacao> planejar(Instant agora) {
        var expirados = pendentes.entrySet().stream()
                .filter(e -> !agora.isBefore(e.getValue().tarefa().prazo()))
                .map(Map.Entry::getKey).toList();
        for (UUID id : expirados) {
            Pendente p = pendentes.remove(id);
            timeouts++;
            atualizar(id, EstadoServico.SUSPEITO, -1L);
            if (p.tentativa() == 1) {
                repetir.put(id, p.tarefa().sentinelaId());
                proxima.put(id, agora);
            } else {
                repetir.remove(id);
                proxima.put(id, agora.plusSeconds(5));
            }
        }

        // Limita a carga: um trabalho em andamento por worker.
        Set<String> livres = new HashSet<>(List.of("A", "B"));
        pendentes.values().forEach(p -> livres.remove(p.tarefa().sentinelaId()));
        var elegiveis = servicos.keySet().stream()
                .filter(id -> !pendentes.containsKey(id) && !proxima.get(id).isAfter(agora))
                .sorted(Comparator.comparing((UUID id) -> !repetir.containsKey(id))
                        .thenComparing(proxima::get))
                .toList();
        List<TarefaVerificacao> tarefas = new ArrayList<>();
        for (UUID id : elegiveis) {
            String anterior = repetir.get(id);
            // Uma reatribuição deve ir obrigatoriamente ao outro worker.
            Set<String> candidatos = new HashSet<>(livres);
            if (anterior != null) candidatos.remove(anterior);
            var escolhido = balanceador.escolher(candidatos);
            if (escolhido.isEmpty()) continue;
            String worker = escolhido.get();
            var tarefa = new TarefaVerificacao(UUID.randomUUID(), UUID.randomUUID(), id,
                    worker, servicos.get(id).urlSaude(), agora.plusSeconds(8));
            pendentes.put(id, new Pendente(tarefa, anterior == null ? 1 : 2));
            if (anterior != null) reatribuicoes++;
            repetir.remove(id);
            proxima.put(id, agora.plusSeconds(5));
            livres.remove(worker);
            envios.merge(worker, 1L, Long::sum);
            tarefas.add(tarefa);
        }
        return tarefas;
    }

    /** Só aceita o resultado da tentativa atual: duplicados e atrasados são ignorados. */
    public synchronized boolean aceitarResultado(ResultadoVerificacao r, Instant agora) {
        Pendente p = pendentes.get(r.servicoId());
        if (p == null) return false;
        var t = p.tarefa();
        if (!t.id().equals(r.tarefaId()) || !t.rodadaId().equals(r.rodadaId())
                || !t.sentinelaId().equals(r.sentinelaId()) || !agora.isBefore(t.prazo()))
            return false;
        atualizar(r.servicoId(), r.sucesso() ? EstadoServico.NO_AR : EstadoServico.FORA_DO_AR,
                r.latencia());
        pendentes.remove(r.servicoId());
        resultadosAceitos++;
        return true;
    }

    private void atualizar(UUID id, EstadoServico estado, long latencia) {
        var s = servicos.get(id);
        if (s != null)
            servicos.put(id, new ServicoMonitorado(id, s.nome(), s.urlSaude(), estado, latencia));
    }

    public synchronized Map<String, Object> metricas() {
        return Map.of("tarefasPlanejadas", Map.copyOf(envios), "timeouts", timeouts,
                "reatribuicoes", reatribuicoes, "resultadosAceitos", resultadosAceitos,
                "pendentes", pendentes.size());
    }
}
