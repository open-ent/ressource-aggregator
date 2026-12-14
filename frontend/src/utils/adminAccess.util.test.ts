import { describe, expect, it } from "vitest";

import { adminTabsFor } from "./adminAccess.util";

describe("adminTabsFor", () => {
  it("ouvre les cinq onglets au super-administrateur", () => {
    expect(adminTabsFor({ SUPER_ADMIN: {} })).toEqual(["globals", "featured", "gar", "free", "catalogue"]);
  });
  it("ne donne que les ressources gratuites au chef d'établissement", () => {
    expect(adminTabsFor({ ADMIN_LOCAL: { scope: ["S1"] } })).toEqual(["free"]);
  });
  it("ne donne rien aux autres profils, ni sans fonctions", () => {
    expect(adminTabsFor({ SOME_OTHER: {} })).toEqual([]);
    expect(adminTabsFor({})).toEqual([]);
    expect(adminTabsFor(undefined)).toEqual([]);
    expect(adminTabsFor(null)).toEqual([]);
  });
  it("le super-administrateur prime sur l'administrateur local", () => {
    expect(adminTabsFor({ SUPER_ADMIN: {}, ADMIN_LOCAL: {} })).toHaveLength(5);
  });
});
