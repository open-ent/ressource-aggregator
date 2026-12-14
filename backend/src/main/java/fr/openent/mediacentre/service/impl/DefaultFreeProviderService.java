package fr.openent.mediacentre.service.impl;

import fr.openent.mediacentre.service.FreeProviderService;
import fr.openent.mediacentre.source.FreeProviderRules;
import io.vertx.core.Future;
import io.vertx.core.Promise;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import fr.wseduc.mongodb.MongoDb;
import org.entcore.common.mongodb.MongoDbResult;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class DefaultFreeProviderService implements FreeProviderService {
    public static final String COLLECTION = "mediacentre.free_provider_structure";

    private final MongoDb mongo = MongoDb.getInstance();

    @Override
    public Future<Map<String, Boolean>> listForStructure(String structureId) {
        Promise<Map<String, Boolean>> promise = Promise.promise();
        mongo.find(COLLECTION, new JsonObject().put("structureId", structureId), MongoDbResult.validResultsHandler(result -> {
            if (result.isLeft()) {
                promise.fail(result.left().getValue());
                return;
            }
            Map<String, Boolean> settings = new HashMap<>();
            for (Object row : result.right().getValue()) {
                JsonObject json = (JsonObject) row;
                settings.put(json.getString("provider"), json.getBoolean("enabled", true));
            }
            promise.complete(settings);
        }));
        return promise.future();
    }

    @Override
    public Future<Void> setEnabled(String structureId, String provider, boolean enabled) {
        Promise<Void> promise = Promise.promise();
        JsonObject criteria = new JsonObject().put("structureId", structureId).put("provider", provider);
        JsonObject update = new JsonObject().put("$set", new JsonObject()
                .put("structureId", structureId).put("provider", provider).put("enabled", enabled));
        mongo.update(COLLECTION, criteria, update, true, false, MongoDbResult.validResultHandler(result -> {
            if (result.isLeft()) promise.fail(result.left().getValue());
            else promise.complete();
        }));
        return promise.future();
    }

    @Override
    public Future<Set<String>> hiddenFor(List<String> structureIds) {
        if (structureIds == null || structureIds.isEmpty()) return Future.succeededFuture(new HashSet<>());
        Promise<Set<String>> promise = Promise.promise();
        JsonObject query = new JsonObject()
                .put("structureId", new JsonObject().put("$in", new JsonArray(structureIds)))
                .put("enabled", false);
        mongo.find(COLLECTION, query, MongoDbResult.validResultsHandler(result -> {
            if (result.isLeft()) {
                promise.fail(result.left().getValue());
                return;
            }
            List<JsonObject> rows = result.right().getValue().stream()
                    .map(JsonObject.class::cast).collect(Collectors.toList());
            promise.complete(FreeProviderRules.hiddenProviders(structureIds, rows));
        }));
        return promise.future();
    }
}
