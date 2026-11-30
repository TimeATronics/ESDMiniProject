import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { act, render, screen, waitFor } from "@testing-library/react";
import { api } from "../api";
import LoginPage from "../components/LoginPage.jsx";

vi.mock("../api", () => ({
  api: vi.fn()
}));

beforeEach(() => {
  api.mockReset();
  delete window.google;
});

afterEach(() => {
  delete window.google;
});

test("explains when Google sign-in is not configured", () => {
  render(<LoginPage clientId="" onLogin={vi.fn()} />);
  expect(screen.getByRole("heading", { name: "Student Fee Payment" })).toBeInTheDocument();
  expect(screen.getByText("Google sign-in could not be loaded.")).toBeInTheDocument();
});

test("exchanges the Google credential for an app token", async () => {
  const initialize = vi.fn();
  window.google = { accounts: { id: { initialize, renderButton: vi.fn() } } };
  api.mockResolvedValue({ accessToken: "app-token", name: "Asha Rao", role: "STUDENT" });
  const onLogin = vi.fn();

  render(<LoginPage clientId="test-client.apps.googleusercontent.com" onLogin={onLogin} />);
  await waitFor(() => expect(initialize).toHaveBeenCalled());

  await act(async () => {
    await initialize.mock.calls[0][0].callback({ credential: "google-credential" });
  });

  expect(api).toHaveBeenCalledWith(
    "/auth/google",
    expect.objectContaining({
      method: "POST",
      body: JSON.stringify({ idToken: "google-credential" })
    })
  );
  expect(onLogin).toHaveBeenCalledWith(expect.objectContaining({ accessToken: "app-token" }));
});

test("shows the backend message when the account is rejected", async () => {
  const initialize = vi.fn();
  window.google = { accounts: { id: { initialize, renderButton: vi.fn() } } };
  api.mockRejectedValue(Object.assign(
    new Error("This Google account is not registered as a student."),
    { status: 403 }
  ));

  render(<LoginPage clientId="test-client.apps.googleusercontent.com" onLogin={vi.fn()} />);
  await waitFor(() => expect(initialize).toHaveBeenCalled());

  await act(async () => {
    await initialize.mock.calls[0][0].callback({ credential: "wrong-account" });
  });

  expect(await screen.findByText("This Google account is not registered as a student."))
    .toBeInTheDocument();
});
