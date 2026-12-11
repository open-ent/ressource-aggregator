/**
 * Vrai quand le serveur a refusé l'accès (401 ou 403) : le compte n'a pas le droit, réessayer ne changera rien.
 * Exemple : le super-administrateur, sans profil ni rôle Médiacentre, reçoit 403 sur « global/resources ».
 * Une erreur réseau ou un 500 ne sont pas concernés : « Réessayer » y garde son sens.
 */
export const isForbiddenError = (error: unknown): boolean => {
  const status = (error as { status?: unknown } | null | undefined)?.status;
  return status === 401 || status === 403;
};
