import { Route, Routes } from "react-router";
import { ProfilePage } from "@/features/social/ProfilePage";
import { UserSearchPage } from "@/features/social/UserSearchPage";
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
        {links.map(([path, title]) => {
          if (path === "/explore") return <Route key={path} path={path} element={<UserSearchPage />} />;
          if (path === "/profile") return <Route key={path} path={path} element={<ProfilePage />} />;
          return <Route key={path} path={path} element={<ComingSoon title={title} />} />;
        })}
        <Route path="/users/:username" element={<ProfilePage />} />
      </Route></Route>
      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}
