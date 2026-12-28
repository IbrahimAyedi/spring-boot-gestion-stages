
package tn.iit.gestionstages.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

@Entity
@Table(name = "observations")
public class Observation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Le contenu est obligatoire")
    @Size(max = 2000)
    @Column(nullable = false, length = 2000)
    private String contenu;

    @Size(max = 2000)
    @Column(length = 2000)
    private String recommandation;

    @NotNull(message = "La date est obligatoire")
    @Column(nullable = false)
    private LocalDateTime dateObservation;

    @NotNull(message = "Le stage est obligatoire")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    public Observation() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getContenu() {
        return contenu;
    }

    public void setContenu(String contenu) {
        this.contenu = contenu;
    }

    public String getRecommandation() {
        return recommandation;
    }

    public void setRecommandation(String recommandation) {
        this.recommandation = recommandation;
    }

    public LocalDateTime getDateObservation() {
        return dateObservation;
    }

    public void setDateObservation(LocalDateTime dateObservation) {
        this.dateObservation = dateObservation;
    }

    public Stage getStage() {
        return stage;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }
}
