package com.manutencao.sistema.usuario.service;

import com.manutencao.sistema.common.exception.RecursoNaoEncontradoException;
import com.manutencao.sistema.common.exception.RegraNegocioException;
import com.manutencao.sistema.os.domain.OrdemServico;
import com.manutencao.sistema.os.service.AcessoOsService;
import com.manutencao.sistema.usuario.domain.Usuario;
import com.manutencao.sistema.usuario.repository.FotoPerfilRepository;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional(readOnly = true)
public class FotoPerfilService {

    private static final long LIMITE_BYTES = 2L * 1024 * 1024;
    private static final long LIMITE_PIXELS = 25_000_000L;

    private final FotoPerfilRepository repository;
    private final AcessoOsService acesso;

    public FotoPerfilService(FotoPerfilRepository repository, AcessoOsService acesso) {
        this.repository = repository;
        this.acesso = acesso;
    }

    @Transactional
    public void salvarMinhaFoto(MultipartFile arquivo, String email) {
        Usuario usuario = acesso.usuario(email);
        FotoPerfilRepository.Foto foto = validar(arquivo);
        repository.salvar(usuario.getId(), foto.tipoConteudo(), foto.dados());
    }

    public FotoPerfilRepository.Foto buscarMinhaFoto(String email) {
        Usuario usuario = acesso.usuario(email);
        return buscar(usuario.getId());
    }

    public FotoPerfilRepository.Foto buscarFotoDoSolicitanteDaOs(Long osId, String email) {
        Usuario usuario = acesso.usuario(email);
        OrdemServico os = acesso.consultar(osId, usuario);
        return buscar(os.getSolicitante().getId());
    }

    @Transactional
    public void excluirMinhaFoto(String email) {
        Usuario usuario = acesso.usuario(email);
        repository.excluir(usuario.getId());
    }

    private FotoPerfilRepository.Foto buscar(Long usuarioId) {
        return repository.buscar(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Foto de perfil", usuarioId));
    }

    private FotoPerfilRepository.Foto validar(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new RegraNegocioException("Selecione uma foto de perfil.");
        }
        if (arquivo.getSize() > LIMITE_BYTES) {
            throw new RegraNegocioException("A foto deve ter no máximo 2 MB.");
        }

        try {
            byte[] dados = arquivo.getBytes();
            String tipo = detectarTipo(dados);
            if (tipo == null || !imagemLegivel(dados)) {
                throw new RegraNegocioException("Envie uma imagem JPEG ou PNG válida.");
            }
            return new FotoPerfilRepository.Foto(tipo, dados);
        } catch (IOException e) {
            throw new RegraNegocioException("Não foi possível ler a imagem enviada.");
        }
    }

    private String detectarTipo(byte[] dados) {
        if (dados.length >= 8
                && (dados[0] & 0xff) == 0x89 && dados[1] == 0x50 && dados[2] == 0x4e
                && dados[3] == 0x47 && dados[4] == 0x0d && dados[5] == 0x0a
                && dados[6] == 0x1a && dados[7] == 0x0a) {
            return "image/png";
        }
        if (dados.length >= 3 && (dados[0] & 0xff) == 0xff
                && (dados[1] & 0xff) == 0xd8 && (dados[2] & 0xff) == 0xff) {
            return "image/jpeg";
        }
        return null;
    }

    private boolean imagemLegivel(byte[] dados) throws IOException {
        try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(dados))) {
            if (entrada == null) return false;
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
            if (!leitores.hasNext()) return false;
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(entrada, true, true);
                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);
                return largura > 0 && altura > 0 && (long) largura * altura <= LIMITE_PIXELS;
            } finally {
                leitor.dispose();
            }
        }
    }
}
