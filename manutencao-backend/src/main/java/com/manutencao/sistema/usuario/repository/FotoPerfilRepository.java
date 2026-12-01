package com.manutencao.sistema.usuario.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FotoPerfilRepository {

    public record Foto(String tipoConteudo, byte[] dados) {}

    private final JdbcTemplate jdbc;

    public FotoPerfilRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void salvar(Long usuarioId, String tipoConteudo, byte[] dados) {
        jdbc.update("""
                insert into usuario_foto_perfil (usuario_id, tipo_conteudo, dados, atualizado_em)
                values (?, ?, ?, current_timestamp)
                on conflict (usuario_id) do update
                    set tipo_conteudo = excluded.tipo_conteudo,
                        dados = excluded.dados,
                        atualizado_em = current_timestamp
                """, usuarioId, tipoConteudo, dados);
    }

    public Optional<Foto> buscar(Long usuarioId) {
        List<Foto> fotos = jdbc.query("""
                select tipo_conteudo, dados
                from usuario_foto_perfil
                where usuario_id = ?
                """, this::mapear, usuarioId);
        return fotos.stream().findFirst();
    }

    public void excluir(Long usuarioId) {
        jdbc.update("delete from usuario_foto_perfil where usuario_id = ?", usuarioId);
    }

    private Foto mapear(ResultSet rs, int linha) throws SQLException {
        return new Foto(rs.getString("tipo_conteudo"), rs.getBytes("dados"));
    }
}
