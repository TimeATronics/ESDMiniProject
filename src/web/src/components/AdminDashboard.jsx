import { useEffect, useState } from "react";
import { api } from "../api";
import { date, dateTime, errorText, money } from "../format";
import AssignmentEditor from "./AssignmentEditor.jsx";
import DataTable from "./DataTable.jsx";
import Modal from "./Modal.jsx";

const TODAY = new Date().toISOString().slice(0, 10);

const EMPTY_USER = { rollNumber: "", firstName: "", lastName: "", email: "", role: "STUDENT" };
const EMPTY_BILL = { description: "", amount: "", billDate: TODAY, deadline: TODAY, studentIds: [] };

export default function AdminDashboard() {
  const [tab, setTab] = useState("users");
  const [students, setStudents] = useState([]);
  const [bills, setBills] = useState([]);
  const [payments, setPayments] = useState([]);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");

  async function load() {
    try {
      const [studentData, billData, paymentData] = await Promise.all([
        api("/admin/users"),
        api("/admin/bills"),
        api("/admin/payments")
      ]);
      setStudents(studentData);
      setBills(billData.content);
      setPayments(paymentData.content);
      setError("");
    } catch (caught) {
      setError(errorText(caught));
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function perform(request, title, message) {
    setError("");
    setNotice("");
    try {
      await request();
      setNotice({ title, message });
      await load();
      return true;
    } catch (caught) {
      setError(errorText(caught));
      return false;
    }
  }

  return (
    <div className="page">
      {error && <p className="notice error">{error}</p>}

      <nav className="tabs">
        {["users", "bills", "payments"].map((name) => (
          <button
            key={name}
            type="button"
            className={tab === name ? "active" : ""}
            onClick={() => setTab(name)}
          >
            {name[0].toUpperCase() + name.slice(1)}
          </button>
        ))}
      </nav>

      {tab === "users" && <UsersTab students={students} perform={perform} />}
      {tab === "bills" && (
        <BillsTab
          students={students.filter((user) => user.role === "STUDENT")}
          bills={bills}
          perform={perform}
          load={load}
        />
      )}
      {tab === "payments" && <PaymentsTab payments={payments} perform={perform} />}

      {notice && (
        <Modal title={notice.title} message={notice.message} onClose={() => setNotice(null)} />
      )}
    </div>
  );
}

function UsersTab({ students, perform }) {
  const [form, setForm] = useState(EMPTY_USER);
  const [editing, setEditing] = useState(null);

  function change(event) {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }));
  }

  async function submit(event) {
    event.preventDefault();
    const body = (values) => JSON.stringify({
      rollNumber: values.role === "STUDENT" ? values.rollNumber : null,
      firstName: values.firstName,
      lastName: values.lastName,
      email: values.email,
      role: values.role
    });

    if (editing) {
      if (await perform(
        () => api(`/admin/users/${editing.id}`, { method: "PUT", body: body(editing.form) }),
        "User updated",
        "The account has been saved."
      )) {
        setEditing(null);
      }
      return;
    }
    if (await perform(
      () => api("/admin/users", { method: "POST", body: body(form) }),
      "User added",
      "The account can now sign in with that Google account."
    )) {
      setForm(EMPTY_USER);
    }
  }

  async function remove(user) {
    if (!window.confirm(`Delete ${user.email}?`)) return;
    await perform(
      () => api(`/admin/users/${user.userId}`, { method: "DELETE" }),
      "User deleted",
      "The account has been removed."
    );
  }

  const values = editing ? editing.form : form;
  const field = editing ? editField(editing, setEditing) : change;

  return (
    <div className="columns">
      <section className="panel">
        <h2>{editing ? "Edit user" : "Add user"}</h2>
        <form className="stack" onSubmit={submit}>
          <select name="role" aria-label="Role" value={values.role} onChange={field}>
            <option value="STUDENT">Student</option>
            <option value="ADMIN">Admin</option>
          </select>
          {values.role === "STUDENT" && (
            <input name="rollNumber" placeholder="Roll number" aria-label="Roll number" maxLength="20" value={values.rollNumber} onChange={field} required />
          )}
          <input name="firstName" placeholder="First name" aria-label="First name" maxLength="60" value={values.firstName} onChange={field} required />
          <input name="lastName" placeholder="Last name" aria-label="Last name" maxLength="60" value={values.lastName} onChange={field} required />
          <input name="email" type="email" placeholder="Google email" aria-label="Google email" maxLength="120" value={values.email} onChange={field} required />
          <div className="row">
            <button type="submit" className="primary">{editing ? "Save" : "Add"}</button>
            {editing && (
              <button type="button" className="ghost" onClick={() => setEditing(null)}>Cancel</button>
            )}
          </div>
        </form>
      </section>

      <section className="panel">
        <h2>Users</h2>
        <DataTable
          empty="No users"
          getKey={(user) => user.userId}
          rows={students}
          columns={[
            { header: "Role", render: (user) => user.role },
            { header: "Roll number", render: (user) => user.rollNumber || "-" },
            { header: "Name", render: (user) => `${user.firstName} ${user.lastName}` },
            { header: "Email", render: (user) => user.email }
          ]}
          actions={{
            header: "Actions",
            render: (user) => (
              <div className="actions">
                <button
                  type="button"
                  className="outline-blue"
                  onClick={() => {
                    setEditing({
                      id: user.userId,
                      form: {
                        rollNumber: user.rollNumber || "",
                        firstName: user.firstName,
                        lastName: user.lastName,
                        email: user.email,
                        role: user.role
                      }
                    });
                    setForm(EMPTY_USER);
                  }}
                >
                  Edit
                </button>
                <button type="button" className="solid-red" onClick={() => remove(user)}>
                  Delete
                </button>
              </div>
            )
          }}
        />
      </section>
    </div>
  );
}
function BillsTab({ students, bills, perform, load }) {
  const [form, setForm] = useState(EMPTY_BILL);
  const [editing, setEditing] = useState(null);
  const [assigning, setAssigning] = useState(null);

  function change(event) {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }));
  }

  function toggle(studentId) {
    setForm((current) => ({
      ...current,
      studentIds: current.studentIds.includes(studentId)
        ? current.studentIds.filter((id) => id !== studentId)
        : [...current.studentIds, studentId]
    }));
  }

  async function submit(event) {
    event.preventDefault();
    if (editing) {
      const { id, form: values } = editing;
      if (await perform(
        () => api(`/admin/bills/${id}`, {
          method: "PUT",
          body: JSON.stringify({ ...values, amount: Number(values.amount) })
        }),
        "Bill updated",
        "The bill details have been saved."
      )) {
        setEditing(null);
      }
      return;
    }
    if (await perform(
      () => api("/admin/bills", {
        method: "POST",
        body: JSON.stringify({ ...form, amount: Number(form.amount) })
      }),
      "Bill added",
      "The bill has been created and assigned."
    )) {
      setForm(EMPTY_BILL);
    }
  }

  async function remove(bill) {
    if (!window.confirm(`Delete "${bill.description}"?`)) return;
    await perform(
      () => api(`/admin/bills/${bill.billId}`, { method: "DELETE" }),
      "Bill deleted",
      "The bill and its assignments have been removed."
    );
  }

  const values = editing ? editing.form : form;
  const field = editing ? editField(editing, setEditing) : change;

  return (
    <div className="columns">
      <section className="panel">
        <h2>{editing ? "Edit bill" : assigning ? "Assign bill" : "Add bill"}</h2>

        {assigning ? (
          <AssignmentEditor
            key={assigning.billId}
            bill={assigning}
            students={students}
            onSaved={async () => {
              setAssigning(null);
              await load();
            }}
            onCancel={() => setAssigning(null)}
          />
        ) : (
          <form className="stack" onSubmit={submit}>
            <input name="description" placeholder="Description" aria-label="Description" maxLength="255" value={values.description} onChange={field} required />
            <input name="amount" type="number" min="0.01" step="0.01" placeholder="Amount" aria-label="Amount" value={values.amount} onChange={field} required />
            <label className="field">
              Bill date
              <input name="billDate" type="date" value={values.billDate} onChange={field} required />
            </label>
            <label className="field">
              Deadline
              <input name="deadline" type="date" value={values.deadline} onChange={field} required />
            </label>
            {!editing && (
              <fieldset className="picker">
                {students.map((student) => (
                  <label key={student.userId}>
                    <input
                      type="checkbox"
                      checked={form.studentIds.includes(student.userId)}
                      onChange={() => toggle(student.userId)}
                    />
                    {student.rollNumber} {student.firstName} {student.lastName}
                  </label>
                ))}
              </fieldset>
            )}
            <div className="row">
              <button type="submit" className="primary">{editing ? "Save" : "Add"}</button>
              {editing && (
                <button type="button" className="ghost" onClick={() => setEditing(null)}>Cancel</button>
              )}
            </div>
          </form>
        )}
      </section>

      <section className="panel">
        <h2>Bills</h2>
        <DataTable
          empty="No bills"
          getKey={(bill) => bill.billId}
          rows={bills}
          columns={[
            { header: "Description", render: (bill) => bill.description },
            { header: "Amount", render: (bill) => money(bill.amount) },
            { header: "Deadline", render: (bill) => date(bill.deadline) },
            { header: "Students", render: (bill) => bill.assignedStudentCount },
            { header: "Created by", render: (bill) => bill.createdBy }
          ]}
          actions={{
            header: "Actions",
              render: (bill) => (
                <div className="actions">
                  <button
                    type="button"
                    className="outline-blue"
                    onClick={() => {
                      setEditing({
                        id: bill.billId,
                        form: {
                          description: bill.description,
                          amount: String(bill.amount),
                          billDate: bill.billDate,
                          deadline: bill.deadline
                        }
                      });
                      setAssigning(null);
                      setForm(EMPTY_BILL);
                    }}
                  >
                    Edit
                  </button>
                  <button
                    type="button"
                    className="solid-green"
                    onClick={() => {
                      setAssigning(bill);
                      setEditing(null);
                    }}
                  >
                    Assign
                  </button>
                  <button type="button" className="solid-red" onClick={() => remove(bill)}>
                    Delete
                  </button>
                </div>
              )
            }}
        />
      </section>
    </div>
  );
}

