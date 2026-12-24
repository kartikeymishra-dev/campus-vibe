import { Route, Routes } from "react-router";
import { AppShell, links } from "./AppShell";
import { ComingSoon, Landing, NotFound } from "./pages";
export function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route element={<AppShell />}>
        {links.map(([path, title]) => <Route key={path} path={path} element={<ComingSoon title={title} />} />)}
      </Route>
      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}
