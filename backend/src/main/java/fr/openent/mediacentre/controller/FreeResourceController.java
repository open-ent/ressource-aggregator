package fr.openent.mediacentre.controller;

import fr.openent.mediacentre.service.FreeProviderService;
import fr.openent.mediacentre.service.impl.DefaultFreeProviderService;
import fr.openent.mediacentre.source.FreeCatalogue;
import fr.openent.mediacentre.source.FreeProviderRules;
import fr.wseduc.rs.Get;
import fr.wseduc.rs.Put;
import fr.wseduc.security.ActionType;
import fr.wseduc.security.SecuredAction;
import fr.wseduc.webutils.http.Renders;
import io.vertx.core.eventbus.EventBus;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import org.entcore.common.controller.ControllerHelper;
import org.entcore.common.user.UserUtils;

import java.util.Map;

/**
 * Réglage des ressources gratuites par établissement. Réservé au super-administrateur et aux administrateurs
 * locaux (chef d'établissement) de l'établissement concerné ; les autres profils reçoivent 403.
 */
public class FreeResourceController extends ControllerHelper {
    private final EventBus eb;
    private final FreeProviderService providerService;
    private final Map<String, String> providers = FreeCatalogue.load().providers();

    public FreeResourceController(EventBus eb) {
        super();
        this.eb = eb;
        this.providerService = new DefaultFreeProviderService();
    }

    /** Fournisseurs avec leur état pour un établissement : {@code [{provider, label, enabled}]}. */
    @Get("/free/providers")
    // Authentifié suffit : le droit se vérifie dans le corps (FreeProviderRules.canManage), car le super-administrateur
    // n'a pas forcément le droit d'accès au médiacentre.
    @SecuredAction(value = "", type = ActionType.AUTHENTICATED)
    public void list(HttpServerRequest request) {
        String structureId = request.getParam("structureId");
        UserUtils.getUserInfos(eb, request, user -> {
            if (user == null) {
                Renders.unauthorized(request);
                return;
            }
            if (!FreeProviderRules.canManage(user, structureId)) {
                Renders.forbidden(request);
                return;
            }
            providerService.listForStructure(structureId)
                    .onSuccess(settings -> {
                        JsonArray result = new JsonArray();
                        providers.forEach((code, label) -> result.add(new JsonObject()
                                .put("provider", code)
                                .put("label", label)
                                // Absence de ligne = activé : visible par défaut.
                                .put("enabled", settings.getOrDefault(code, true))));
                        renderJson(request, result);
                    })
                    .onFailure(error -> {
                        log.error("[Mediacentre@FreeResourceController::list] " + error.getMessage());
                        renderError(request);
                    });
        });
    }

    /** Active ou masque un fournisseur : {@code {structureId, provider, enabled}}. */
    @Put("/free/providers")
    // Authentifié suffit : le droit se vérifie dans le corps (FreeProviderRules.canManage), car le super-administrateur
    // n'a pas forcément le droit d'accès au médiacentre.
    @SecuredAction(value = "", type = ActionType.AUTHENTICATED)
    public void update(HttpServerRequest request) {
        UserUtils.getUserInfos(eb, request, user -> {
            if (user == null) {
                Renders.unauthorized(request);
                return;
            }
            request.bodyHandler(body -> {
                JsonObject json;
                try {
                    json = body.toJsonObject();
                } catch (RuntimeException e) {
                    badRequest(request);
                    return;
                }
                String structureId = json.getString("structureId");
                String provider = json.getString("provider");
                Object enabled = json.getValue("enabled");
                if (!FreeProviderRules.canManage(user, structureId)) {
                    Renders.forbidden(request);
                    return;
                }
                if (provider == null || !providers.containsKey(provider) || !(enabled instanceof Boolean)) {
                    badRequest(request);
                    return;
                }
                providerService.setEnabled(structureId, provider, (Boolean) enabled)
                        .onSuccess(v -> ok(request))
                        .onFailure(error -> {
                            log.error("[Mediacentre@FreeResourceController::update] " + error.getMessage());
                            renderError(request);
                        });
            });
        });
    }
}
