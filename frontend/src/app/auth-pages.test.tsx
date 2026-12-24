import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { AxiosError, AxiosHeaders } from "axios";
import { MemoryRouter, Route, Routes } from "react-router";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import * as authApi from "@/lib/auth";
import { Login, Register } from "./auth-pages";

vi.mock("@/lib/auth", async () => {
  const actual = await vi.importActual<typeof import("@/lib/auth")>("@/lib/auth");
  return {
    ...actual,
    post: vi.fn(),
    login: vi.fn(),
  };
});

beforeEach(() => {
  vi.resetAllMocks();
});

afterEach(cleanup);

test("create account uses 'Email address' label and accepts Gmail/Outlook emails", async () => {
  vi.mocked(authApi.post).mockResolvedValueOnce(undefined);

  render(
    <MemoryRouter initialEntries={["/register"]}>
      <Register />
    </MemoryRouter>,
  );

  expect(screen.getByLabelText("Email address")).toBeTruthy();
  expect(screen.queryByLabelText("College email")).toBeNull();

  fireEvent.change(screen.getByLabelText("Full name"), { target: { value: "Ravi Kumar" } });
  fireEvent.change(screen.getByLabelText("Email address"), { target: { value: "ravi@gmail.com" } });
  fireEvent.change(screen.getByLabelText("Username"), { target: { value: "ravi_k" } });
  fireEvent.change(screen.getByLabelText("Password"), { target: { value: "long-password-1" } });
  fireEvent.change(screen.getByLabelText("Confirm password"), { target: { value: "long-password-1" } });
  fireEvent.change(screen.getByLabelText("Course"), { target: { value: "CS" } });
  fireEvent.change(screen.getByLabelText("Year of study"), { target: { value: "2" } });
  fireEvent.click(screen.getByLabelText("I am 18 or older"));
  fireEvent.click(screen.getByRole("button", { name: "Create account" }));

  expect(await screen.findByText("Account created. Check your email for a verification link.")).toBeTruthy();
  expect(authApi.post).toHaveBeenCalledWith(
    "/auth/register",
    expect.objectContaining({ email: "ravi@gmail.com", username: "ravi_k" }),
  );
});

test("create account rejects invalid email format and shows duplicate email error", async () => {
  const duplicateError = new AxiosError("Conflict", "ERR_BAD_REQUEST", undefined, undefined, {
    status: 409,
    statusText: "Conflict",
    headers: new AxiosHeaders(),
    config: { headers: new AxiosHeaders() },
    data: { detail: "An account with this email already exists" },
  });
  vi.mocked(authApi.post).mockRejectedValueOnce(duplicateError);

  render(
    <MemoryRouter initialEntries={["/register"]}>
      <Register />
    </MemoryRouter>,
  );

  fireEvent.change(screen.getByLabelText("Full name"), { target: { value: "Maya" } });
  fireEvent.change(screen.getByLabelText("Email address"), { target: { value: "bad-email" } });
  fireEvent.change(screen.getByLabelText("Username"), { target: { value: "maya" } });
  fireEvent.change(screen.getByLabelText("Password"), { target: { value: "long-password-1" } });
  fireEvent.change(screen.getByLabelText("Confirm password"), { target: { value: "long-password-1" } });
  fireEvent.change(screen.getByLabelText("Course"), { target: { value: "ECE" } });
  fireEvent.change(screen.getByLabelText("Year of study"), { target: { value: "3" } });
  fireEvent.click(screen.getByLabelText("I am 18 or older"));
  fireEvent.click(screen.getByRole("button", { name: "Create account" }));

  expect(await screen.findByText("Enter a valid email")).toBeTruthy();
  expect(authApi.post).not.toHaveBeenCalled();

  fireEvent.change(screen.getByLabelText(/Email address/), { target: { value: "maya@outlook.com" } });
  fireEvent.click(screen.getByRole("button", { name: "Create account" }));

  expect(await screen.findByText("An account with this email already exists")).toBeTruthy();
});

