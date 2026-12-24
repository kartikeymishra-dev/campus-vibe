import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router";
import { afterEach, expect, test } from "vitest";
import { App } from "./App";
afterEach(cleanup);
const at = (path: string) => render(<MemoryRouter initialEntries={[path]}><App /></MemoryRouter>);
test("navigates between pages", () => {
  at("/home");
  fireEvent.click(screen.getByRole("link", { name: "Explore" }));
  expect(screen.getByRole("heading", { name: "Explore" })).toBeTruthy();
});
test("toggles dark mode", () => {
  at("/");
  fireEvent.click(screen.getByRole("button", { name: "Use dark mode" }));
  expect(document.documentElement.classList.contains("dark")).toBe(true);
});
