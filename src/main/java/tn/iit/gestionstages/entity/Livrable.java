
package tn.iit.gestionstages.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "livrables")
public class Livrable {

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

    @Size(max = 1000)
    @Pattern(
        regexp = "https?://.+",
        message = "Le lien doit commencer par http:// ou https://"
    )
    @Column(length = 1000)
    private String lien;

    @NotNull(message = "La date de dépôt est obligatoire")
    @Column(nullable = false)
    private LocalDateTime dateDepot;

    @NotNull(message = "Le stage est obligatoire")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    public Livrable() {
    }

    @AssertTrue(
        message = "Une description ou un lien est obligatoire"
    )
    public boolean isContenuPresent() {
        return (description != null && !description.isBlank())
            || (lien != null && !lien.isBlank());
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

    public String getLien() {
        return lien;
    }

    public void setLien(String lien) {
        this.lien = lien;
    }

    public LocalDateTime getDateDepot() {
        return dateDepot;
    }

    public void setDateDepot(LocalDateTime dateDepot) {
        this.dateDepot = dateDepot;
    }

    public Stage getStage() {
        return stage;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }
}
