import React, { useRef, useCallback } from "react";

export default function RecordTable({
  fields,
  records,
  loading,
  hasMore,
  onLoadMore,
  onEdit,
  onDelete
}) {
  const observerRef = useRef(null);

  // IntersectionObserver-based infinite scroll: when the sentinel row
  // scrolls into view, fetch the next page of 20 records.
  const sentinelRef = useCallback(
    (node) => {
      if (loading) return;
      if (observerRef.current) observerRef.current.disconnect();

      observerRef.current = new IntersectionObserver((entries) => {
        if (entries[0].isIntersecting && hasMore) {
          onLoadMore();
        }
      });

      if (node) observerRef.current.observe(node);
    },
    [loading, hasMore, onLoadMore]
  );

  if (!loading && records.length === 0) {
    return <p className="empty-state">No records found for this object.</p>;
  }

  return (
    <div className="table-wrapper">
      <table>
        <thead>
          <tr>
            {fields.map((f) => (
              <th key={f.name}>{f.label}</th>
            ))}
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          {records.map((rec, idx) => (
            <tr key={rec.Id} ref={idx === records.length - 1 ? sentinelRef : null}>
              {fields.map((f) => (
                <td key={f.name}>{formatValue(rec[f.name])}</td>
              ))}
              <td className="actions-cell">
                <button className="btn small" onClick={() => onEdit(rec)}>
                  Edit
                </button>
                <button className="btn small danger" onClick={() => onDelete(rec)}>
                  Delete
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {loading && <p className="loading-text">Loading more records...</p>}
      {!hasMore && records.length > 0 && (
        <p className="loading-text">End of results ({records.length} loaded)</p>
      )}
    </div>
  );
}

function formatValue(val) {
  if (val === null || val === undefined) return "";
  if (typeof val === "boolean") return val ? "Yes" : "No";
  return String(val);
}
