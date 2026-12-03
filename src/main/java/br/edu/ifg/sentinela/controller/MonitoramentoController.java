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

// Camada HTTP: encaminha requisições ao coordenador, sem regras de negócio.
@RestController
@Profile("coordenador")
@RequestMapping("/api/servicos")
public class MonitoramentoController {
    private final Coordenador coordenador;

    public MonitoramentoController(Coordenador coordenador) {
        this.coordenador = coordenador;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServicoMonitorado cadastrar(@Valid @RequestBody CadastroServicoRequest dados) {
        try {
            return coordenador.cadastrarServico(dados.nome(), dados.urlSaude());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dados de cadastro inválidos", e);
        }
    }

    @GetMapping
    public List<ServicoMonitorado> listar() { return coordenador.listarServicos(); }

    @GetMapping("/{id}")
    public ResponseEntity<ServicoMonitorado> consultar(@PathVariable UUID id) {
        return ResponseEntity.of(coordenador.buscarServico(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable UUID id) {
        return coordenador.removerServico(id)
                ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    // Evidências quantitativas dos algoritmos para a demonstração acadêmica.
    @GetMapping("/metricas")
    public Map<String, Object> metricas() { return coordenador.metricas(); }
}
