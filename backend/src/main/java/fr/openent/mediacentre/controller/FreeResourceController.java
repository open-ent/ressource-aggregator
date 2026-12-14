package fr.openent.mediacentre.controller;

import fr.openent.mediacentre.service.FreeCatalogueService;
import fr.openent.mediacentre.service.FreeProviderService;
import fr.openent.mediacentre.service.impl.DefaultFreeCatalogueService;
import fr.openent.mediacentre.source.FreeResource;
import fr.wseduc.rs.Delete;
import fr.wseduc.rs.Post;
import io.vertx.core.Future;
import java.util.List;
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
    private final FreeCatalogueService catalogueService = new DefaultFreeCatalogueService();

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
            Future.all(providerService.listForStructure(structureId), providers())
                    .map(all -> (Object[]) new Object[]{all.resultAt(0), all.resultAt(1)})
                    .onSuccess(both -> {
                        @SuppressWarnings("unchecked") Map<String, Boolean> settings = (Map<String, Boolean>) both[0];
                        @SuppressWarnings("unchecked") Map<String, String> providers = (Map<String, String>) both[1];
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
                if (provider == null || !(enabled instanceof Boolean)) {
                    badRequest(request);
                    return;
                }
                providers().compose(known -> known.containsKey(provider)
                                ? providerService.setEnabled(structureId, provider, (Boolean) enabled)
                                : Future.<Void>failedFuture(new IllegalArgumentException("unknown provider")))
                        .onSuccess(v -> ok(request))
                        .onFailure(error -> {
                            if (error instanceof IllegalArgumentException) {
                                badRequest(request);
                                return;
                            }
                            log.error("[Mediacentre@FreeResourceController::update] " + error.getMessage());
                            renderError(request);
                        });
            });
        });
    }

    /** Fournisseurs connus (catalogue livré + ressources ajoutées) : code → libellé. */
    private Future<Map<String, String>> providers() {
        return catalogueService.custom()
                .recover(error -> Future.succeededFuture(new java.util.ArrayList<JsonObject>()))
                .map(custom -> FreeCatalogue.loadWith(custom).providers());
    }

    /** Le catalogue ne se gère que par le super-administrateur ; répond 403 sinon et renvoie false. */
    private boolean superAdminOnly(HttpServerRequest request, org.entcore.common.user.UserInfos user) {
        if (user == null) {
            Renders.unauthorized(request);
            return false;
        }
        if (user.getFunctions() == null || !user.getFunctions().containsKey("SUPER_ADMIN")) {
            Renders.forbidden(request);
            return false;
        }
        return true;
    }

    /** Ressources du catalogue : {@code [{…ressource, builtin}]} ; « builtin » = livrée avec le module, non supprimable. */
    @Get("/free/catalogue")
    @SecuredAction(value = "", type = ActionType.AUTHENTICATED)
    public void catalogue(HttpServerRequest request) {
        UserUtils.getUserInfos(eb, request, user -> {
            if (!superAdminOnly(request, user)) return;
            catalogueService.custom().onSuccess(custom -> {
                JsonArray result = new JsonArray();
                FreeCatalogue.load().resources().forEach(r -> result.add(r.copy().put("builtin", true)));
                custom.forEach(r -> result.add(r.copy().put("builtin", false)));
                renderJson(request, result);
            }).onFailure(error -> {
                log.error("[Mediacentre@FreeResourceController::catalogue] " + error.getMessage());
                renderError(request);
            });
        });
    }

    /** Ajoute ou modifie une ressource du catalogue, puis la rend recherchable tout de suite (sans attendre l'heure suivante). */
    @Post("/free/catalogue")
    @SecuredAction(value = "", type = ActionType.AUTHENTICATED)
    public void saveResource(HttpServerRequest request) {
        UserUtils.getUserInfos(eb, request, user -> {
            if (!superAdminOnly(request, user)) return;
            request.bodyHandler(body -> {
                JsonObject entry;
                try {
                    entry = FreeCatalogue.normalize(body.toJsonObject());
                } catch (RuntimeException e) {
                    entry = null;
                }
                if (entry == null) {
                    badRequest(request);
                    return;
                }
                JsonObject saved = entry;
                catalogueService.save(saved).onSuccess(v -> {
                    new FreeResource().amass();
                    renderJson(request, saved);
                }).onFailure(error -> {
                    log.error("[Mediacentre@FreeResourceController::saveResource] " + error.getMessage());
                    renderError(request);
                });
            });
        });
    }

    /** Supprime une ressource ajoutée ; celles livrées avec le module (sans préfixe « custom- ») ne se suppriment pas. */
    @Delete("/free/catalogue/:id")
    @SecuredAction(value = "", type = ActionType.AUTHENTICATED)
    public void deleteResource(HttpServerRequest request) {
        UserUtils.getUserInfos(eb, request, user -> {
            if (!superAdminOnly(request, user)) return;
            String id = request.getParam("id");
            if (id == null || !id.startsWith(FreeCatalogue.CUSTOM_PREFIX)) {
                badRequest(request);
                return;
            }
            catalogueService.delete(id).onSuccess(v -> {
                new FreeResource().amass();
                ok(request);
            }).onFailure(error -> {
                log.error("[Mediacentre@FreeResourceController::deleteResource] " + error.getMessage());
                renderError(request);
            });
        });
    }
}
