import React, { useState } from "react";

// Renders an input appropriate to each Salesforce field's describe() type.
function FieldInput({ field, value, onChange }) {
  const common = {
    id: field.name,
    value: value ?? "",
    onChange: (e) => onChange(field.name, e.target.value),
    disabled: !field.updateable && !field.createable
  };

  if (field.type === "picklist" && field.picklistValues.length > 0) {
    return (
      <select {...common}>
        <option value="">-- Select --</option>
        {field.picklistValues.map((p) => (
          <option key={p.value} value={p.value}>
            {p.label}
          </option>
        ))}
      </select>
    );
  }

  if (field.type === "textarea") {
    return <textarea {...common} rows={3} />;
  }

  if (field.type === "boolean") {
    return (
      <input
        type="checkbox"
        id={field.name}
        checked={!!value}
        onChange={(e) => onChange(field.name, e.target.checked)}
      />
    );
  }

  if (field.type === "date") {
    return <input type="date" {...common} />;
  }

  if (field.type === "double" || field.type === "currency" || field.type === "int" || field.type === "percent") {
    return <input type="number" step="any" {...common} />;
  }

  if (field.type === "email") {
    return <input type="email" {...common} />;
  }

  return <input type="text" {...common} />;
}

export default function RecordForm({ fields, initialValues, mode, onSubmit, onCancel }) {
  const [values, setValues] = useState(initialValues || {});
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  const handleChange = (name, val) => {
    setValues((prev) => ({ ...prev, [name]: val }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      // Strip Id / blank fields before sending on create; SF rejects unwritable fields.
      const payload = {};
      fields.forEach((f) => {
        if (mode === "create" && !f.createable) return;
        if (mode === "edit" && !f.updateable) return;
        if (values[f.name] !== undefined && values[f.name] !== "") {
          payload[f.name] = values[f.name];
        }
      });
      await onSubmit(payload);
    } catch (err) {
      setError(err.response?.data?.details?.[0]?.message || "Failed to save record.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="modal-backdrop">
      <div className="modal">
        <h3>{mode === "create" ? "New Record" : "Edit Record"}</h3>
        <form onSubmit={handleSubmit}>
          {fields.map((field) => (
            <div className="form-row" key={field.name}>
              <label htmlFor={field.name}>
                {field.label}
                {field.required && <span className="required">*</span>}
              </label>
              <FieldInput field={field} value={values[field.name]} onChange={handleChange} />
            </div>
          ))}

          {error && <p className="error-text">{error}</p>}

          <div className="modal-actions">
            <button type="button" className="btn secondary" onClick={onCancel} disabled={saving}>
              Cancel
            </button>
            <button type="submit" className="btn primary" disabled={saving}>
              {saving ? "Saving..." : "Save"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
