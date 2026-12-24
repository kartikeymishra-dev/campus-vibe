import { Moon, Sun } from "lucide-react";
import { useTheme } from "@/lib/theme";
import { Button } from "./ui/button";
export function ThemeToggle() {
  const { dark, toggle } = useTheme();
  return <Button onClick={toggle} aria-label={dark ? "Use light mode" : "Use dark mode"}>{dark ? <Sun /> : <Moon />}</Button>;
}
