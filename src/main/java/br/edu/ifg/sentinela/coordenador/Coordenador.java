package br.edu.ifg.sentinela.coordenador;

import br.edu.ifg.sentinela.model.EstadoServico;
import br.edu.ifg.sentinela.model.ServicoMonitorado;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Regra de negócio do coordenador. Nesta etapa, armazena o cadastro
 * em memória; não executa verificações HTTP, que serão responsabilidade do worker.
 */
@Service
@Profile("coordenador")
public class Coordenador {
    // Map permite localizar um serviço pelo UUID sem percorrer toda a coleção.
    // ConcurrentHashMap protege operações individuais de acessos concorrentes.
    private final Map<UUID, ServicoMonitorado> servicos = new ConcurrentHashMap<>();

    public ServicoMonitorado cadastrarServico(String nome, String urlSaude) {
        if (nome == null || nome.isBlank() || urlSaude == null || urlSaude.isBlank()) {
            throw new IllegalArgumentException("Nome e URL são obrigatórios.");
        }
        // Validação sintática apenas; destinos devem ser autorizados no laboratório.
        URI uri = URI.create(urlSaude.trim());
        if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Informe uma URL HTTP ou HTTPS válida.");
        }
        UUID id = UUID.randomUUID();
        // Ainda não há medição: SUSPEITO e latência -1 são convenções do MVP.
        ServicoMonitorado servico = new ServicoMonitorado(
                id, nome.trim(), uri.toString(), EstadoServico.SUSPEITO, -1L);
        servicos.put(id, servico);
        return servico;
    }

    public List<ServicoMonitorado> listarServicos() {
        // A cópia evita expor a coleção interna a quem usa o coordenador.
        return List.copyOf(servicos.values());
    }

    public Optional<ServicoMonitorado> buscarServico(UUID id) {
        return Optional.ofNullable(servicos.get(id));
    }
}
