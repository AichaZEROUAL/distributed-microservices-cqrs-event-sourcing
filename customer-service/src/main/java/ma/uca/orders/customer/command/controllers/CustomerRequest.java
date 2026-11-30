package ma.uca.orders.customer.command.controllers;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Corps JSON recu par les endpoints de creation et de modification. */
public record CustomerRequest(
        @NotBlank String nom,
        String adresse,
        @NotBlank @Email String email,
        String telephone) {
}
