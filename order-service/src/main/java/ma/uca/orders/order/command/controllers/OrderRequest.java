package ma.uca.orders.order.command.controllers;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDate;
import java.util.List;

/** Corps JSON de creation d'une commande. {@code dateLivraison} est facultative (par defaut : dans 3 jours). */
public record OrderRequest(
        @NotBlank String customerId,
        LocalDate dateLivraison,
        @NotBlank String adresseLivraison,
        @NotEmpty List<@Valid OrderLineRequest> lines) {
}
