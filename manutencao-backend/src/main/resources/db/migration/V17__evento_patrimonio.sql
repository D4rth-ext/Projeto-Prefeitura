-- A correção do patrimônio informado (PATCH /os/{id}/patrimonio) grava um evento
-- do tipo PATRIMONIO, que não estava na lista permitida desde a V3. Sem este tipo,
-- a inserção do evento falhava e a correção inteira era desfeita (HTTP 409).
ALTER TABLE os_evento DROP CONSTRAINT ck_os_evento_tipo;

ALTER TABLE os_evento
    ADD CONSTRAINT ck_os_evento_tipo CHECK (
        tipo IN (
                 'STATUS', 'MODALIDADE', 'PRIORIDADE', 'PRAZO',
                 'TECNICO_ENTROU', 'TECNICO_SAIU',
                 'RECEBIMENTO', 'BACKUP',
                 'PATRIMONIO'
            )
        );
