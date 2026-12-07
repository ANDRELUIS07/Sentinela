package br.edu.ifg.sentinela.controller.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO de entrada REST: separa o JSON fornecido pelo cliente do modelo interno.
 * @param nome nome não vazio, validado por @NotBlank quando o controller usa @Valid
 * @param urlSaude endereço não vazio; a validação sintática ocorre no coordenador
 */
public record CadastroServicoRequest(@NotBlank String nome, @NotBlank String urlSaude) {}
