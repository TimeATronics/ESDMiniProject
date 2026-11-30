import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import { api, clearToken, getToken, setToken } from "../api";

describe("api client", () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  test("attaches the stored token and parses a successful response", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      text: () => Promise.resolve('{"status":"ok"}')
    });
    vi.stubGlobal("fetch", fetchMock);
    setToken("test-token");

    const result = await api("/health");

    expect(result).toEqual({ status: "ok" });
    expect(fetchMock).toHaveBeenCalledWith(
      "/api/health",
      expect.objectContaining({ headers: expect.any(Headers) })
    );
    const headers = fetchMock.mock.calls[0][1].headers;
    expect(headers.get("Authorization")).toBe("Bearer test-token");
  });

  test("does not attach an Authorization header without a token", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 204,
      text: () => Promise.resolve("")
    });
    vi.stubGlobal("fetch", fetchMock);

    await api("/student/bills");

    const headers = fetchMock.mock.calls[0][1].headers;
    expect(headers.get("Authorization")).toBeNull();
  });

  test("turns an error response into an error with status and field errors", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue({
      ok: false,
      status: 400,
      text: () => Promise.resolve(JSON.stringify({
        message: "Validation failed",
        fieldErrors: { amount: "Amount must be greater than zero." }
      }))
    }));

    await expect(api("/student/bills/1/payments", { method: "POST", body: "{}" }))
      .rejects
      .toMatchObject({
        status: 400,
        message: "Validation failed",
        fieldErrors: { amount: "Amount must be greater than zero." }
      });
  });

  test("token helpers use the browser storage", () => {
    expect(getToken()).toBeNull();
    setToken("abc");
    expect(getToken()).toBe("abc");
    clearToken();
    expect(getToken()).toBeNull();
  });
});