function PaymentsTab({ payments, perform }) {
  const [editing, setEditing] = useState(null);

  async function submit(event) {
    event.preventDefault();
    const { id, form } = editing;
    if (await perform(
      () => api(`/admin/payments/${id}`, {
        method: "PUT",
        body: JSON.stringify({
          paymentDate: form.paymentDate,
          description: form.description || null
        })
      }),
      "Payment updated",
      "The date and note have been corrected. The amount stays as recorded."
    )) {
      setEditing(null);
    }
  }

  async function remove(payment) {
    if (!window.confirm(`Void ${money(payment.amount)} from ${payment.studentName}?`)) return;
    await perform(
      () => api(`/admin/payments/${payment.paymentId}`, { method: "DELETE" }),
      "Payment voided",
      "The payment has been removed from the student's ledger."
    );
  }

  return (
    <div className="page">
      {editing && (
        <section className="panel">
          <h2>Edit payment</h2>
          <form className="stack" onSubmit={submit}>
            <label className="field">
              Amount (fixed)
              <input type="text" value={money(editing.form.amount)} readOnly />
            </label>
            <input
              name="paymentDate"
              type="datetime-local"
              aria-label="Payment date"
              value={editing.form.paymentDate}
              onChange={editField(editing, setEditing)}
              required
            />
            <input
              name="description"
              type="text"
              maxLength="255"
              placeholder="Note"
              aria-label="Note"
              value={editing.form.description}
              onChange={editField(editing, setEditing)}
            />
            <div className="row">
              <button type="submit" className="primary">Save</button>
              <button type="button" className="ghost" onClick={() => setEditing(null)}>Cancel</button>
            </div>
          </form>
        </section>
      )}

      <section className="panel">
        <h2>Payments</h2>
        <DataTable
          empty="No payments"
          getKey={(payment) => payment.paymentId}
          rows={payments}
          columns={[
            { header: "Date", render: (payment) => dateTime(payment.paymentDate) },
            {
              header: "Student",
              render: (payment) => (
                <>
                  {payment.studentName}
                  <span className="sub">{payment.rollNumber}</span>
                </>
              )
            },
            { header: "Bill", render: (payment) => payment.billDescription },
            { header: "Note", render: (payment) => payment.description },
            {
              header: "Amount",
              render: (payment) => (
                <>
                  {money(payment.amount)}
                  {payment.edited && <span className="badge">EDITED</span>}
                </>
              )
            }
          ]}
          actions={{
            header: "Actions",
              render: (payment) => (
                <div className="actions">
                  <button
                    type="button"
                    className="outline-blue"
                    onClick={() => setEditing({
                      id: payment.paymentId,
                      form: {
                        amount: String(payment.amount),
                        paymentDate: payment.paymentDate.slice(0, 16),
                        description: payment.description || ""
                      }
                    })}
                  >
                    Edit
                  </button>
                  <button type="button" className="solid-red" onClick={() => remove(payment)}>
                    Void
                  </button>
                </div>
              )
            }}
        />
      </section>
    </div>
  );
}

function editField(editing, setEditing) {
  return (event) => {
    const { name, value } = event.target;
    setEditing((current) => ({ ...current, form: { ...current.form, [name]: value } }));
  };
}
