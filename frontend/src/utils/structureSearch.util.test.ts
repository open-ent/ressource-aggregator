import { describe, expect, it } from "vitest";

import { filterStructures } from "./structureSearch.util";

const LISTE = [
  { id: "1", name: "Collège André Malraux-Dijon", UAI: "0210001A" },
  { id: "2", name: "Lycée Éluard", UAI: "0220003J" },
  { id: "3", name: "Collège Jules Ferry", UAI: null },
];

describe("filterStructures", () => {
  it("trouve par nom sans tenir compte des accents ni de la casse", () => {
    expect(filterStructures(LISTE, "ELUARD").map((s) => s.id)).toEqual(["2"]);
    expect(filterStructures(LISTE, "andre malraux").map((s) => s.id)).toEqual(["1"]);
  });
  it("trouve par UAI", () => {
    expect(filterStructures(LISTE, "0220003").map((s) => s.id)).toEqual(["2"]);
  });
  it("renvoie tout, trié par nom, pour une saisie vide, dans la limite demandée", () => {
    expect(filterStructures(LISTE, "").map((s) => s.id)).toEqual(["1", "3", "2"]);
    expect(filterStructures(LISTE, "", 2)).toHaveLength(2);
  });
  it("ne renvoie rien si rien ne correspond", () => {
    expect(filterStructures(LISTE, "zzz")).toEqual([]);
  });
});
