import { useState } from "react";
import { api } from "../api";
import { errorText } from "../format";

export default function AssignmentEditor({ bill, students, onSaved, onCancel }) {
  const [selected, setSelected] = useState([]);
  const [error, setError] = useState("");

  function toggle(studentId) {
    setSelected((current) =>
      current.includes(studentId)
        ? current.filter((id) => id !== studentId)
        : [...current, studentId]
    );
  }

  async function save(event) {
    event.preventDefault();
    if (selected.length === 0) {
      setError("Select at least one student.");
      return;
    }
    try {
      await api(`/admin/bills/${bill.billId}/assign`, {
        method: "POST",
        body: JSON.stringify({ studentIds: selected })
      });
      await onSaved();
    } catch (caught) {
      setError(errorText(caught));
    }
  }

  return (
    <form className="stack" onSubmit={save}>
      <fieldset className="picker">
        {students.map((student) => (
          <label key={student.userId}>
            <input
              type="checkbox"
              checked={selected.includes(student.userId)}
              onChange={() => toggle(student.userId)}
            />
            {student.rollNumber} {student.firstName} {student.lastName}
          </label>
        ))}
      </fieldset>
      {error && <p className="notice error">{error}</p>}
      <div className="row">
        <button type="submit" className="primary">Assign</button>
        <button type="button" className="ghost" onClick={onCancel}>
          Cancel
        </button>
      </div>
    </form>
  );
}
