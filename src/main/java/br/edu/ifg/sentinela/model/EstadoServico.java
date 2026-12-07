package br.edu.ifg.sentinela.model;
/** Enum limita os estados válidos e evita comparações frágeis com strings. */
public enum EstadoServico {
    /** Última verificação válida retornou HTTP 200. */
    NO_AR,
    /** Ainda sem medição ou sem resultado válido dentro do prazo. */
    SUSPEITO,
    /** Última verificação válida observou falha HTTP ou de rede. */
    FORA_DO_AR
}
