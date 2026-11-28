package com.manutencao.sistema.os.domain;

public enum CategoriaOs {
    NAO_LIGA,
    LENTO,
    SEM_REDE,
    IMPRESSORA,
    SISTEMA,
    EMAIL,
    OUTRO;

    public boolean permiteBackup() {
        return switch (this) {
            case NAO_LIGA, LENTO, SEM_REDE, SISTEMA, EMAIL -> true;
            case IMPRESSORA, OUTRO -> false;
        };
    }
}
