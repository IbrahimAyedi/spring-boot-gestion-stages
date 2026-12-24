package tn.iit.gestionstages.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import tn.iit.gestionstages.entity.Stage;
import tn.iit.gestionstages.entity.Utilisateur;
import tn.iit.gestionstages.repository.EnseignantRepository;
import tn.iit.gestionstages.repository.EntrepriseRepository;
import tn.iit.gestionstages.repository.EtapeStageRepository;
import tn.iit.gestionstages.repository.EtudiantRepository;
import tn.iit.gestionstages.repository.LivrableRepository;
import tn.iit.gestionstages.repository.ObservationRepository;
import tn.iit.gestionstages.repository.ReunionRepository;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.UtilisateurRepository;

@ExtendWith(MockitoExtension.class)
class DemoLocaleBootstrapTest {

    @Mock private JdbcTemplate jdbc;
    @Mock private UtilisateurRepository utilisateurs;
    @Mock private EnseignantRepository enseignants;
    @Mock private EtudiantRepository etudiants;
    @Mock private EntrepriseRepository entreprises;
    @Mock private StageRepository stages;
    @Mock private EtapeStageRepository etapes;
    @Mock private ReunionRepository reunions;
    @Mock private ObservationRepository observations;
    @Mock private LivrableRepository livrables;

    private final BCryptPasswordEncoder encodeur = new BCryptPasswordEncoder(4);

    @Test
    void creeDesComptesLiesEtNeReinserePasAuSecondLancement() {
        String motDePasseAdmin = UUID.randomUUID().toString();
        String motDePasseEnseignant = UUID.randomUUID().toString();
        String motDePasseEtudiant = UUID.randomUUID().toString();
        when(utilisateurs.count()).thenReturn(0L, 6L);
        when(enseignants.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(etudiants.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(entreprises.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(stages.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        DemoLocaleBootstrap bootstrap = bootstrap(motDePasseAdmin, motDePasseEnseignant, motDePasseEtudiant);
        bootstrap.run(new DefaultApplicationArguments());
        bootstrap.run(new DefaultApplicationArguments());

        var comptes = ArgumentCaptor.forClass(Utilisateur.class);
        var stagesCrees = ArgumentCaptor.forClass(Stage.class);
        verify(utilisateurs, times(6)).save(comptes.capture());
        verify(stages, times(2)).save(stagesCrees.capture());
        verify(entreprises, times(2)).save(any());
        verify(etapes, times(4)).save(any());
        verify(reunions, times(2)).save(any());
        verify(observations, times(2)).save(any());
        verify(livrables, times(2)).save(any());

        List<Stage> stagesDemo = stagesCrees.getAllValues();
        assertThat(comptes.getAllValues()).allSatisfy(compte -> {
            assertThat(compte.isActif()).isTrue();
            switch (compte.getRole()) {
                case ADMIN -> {
                    assertThat(compte.getEnseignant()).isNull();
                    assertThat(compte.getEtudiant()).isNull();
                    assertThat(encodeur.matches(motDePasseAdmin, compte.getPasswordHash())).isTrue();
                }
                case ENSEIGNANT -> {
                    assertThat(stagesDemo).anyMatch(stage -> stage.getEnseignant() == compte.getEnseignant());
                    assertThat(compte.getEtudiant()).isNull();
                    assertThat(encodeur.matches(motDePasseEnseignant, compte.getPasswordHash())).isTrue();
                }
                case ETUDIANT -> {
                    assertThat(compte.getEtudiant()).isNotNull();
                    assertThat(compte.getEtudiant().getMatricule()).isEqualTo(Map.of(
                        "demo-etudiant-1", "000001",
                        "demo-etudiant-2", "000002",
                        "demo-etudiant-3", "000003"
                    ).get(compte.getUsername()));
                    assertThat(compte.getEnseignant()).isNull();
                    boolean aUnStage = stagesDemo.stream().anyMatch(stage -> stage.getEtudiant() == compte.getEtudiant());
                    assertThat(aUnStage).isEqualTo(!compte.getUsername().equals("demo-etudiant-3"));
                    assertThat(encodeur.matches(motDePasseEtudiant, compte.getPasswordHash())).isTrue();
                }
            }
        });
        assertThat(comptes.getAllValues()).extracting(Utilisateur::getUsername).containsExactlyInAnyOrder(
            "demo-admin", "demo-enseignant-1", "demo-enseignant-2",
            "demo-etudiant-1", "demo-etudiant-2", "demo-etudiant-3"
        );
    }

    @Test
    void refuseUnPremierAmorcageSansLesTroisMotsDePasse() {
        String motDePasse = UUID.randomUUID().toString();
        DemoLocaleBootstrap bootstrap = bootstrap(motDePasse, "", motDePasse);

        assertThatThrownBy(() -> bootstrap.run(new DefaultApplicationArguments()))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("GESTION_STAGES_DEMO");
        verify(utilisateurs, never()).save(any());
        verify(stages, never()).save(any());
    }

    private DemoLocaleBootstrap bootstrap(String admin, String enseignant, String etudiant) {
        return new DemoLocaleBootstrap(
            jdbc, encodeur, utilisateurs, enseignants, etudiants, entreprises, stages, etapes,
            reunions, observations, livrables, admin, enseignant, etudiant
        );
    }
}
