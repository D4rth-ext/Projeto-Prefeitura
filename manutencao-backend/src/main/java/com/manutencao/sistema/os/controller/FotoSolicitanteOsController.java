package com.manutencao.sistema.os.controller;

import com.manutencao.sistema.usuario.controller.FotoPerfilController;
import com.manutencao.sistema.usuario.service.FotoPerfilService;
import java.security.Principal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/os")
public class FotoSolicitanteOsController {

    private final FotoPerfilService service;

    public FotoSolicitanteOsController(FotoPerfilService service) {
        this.service = service;
    }

    @GetMapping("/{id}/foto-solicitante")
    public ResponseEntity<byte[]> fotoSolicitante(@PathVariable Long id, Principal principal) {
        return FotoPerfilController.resposta(service.buscarFotoDoSolicitanteDaOs(id, principal.getName()));
    }
}
