package tn.iit.gestionstages.controller.rest;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.iit.gestionstages.dto.CompteRequest;
import tn.iit.gestionstages.service.CompteService;

@RestController
public class CompteRestController {
    private final CompteService comptes;

    public CompteRestController(CompteService comptes) {
        this.comptes = comptes;
    }

    @PostMapping("/api/{groupe:etudiants|enseignants}/{id}/compte")
    public ResponseEntity<Void> gerer(@PathVariable String groupe, @PathVariable Long id,
            @RequestBody CompteRequest demande) {
        comptes.gerer(groupe, id, demande);
        return ResponseEntity.status("creer".equals(demande.action()) ? 201 : 204).build();
    }
}
