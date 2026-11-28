import { useEffect, useState } from "react";
import { api } from "../api";
import { date, dateTime, errorText, money } from "../format";
import DataTable from "./DataTable.jsx";
import Modal from "./Modal.jsx";

export default function StudentDashboard() {
  const [bills, setBills] = useState([]);
  const [payments, setPayments] = useState([]);
  const [error, setError] = useState("");
  const [done, setDone] = useState(null);

  async function load() {
    try {
      const [billData, paymentData] = await Promise.all([
        api("/student/bills"),
        api("/student/payments")
      ]);
      setBills(billData.content);
      setPayments(paymentData);
      setError("");
    } catch (caught) {
      setError(errorText(caught));
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function paid(payment) {
    setDone(payment);
    await load();
  }

  return (
    <div className="page">
      {error && <p className="notice error">{error}</p>}

      <section className="panel">
        <h2>Due bills</h2>
        <DataTable
          empty="No bills due"
          getKey={(bill) => bill.studentBillId}
          rows={bills}
          columns={[
            { header: "Bill", render: (bill) => bill.description },
            { header: "Total", render: (bill) => money(bill.amount) },
            { header: "Paid", render: (bill) => money(bill.paidAmount) },
            { header: "Outstanding", render: (bill) => money(bill.outstandingAmount) },
            {
              header: "Deadline",
              render: (bill) =>
                bill.overdue ? <span className="overdue">Overdue</span> : date(bill.deadline)
            }
          ]}
          actions={{
            header: "Pay",
            render: (bill) => <PayForm bill={bill} onPaid={paid} />
          }}
        />
      </section>

      <section className="panel">
        <h2>Payment history</h2>
        <DataTable
          empty="No payments yet"
          getKey={(payment) => payment.paymentId}
          rows={payments}
          columns={[
            { header: "Date", render: (payment) => dateTime(payment.paymentDate) },
            { header: "Bill", render: (payment) => payment.billDescription },
            { header: "Note", render: (payment) => payment.description },
            { header: "Amount", render: (payment) => money(payment.amount) }
          ]}
        />
      </section>

      {done && (
        <Modal
          title="Payment recorded"
          message={`${money(done.amount)} paid towards ${done.billDescription}.`}
          onClose={() => setDone(null)}
        />
      )}
    </div>
  );
}

function PayForm({ bill, onPaid }) {
  const [amount, setAmount] = useState(bill.outstandingAmount);
  const [note, setNote] = useState("");
  const [error, setError] = useState("");
  const [saving, setSaving] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setError("");
    setSaving(true);
    try {
      const payment = await api("/student/payments", {
        method: "POST",
        body: JSON.stringify({
          studentBillId: bill.studentBillId,
          amount: Number(amount),
          description: note.trim() || null
        })
      });
      setNote("");
      await onPaid(payment);
    } catch (caught) {
      setError(errorText(caught));
    } finally {
      setSaving(false);
    }
  }

  return (
    <form className="pay-row" aria-label={`Pay ${bill.description}`} onSubmit={submit}>
      <input
        type="number"
        min="0.01"
        max={bill.outstandingAmount}
        step="0.01"
        value={amount}
        onChange={(event) => setAmount(event.target.value)}
        aria-label="Amount"
        required
      />
      <button type="submit" className="primary" disabled={saving}>
        {saving ? "Paying..." : "Pay"}
      </button>
      <input
        type="text"
        maxLength="255"
        placeholder="Note"
        value={note}
        onChange={(event) => setNote(event.target.value)}
        aria-label="Note"
      />
      {error && <span className="inline-error">{error}</span>}
    </form>
  );
}
