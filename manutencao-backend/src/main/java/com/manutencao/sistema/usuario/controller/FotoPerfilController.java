package com.manutencao.sistema.usuario.controller;

import com.manutencao.sistema.usuario.repository.FotoPerfilRepository;
import com.manutencao.sistema.usuario.service.FotoPerfilService;
import java.security.Principal;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/usuarios/me/foto")
public class FotoPerfilController {

    private final FotoPerfilService service;

    public FotoPerfilController(FotoPerfilService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<byte[]> minhaFoto(Principal principal) {
        return resposta(service.buscarMinhaFoto(principal.getName()));
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> salvar(@RequestParam("foto") MultipartFile foto, Principal principal) {
        service.salvarMinhaFoto(foto, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> excluir(Principal principal) {
        service.excluirMinhaFoto(principal.getName());
        return ResponseEntity.noContent().build();
    }

    public static ResponseEntity<byte[]> resposta(FotoPerfilRepository.Foto foto) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.tipoConteudo()))
                .contentLength(foto.dados().length)
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename("foto-perfil").build().toString())
                .body(foto.dados());
    }
}