test("login page uses 'Email address' label and submits registered email", async () => {
  vi.mocked(authApi.login).mockResolvedValueOnce(undefined);

  render(
    <MemoryRouter initialEntries={["/login"]}>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/home" element={<h1>Home</h1>} />
      </Routes>
    </MemoryRouter>,
  );

  expect(screen.getByLabelText("Email address")).toBeTruthy();
  expect(screen.queryByLabelText("College email")).toBeNull();

  fireEvent.change(screen.getByLabelText("Email address"), { target: { value: "ravi@gmail.com" } });
  fireEvent.change(screen.getByLabelText("Password"), { target: { value: "long-password-1" } });
  fireEvent.click(screen.getByRole("button", { name: "Log in" }));

  await waitFor(() => {
    expect(screen.getByRole("heading", { name: "Home" })).toBeTruthy();
  });
  expect(authApi.login).toHaveBeenCalledWith({ email: "ravi@gmail.com", password: "long-password-1" });
});

test("create account rejects empty fields and mismatched passwords, and shows loading state", async () => {
  let resolvePost: (() => void) | undefined;
  vi.mocked(authApi.post).mockImplementationOnce(
    () => new Promise<void>((resolve) => { resolvePost = resolve; }),
  );

  render(
    <MemoryRouter initialEntries={["/register"]}>
      <Register />
    </MemoryRouter>,
  );

  // Empty required fields
  fireEvent.click(screen.getByRole("button", { name: "Create account" }));
  expect(await screen.findByText("Enter your name")).toBeTruthy();
  expect(screen.getByText("Enter a valid email")).toBeTruthy();
  expect(screen.getByText("Enter your course")).toBeTruthy();
  expect(screen.getByText("You must be 18 or older")).toBeTruthy();
  expect(screen.queryByText(/Use your college email address/i)).toBeNull();

  // Mismatched passwords
  fireEvent.change(screen.getByLabelText(/Full name/), { target: { value: "Asha" } });
  fireEvent.change(screen.getByLabelText(/Email address/), { target: { value: "asha@uni.edu" } });
  fireEvent.change(screen.getByLabelText(/Username/), { target: { value: "asha_u" } });
  fireEvent.change(screen.getByLabelText(/^Password/), { target: { value: "long-password-1" } });
  fireEvent.change(screen.getByLabelText(/Confirm password/), { target: { value: "different-password-2" } });
  fireEvent.change(screen.getByLabelText(/Course/), { target: { value: "CS" } });
  fireEvent.change(screen.getByLabelText(/Year of study/), { target: { value: "2" } });
  fireEvent.click(screen.getByLabelText(/I am 18 or older/));
  fireEvent.click(screen.getByRole("button", { name: "Create account" }));

  expect(await screen.findByText("Passwords don’t match")).toBeTruthy();
  expect(authApi.post).not.toHaveBeenCalled();

  // Matching passwords -> submit button disabled while loading
  fireEvent.change(screen.getByLabelText(/Confirm password/), { target: { value: "long-password-1" } });
  const submit = screen.getByRole("button", { name: "Create account" }) as HTMLButtonElement;
  fireEvent.click(submit);

  await waitFor(() => expect(submit.disabled).toBe(true));
  resolvePost?.();
  expect(await screen.findByText("Account created. Check your email for a verification link.")).toBeTruthy();
  expect(submit.disabled).toBe(false);
});

test("login rejects empty fields and shows backend auth error message", async () => {
  const unauthError = new AxiosError("Unauthorized", "ERR_BAD_REQUEST", undefined, undefined, {
    status: 401,
    statusText: "Unauthorized",
    headers: new AxiosHeaders(),
    config: { headers: new AxiosHeaders() },
    data: { detail: "Wrong email or password, or the account is not verified" },
  });
  vi.mocked(authApi.login).mockRejectedValueOnce(unauthError);

  render(
    <MemoryRouter initialEntries={["/login"]}>
      <Login />
    </MemoryRouter>,
  );

  fireEvent.click(screen.getByRole("button", { name: "Log in" }));
  expect(await screen.findByText("Enter a valid email")).toBeTruthy();
  expect(screen.getByText("Enter your password")).toBeTruthy();
  expect(authApi.login).not.toHaveBeenCalled();

  fireEvent.change(screen.getByLabelText(/Email address/), { target: { value: "nobody@gmail.com" } });
  fireEvent.change(screen.getByLabelText(/Password/), { target: { value: "wrong-pass-123" } });
  fireEvent.click(screen.getByRole("button", { name: "Log in" }));

  expect(await screen.findByText("Wrong email or password, or the account is not verified")).toBeTruthy();
  expect(screen.queryByText(/Use your college email address/i)).toBeNull();
});
