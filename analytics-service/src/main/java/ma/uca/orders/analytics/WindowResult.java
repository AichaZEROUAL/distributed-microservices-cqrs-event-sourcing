package ma.uca.orders.analytics;

import java.time.Instant;

/** Une fenetre de 5 secondes [windowStart, windowEnd[ avec le nombre de commandes et leur montant total. */
public record WindowResult(Instant windowStart, Instant windowEnd, long count, double total) {
}
