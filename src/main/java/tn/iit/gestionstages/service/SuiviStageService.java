package tn.iit.gestionstages.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.EtapeStage;
import tn.iit.gestionstages.entity.Livrable;
import tn.iit.gestionstages.entity.Observation;
import tn.iit.gestionstages.entity.Reunion;

@Service
// L'affectation et les données de suivi sont lues dans le même instantané.
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class SuiviStageService {

    private final MesStagesService mesStages;
    private final EspaceEtudiantService espaceEtudiant;
    private final EtapeStageService etapes;
    private final ReunionService reunions;
    private final ObservationService observations;
    private final LivrableService livrables;

    public SuiviStageService(MesStagesService mesStages, EspaceEtudiantService espaceEtudiant,
            EtapeStageService etapes, ReunionService reunions, ObservationService observations,
            LivrableService livrables) {
        this.mesStages = mesStages;
        this.espaceEtudiant = espaceEtudiant;
        this.etapes = etapes;
        this.reunions = reunions;
        this.observations = observations;
        this.livrables = livrables;
    }

    public List<EtapeStage> listerEtapes(Authentication utilisateur, Long stageId) {
        verifierLecture(utilisateur, stageId);
        return etapes.listerEtapes(stageId);
    }

    public EtapeStage chercherEtape(Authentication utilisateur, Long stageId, Long id) {
        verifierLecture(utilisateur, stageId);
        return etapes.chercherEtape(stageId, id);
    }

    public List<Reunion> listerReunions(Authentication utilisateur, Long stageId) {
        mesStages.verifierAccesSuiviStage(utilisateur, stageId);
        return reunions.listerReunions(stageId);
    }

    public Reunion chercherReunion(Authentication utilisateur, Long stageId, Long id) {
        mesStages.verifierAccesSuiviStage(utilisateur, stageId);
        return reunions.chercherReunionPourSuivi(utilisateur, stageId, id);
    }

    public List<Observation> listerObservations(Authentication utilisateur, Long stageId) {
        verifierLecture(utilisateur, stageId);
        return observations.listerObservations(stageId);
    }

    public Observation chercherObservation(Authentication utilisateur, Long stageId, Long id) {
        verifierLecture(utilisateur, stageId);
        return observations.chercherObservation(stageId, id);
    }

    public List<Livrable> listerLivrables(Authentication utilisateur, Long stageId) {
        verifierLectureLivrables(utilisateur, stageId);
        return livrables.listerLivrables(stageId);
    }

    public Livrable chercherLivrable(Authentication utilisateur, Long stageId, Long id) {
        verifierLectureLivrables(utilisateur, stageId);
        return livrables.chercherLivrable(stageId, id);
    }

    private void verifierLecture(Authentication utilisateur, Long stageId) {
        if (estEtudiant(utilisateur)) {
            espaceEtudiant.verifierAccesStageEtudiant(utilisateur.getName(), stageId);
        } else {
            mesStages.verifierAccesSuiviStage(utilisateur, stageId);
        }
    }

    private void verifierLectureLivrables(Authentication utilisateur, Long stageId) {
        if (estEtudiant(utilisateur)) {
            espaceEtudiant.verifierAccesStageEtudiant(utilisateur.getName(), stageId);
        } else if (!mesStages.estAdministrateurDuSuivi(utilisateur, stageId)) {
            throw new AccessDeniedException("Accès réservé aux administrateurs et étudiants");
        }
    }

    private boolean estEtudiant(Authentication utilisateur) {
        return utilisateur != null && utilisateur.isAuthenticated()
                && utilisateur.getAuthorities().stream()
                    .anyMatch(autorite -> "ROLE_ETUDIANT".equals(autorite.getAuthority()));
    }
}
