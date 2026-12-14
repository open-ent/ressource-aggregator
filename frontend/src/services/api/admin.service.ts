import { emptySplitApi } from "./emptySplitApi.service";

/**
 * Administration (super-administrateur) : ressources globales, ressources mises en avant, réindexation GAR.
 * Les lectures remontent leurs échecs : une liste vide ne doit pas masquer une panne.
 */
/** Ressource gratuite du catalogue ; « builtin » = livrée avec le module (non supprimable). */
export interface FreeCatalogueEntry {
  id: string;
  provider: string;
  providerLabel: string;
  title: string;
  link: string;
  description?: string;
  levels?: string[];
  disciplines?: string[];
  builtin?: boolean;
}

export const adminApi = emptySplitApi.injectEndpoints({
  endpoints: (builder) => ({
    getAdminGlobals: builder.query<any[], void>({
      query: () => "global/resources/all",
      providesTags: ["AdminChanged"],
      extraOptions: { surfaceErrors: true },
    }),
    createGlobal: builder.mutation({
      query: (payload) => ({ url: "global/resources", method: "POST", body: payload }),
      invalidatesTags: ["AdminChanged", "FavoritesChanged"],
    }),
    updateGlobal: builder.mutation({
      query: ({ id, payload }) => ({ url: `global/resources/${id}`, method: "PUT", body: payload }),
      invalidatesTags: ["AdminChanged", "FavoritesChanged"],
    }),
    deleteGlobal: builder.mutation({
      query: (id: string) => ({ url: `global/resources/${id}`, method: "DELETE" }),
      invalidatesTags: ["AdminChanged", "FavoritesChanged"],
    }),
    getAdminFeatured: builder.query<any[], void>({
      query: () => "featured",
      providesTags: ["AdminChanged"],
      extraOptions: { surfaceErrors: true },
    }),
    createFeatured: builder.mutation({
      query: (payload) => ({ url: "featured", method: "POST", body: payload }),
      invalidatesTags: ["AdminChanged"],
    }),
    deleteFeatured: builder.mutation({
      query: (resourceId: string) => ({ url: `featured?idRessource=${encodeURIComponent(resourceId)}`, method: "DELETE" }),
      invalidatesTags: ["AdminChanged"],
    }),
    // Tous les établissements (super-administrateur) : l'URL absolue court-circuite la base « /mediacentre/ ».
    getAllStructures: builder.query<{ id: string; name: string; UAI?: string | null }[], void>({
      query: () => `${window.location.origin}/directory/structure/admin/list`,
      transformResponse: (rows: any[]) => rows.map((r) => ({ id: r.id, name: r.name, UAI: r.UAI })),
      extraOptions: { surfaceErrors: true },
    }),
    getFreeProviders: builder.query<{ provider: string; label: string; enabled: boolean }[], string>({
      query: (structureId) => `free/providers?structureId=${encodeURIComponent(structureId)}`,
      providesTags: ["AdminChanged"],
      extraOptions: { surfaceErrors: true },
    }),
    setFreeProvider: builder.mutation<void, { structureId: string; provider: string; enabled: boolean }>({
      query: (payload) => ({ url: "free/providers", method: "PUT", body: payload }),
      invalidatesTags: ["AdminChanged"],
    }),
    getFreeCatalogue: builder.query<FreeCatalogueEntry[], void>({
      query: () => "free/catalogue",
      providesTags: ["AdminChanged"],
      extraOptions: { surfaceErrors: true },
    }),
    saveFreeResource: builder.mutation<FreeCatalogueEntry, Partial<FreeCatalogueEntry>>({
      query: (payload) => ({ url: "free/catalogue", method: "POST", body: payload }),
      invalidatesTags: ["AdminChanged"],
    }),
    deleteFreeResource: builder.mutation<void, string>({
      query: (id) => ({ url: `free/catalogue/${encodeURIComponent(id)}`, method: "DELETE" }),
      invalidatesTags: ["AdminChanged"],
    }),
    reindexGar: builder.mutation<{ status?: string; message?: string }, void>({
      query: () => ({ url: "gar/reindex", method: "POST" }),
    }),
  }),
});

export const {
  useGetAdminGlobalsQuery,
  useCreateGlobalMutation,
  useUpdateGlobalMutation,
  useDeleteGlobalMutation,
  useGetAdminFeaturedQuery,
  useCreateFeaturedMutation,
  useDeleteFeaturedMutation,
  useReindexGarMutation,
  useGetAllStructuresQuery,
  useGetFreeProvidersQuery,
  useSetFreeProviderMutation,
  useGetFreeCatalogueQuery,
  useSaveFreeResourceMutation,
  useDeleteFreeResourceMutation,
} = adminApi;
