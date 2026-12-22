package fr.miage.skull;

import fr.miage.skull.Exceptions.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Construit la réponse d'erreur : statut, titre, détail, date, et un champ "message" (format du contrat API)
    private ProblemDetail construire(HttpStatus statut, String titre, String message) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(statut, message);
        problem.setTitle(titre);
        problem.setProperty("message", message);
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    //400
    @ExceptionHandler(InvalidPayloadException.class)
    public ProblemDetail handleInvalidPayload(InvalidPayloadException exception) {
        ProblemDetail problem=ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                exception.getMessage()
        );
        problem.setTitle("Payload invalide");
        problem.setTitle("http:///com/errors/bad_request");
        problem.setProperty("timestamp",Instant.now());
        return problem;
    }

    //401
    @ExceptionHandler(UnauthorizedException.class)
    public ProblemDetail handleUnauthorized(UnauthorizedException exception) {
        ProblemDetail problem=ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                exception.getMessage()
        );
        problem.setTitle("Accès non autorisé");
        problem.setTitle("http:///com/errors/unauthorized");
        problem.setProperty("timestamp",Instant.now());
        return problem;
    }

    //403
    @ExceptionHandler(ForbiddenException.class)
    public ProblemDetail handleForbidden(ForbiddenException exception) {
        ProblemDetail problem=ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                exception.getMessage()
        );
        problem.setTitle("Action interdite");
        problem.setTitle("http:///com/errors/forbidden");
        problem.setProperty("timestamp",Instant.now());
        return problem;
    }

    //404
    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException exception) {
        ProblemDetail problem=ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );
        problem.setTitle("Ressource introuvable");
        problem.setTitle("http:///com/errors/not-found");
        problem.setProperty("timestamp",Instant.now());
        return problem;
    }

    //409
    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException exception) {
        ProblemDetail problem=ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );
        problem.setTitle("Conflit");
        problem.setTitle("http:///com/errors/conflict");
        problem.setProperty("timestamp",Instant.now());
        return problem;
    }
}
