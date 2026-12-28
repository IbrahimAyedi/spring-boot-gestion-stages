
package tn.iit.gestionstages.service;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.iit.gestionstages.entity.Livrable;
import tn.iit.gestionstages.entity.Stage;

import tn.iit.gestionstages.repository.LivrableRepository;
import tn.iit.gestionstages.repository.StageRepository;

import tn.iit.gestionstages.exception.ResourceNotFoundException;

@Service
public class LivrableService {

    public record LivrableDonnees(String titre, String description, String lien) {
    }

    private final LivrableRepository livrableRepository;
    private final StageRepository stageRepository;

    public LivrableService(
            LivrableRepository livrableRepository,
            StageRepository stageRepository) {

        this.livrableRepository = livrableRepository;
        this.stageRepository = stageRepository;
    }

    // ===== LISTER LES LIVRABLES =====

    @Transactional(readOnly = true)
    public List<Livrable> listerLivrables(Long stageId) {

        chercherStage(stageId);

        return livrableRepository
                .findByStage_IdOrderByDateDepotDesc(stageId);
    }

    // ===== CHERCHER UN LIVRABLE =====

    @Transactional(readOnly = true)
    public Livrable chercherLivrable(
            Long stageId,
            Long livrableId) {

        Livrable livrable = livrableRepository
                .findById(livrableId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Livrable introuvable"
                    )
                );

        if (!livrable.getStage().getId().equals(stageId)) {
            throw new ResourceNotFoundException(
                "Ce livrable n'appartient pas à ce stage"
            );
        }

        return livrable;
    }

    // ===== AJOUTER =====

    @Transactional
    public Livrable ajouterLivrable(
            Long stageId,
            LivrableDonnees donnees) {

        valider(donnees);

        Stage stage = verrouillerStage(stageId);

        Livrable livrable = new Livrable();

        remplir(livrable, donnees);

        livrable.setStage(stage);

        // Date de dépôt automatique
        livrable.setDateDepot(LocalDateTime.now());

        return livrableRepository.save(livrable);
    }

    // ===== MODIFIER =====

    @Transactional
    public Livrable modifierLivrable(
            Long stageId,
            Long livrableId,
            LivrableDonnees donnees) {

        verrouillerStage(stageId);
        Livrable existant =
                chercherLivrable(stageId, livrableId);

        valider(donnees);

        remplir(existant, donnees);

        // La date de dépôt originale est conservée
        return livrableRepository.save(existant);
    }

    // ===== SUPPRIMER =====

    @Transactional
    public void supprimerLivrable(
            Long stageId,
            Long livrableId) {

        verrouillerStage(stageId);
        Livrable livrable =
                chercherLivrable(stageId, livrableId);

        livrableRepository.delete(livrable);
    }

    // ===== COPIER LES INFORMATIONS =====

    private void remplir(
            Livrable livrable,
            LivrableDonnees donnees) {

        livrable.setTitre(donnees.titre().trim());
        livrable.setDescription(donnees.description());

        String lien = donnees.lien();

        if (lien == null || lien.isBlank()) {
            livrable.setLien(null);
        } else {
            lien = lien.trim();
            int separateur = lien.indexOf(':');
            livrable.setLien(lien.substring(0, separateur).toLowerCase(Locale.ROOT) + lien.substring(separateur));
        }
    }

    // ===== VALIDATION METIER =====

    private void valider(LivrableDonnees donnees) {

        if (donnees == null
                || donnees.titre() == null
                || donnees.titre().isBlank()) {

            throw new IllegalArgumentException(
                "Le titre du livrable est obligatoire"
            );
        }

        if (donnees.titre().length() > 255) {
            throw new IllegalArgumentException(
                "Le titre ne doit pas dépasser 255 caractères"
            );
        }

        if ((donnees.description() == null || donnees.description().isBlank())
                && (donnees.lien() == null || donnees.lien().isBlank())) {
            throw new IllegalArgumentException(
                "Une description ou un lien est obligatoire"
            );
        }

        if (donnees.description() != null
                && donnees.description().length() > 2000) {

            throw new IllegalArgumentException(
                "La description est trop longue"
            );
        }

        if (donnees.lien() != null
                && donnees.lien().length() > 1000) {

            throw new IllegalArgumentException(
                "Le lien est trop long"
            );
        }

        // Accepter seulement des liens HTTP ou HTTPS
        if (donnees.lien() != null
                && !donnees.lien().isBlank()) {

            try {
                URI uri = URI.create(donnees.lien().trim());

                String scheme = uri.getScheme();

                if (scheme == null
                        || (!scheme.equalsIgnoreCase("http")
                            && !scheme.equalsIgnoreCase("https"))
                        || uri.getHost() == null) {

                    throw new IllegalArgumentException(
                        "Lien invalide"
                    );
                }

            } catch (IllegalArgumentException ex) {

                throw new IllegalArgumentException(
                    "Le lien doit être une URL HTTP ou HTTPS valide"
                );
            }
        }
    }

    // ===== CHERCHER LE STAGE =====

    private Stage chercherStage(Long stageId) {

        return stageRepository.findById(stageId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Stage introuvable"
                    )
                );
    }

    private Stage verrouillerStage(Long stageId) {
        return stageRepository.verrouillerStage(stageId)
                .orElseThrow(() -> new ResourceNotFoundException("Stage introuvable"));
    }
}
