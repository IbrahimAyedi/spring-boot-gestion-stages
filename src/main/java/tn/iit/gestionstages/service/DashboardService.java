
package tn.iit.gestionstages.service;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.repository.EtudiantRepository;
import tn.iit.gestionstages.repository.EnseignantRepository;
import tn.iit.gestionstages.repository.EntrepriseRepository;
import tn.iit.gestionstages.repository.StageRepository;
import tn.iit.gestionstages.repository.ReunionRepository;
import tn.iit.gestionstages.repository.ObservationRepository;
import tn.iit.gestionstages.repository.EtapeStageRepository;
import tn.iit.gestionstages.repository.LivrableRepository;

@Service
public class DashboardService {

    private final EtudiantRepository etudiantRepository;
    private final EnseignantRepository enseignantRepository;
    private final EntrepriseRepository entrepriseRepository;
    private final StageRepository stageRepository;
    private final ReunionRepository reunionRepository;
    private final ObservationRepository observationRepository;
    private final EtapeStageRepository etapeStageRepository;
    private final LivrableRepository livrableRepository;

    public DashboardService(
            EtudiantRepository etudiantRepository,
            EnseignantRepository enseignantRepository,
            EntrepriseRepository entrepriseRepository,
            StageRepository stageRepository,
            ReunionRepository reunionRepository,
            ObservationRepository observationRepository,
            EtapeStageRepository etapeStageRepository,
            LivrableRepository livrableRepository) {

        this.etudiantRepository = etudiantRepository;
        this.enseignantRepository = enseignantRepository;
        this.entrepriseRepository = entrepriseRepository;
        this.stageRepository = stageRepository;
        this.reunionRepository = reunionRepository;
        this.observationRepository = observationRepository;
        this.etapeStageRepository = etapeStageRepository;
        this.livrableRepository = livrableRepository;
    }

    // ===== STATISTIQUES GLOBALES =====

    @Transactional(readOnly = true)
    public Map<String, Long> statistiques() {

        return Map.of(
            "etudiants", etudiantRepository.count(),
            "enseignants", enseignantRepository.count(),
            "entreprises", entrepriseRepository.count(),
            "stages", stageRepository.count(),
            "reunions", reunionRepository.count(),
            "observations", observationRepository.count(),
            "etapes", etapeStageRepository.count(),
            "livrables", livrableRepository.count()
        );
    }
}
