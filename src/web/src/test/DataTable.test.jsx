import { expect, test, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import DataTable from "../components/DataTable.jsx";

const rows = Array.from({ length: 7 }, (_, index) => ({ id: index + 1, name: `Row ${index + 1}` }));

const columns = [{ header: "Name", render: (row) => row.name }];

test("shows five rows per page and pages through the rest", async () => {
  const user = userEvent.setup();
  render(<DataTable columns={columns} rows={rows} getKey={(row) => row.id} empty="Nothing" />);

  expect(screen.getAllByRole("row")).toHaveLength(6);
  expect(screen.getByText("1 / 2")).toBeInTheDocument();
  expect(screen.queryByText("Row 6")).not.toBeInTheDocument();

  await user.click(screen.getByRole("button", { name: "Next" }));

  expect(screen.getByText("Row 6")).toBeInTheDocument();
  expect(screen.getByText("Row 7")).toBeInTheDocument();
  expect(screen.getByText("2 / 2")).toBeInTheDocument();
  expect(screen.queryByText("Row 1")).not.toBeInTheDocument();
});

test("hides the pager when everything fits on one page", () => {
  render(<DataTable columns={columns} rows={rows.slice(0, 3)} getKey={(row) => row.id} empty="Nothing" />);

  expect(screen.queryByRole("button", { name: "Next" })).not.toBeInTheDocument();
});
