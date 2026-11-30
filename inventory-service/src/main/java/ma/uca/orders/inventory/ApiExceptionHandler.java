package ma.uca.orders.inventory;

import java.util.Map;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Traduit les erreurs metier levees par les agregats en reponses HTTP lisibles (au lieu d'une erreur 500). */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(AggregateNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(AggregateNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(CommandExecutionException.class)
    public ResponseEntity<Map<String, String>> commandRefused(CommandExecutionException e) {
        // Regle metier refusee par l'agregat (ex : stock insuffisant) ou agregat inexistant
        String message = String.valueOf(e.getMessage());
        HttpStatus status = message.contains("not found") || message.contains("AXONIQ-4000")
                ? HttpStatus.NOT_FOUND : HttpStatus.CONFLICT;
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
