package fr.openent.mediacentre.source;

import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Catalogue des ressources gratuites, lu dans {@code free-resources.json} (livré avec le module).
 * Exemple : une entrée {@code { "id": "eduscol", "provider": "eduscol", "providerLabel": "Éduscol", … }}
 * est proposée dans la recherche et rattachée au fournisseur « eduscol », que chaque établissement peut masquer.
 */
public class FreeCatalogue {
    public static final String RESOURCE_FILE = "free-resources.json";

    private final List<JsonObject> resources;

    public FreeCatalogue(JsonArray entries) {
        this.resources = new ArrayList<>();
        for (Object entry : entries) {
            if (entry instanceof JsonObject) {
                JsonObject resource = (JsonObject) entry;
                // Une entrée sans identifiant, adresse ou fournisseur ne peut être ni retrouvée ni masquée : écartée.
                if (!isBlank(resource.getString("id")) && !isBlank(resource.getString("link"))
                        && !isBlank(resource.getString("provider"))) {
                    resources.add(resource);
                }
            }
        }
    }

    /** Charge le catalogue livré avec le module ; vide si le fichier est absent ou illisible. */
    public static FreeCatalogue load() {
        try (InputStream in = FreeCatalogue.class.getClassLoader().getResourceAsStream(RESOURCE_FILE)) {
            if (in == null) return new FreeCatalogue(new JsonArray());
            return new FreeCatalogue(new JsonArray(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
        } catch (IOException | RuntimeException e) {
            return new FreeCatalogue(new JsonArray());
        }
    }

    public List<JsonObject> resources() {
        return resources;
    }

    /** Fournisseurs du catalogue : code → libellé, dans l'ordre d'apparition. Exemple : {@code {"lumni": "Lumni Enseignement"}}. */
    public Map<String, String> providers() {
        Map<String, String> providers = new LinkedHashMap<>();
        for (JsonObject resource : resources) {
            String code = resource.getString("provider");
            providers.putIfAbsent(code, resource.getString("providerLabel", code));
        }
        return providers;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
