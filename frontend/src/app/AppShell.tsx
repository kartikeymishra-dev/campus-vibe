import { NavLink, Outlet } from "react-router";
import { Bell, Compass, Home, MessageCircle, User } from "lucide-react";
import { logout } from "@/lib/auth";
import { ThemeToggle } from "@/components/ThemeToggle";
export const links = [["/home","Home",Home],["/explore","Explore",Compass],["/chat","Chat",MessageCircle],["/notifications","Alerts",Bell],["/profile","Profile",User]] as const;
export function AppShell() {
  return (
    <div className="mx-auto min-h-dvh max-w-5xl pb-20 md:pb-0 md:pl-56">
      <header className="flex items-center justify-between p-4">
        <span className="font-display text-xl font-extrabold">Campus Vibe</span><div className="flex items-center gap-3"><button type="button" onClick={() => void logout().catch(() => window.alert("Could not log out. Try again."))}>Log out</button><ThemeToggle /></div>
      </header>
      <nav aria-label="Main" className="fixed inset-x-0 bottom-0 flex justify-around border-t border-violet/20 bg-white p-2 dark:bg-charcoal md:right-auto md:top-0 md:w-56 md:flex-col md:justify-start md:gap-1 md:border-r md:border-t-0 md:pt-20 md:left-[max(0px,calc((100%-64rem)/2))]">
        {links.map(([to, label, Icon]) => (
          <NavLink key={to} to={to} className={({ isActive }) => `flex flex-col items-center gap-1 rounded-2xl px-3 py-2 text-xs md:flex-row md:gap-3 md:text-base ${isActive ? "bg-lavender text-plum" : ""}`}>
            <Icon aria-hidden />{label}
          </NavLink>
        ))}
      </nav>
      <main className="p-4"><Outlet /></main>
    </div>
  );
}
