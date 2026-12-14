package fr.openent.mediacentre.security;

import fr.wseduc.webutils.http.Binding;
import io.vertx.core.Handler;
import io.vertx.core.http.HttpServerRequest;
import org.entcore.common.http.filter.ResourcesProvider;
import org.entcore.common.user.UserInfos;


public class ViewRight implements ResourcesProvider {
    @Override
    public void authorize(HttpServerRequest resourceRequest, Binding binding, UserInfos user, Handler<Boolean> handler) {
        // Le super-administrateur n'a ni profil ni établissement, donc aucun droit de workflow : sans ce passe-droit, les
        // pages Ressources, Favoris et Manuels répondent 401 (« Impossible de charger les ressources »). Lecture seule :
        // les routes protégées par ce filtre ne modifient rien.
        handler.handle(isSuperAdmin(user) || WorkflowActionUtils.hasRight(user, WorkflowActions.VIEW_RIGHT.toString()));
    }

    /** Vrai pour la fonction SUPER_ADMIN. */
    static boolean isSuperAdmin(UserInfos user) {
        return user != null && user.getFunctions() != null && user.getFunctions().containsKey("SUPER_ADMIN");
    }
}
