package br.edu.ifg.sentinela.messaging.dto;
import java.util.UUID;
import java.time.Instant;
/** Mensagem imutável de trabalho, serializada em JSON.
 * @param id UUID exclusivo da tentativa
 * @param rodadaId identificador auxiliar gerado junto com a tentativa
 * @param servicoId referência ao cadastro
 * @param sentinelaId destino A ou B
 * @param url endereço HTTP a verificar
 * @param prazo limite absoluto da tentativa, também verificado pelo worker
 */
public record TarefaVerificacao(UUID id, UUID rodadaId, UUID servicoId, String sentinelaId, String url, Instant prazo) {}
