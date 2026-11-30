package ma.uca.orders.customer.command.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Ordre : modifier un client existant. */
public record UpdateCustomerCommand(
        @TargetAggregateIdentifier String id,
        String nom,
        String adresse,
        String email,
        String telephone) {
}
