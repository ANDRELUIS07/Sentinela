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
    // LinkedHashMap mantém a ordem de cadastro e permite busca por UUID.
    private final Map<UUID, ServicoMonitorado> servicos = new LinkedHashMap<>();
    // Próximo instante elegível para monitoramento; HashMap basta para consulta por chave.
    private final Map<UUID, Instant> proxima = new HashMap<>();
    // Tarefa vigente por serviço, incluindo prazo e número de tentativa.
    private final Map<UUID, Pendente> pendentes = new HashMap<>();
    // Guarda o worker da tentativa expirada, para excluí-lo na reatribuição.
    private final Map<UUID, String> repetir = new HashMap<>();
    // Composição: delega a escolha circular a uma classe especializada.
    private final RoundRobin balanceador = new RoundRobin();
    // Contadores de planejamento, não de publicação confirmada.
    private final Map<String, Long> envios = new LinkedHashMap<>(Map.of("A", 0L, "B", 0L));
    // Contadores cumulativos durante a vida do processo; não são persistidos.
    private long timeouts, reatribuicoes, resultadosAceitos;

    // Cada serviço tem no máximo uma tarefa válida em andamento.
    private record Pendente(TarefaVerificacao tarefa, int tentativa) {}

    /** Valida nome/URI e cria registro imutável inicialmente SUSPEITO.
     * @param nome rótulo do serviço
     * @param urlSaude URL HTTP(S) de laboratório autorizada
     * @return registro recém-criado
     * @throws IllegalArgumentException quando os dados são inválidos
     */
    public synchronized ServicoMonitorado cadastrarServico(String nome, String urlSaude) {
        if (nome == null || nome.isBlank() || urlSaude == null || urlSaude.isBlank())
            throw new IllegalArgumentException("Nome e URL são obrigatórios.");
        // URI valida sintaxe, não autorização de destino; API restrita ao laboratório.
        URI uri = URI.create(urlSaude.trim());
        if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null || uri.getUserInfo() != null)
            throw new IllegalArgumentException("URL HTTP ou HTTPS inválida.");
        // UUID evita depender de nomes únicos; -1 distingue latência não medida de zero.
        var s = new ServicoMonitorado(UUID.randomUUID(), nome.trim(), uri.toString(),
                EstadoServico.SUSPEITO, -1L);
        servicos.put(s.id(), s);
        proxima.put(s.id(), Instant.EPOCH); // primeira verificação imediatamente elegível
        return s;
    }

    /** Retorna cópia não modificável, sem expor a coleção interna. */
    public synchronized List<ServicoMonitorado> listarServicos() {
        return List.copyOf(servicos.values());
    }

    /** Busca por UUID; Optional representa ausência sem devolver null ao cliente. */
    public synchronized Optional<ServicoMonitorado> buscarServico(UUID id) {
        return Optional.ofNullable(servicos.get(id));
    }

    /** Remove serviço e controles relacionados; resultados já em trânsito serão ignorados. */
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
        // 1. Identifica os IDs expirados antes de modificar o mapa (evita alteração durante iteração).
        var expirados = pendentes.entrySet().stream()
                .filter(e -> !agora.isBefore(e.getValue().tarefa().prazo()))
                .map(Map.Entry::getKey).toList();
        for (UUID id : expirados) {
            Pendente p = pendentes.remove(id);
            timeouts++;
            atualizar(id, EstadoServico.SUSPEITO, -1L);
            // Só uma reatribuição imediata; após a segunda falha, aguarda novo ciclo.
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
        // 2. Prioriza reatribuições e depois o serviço há mais tempo elegível.
        // Não agenda serviço com tarefa pendente nem antes de seu próximo horário.
        var elegiveis = servicos.keySet().stream()
                .filter(id -> !pendentes.containsKey(id) && !proxima.get(id).isAfter(agora))
                .sorted(Comparator.comparing((UUID id) -> !repetir.containsKey(id))
                        .thenComparing(proxima::get))
                .toList();
        List<TarefaVerificacao> tarefas = new ArrayList<>();
        // 3. Seleciona destino e reserva o slot antes de liberar o bloqueio.
        for (UUID id : elegiveis) {
            String anterior = repetir.get(id);
            // Uma reatribuição deve ir obrigatoriamente ao outro worker.
            Set<String> candidatos = new HashSet<>(livres);
            if (anterior != null) candidatos.remove(anterior);
            var escolhido = balanceador.escolher(candidatos);
            if (escolhido.isEmpty()) continue;
            String worker = escolhido.get();
            // Novos IDs distinguem tentativas; prazo de 8 s permite HTTP e trânsito da mensagem.
            var tarefa = new TarefaVerificacao(UUID.randomUUID(), UUID.randomUUID(), id,
                    worker, servicos.get(id).urlSaude(), agora.plusSeconds(8));
            pendentes.put(id, new Pendente(tarefa, anterior == null ? 1 : 2));
            if (anterior != null) reatribuicoes++;
            repetir.remove(id);
            // Intervalo mínimo de 5 s entre despachos; sob carga pode ser maior.
            proxima.put(id, agora.plusSeconds(5));
            livres.remove(worker);
            envios.merge(worker, 1L, Long::sum);
            tarefas.add(tarefa);
        }
        return tarefas;
    }

    /**
     * Só aceita o resultado da tentativa atual: duplicados e atrasados são ignorados.
     * @param r resultado recebido do RabbitMQ
     * @param agora instante local de recebimento, usado para validar prazo
     * @return true se o estado foi atualizado, false se resultado obsoleto/incompatível
     */
    public synchronized boolean aceitarResultado(ResultadoVerificacao r, Instant agora) {
        Pendente p = pendentes.get(r.servicoId());
        if (p == null) return false;
        var t = p.tarefa();
        if (!t.id().equals(r.tarefaId()) || !t.rodadaId().equals(r.rodadaId())
                || !t.sentinelaId().equals(r.sentinelaId()) || !agora.isBefore(t.prazo()))
            return false;
        // Falha observada pelo worker é diferente de ausência de resultado (SUSPEITO).
        atualizar(r.servicoId(), r.sucesso() ? EstadoServico.NO_AR : EstadoServico.FORA_DO_AR,
                r.latencia());
        pendentes.remove(r.servicoId());
        resultadosAceitos++;
        return true;
    }

    /** Record é imutável: substitui o registro preservando identidade e URL. */
    private void atualizar(UUID id, EstadoServico estado, long latencia) {
        var s = servicos.get(id);
        if (s != null)
            servicos.put(id, new ServicoMonitorado(id, s.nome(), s.urlSaude(), estado, latencia));
    }

    /** Fotografia dos indicadores; Map.copyOf impede alteração externa dos contadores. */
    public synchronized Map<String, Object> metricas() {
        return Map.of("tarefasPlanejadas", Map.copyOf(envios), "timeouts", timeouts,
                "reatribuicoes", reatribuicoes, "resultadosAceitos", resultadosAceitos,
                "pendentes", pendentes.size());
    }
}
