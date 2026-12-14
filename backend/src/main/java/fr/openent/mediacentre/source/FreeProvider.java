package fr.openent.mediacentre.source;

import io.vertx.core.Future;
import io.vertx.core.json.JsonArray;

/**
 * Fournisseur de ressources gratuites interrogé EN DIRECT à chaque recherche, en plus du catalogue indexé.
 * À implémenter seulement quand le fournisseur expose une API publique gratuite confirmée (aucune n'est
 * connue à ce jour pour Lumni, Éduscol ni Canopé : ils sont servis par le catalogue).
 *
 * <p>Un fournisseur en direct est masquable par établissement comme les autres : son {@link #code()} est le code
 * de fournisseur réglé dans l'administration. Les ressources renvoyées reprennent le format du catalogue
 * ({@code id, title, link, description, levels, disciplines, document_types, provider, providerLabel}).
 *
 * <p>Exemple : un fournisseur « exemple » dont {@code search("fractions")} renvoie les fiches « fractions »
 * de son API apparaît dans les résultats, sauf si l'établissement a décoché « exemple ».
 */
public interface FreeProvider {
    /** Code du fournisseur, identique à celui utilisé dans le réglage par établissement. Exemple : « lumni ». */
    String code();

    /** Libellé affiché dans l'administration. Exemple : « Lumni Enseignement ». */
    String label();

    /**
     * Ressources correspondant à la recherche. Un échec ou un délai dépassé n'empêche jamais la recherche :
     * l'appelant ignore ce fournisseur pour cette requête.
     */
    Future<JsonArray> search(String query);
}
