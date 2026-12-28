package tn.iit.gestionstages.service;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class CompteServiceTest {
    @Test
    void limitesUnicodeEtConfirmationExacte() {
        String limite = "é".repeat(36);
        assertDoesNotThrow(() -> CompteService.validerSecret(limite, limite));
        assertThrows(IllegalArgumentException.class, () -> CompteService.validerSecret(limite + "a", limite + "a"));
        String court = "😀".repeat(11);
        assertThrows(IllegalArgumentException.class, () -> CompteService.validerSecret(court, court));
        assertThrows(IllegalArgumentException.class, () -> CompteService.validerSecret(limite, limite + " "));
        assertThrows(IllegalArgumentException.class, () -> CompteService.validerSecret("", ""));
        assertThrows(IllegalArgumentException.class, () -> CompteService.validerSecret(null, null));
    }
}
