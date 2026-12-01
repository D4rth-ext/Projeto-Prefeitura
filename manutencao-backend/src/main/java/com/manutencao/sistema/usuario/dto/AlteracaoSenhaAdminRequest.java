package com.manutencao.sistema.usuario.dto;

import jakarta.validation.constraints.NotBlank;

public record AlteracaoSenhaAdminRequest(@NotBlank String novaSenha, @NotBlank String confirmarSenha) {

    @Override
    public String toString() {
        return "AlteracaoSenhaAdminRequest";
    }
}
