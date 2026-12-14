import { useUser } from "@open-ent/react";
import { useEffect, useState } from "react";

import { useFavorite } from "./useFavorite";
import { useSearchQuery } from "../services/api/search.service";
import { Pin } from "~/model/Pin.model";
import { Resource } from "~/model/Resource.model";
import { SearchResultCategory } from "~/model/SearchResultCategory";
import { usePinProvider } from "~/providers/PinProvider";

export const useSearch = (query: any, idSelectedStructure: string) => {
  const { pins } = usePinProvider();
  const [allResources, setAllResources] = useState<Resource[] | null>(null);
  const { favorites } = useFavorite();
  // Sans structure résolue, la requête partait avec `structureIds=` vide : on attend la structure.
  // On attend la structure de l'usager (sinon la requête partait avec `structureIds=` vide) ; sans
  // aucune structure, on interroge quand même.
  const { user } = useUser();
  const skip = !idSelectedStructure && (user?.structures?.length ?? 0) > 0;
  const {
    data,
    error,
    isLoading: isQueryLoading,
    isUninitialized,
    refetch,
  } = useSearchQuery(
    { jsondata: query, idStructure: idSelectedStructure },
    { skip },
  );
  const isLoading = isQueryLoading || isUninitialized;

  useEffect(() => {
    if (!isLoading) {
      const searchResult: SearchResultCategory[] = data;

      const signets = searchResult?.find(
        (result) =>
          result?.data?.source == "fr.openent.mediacentre.source.Signet",
      );
      const moodle = searchResult?.find(
        (result) =>
          result?.data?.source == "fr.openent.mediacentre.source.Moodle",
      );
      const gar = searchResult?.find(
        (result) => result?.data?.source == "fr.openent.mediacentre.source.GAR",
      );
      const pmb = searchResult?.find(
        (result) => result?.data?.source == "fr.openent.mediacentre.source.PMB",
      );
      const free = searchResult?.find(
        (result) =>
          result?.data?.source == "fr.openent.mediacentre.source.FreeResource",
      );
      let signetResources = signets?.data?.resources || [];
      let moodleResources = moodle?.data?.resources || [];
      let garResources = gar?.data?.resources || [];
      let pmbResources = pmb?.data?.resources || [];
      // Ressources gratuites : jamais épinglées (aucun identifiant stable côté épingle).
      const freeResources = free?.data?.resources || [];

      // map with pins
      if (pins) {
        signetResources = signetResources.map((signetResource: Resource) => ({
          ...signetResource,
          is_pinned: pins.some(
            (pin: Pin) =>
              pin?.id == signetResource?.id &&
              pin.source === "fr.openent.mediacentre.source.Signet",
          ),
        }));
        moodleResources = moodleResources.map((moodleResource: Resource) => ({
          ...moodleResource,
          is_pinned: pins.some(
            (pin: Pin) =>
              pin?.id == moodleResource?.id &&
              pin.source === "fr.openent.mediacentre.source.Moodle",
          ),
        }));
        garResources = garResources.map((garResource: Resource) => ({
          ...garResource,
          is_pinned: pins.some(
            (pin: Pin) =>
              pin?.id == garResource?.id &&
              pin.source === "fr.openent.mediacentre.source.GAR",
          ),
        }));
        pmbResources = pmbResources.map((pmbResource: Resource) => ({
          ...pmbResource,
          is_pinned: pins.some(
            (pin: Pin) =>
              pin?.id == pmbResource?.id &&
              pin.source === "fr.openent.mediacentre.source.PMB",
          ),
        }));
      }

      setAllResources([
        ...garResources,
        ...signetResources,
        ...moodleResources,
        ...pmbResources,
        ...freeResources,
      ]);
    }
  }, [data, isLoading, favorites, pins]);

  return {
    allResources,
    error,
    isLoading,
    refetch,
  };
};
