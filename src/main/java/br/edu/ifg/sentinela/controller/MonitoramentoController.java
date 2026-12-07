package br.edu.ifg.sentinela.controller;

import br.edu.ifg.sentinela.controller.dto.CadastroServicoRequest;
import br.edu.ifg.sentinela.coordenador.Coordenador;
import br.edu.ifg.sentinela.model.ServicoMonitorado;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

/**
 * Adaptador REST: recebe JSON e traduz operações de negócio em respostas HTTP.
 * @RestController serializa retornos em JSON; @Profile ativa apenas o coordenador;
 * @RequestMapping estabelece o prefixo comum dos endpoints.
 * Não realiza verificações de rede: delega ao serviço de negócio.
 */
@RestController
@Profile("coordenador")
@RequestMapping("/api/servicos")
public class MonitoramentoController {
    // Dependência única; final protege a referência após a construção.
    private final Coordenador coordenador;

    /** Injeção por construtor: facilita testes e evita criar estado duplicado. */
    public MonitoramentoController(Coordenador coordenador) {
        this.coordenador = coordenador;
    }

    /**
     * Cria um serviço. @RequestBody converte JSON e @Valid valida o DTO.
     * Retorna HTTP 201; dados inválidos são convertidos em HTTP 400.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServicoMonitorado cadastrar(@Valid @RequestBody CadastroServicoRequest dados) {
        try {
            return coordenador.cadastrarServico(dados.nome(), dados.urlSaude());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dados de cadastro inválidos", e);
        }
    }

    /** GET sem sufixo: retorna uma lista dos serviços atuais. */
    @GetMapping
    public List<ServicoMonitorado> listar() { return coordenador.listarServicos(); }

    /** @PathVariable converte o segmento da URL em UUID; Optional vazio gera 404. */
    @GetMapping("/{id}")
    public ResponseEntity<ServicoMonitorado> consultar(@PathVariable UUID id) {
        return ResponseEntity.of(coordenador.buscarServico(id));
    }

    /** Remove o cadastro e seus controles de tarefas; retorna 204 ou 404. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable UUID id) {
        return coordenador.removerServico(id)
                ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    /** Expõe contadores acumulados para avaliar os algoritmos durante o experimento. */
    @GetMapping("/metricas")
    public Map<String, Object> metricas() { return coordenador.metricas(); }
}
