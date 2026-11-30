import { useState } from "react";

const NUMERIC = ["Total", "Paid", "Outstanding", "Amount"];
const PAGE_SIZE = 5;

function align(header) {
  return NUMERIC.includes(header) ? "right" : "";
}

export default function DataTable({ columns, actions, rows, getKey, empty }) {
  const [page, setPage] = useState(0);

  // Keep the current page valid after rows shrink (a payment, a delete).
  const boundedPage = Math.min(page, Math.max(0, Math.ceil(rows.length / PAGE_SIZE) - 1));

  if (rows.length === 0) {
    return <p className="empty">{empty}</p>;
  }

  const current = Math.min(page, Math.max(0, Math.ceil(rows.length / PAGE_SIZE) - 1));

  const pages = Math.ceil(rows.length / PAGE_SIZE);
  const current = Math.min(page, pages - 1);
  const visible = rows.slice(current * PAGE_SIZE, current * PAGE_SIZE + PAGE_SIZE);

  return (
    <>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              {columns.map((column) => (
                <th key={column.header} className={align(column.header)}>
                  {column.header}
                </th>
              ))}
              {actions && <th>{actions.header}</th>}
            </tr>
          </thead>
          <tbody>
            {visible.map((row) => (
              <tr key={getKey(row)}>
                {columns.map((column) => (
                  <td key={column.header} className={align(column.header)}>
                    {column.render(row)}
                  </td>
                ))}
                {actions && <td>{actions.render(row)}</td>}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {pages > 1 && (
        <div className="pager">
          <button type="button" disabled={current === 0} onClick={() => setPage(current - 1)}>
            Previous
          </button>
          <span>
            {current + 1} / {pages}
          </span>
          <button
            type="button"
            disabled={current === pages - 1}
            onClick={() => setPage(current + 1)}
          >
            Next
          </button>
        </div>
      )}
    </>
  );
}
