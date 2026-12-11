
package tn.iit.gestionstages.exception;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(
    basePackages = "tn.iit.gestionstages.controller.rest"
)
public class GlobalExceptionHandler {

    // Format commun des réponses d'erreur
    public record ApiError(
        int status,
        String error,
        String message,
        LocalDateTime timestamp
    ) {
        public static ApiError de(HttpStatus status, String message) {
            return new ApiError(status.value(), status.getReasonPhrase(), message, LocalDateTime.now());
        }
    }

    // Construire une réponse d'erreur
    private ResponseEntity<ApiError> construireErreur(
            HttpStatus status,
            String message) {

        return ResponseEntity.status(status).body(ApiError.de(status, message));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> gererAccesInterdit() {
        return construireErreur(HttpStatus.FORBIDDEN, "Accès interdit.");
    }

    // 404 - Ressource introuvable
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> gererNotFound(
            ResourceNotFoundException ex) {

        return construireErreur(
            HttpStatus.NOT_FOUND,
            ex.getMessage()
        );
    }

    // 409 - Ressource déjà existante
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiError> gererDoublon(
            DuplicateResourceException ex) {

        return construireErreur(
            HttpStatus.CONFLICT,
            ex.getMessage()
        );
    }

    // 400 - Paramètre métier invalide
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> gererArgumentInvalide(
            IllegalArgumentException ex) {

        return construireErreur(
            HttpStatus.BAD_REQUEST,
            ex.getMessage()
        );
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> gererFormatInvalide() {
        return construireErreur(HttpStatus.BAD_REQUEST, "Format de requête invalide");
    }

    // 400 - Validation des DTO avec @Valid
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> gererValidation(
            MethodArgumentNotValidException ex) {

        String message = ex.getBindingResult()
            .getFieldErrors()
            .stream()
            .findFirst()
            .map(erreur -> erreur.getField()
                + " : " + erreur.getDefaultMessage())
            .orElse("Données invalides");

        return construireErreur(
            HttpStatus.BAD_REQUEST,
            message
        );
    }

        // 409 - Conflit avec une règle métier
        @ExceptionHandler(BusinessConflictException.class)
        public ResponseEntity<ApiError> gererConflitMetier(
                BusinessConflictException ex) {

            return construireErreur(
                HttpStatus.CONFLICT,
                ex.getMessage()
            );
        }

}
