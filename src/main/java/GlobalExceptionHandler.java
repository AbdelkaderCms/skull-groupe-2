import Exceptions.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {
    //400
    public ProblemDetail handleInvalidPayload(InvalidPayloadException exception){
        ProblemDetail problem= ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                exception.getMessage()
        );
        problem.setTitle("Champ manquant ou invalide");
        problem.setProperty("timestamp", Instant.now());

        return problem;
    }
    //401
    public ProblemDetail handleUnhauthorized(UnauthorizedException exception){
        ProblemDetail problem=ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                exception.getMessage()
        );
        problem.setTitle("Non autorisé");
        problem.setProperty("timestamp",Instant.now());

        return  problem;
    }
    //403
    public ProblemDetail handleForbidden(ForbiddenException exception){
        ProblemDetail problem=ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                exception.getMessage()
        );
        problem.setTitle("Interdiction");
        problem.setProperty("timestamp",Instant.now());

        return  problem;
    }
    //404
    public ProblemDetail handleNotFound(NotFoundException exception){
        ProblemDetail problem=ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );
        problem.setTitle("Donnée non trouvée");
        problem.setProperty("timestamp",Instant.now());

        return  problem;
    }
    //409
    public ProblemDetail handleConflict(ConflictException exception){
        ProblemDetail problem=ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT,
            exception.getMessage()
        );
        problem.setTitle("Conflit");
        problem.setProperty("timestamp",Instant.now());

        return  problem;
    }
}
