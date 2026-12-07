package br.edu.ifg.sentinela.coordenador;

import java.util.*;

/**
 * Balanceador implementado na aplicação, independente do RabbitMQ e do Swarm.
 * O índice circular distribui oportunidades entre workers com capacidade similar.
 * Para dois workers, percorre no máximo duas posições; não mede carga por CPU.
 */
public class RoundRobin {
    // Lista fixa e imutável: configuração deliberadamente reduzida para o MVP.
    private final List<String> workers = List.of("A", "B");
    // Índice começa em zero (A) e permanece entre as chamadas.
    private int proximo;

    /**
     * Escolhe o próximo candidato sem tarefa válida em andamento.
     * synchronized protege o índice caso haja chamadas concorrentes.
     * @param livres identificadores elegíveis nesta decisão
     * @return worker escolhido ou Optional vazio quando não há candidato
     */
    public synchronized Optional<String> escolher(Set<String> livres) {
        for (int i = 0; i < workers.size(); i++) {
            String worker = workers.get(proximo);
            // Módulo faz o índice voltar ao início ao chegar ao fim.
            proximo = (proximo + 1) % workers.size();
            // Set oferece teste de pertinência; pula worker ocupado ou excluído.
            if (livres.contains(worker)) return Optional.of(worker);
        }
        return Optional.empty();
    }
}
