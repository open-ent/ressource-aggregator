package fr.openent.mediacentre.source;

import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import org.entcore.common.user.UserInfos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Règles du réglage « ressources gratuites » par établissement, sans accès aux bases (donc testables seules).
 * Par défaut tout est visible : seule une ligne {@code enabled = false} masque un fournisseur.
 */
public final class FreeProviderRules {
    private FreeProviderRules() {
    }

    /**
     * Fournisseurs à masquer pour un usager rattaché à ces établissements : ceux désactivés dans TOUS ses
     * établissements. Exemple : Lumni désactivé en A mais pas en B → visible pour un usager de A et B,
     * masqué pour un usager de A seul.
     *
     * @param structures établissements de la recherche (vide : rien n'est masqué)
     * @param disabledRows lignes {@code {structureId, provider, enabled:false}}
     */
    public static Set<String> hiddenProviders(List<String> structures, List<JsonObject> disabledRows) {
        Set<String> hidden = new HashSet<>();
        if (structures == null || structures.isEmpty() || disabledRows == null) return hidden;
        Map<String, Set<String>> disabledBy = new HashMap<>();
        for (JsonObject row : disabledRows) {
            if (Boolean.FALSE.equals(row.getBoolean("enabled"))) {
                disabledBy.computeIfAbsent(row.getString("provider"), k -> new HashSet<>()).add(row.getString("structureId"));
            }
        }
        disabledBy.forEach((provider, disabledIn) -> {
            if (provider != null && disabledIn.containsAll(structures)) hidden.add(provider);
        });
        return hidden;
    }

    /** Retire des résultats ceux dont le fournisseur est masqué. Un résultat sans fournisseur est conservé. */
    public static JsonArray keepVisible(JsonArray resources, Set<String> hidden) {
        JsonArray visible = new JsonArray();
        for (Object item : resources) {
            if (!(item instanceof JsonObject)) continue;
            JsonObject resource = (JsonObject) item;
            String provider = resource.getString("provider");
            if (provider == null || !hidden.contains(provider)) visible.add(resource);
        }
        return visible;
    }

    /**
     * Qui règle un établissement : le super-administrateur partout, un administrateur local pour les établissements
     * de son périmètre (le chef d'établissement porte cette fonction).
     */
    public static boolean canManage(UserInfos user, String structureId) {
        if (user == null || structureId == null || structureId.isEmpty() || user.getFunctions() == null) return false;
        if (user.getFunctions().containsKey("SUPER_ADMIN")) return true;
        UserInfos.Function adml = user.getFunctions().get("ADMIN_LOCAL");
        return adml != null && adml.getScope() != null && adml.getScope().contains(structureId);
    }
}
