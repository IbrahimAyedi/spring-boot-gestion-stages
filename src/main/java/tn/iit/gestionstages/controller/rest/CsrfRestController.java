
package tn.iit.gestionstages.controller.rest;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CsrfRestController {

    public record CsrfResponse(
        String headerName,
        String token
    ) {}

    @GetMapping({"/api/csrf", "/api/session/csrf"})
    public ResponseEntity<CsrfResponse> getCsrfToken(
            CsrfToken csrfToken) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new CsrfResponse(
                    csrfToken.getHeaderName(),
                    csrfToken.getToken()
                ));
    }
}
