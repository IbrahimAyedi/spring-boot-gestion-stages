
package tn.iit.gestionstages.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@Entity
@Table(name = "etapes_stage")
public class EtapeStage {

    public enum StatutEtape {
        A_FAIRE("À faire"),
        EN_COURS("En cours"),
        VALIDEE("Validée");

        private final String libelle;

        StatutEtape(String libelle) {
            this.libelle = libelle;
        }

        public String getLibelle() {
            return libelle;
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 255)
    @Column(nullable = false)
    private String titre;

    @Size(max = 2000)
    @Column(length = 2000)
    private String description;

    @NotNull(message = "L'ordre est obligatoire")
    @Positive(message = "L'ordre doit être positif")
    @Column(nullable = false)
    private Integer ordre;

    @NotNull(message = "Le statut est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutEtape statut = StatutEtape.A_FAIRE;

    private LocalDate dateValidation;

    @Size(max = 2000)
    @Column(name = "commentaire_avancement", length = 2000)
    private String commentaireAvancement;

    @NotNull(message = "Le stage est obligatoire")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    public EtapeStage() {
    }

    @AssertTrue(message = "La date de validation doit correspondre au statut")
    public boolean isValidationCoherente() {
        if (statut == StatutEtape.VALIDEE) {
            return dateValidation != null;
        }

        return dateValidation == null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getOrdre() {
        return ordre;
    }

    public void setOrdre(Integer ordre) {
        this.ordre = ordre;
    }

    public StatutEtape getStatut() {
        return statut;
    }

    public void setStatut(StatutEtape statut) {
        this.statut = statut;
    }

    public LocalDate getDateValidation() {
        return dateValidation;
    }

    public void setDateValidation(LocalDate dateValidation) {
        this.dateValidation = dateValidation;
    }

    public String getCommentaireAvancement() {
        return commentaireAvancement;
    }

    public void setCommentaireAvancement(String commentaireAvancement) {
        this.commentaireAvancement = commentaireAvancement;
    }

    public boolean isDeclarationAutorisee() {
        return statut == StatutEtape.A_FAIRE || statut == StatutEtape.EN_COURS;
    }

    public boolean isValidationAttendue() {
        return statut == StatutEtape.EN_COURS && commentaireAvancement != null;
    }

    public Stage getStage() {
        return stage;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }
}
