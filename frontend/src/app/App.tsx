import { Route, Routes } from "react-router";
import { AppShell, links } from "./AppShell";
import { Login, Protected, Register, Verify } from "./auth-pages";
import { ComingSoon, Landing, NotFound } from "./pages";
export function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/verify" element={<Verify />} />
      <Route element={<Protected />}><Route element={<AppShell />}>
        {links.map(([path, title]) => <Route key={path} path={path} element={<ComingSoon title={title} />} />)}
      </Route></Route>
      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}
