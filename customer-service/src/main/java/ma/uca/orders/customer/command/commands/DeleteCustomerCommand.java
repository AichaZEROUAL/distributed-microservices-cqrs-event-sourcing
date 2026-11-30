package ma.uca.orders.customer.command.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Ordre : supprimer un client. */
public record DeleteCustomerCommand(@TargetAggregateIdentifier String id) {
}
