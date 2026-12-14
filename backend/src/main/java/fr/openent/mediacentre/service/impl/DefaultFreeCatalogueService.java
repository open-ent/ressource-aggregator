package fr.openent.mediacentre.service.impl;

import fr.openent.mediacentre.service.FreeCatalogueService;
import fr.wseduc.mongodb.MongoDb;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonObject;
import org.entcore.common.mongodb.MongoDbResult;

import java.util.List;
import java.util.stream.Collectors;

public class DefaultFreeCatalogueService implements FreeCatalogueService {
    public static final String COLLECTION = "mediacentre.free_resource";

    private final MongoDb mongo = MongoDb.getInstance();

    @Override
    public Future<List<JsonObject>> custom() {
        Promise<List<JsonObject>> promise = Promise.promise();
        mongo.find(COLLECTION, new JsonObject(), MongoDbResult.validResultsHandler(result -> {
            if (result.isLeft()) {
                promise.fail(result.left().getValue());
                return;
            }
            // Le _id Mongo n'est pas exposé : l'identifiant fonctionnel est « id ».
            promise.complete(result.right().getValue().stream()
                    .map(JsonObject.class::cast)
                    .map(row -> {
                        JsonObject copy = row.copy();
                        copy.remove("_id");
                        return copy;
                    })
                    .collect(Collectors.toList()));
        }));
        return promise.future();
    }

    @Override
    public Future<Void> save(JsonObject entry) {
        Promise<Void> promise = Promise.promise();
        mongo.update(COLLECTION, new JsonObject().put("id", entry.getString("id")),
                new JsonObject().put("$set", entry), true, false, MongoDbResult.validResultHandler(result -> {
                    if (result.isLeft()) promise.fail(result.left().getValue());
                    else promise.complete();
                }));
        return promise.future();
    }

    @Override
    public Future<Void> delete(String id) {
        Promise<Void> promise = Promise.promise();
        mongo.delete(COLLECTION, new JsonObject().put("id", id), MongoDbResult.validResultHandler(result -> {
            if (result.isLeft()) promise.fail(result.left().getValue());
            else promise.complete();
        }));
        return promise.future();
    }
}
