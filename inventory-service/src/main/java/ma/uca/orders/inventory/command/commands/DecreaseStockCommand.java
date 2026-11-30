package ma.uca.orders.inventory.command.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Diminue le stock d'un produit (utilise par le service de commandes quand une commande est passee). */
public record DecreaseStockCommand(@TargetAggregateIdentifier String id, int quantity) {
}
