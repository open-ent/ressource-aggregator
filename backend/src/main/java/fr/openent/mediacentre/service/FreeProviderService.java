package fr.openent.mediacentre.service;

import io.vertx.core.Future;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Réglage par établissement des fournisseurs de ressources gratuites (visibles par défaut). */
public interface FreeProviderService {
    /** Fournisseurs explicitement réglés pour un établissement : code → activé. Les absents sont activés. */
    Future<Map<String, Boolean>> listForStructure(String structureId);

    /** Active ou masque un fournisseur pour un établissement. */
    Future<Void> setEnabled(String structureId, String provider, boolean enabled);

    /** Fournisseurs à masquer pour un usager de ces établissements (désactivés dans tous). */
    Future<Set<String>> hiddenFor(List<String> structureIds);
}
