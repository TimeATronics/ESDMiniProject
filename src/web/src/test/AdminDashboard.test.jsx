import { beforeEach, expect, test, vi } from "vitest";
import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { api } from "../api";
import AdminDashboard from "../components/AdminDashboard.jsx";

vi.mock("../api", () => ({
  api: vi.fn()
}));

const students = [
  { userId: 1, rollNumber: "MT2026012", firstName: "Asha", lastName: "Rao", email: "asha@test.local", role: "STUDENT" }
];

const bills = [
  { billId: 1, description: "Semester Fee", amount: 1000, billDate: "2026-11-01", deadline: "2026-12-15", assignedStudentCount: 1 }
];

const payments = [
  { paymentId: 1, studentName: "Asha Rao", rollNumber: "MT2026012", billDescription: "Semester Fee", amount: 250, paymentDate: "2026-11-05T10:15:00", description: "First instalment" }
];

beforeEach(() => {
  api.mockReset();
  api.mockImplementation(async (path, options = {}) => {
    if (path === "/admin/users" && !options.method) return students;
    if (path === "/admin/bills" && !options.method) return { content: bills, totalPages: 1 };
    if (path === "/admin/payments" && !options.method) return { content: payments, totalPages: 1 };
    if (path === "/admin/users" && options.method === "POST") {
      return { userId: 3, ...JSON.parse(options.body) };
    }
    if (path === "/admin/users/1" && options.method === "PUT") {
      return { userId: 1, ...JSON.parse(options.body) };
    }
    if (path === "/admin/bills" && options.method === "POST") {
      return { billId: 2, assignedStudentCount: 0 };
    }
    if (path === "/admin/bills/1" && options.method === "DELETE") {
      return null;
    }
    throw new Error(`Unexpected request: ${path}`);
  });
});

test("adds a user", async () => {
  const user = userEvent.setup();
  render(<AdminDashboard />);

  await screen.findByRole("heading", { name: "Add user" });
  await user.type(screen.getByLabelText("Roll number"), "MT2003");
  await user.type(screen.getByLabelText("First name"), "New");
  await user.type(screen.getByLabelText("Last name"), "Student");
  await user.type(screen.getByLabelText("Google email"), "new@test.local");
  await user.click(screen.getByRole("button", { name: "Add" }));

  await waitFor(() => {
    expect(api).toHaveBeenCalledWith(
      "/admin/users",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({
          rollNumber: "MT2003",
          firstName: "New",
          lastName: "Student",
          email: "new@test.local",
          role: "STUDENT"
        })
      })
    );
  });
  expect(await screen.findByRole("dialog")).toHaveTextContent("User added");});

test("edits an existing student", async () => {
  const user = userEvent.setup();
  render(<AdminDashboard />);

  const row = (await screen.findByText("MT2026012")).closest("tr");
  await user.click(within(row).getByRole("button", { name: "Edit" }));
  expect(await screen.findByRole("heading", { name: "Edit user" })).toBeInTheDocument();

  const lastName = screen.getByLabelText("Last name");
  await user.clear(lastName);
  await user.type(lastName, "Rao-Updated");
  await user.click(screen.getByRole("button", { name: "Save" }));

  await waitFor(() => {
    const call = api.mock.calls.find(
      ([path, options]) => path === "/admin/users/1" && options?.method === "PUT"
    );
    expect(call).toBeTruthy();
    expect(call[1].body).toContain('"lastName":"Rao-Updated"');
  });
});

test("adds a bill with a student assigned", async () => {
  const user = userEvent.setup();
  render(<AdminDashboard />);

  await screen.findByText("MT2026012");
  await user.click(screen.getByRole("button", { name: "Bills" }));
  await screen.findByRole("heading", { name: "Add bill" });

  await user.type(screen.getByLabelText("Description"), "Lab Fee");
  await user.type(screen.getByLabelText("Amount"), "500");
  await user.click(screen.getByRole("checkbox", { name: /MT2026012/ }));
  await user.click(screen.getByRole("button", { name: "Add" }));

  await waitFor(() => {
    const call = api.mock.calls.find(
      ([path, options]) => path === "/admin/bills" && options?.method === "POST"
    );
    expect(call).toBeTruthy();
    expect(call[1].body).toContain('"description":"Lab Fee"');
    expect(call[1].body).toContain('"studentIds":[1]');
  });
});

test("deletes a bill after confirmation", async () => {
  vi.spyOn(window, "confirm").mockReturnValue(true);
  const user = userEvent.setup();
  render(<AdminDashboard />);

  await screen.findByText("MT2026012");
  await user.click(screen.getByRole("button", { name: "Bills" }));
  const row = (await screen.findByText("Semester Fee")).closest("tr");
  await user.click(within(row).getByRole("button", { name: "Delete" }));

  await waitFor(() => {
    expect(api).toHaveBeenCalledWith("/admin/bills/1", { method: "DELETE" });
  });
});

test("lists payments", async () => {
  const user = userEvent.setup();
  render(<AdminDashboard />);

  await screen.findByText("MT2026012");
  await user.click(screen.getByRole("button", { name: "Payments" }));

  expect(await screen.findByText("Asha Rao")).toBeInTheDocument();
  expect(screen.getByText("First instalment")).toBeInTheDocument();
});
