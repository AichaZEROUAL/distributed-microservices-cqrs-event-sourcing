package ma.uca.orders.customer.command.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Ordre : creer un client. */
public record CreateCustomerCommand(
        @TargetAggregateIdentifier String id,
        String nom,
        String adresse,
        String email,
        String telephone) {
}
