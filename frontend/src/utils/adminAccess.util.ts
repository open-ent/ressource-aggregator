export type AdminTab = "globals" | "featured" | "gar" | "free" | "catalogue";

type Functions = Record<string, unknown> | undefined | null;

/**
 * Onglets d'administration ouverts à un usager, d'après ses fonctions.
 * Exemple : super-administrateur → les cinq ; chef d'établissement (ADMIN_LOCAL) → « free » seul ; élève → aucun.
 */
export const adminTabsFor = (functions: Functions): AdminTab[] => {
  if (functions?.SUPER_ADMIN) return ["globals", "featured", "gar", "free", "catalogue"];
  if (functions?.ADMIN_LOCAL) return ["free"];
  return [];
};
