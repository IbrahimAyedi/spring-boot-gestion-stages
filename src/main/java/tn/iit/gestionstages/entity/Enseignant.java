
package tn.iit.gestionstages.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "enseignants")
public class Enseignant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    @NotBlank
    @Size(max = 255, message = "Maximum 255 caractères")
    private String nom;

    @Column(nullable = false)
    @NotBlank
    @Size(max = 255, message = "Maximum 255 caractères")
    private String prenom;

    @Column(nullable = false, unique = true)
    @NotBlank
    @Email
    @Size(max = 255, message = "Maximum 255 caractères")
    private String email;

    @Size(max = 255, message = "Maximum 255 caractères")
    private String specialite;

    @org.hibernate.annotations.Formula("(select u.actif from utilisateurs u where u.enseignant_id = id)")
    private Boolean compteActif;

    public Boolean getCompteActif() {
        return compteActif;
    }

    public Enseignant() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSpecialite() {
        return specialite;
    }

    public void setSpecialite(String specialite) {
        this.specialite = specialite;
    }
}
