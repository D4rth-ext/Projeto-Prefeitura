create table usuario_foto_perfil (
    usuario_id bigint primary key references usuario(id) on delete cascade,
    tipo_conteudo varchar(30) not null,
    dados bytea not null,
    atualizado_em timestamptz not null default current_timestamp,
    constraint ck_usuario_foto_perfil_tipo check (tipo_conteudo in ('image/jpeg', 'image/png'))
);
