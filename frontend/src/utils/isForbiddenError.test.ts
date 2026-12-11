import { describe, expect, it } from "vitest";

import { isForbiddenError } from "./isForbiddenError";

describe("isForbiddenError", () => {
  it("reconnaît un refus de droit (401, 403)", () => {
    expect(isForbiddenError({ status: 403, data: {} })).toBe(true);
    expect(isForbiddenError({ status: 401 })).toBe(true);
  });
  it("ignore les autres erreurs et les valeurs vides", () => {
    expect(isForbiddenError({ status: 500 })).toBe(false);
    expect(isForbiddenError({ status: "FETCH_ERROR", error: "x" })).toBe(false);
    expect(isForbiddenError(undefined)).toBe(false);
    expect(isForbiddenError(null)).toBe(false);
  });
});
