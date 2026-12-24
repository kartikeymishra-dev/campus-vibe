import { create } from "zustand";
const read = () => { try { return localStorage.getItem("theme") === "dark"; } catch { return false; } };
const apply = (dark: boolean) => document.documentElement.classList.toggle("dark", dark);
apply(read());
export const useTheme = create<{ dark: boolean; toggle: () => void }>((set, get) => ({
  dark: read(),
  toggle: () => {
    const dark = !get().dark;
    apply(dark);
    try { localStorage.setItem("theme", dark ? "dark" : "light"); } catch { /* storage blocked: theme lasts this visit */ }
    set({ dark });
  },
}));
