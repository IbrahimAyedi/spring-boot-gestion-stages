package tn.iit.gestionstages.controller.mvc;

import java.net.URI;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(basePackages = "tn.iit.gestionstages.controller.mvc")
public class CsrNavigationAdvice {

    private final String csrUrl;

    public CsrNavigationAdvice(@Value("${app.csr.url:/admin/}") String csrUrl) {
        this.csrUrl = validerUrl(csrUrl);
    }

    @ModelAttribute("csrUrl")
    public String csrUrl() {
        return csrUrl;
    }

    private static String validerUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("La propriété app.csr.url ne peut pas être vide.");
        }
        String candidate = url.trim();
        if (candidate.startsWith("/") && !candidate.startsWith("//")) {
            return candidate;
        }
        URI uri = URI.create(candidate);
        String scheme = uri.getScheme();
        if (scheme == null
                || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))
                || uri.getHost() == null) {
            throw new IllegalStateException(
                    "La propriété app.csr.url doit être un chemin relatif commençant par '/' ou une URL HTTP(S) valide.");
        }
        return candidate;
    }
}
