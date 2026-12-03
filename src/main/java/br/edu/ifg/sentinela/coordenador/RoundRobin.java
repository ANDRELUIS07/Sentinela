package br.edu.ifg.sentinela.coordenador;

import java.util.*;

/** Algoritmo próprio: alterna A e B, pulando quem não está livre. */
public class RoundRobin {
    private final List<String> workers = List.of("A", "B");
    private int proximo;

    public synchronized Optional<String> escolher(Set<String> livres) {
        for (int i = 0; i < workers.size(); i++) {
            String worker = workers.get(proximo);
            proximo = (proximo + 1) % workers.size();
            if (livres.contains(worker)) return Optional.of(worker);
        }
        return Optional.empty();
    }
}
