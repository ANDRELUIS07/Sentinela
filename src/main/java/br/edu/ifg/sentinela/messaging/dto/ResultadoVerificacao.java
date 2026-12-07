package br.edu.ifg.sentinela.messaging.dto;
import java.util.UUID;
import java.time.Instant;
/** Resposta da sentinela, correlacionada à tarefa original.
 * @param tarefaId identifica a tentativa e permite rejeitar duplicados
 * @param rodadaId identificador auxiliar da tentativa
 * @param servicoId serviço que foi verificado
 * @param sentinelaId worker responsável
 * @param sucesso true somente para HTTP 200
 * @param latencia duração da verificação em milissegundos
 * @param horario instante de conclusão no worker
 */
public record ResultadoVerificacao(UUID tarefaId, UUID rodadaId, UUID servicoId, String sentinelaId, boolean sucesso, long latencia, Instant horario) {}
