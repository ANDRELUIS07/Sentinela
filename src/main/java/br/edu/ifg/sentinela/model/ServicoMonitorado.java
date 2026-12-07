package br.edu.ifg.sentinela.model;
import java.util.UUID;
/**
 * Fotografia imutável de um serviço cadastrado. Record gera construtor,
 * acessores, equals e hashCode, reduzindo código repetitivo.
 * @param id identificador UUID, independente do nome do serviço
 * @param nome rótulo exibido ao usuário
 * @param urlSaude endereço HTTP autorizado a verificar
 * @param estado situação da última observação válida
 * @param ultimaLatencia duração em ms; -1 indica ausência de medição
 */
public record ServicoMonitorado(UUID id, String nome, String urlSaude, EstadoServico estado, long ultimaLatencia) {}
