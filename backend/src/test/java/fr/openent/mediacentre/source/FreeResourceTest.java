package fr.openent.mediacentre.source;

import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import org.entcore.common.user.UserInfos;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FreeResourceTest {

    private static JsonObject disabled(String structure, String provider) {
        return new JsonObject().put("structureId", structure).put("provider", provider).put("enabled", false);
    }

    @Test
    public void hiddenOnlyWhenDisabledInEveryStructureOfTheUser() {
        List<JsonObject> rows = Arrays.asList(disabled("A", "lumni"), disabled("A", "eduscol"), disabled("B", "eduscol"));
        Set<String> hidden = FreeProviderRules.hiddenProviders(Arrays.asList("A", "B"), rows);
        // Lumni n'est masqué qu'en A : un usager de A et B le voit encore. Éduscol est masqué dans les deux.
        assertEquals(Collections.singleton("eduscol"), hidden);
    }

    @Test
    public void everythingVisibleByDefault() {
        assertTrue(FreeProviderRules.hiddenProviders(Arrays.asList("A"), Collections.emptyList()).isEmpty());
        assertTrue(FreeProviderRules.hiddenProviders(Collections.emptyList(), Arrays.asList(disabled("A", "lumni"))).isEmpty());
        assertTrue(FreeProviderRules.hiddenProviders(null, null).isEmpty());
    }

    @Test
    public void anEnabledRowNeverHides() {
        JsonObject enabled = new JsonObject().put("structureId", "A").put("provider", "lumni").put("enabled", true);
        assertTrue(FreeProviderRules.hiddenProviders(Arrays.asList("A"), Arrays.asList(enabled)).isEmpty());
    }

    @Test
    public void keepVisibleRemovesHiddenProvidersOnly() {
        JsonArray resources = new JsonArray()
                .add(new JsonObject().put("id", "1").put("provider", "lumni"))
                .add(new JsonObject().put("id", "2").put("provider", "eduscol"))
                .add(new JsonObject().put("id", "3"));
        JsonArray visible = FreeProviderRules.keepVisible(resources, Collections.singleton("lumni"));
        assertEquals(2, visible.size());
        assertEquals("2", visible.getJsonObject(0).getString("id"));
        assertEquals("3", visible.getJsonObject(1).getString("id"));
    }

    private static UserInfos userWith(String function, String... scope) {
        UserInfos user = new UserInfos();
        UserInfos.Function f = new UserInfos.Function();
        f.setScope(Arrays.asList(scope));
        Map<String, UserInfos.Function> functions = new HashMap<>();
        functions.put(function, f);
        user.setFunctions(functions);
        return user;
    }

    @Test
    public void adminLocalManagesOnlyItsOwnStructures() {
        UserInfos chef = userWith("ADMIN_LOCAL", "S1");
        assertTrue(FreeProviderRules.canManage(chef, "S1"));
        assertFalse(FreeProviderRules.canManage(chef, "S2"));
    }

    @Test
    public void superAdminManagesAnyStructure() {
        assertTrue(FreeProviderRules.canManage(userWith("SUPER_ADMIN"), "S2"));
    }

    @Test
    public void otherProfilesCannotManage() {
        assertFalse(FreeProviderRules.canManage(new UserInfos(), "S1"));
        assertFalse(FreeProviderRules.canManage(userWith("ADMIN_LOCAL", "S1"), null));
        assertFalse(FreeProviderRules.canManage(null, "S1"));
    }

    @Test
    public void bundledCatalogueIsValidAndExposesProviders() {
        FreeCatalogue catalogue = FreeCatalogue.load();
        assertFalse(catalogue.resources().isEmpty());
        Map<String, String> providers = catalogue.providers();
        assertTrue(providers.containsKey("lumni"));
        assertEquals("Éduscol", providers.get("eduscol"));
        catalogue.resources().forEach(r -> assertTrue(r.getString("link").startsWith("https://")));
    }

    @Test
    public void catalogueDropsEntriesWithoutIdLinkOrProvider() {
        JsonArray entries = new JsonArray()
                .add(new JsonObject().put("id", "ok").put("link", "https://exemple.fr").put("provider", "p"))
                .add(new JsonObject().put("link", "https://exemple.fr").put("provider", "p"))
                .add(new JsonObject().put("id", "x").put("provider", "p"))
                .add(new JsonObject().put("id", "y").put("link", "https://exemple.fr"));
        assertEquals(1, new FreeCatalogue(entries).resources().size());
    }

    @Test
    public void formatMarksTheResourceAsFreeWithItsProvider() {
        JsonObject entry = new JsonObject().put("id", "eduscol").put("title", "Éduscol").put("link", "https://eduscol.education.fr")
                .put("provider", "eduscol").put("providerLabel", "Éduscol");
        JsonObject formatted = new FreeResource().format(entry);
        assertEquals(true, formatted.getBoolean("free"));
        assertEquals("eduscol", formatted.getString("provider"));
        assertEquals("Éduscol", formatted.getJsonArray("editors").getString(0));
        assertEquals(FreeResource.class.getName(), formatted.getString("source"));
    }

    @Test
    public void normalizeBuildsCustomEntryWithSlugProviderAndGeneratedId() {
        JsonObject entry = FreeCatalogue.normalize(new JsonObject()
                .put("title", " Fiches de maths ").put("link", "https://exemple.fr/fiches")
                .put("providerLabel", "Réseau Éditeur Libre").put("levels", new JsonArray().add("6e").add(" ")));
        assertEquals("reseau-editeur-libre", entry.getString("provider"));
        assertEquals("Fiches de maths", entry.getString("title"));
        assertTrue(entry.getString("id").startsWith(FreeCatalogue.CUSTOM_PREFIX));
        // Les valeurs vides sont écartées de la liste des niveaux.
        assertEquals(1, entry.getJsonArray("levels").size());
    }

    @Test
    public void normalizeRejectsUnusableEntries() {
        JsonObject ok = new JsonObject().put("title", "T").put("link", "https://x.fr").put("providerLabel", "P");
        assertTrue(FreeCatalogue.normalize(ok.copy()) != null);
        assertEquals(null, FreeCatalogue.normalize(ok.copy().put("link", "javascript:alert(1)")));
        assertEquals(null, FreeCatalogue.normalize(ok.copy().put("title", " ")));
        assertEquals(null, FreeCatalogue.normalize(ok.copy().put("providerLabel", "")));
        assertEquals(null, FreeCatalogue.normalize(null));
    }

    @Test
    public void normalizeKeepsAnExistingCustomIdButNeverAdoptsABuiltinId() {
        JsonObject base = new JsonObject().put("title", "T").put("link", "https://x.fr").put("providerLabel", "P");
        assertEquals("custom-abc", FreeCatalogue.normalize(base.copy().put("id", "custom-abc")).getString("id"));
        // Un identifiant du fichier livré (ex. « eduscol ») ne peut pas être écrasé : un nouvel identifiant est généré.
        assertFalse("eduscol".equals(FreeCatalogue.normalize(base.copy().put("id", "eduscol")).getString("id")));
    }

    @Test
    public void loadWithMergesCustomResourcesAndTheirProviders() {
        JsonObject custom = FreeCatalogue.normalize(new JsonObject().put("title", "T")
                .put("link", "https://x.fr").put("providerLabel", "Mon Éditeur"));
        FreeCatalogue catalogue = FreeCatalogue.loadWith(Collections.singletonList(custom));
        assertEquals("Mon Éditeur", catalogue.providers().get("mon-editeur"));
        assertTrue(catalogue.providers().containsKey("eduscol"));
    }

    @Test
    public void i18nPlaceholdersUseTheDoubleBracketSyntax() throws Exception {
        // Le front de ce module interpole « [[nom]] » ; « {{nom}} » s'afficherait tel quel à l'écran.
        for (String lang : new String[]{"fr", "en"}) {
            try (java.io.InputStream in = getClass().getClassLoader().getResourceAsStream("i18n/" + lang + ".json")) {
                JsonObject json = new JsonObject(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                for (String key : json.fieldNames()) {
                    if (key.startsWith("mediacentre.free.") || key.startsWith("mediacentre.admin.catalogue.")) {
                        assertFalse(key + " (" + lang + ")", json.getString(key).contains("{{"));
                    }
                }
            }
        }
    }
}
