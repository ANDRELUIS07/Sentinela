package br.edu.ifg.sentinela.controller.dto;

import jakarta.validation.constraints.NotBlank;

// O cliente informa apenas nome e URL. ID, estado e latência pertencem ao sistema.
public record CadastroServicoRequest(@NotBlank String nome, @NotBlank String urlSaude) {}
