package tn.iit.gestionstages.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import tn.iit.gestionstages.entity.Enseignant;
import tn.iit.gestionstages.entity.Etudiant;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.repository.EnseignantRepository;
import tn.iit.gestionstages.repository.EtudiantRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;

class InitialUsersBootstrapTest {
    private final UtilisateurRepository comptes = mock(UtilisateurRepository.class);
    private final EnseignantRepository enseignants = mock(EnseignantRepository.class);
    private final EtudiantRepository etudiants = mock(EtudiantRepository.class);

    private InitialUsersBootstrap bootstrap(Long enseignantId, Long etudiantId) {
        return new InitialUsersBootstrap(comptes, mock(PasswordEncoder.class), enseignants, etudiants,
                enseignantId, etudiantId, UUID.randomUUID().toString(), UUID.randomUUID().toString(),
                UUID.randomUUID().toString());
    }

    @Test
    void lieUniquementLesFichesDesignees() {
        var enseignant = new Enseignant();
        var etudiant = new Etudiant();
        when(enseignants.findById(17L)).thenReturn(Optional.of(enseignant));
        when(etudiants.findById(23L)).thenReturn(Optional.of(etudiant));
        bootstrap(17L, 23L).run(null);

        var comptesCrees = ArgumentCaptor.forClass(Utilisateur.class);
        verify(comptes, times(3)).save(comptesCrees.capture());
        assertThat(comptesCrees.getAllValues()).allSatisfy(compte -> {
            switch (compte.getRole()) {
                case ADMIN -> {
                    assertThat(compte.getEnseignant()).isNull();
                    assertThat(compte.getEtudiant()).isNull();
                }
                case ENSEIGNANT -> {
                    assertThat(compte.getEnseignant()).isSameAs(enseignant);
                    assertThat(compte.getEtudiant()).isNull();
                }
                case ETUDIANT -> {
                    assertThat(compte.getEtudiant()).isSameAs(etudiant);
                    assertThat(compte.getEnseignant()).isNull();
                }
            }
        });
    }

    @Test
    void refuseLesIdentifiantsAbsentsOuInconnusAvantTouteEcriture() {
        assertThatThrownBy(() -> bootstrap(null, 23L).run(null)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> bootstrap(17L, 23L).run(null)).hasMessageContaining("APP_ENSEIGNANT_ID");
        when(enseignants.findById(17L)).thenReturn(Optional.of(new Enseignant()));
        assertThatThrownBy(() -> bootstrap(17L, 23L).run(null)).hasMessageContaining("APP_ETUDIANT_ID");
        verify(comptes, never()).save(any());
    }

    @Test
    void ignoreLesComptesExistantsSansReaffectation() {
        when(comptes.count()).thenReturn(1L);
        bootstrap(null, null).run(null);
        verifyNoInteractions(enseignants, etudiants);
        verify(comptes, never()).save(any());
    }
}
