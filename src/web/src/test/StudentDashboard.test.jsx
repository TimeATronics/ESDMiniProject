import { beforeEach, expect, test, vi } from "vitest";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { api } from "../api";
import StudentDashboard from "../components/StudentDashboard.jsx";

vi.mock("../api", () => ({
  api: vi.fn()
}));

const bills = [
  {
    studentBillId: 7,
    description: "Semester Fee",
    amount: 1000,
    paidAmount: 250,
    outstandingAmount: 750,
    overdue: false,
    deadline: "2026-12-15"
  }
];

const payments = [
  {
    paymentId: 1,
    billDescription: "Semester Fee",
    amount: 250,
    paymentDate: "2026-11-05T10:15:00",
    description: "First instalment"
  }
];

beforeEach(() => {
  api.mockReset();
  api.mockImplementation(async (path, options = {}) => {
    if (path === "/student/bills" && !options.method) return { content: bills, totalPages: 1 };
    if (path === "/student/payments" && !options.method) return payments;
    if (path === "/student/payments" && options.method === "POST") {
      return { paymentId: 2, billDescription: "Semester Fee", amount: 100, paymentDate: "2026-11-06T10:00:00", description: null };
    }
    throw new Error(`Unexpected request: ${path}`);
  });
});

test("shows due bills and payment history", async () => {
  render(<StudentDashboard />);

  expect(await screen.findByRole("heading", { name: "Due bills" })).toBeInTheDocument();
  expect(screen.getAllByText("Semester Fee").length).toBeGreaterThan(0);
  expect(screen.getByText("First instalment")).toBeInTheDocument();
  expect(screen.getByRole("columnheader", { name: "Outstanding" })).toBeInTheDocument();
});

test("pays an instalment against the bill", async () => {
  const user = userEvent.setup();
  render(<StudentDashboard />);

  await screen.findByRole("heading", { name: "Due bills" });
  const amount = screen.getByLabelText("Amount");
  await user.clear(amount);
  await user.type(amount, "100");
  await user.click(screen.getByRole("button", { name: "Pay" }));

  await waitFor(() => {
    expect(api).toHaveBeenCalledWith(
      "/student/payments",
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ studentBillId: 7, amount: 100, description: null })
      })
    );
  });
  expect(await screen.findByRole("dialog")).toHaveTextContent("Payment recorded");
});

test("shows the backend error when a payment is rejected", async () => {
  api.mockImplementation(async (path, options = {}) => {
    if (path === "/student/bills" && !options.method) return { content: bills, totalPages: 1 };
    if (path === "/student/payments" && !options.method) return payments;
    throw Object.assign(new Error("Payment cannot exceed the outstanding amount of 750.00."), { status: 400 });
  });

  const user = userEvent.setup();
  render(<StudentDashboard />);

  await screen.findByRole("heading", { name: "Due bills" });
  await user.click(screen.getByRole("button", { name: "Pay" }));

  expect(await screen.findByText("Payment cannot exceed the outstanding amount of 750.00."))
    .toBeInTheDocument();
});
