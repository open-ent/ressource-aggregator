export interface StructureLite {
  id: string;
  name: string;
  UAI?: string | null;
}

const plain = (text: string): string =>
  text.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase();

/**
 * Établissements dont le nom ou l'UAI contient la saisie (sans tenir compte des accents ni de la casse), triés par nom.
 * Exemple : « malraux » ou « 0210 » retrouvent « Collège André Malraux-Dijon » ; une saisie vide renvoie les premiers.
 */
export const filterStructures = (structures: StructureLite[], query: string, limit = 10): StructureLite[] => {
  const q = plain(query.trim());
  return structures
    .filter((s) => !q || plain(s.name).includes(q) || plain(s.UAI ?? "").includes(q))
    .sort((a, b) => a.name.localeCompare(b.name, "fr"))
    .slice(0, limit);
};
