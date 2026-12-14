export interface SearchResource {
  authors?: string[];
  date?: number;
  description?: string | null;
  disciplines?: string[];
  document_types?: string[];
  editors?: string[];
  favorite?: boolean;
  id?: string | number;
  _id?: string;
  image?: string;
  levels?: string[];
  link?: string;
  url?: string;
  /**
   * Réservation d'un exemplaire dans l'OPAC de l'établissement. Propre aux notices PMB, et
   * absent des notices moissonnées avant l'ajout de la réservation : toujours tester sa
   * présence plutôt que la source.
   */
  reservation_link?: string;
  plain_text?: string[];
  source?: string;
  title?: string;
  favoriteId?: string;
  structure_name?: string;
  structure_uai?: string;
  is_textbook?: boolean;
  /** Ressource gratuite du catalogue (source FreeResource) et son fournisseur affiché. */
  free?: boolean;
  provider?: string;
  provider_label?: string;
  is_pinned?: boolean;
  published?: boolean;
  rights?: [];
  owner_id?: string;
  owner_name?: string;
  orientation?: boolean;
}
