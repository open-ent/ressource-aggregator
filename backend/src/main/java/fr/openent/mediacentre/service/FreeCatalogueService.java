package fr.openent.mediacentre.service;

import io.vertx.core.Future;
import io.vertx.core.json.JsonObject;

import java.util.List;

/** Ressources gratuites ajoutées par le super-administrateur, en plus du catalogue livré avec le module. */
public interface FreeCatalogueService {
    /** Ressources ajoutées (jamais celles du fichier livré). */
    Future<List<JsonObject>> custom();

    /** Crée ou remplace une ressource déjà normalisée par {@code FreeCatalogue.normalize}. */
    Future<Void> save(JsonObject entry);

    /** Supprime une ressource ajoutée ; sans effet si l'identifiant n'existe pas. */
    Future<Void> delete(String id);
}
