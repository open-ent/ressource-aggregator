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
    /** Préfixe des identifiants des ressources ajoutées par le super-administrateur (les autres sont livrées avec le module). */
    public static final String CUSTOM_PREFIX = "custom-";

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

    /**
     * Valide et normalise une ressource saisie par le super-administrateur ; {@code null} si elle est inutilisable.
     * Exemple : {@code {"title":"Fiches", "link":"https://x.fr", "providerLabel":"Mon Éditeur"}} devient une entrée de
     * fournisseur « mon-editeur » avec un identifiant « custom-… » généré. Seuls les liens http(s) sont acceptés.
     */
    public static JsonObject normalize(JsonObject input) {
        if (input == null) return null;
        String title = trim(input.getString("title"));
        String link = trim(input.getString("link"));
        String label = trim(input.getString("providerLabel"));
        if (title.isEmpty() || label.isEmpty() || !(link.startsWith("https://") || link.startsWith("http://"))) return null;
        String provider = trim(input.getString("provider"));
        if (provider.isEmpty()) provider = slug(label);
        if (provider.isEmpty()) return null;
        String id = trim(input.getString("id"));
        if (!id.startsWith(CUSTOM_PREFIX)) id = CUSTOM_PREFIX + java.util.UUID.randomUUID();
        return new JsonObject()
                .put("id", id)
                .put("provider", provider)
                .put("providerLabel", label)
                .put("title", title)
                .put("link", link)
                .put("description", trim(input.getString("description")))
                .put("levels", strings(input.getValue("levels")))
                .put("disciplines", strings(input.getValue("disciplines")))
                .put("document_types", strings(input.getValue("document_types")));
    }

    /** Code de fournisseur sans accent ni espace. Exemple : « Réseau Canopé » → « reseau-canope ». */
    public static String slug(String label) {
        String plain = java.text.Normalizer.normalize(label == null ? "" : label, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT);
        return plain.replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
    }

    private static JsonArray strings(Object value) {
        JsonArray result = new JsonArray();
        if (value instanceof JsonArray) {
            for (Object item : (JsonArray) value) {
                if (item instanceof String && !((String) item).trim().isEmpty()) result.add(((String) item).trim());
            }
        }
        return result;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    /** Catalogue livré avec le module complété des ressources ajoutées par le super-administrateur. */
    public static FreeCatalogue loadWith(List<JsonObject> custom) {
        JsonArray entries = new JsonArray();
        load().resources().forEach(entries::add);
        if (custom != null) custom.forEach(entries::add);
        return new FreeCatalogue(entries);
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
