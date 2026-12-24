import axios from "axios";
import { create } from "zustand";
export const api = axios.create({ baseURL: "/api/v1" });
export const useAuth = create<{ token: string | null; ready: boolean }>(() => ({ token: null, ready: false }));
export async function post<T>(url: string, body: unknown = {}) {
  await api.get("/auth/csrf");
  return (await api.post<T>(url, body)).data;
}
export async function login(body: unknown) {
  const { accessToken } = await post<{ accessToken: string }>("/auth/login", body);
  useAuth.setState({ token: accessToken, ready: true });
}
let restoring: Promise<void> | undefined;
// One shared request: sending the same refresh token twice would end the session.
export function restore() {
  restoring ??= post<{ accessToken: string }>("/auth/refresh")
    .then((d) => useAuth.setState({ token: d.accessToken, ready: true }))
    .catch(() => useAuth.setState({ token: null, ready: true }))
    .finally(() => { restoring = undefined; });
  return restoring;
}
export async function logout() {
  await post("/auth/logout");
  useAuth.setState({ token: null, ready: true });
}
