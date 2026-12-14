package fr.openent.mediacentre.source;

import fr.openent.mediacentre.helper.ElasticSearchHelper;
import fr.openent.mediacentre.helper.elasticsearch.BulkRequest;
import fr.openent.mediacentre.helper.elasticsearch.ElasticSearch;
import fr.openent.mediacentre.service.FreeProviderService;
import fr.openent.mediacentre.service.impl.DefaultFreeProviderService;
import fr.wseduc.webutils.Either;
import io.vertx.core.AsyncResult;
import io.vertx.core.Future;
import io.vertx.core.Handler;
import io.vertx.core.eventbus.EventBus;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.core.logging.Logger;
import io.vertx.core.logging.LoggerFactory;
import org.entcore.common.user.UserInfos;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Ressources éducatives gratuites : un catalogue livré avec le module ({@link FreeCatalogue}), visible par défaut,
 * qu'un établissement peut masquer fournisseur par fournisseur ({@link FreeProviderRules}).
 */
public class FreeResource implements Source {
    private static final Logger log = LoggerFactory.getLogger(FreeResource.class);
    private static final String ID_PREFIX = FreeResource.class.getName() + "$";

    private FreeProviderService providerService;

    private FreeProviderService providerService() {
        // Créé à la première recherche : la base Mongo n'est pas encore initialisée quand les sources sont instanciées.
        if (providerService == null) providerService = new DefaultFreeProviderService();
        return providerService;
    }

    @Override
    public void plainTextSearch(String query, UserInfos user, Handler<Either<JsonObject, JsonObject>> handler) {
        plainTextSearch(query, user, null, handler);
    }

    @Override
    public void plainTextSearch(String query, UserInfos user, List<String> idStructures,
                                Handler<Either<JsonObject, JsonObject>> handler) {
        searchVisible(user, idStructures, handler,
                es -> ElasticSearchHelper.plainTextSearch(FreeResource.class, query, user.getUserId(), null, false, es));
    }

    @Override
    public void advancedSearch(JsonObject query, UserInfos user, Handler<Either<JsonObject, JsonObject>> handler) {
        searchVisible(user, null, handler,
                es -> ElasticSearchHelper.advancedSearch(FreeResource.class, query, user.getUserId(), null, es));
    }

    /**
     * Cherche puis retire les fournisseurs masqués pour les établissements de l'usager. Si le réglage est illisible,
     * on n'empêche pas la recherche : tout est montré (visible par défaut).
     */
    private void searchVisible(UserInfos user, List<String> idStructures,
                               Handler<Either<JsonObject, JsonObject>> handler,
                               Consumer<Handler<AsyncResult<JsonArray>>> run) {
        List<String> structures = (idStructures == null || idStructures.isEmpty()) ? user.getStructures() : idStructures;
        providerService().hiddenFor(structures)
                .recover(error -> {
                    log.error("[Mediacentre@FreeResource::search] Réglage des fournisseurs illisible : " + error.getMessage());
                    return Future.succeededFuture((Set<String>) new java.util.HashSet<String>());
                })
                .onSuccess(hidden -> run.accept(ar -> {
                    AsyncResult<JsonArray> filtered = ar.failed() ? ar
                            : Future.succeededFuture(FreeProviderRules.keepVisible(ar.result(), hidden));
                    ElasticSearchHelper.searchHandler(FreeResource.class, null, handler).handle(filtered);
                }));
    }

    @Override
    public JsonObject format(JsonObject resource) {
        return new JsonObject()
                .put("id", resource.getString("id"))
                .put("title", resource.getString("title"))
                .put("description", resource.getString("description", ""))
                .put("link", resource.getString("link"))
                .put("image", resource.getString("image", ""))
                .put("authors", resource.getJsonArray("authors", new JsonArray()))
                .put("editors", new JsonArray().add(resource.getString("providerLabel", resource.getString("provider", ""))))
                .put("disciplines", resource.getJsonArray("disciplines", new JsonArray()))
                .put("levels", resource.getJsonArray("levels", new JsonArray()))
                .put("document_types", resource.getJsonArray("document_types", new JsonArray()))
                .put("provider", resource.getString("provider"))
                .put("provider_label", resource.getString("providerLabel", resource.getString("provider", "")))
                .put("free", true)
                .put("source", FreeResource.class.getName());
    }

    /** Recharge le catalogue dans l'index : retire d'abord les anciennes entrées pour qu'une ressource retirée disparaisse. */
    @Override
    public void amass() {
        FreeCatalogue catalogue = FreeCatalogue.load();
        JsonObject purge = new JsonObject().put("query", new JsonObject().put("term",
                new JsonObject().put("source.keyword", FreeResource.class.getName())));
        ElasticSearch.getInstance().delete(purge, purged -> {
            if (purged.failed()) {
                // Index absent au premier lancement : sans conséquence, on indexe quand même.
                log.warn("[Mediacentre@FreeResource::amass] Purge impossible : " + purged.cause().getMessage());
            }
            BulkRequest bulk = ElasticSearch.getInstance().bulk(RESOURCE_TYPE_NAME, ar -> {
                if (ar.failed()) {
                    log.error("[Mediacentre@FreeResource::amass] Indexation impossible : " + ar.cause().getMessage());
                    return;
                }
                log.info(String.format("[Mediacentre@FreeResource::amass] %d ressources gratuites indexées",
                        ar.result().getJsonArray("items", new JsonArray()).size()));
            });
            for (JsonObject entry : catalogue.resources()) {
                bulk.index(format(entry), new JsonObject().put("_id", ID_PREFIX + entry.getString("id")));
            }
            bulk.end();
        });
    }

    @Override
    public void setEventBus(EventBus eb) {
        // Aucun message à écouter.
    }

    @Override
    public void setConfig(JsonObject config) {
        log.info("FreeResource source does not need config");
    }
}
