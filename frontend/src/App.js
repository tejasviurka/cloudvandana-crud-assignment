import React, { useEffect, useState, useCallback } from "react";
import * as api from "./api";
import RecordTable from "./components/RecordTable";
import RecordForm from "./components/RecordForm";
import "./index.css";

const PAGE_SIZE = 20;

export default function App() {
  const [checkingAuth, setCheckingAuth] = useState(true);
  const [loggedIn, setLoggedIn] = useState(false);
  const [instanceUrl, setInstanceUrl] = useState(null);

  const [objects, setObjects] = useState([]);
  const [selectedObject, setSelectedObject] = useState("");
  const [fields, setFields] = useState([]);

  const [records, setRecords] = useState([]);
  const [offset, setOffset] = useState(0);
  const [hasMore, setHasMore] = useState(true);
  const [loadingRecords, setLoadingRecords] = useState(false);

  const [formOpen, setFormOpen] = useState(false);
  const [formMode, setFormMode] = useState("create");
  const [editingRecord, setEditingRecord] = useState(null);

  const [banner, setBanner] = useState(null);

  // On load: check session, and surface any ?auth=success / ?auth_error=... from the OAuth redirect
  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.get("auth") === "success") {
      setBanner({ type: "success", text: "Successfully connected to Salesforce." });
    } else if (params.get("auth_error")) {
      setBanner({ type: "error", text: `Login failed: ${params.get("auth_error")}` });
    }
    window.history.replaceState({}, "", window.location.pathname);

    api
      .authStatus()
      .then((data) => {
        setLoggedIn(data.loggedIn);
        setInstanceUrl(data.instanceUrl);
      })
      .finally(() => setCheckingAuth(false));
  }, []);

  // Once logged in, load the dropdown of objects
  useEffect(() => {
    if (loggedIn) {
      api.listObjects().then(setObjects);
    }
  }, [loggedIn]);

  const loadFieldsAndFirstPage = useCallback(async (objectName) => {
    setLoadingRecords(true);
    const fieldData = await api.getFields(objectName);
    setFields(fieldData.fields);

    const page = await api.getRecords(objectName, 0, PAGE_SIZE);
    setRecords(page.records);
    setOffset(page.records.length);
    setHasMore(page.hasMore);
    setLoadingRecords(false);
  }, []);

  const handleSelectObject = (objectName) => {
    setSelectedObject(objectName);
    setRecords([]);
    setOffset(0);
    setHasMore(true);
    if (objectName) loadFieldsAndFirstPage(objectName);
  };

  const handleLoadMore = async () => {
    if (loadingRecords) return;
    setLoadingRecords(true);
    const page = await api.getRecords(selectedObject, offset, PAGE_SIZE);
    setRecords((prev) => [...prev, ...page.records]);
    setOffset((prev) => prev + page.records.length);
    setHasMore(page.hasMore);
    setLoadingRecords(false);
  };

  const refreshFirstPage = async () => {
    const page = await api.getRecords(selectedObject, 0, PAGE_SIZE);
    setRecords(page.records);
    setOffset(page.records.length);
    setHasMore(page.hasMore);
  };

  const openCreateForm = () => {
    setFormMode("create");
    setEditingRecord(null);
    setFormOpen(true);
  };

  const openEditForm = (record) => {
    setFormMode("edit");
    setEditingRecord(record);
    setFormOpen(true);
  };

  const handleFormSubmit = async (payload) => {
    if (formMode === "create") {
      await api.createRecord(selectedObject, payload);
      setBanner({ type: "success", text: "Record created." });
    } else {
      await api.updateRecord(selectedObject, editingRecord.Id, payload);
      setBanner({ type: "success", text: "Record updated." });
    }
    setFormOpen(false);
    refreshFirstPage();
  };

  const handleDelete = async (record) => {
    if (!window.confirm(`Delete this ${selectedObject} record permanently?`)) return;
    await api.deleteRecord(selectedObject, record.Id);
    setBanner({ type: "success", text: "Record deleted." });
    setRecords((prev) => prev.filter((r) => r.Id !== record.Id));
  };

  const handleLogout = async () => {
    await api.logout();
    setLoggedIn(false);
    setSelectedObject("");
    setRecords([]);
  };

  if (checkingAuth) {
    return <div className="center-screen">Checking session...</div>;
  }

  if (!loggedIn) {
    return (
      <div className="center-screen">
        <div className="login-card">
          <h1>Salesforce CRUD Console</h1>
          <p>Manage Accounts, Opportunities, Leads, Contacts, and Cases without the native UI.</p>
          {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}
          <button className="btn primary large" onClick={api.login}>
            Log in with Salesforce
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="app">
      <header className="topbar">
        <h1>Salesforce CRUD Console</h1>
        <div className="topbar-right">
          {instanceUrl && <span className="org-info">{instanceUrl.replace("https://", "")}</span>}
          <button className="btn secondary" onClick={handleLogout}>
            Log out
          </button>
        </div>
      </header>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="toolbar">
        <select value={selectedObject} onChange={(e) => handleSelectObject(e.target.value)}>
          <option value="">-- Select an Object --</option>
          {objects.map((o) => (
            <option key={o.apiName} value={o.apiName}>
              {o.label}
            </option>
          ))}
        </select>

        {selectedObject && (
          <button className="btn primary" onClick={openCreateForm}>
            + New {selectedObject}
          </button>
        )}
      </div>

      {selectedObject && fields.length > 0 && (
        <RecordTable
          fields={fields}
          records={records}
          loading={loadingRecords}
          hasMore={hasMore}
          onLoadMore={handleLoadMore}
          onEdit={openEditForm}
          onDelete={handleDelete}
        />
      )}

      {formOpen && (
        <RecordForm
          fields={fields}
          mode={formMode}
          initialValues={formMode === "edit" ? editingRecord : {}}
          onSubmit={handleFormSubmit}
          onCancel={() => setFormOpen(false)}
        />
      )}
    </div>
  );
}
