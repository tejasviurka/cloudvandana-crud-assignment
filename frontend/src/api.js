import axios from "axios";

const API_BASE_URL = process.env.REACT_APP_API_BASE_URL || "http://localhost:8080";

const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true // required so the session cookie is sent with every request
});

export const authStatus = () => api.get("/auth/status").then((r) => r.data);
export const login = () => {
  window.location.href = `${API_BASE_URL}/auth/login`;
};
export const logout = () => api.post("/auth/logout").then((r) => r.data);

export const listObjects = () => api.get("/api/objects").then((r) => r.data);
export const getFields = (objectName) =>
  api.get(`/api/objects/${objectName}/fields`).then((r) => r.data);

export const getRecords = (objectName, offset, limit = 20) =>
  api
    .get(`/api/objects/${objectName}/records`, { params: { offset, limit } })
    .then((r) => r.data);

export const createRecord = (objectName, values) =>
  api.post(`/api/objects/${objectName}/records`, values).then((r) => r.data);

export const updateRecord = (objectName, id, values) =>
  api.patch(`/api/objects/${objectName}/records/${id}`, values).then((r) => r.data);

export const deleteRecord = (objectName, id) =>
  api.delete(`/api/objects/${objectName}/records/${id}`).then((r) => r.data);

export default api;
