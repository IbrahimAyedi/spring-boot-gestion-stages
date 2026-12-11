
package tn.iit.gestionstages.controller.mvc.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class EntrepriseForm {

    @NotBlank(message = "Le nom de l'entreprise est obligatoire")
    private String nom;

    private String adresse;

    @Email(message = "L'adresse email est invalide")
    private String email;

    private String telephone;

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }
}
