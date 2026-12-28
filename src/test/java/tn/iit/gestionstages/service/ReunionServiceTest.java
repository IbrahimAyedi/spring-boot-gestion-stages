package tn.iit.gestionstages.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import tn.iit.gestionstages.entity.Reunion;
import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.repository.ReunionRepository;
import tn.iit.gestionstages.repository.StageRepository;

class ReunionServiceTest {

    private ReunionRepository reunionRepository;
    private MesStagesService mesStagesService;
    private ReunionService service;
    private Authentication admin;

    @BeforeEach
    void setUp() {
        reunionRepository = mock(ReunionRepository.class);
        mesStagesService = mock(MesStagesService.class);
        service = new ReunionService(reunionRepository, mock(StageRepository.class), mesStagesService);
        admin = new UsernamePasswordAuthenticationToken(
                "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        when(mesStagesService.verrouillerStageSuivi(admin, 1L)).thenReturn(new Stage());
    }

    @Test
    void refuseSujetDepassant255Caracteres() {
        Reunion reunion = reunionValide();
        reunion.setSujet("x".repeat(256));

        IllegalArgumentException erreur = assertThrows(
                IllegalArgumentException.class,
                () -> service.ajouterReunion(admin, 1L, reunion));

        assertEquals("Le sujet de la réunion ne doit pas dépasser 255 caractères", erreur.getMessage());
        verify(reunionRepository, never()).save(any());
    }

    @Test
    void refuseCompteRenduDepassant2000Caracteres() {
        Reunion reunion = reunionValide();
        reunion.setCompteRendu("x".repeat(2001));

        IllegalArgumentException erreur = assertThrows(
                IllegalArgumentException.class,
                () -> service.ajouterReunion(admin, 1L, reunion));

        assertEquals("Le compte rendu ne doit pas dépasser 2000 caractères", erreur.getMessage());
        verify(reunionRepository, never()).save(any());
    }

    private Reunion reunionValide() {
        Reunion reunion = new Reunion();
        reunion.setSujet("Point d'avancement");
        reunion.setDateReunion(LocalDateTime.of(2027, 3, 1, 10, 0));
        reunion.setCompteRendu("Compte rendu");
        return reunion;
    }
}
