import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { isAxiosError } from "axios";
import { Link, Navigate, Outlet, useNavigate } from "react-router";
import { login, post, restore, useAuth } from "@/lib/auth";

const email = z.email("Enter a valid email");
const password = z.string().min(10, "Use at least 10 characters").max(72);
type Field = [name: string, label: string, type: string];
type Values = Record<string, unknown>;

function AuthForm({ title, fields, schema, action, send }: { title: string; fields: Field[]; schema: z.ZodType<Values, Values>; action: string; send: (v: Values) => Promise<string | void> }) {
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<Values>({ resolver: zodResolver(schema) });
  const [message, setMessage] = useState("");
  const submit = handleSubmit(async (v) => {
    setMessage("");
    try { setMessage((await send(v)) ?? ""); }
    catch (e) { setMessage((isAxiosError(e) && e.response?.data?.detail) || "That didn’t work. Check your connection and try again."); }
  });
  return (
    <main className="mx-auto max-w-sm p-6">
      <h1 className="mb-6 text-3xl font-extrabold">{title}</h1>
      <form onSubmit={submit} noValidate className="space-y-4">
        {fields.map(([name, label, type]) => (
          <label key={name} className="block">{label}
            <input type={type} {...register(name)} className={type === "checkbox" ? "ml-2" : "mt-1 w-full rounded-xl border border-violet/40 bg-transparent p-3"} />
            {errors[name] && <span role="alert" className="block text-sm text-red-600">{String(errors[name]?.message)}</span>}
          </label>
        ))}
        <button disabled={isSubmitting} className="w-full rounded-full bg-violet p-3 font-bold text-white disabled:opacity-50">{action}</button>
      </form>
      <p role="status" className="mt-4">{message}</p>
      <p className="mt-4 flex gap-4 underline"><Link to="/login">Log in</Link><Link to="/register">Create an account</Link></p>
    </main>
  );
}
export function Login() {
  const go = useNavigate();
  return <AuthForm title="Log in" action="Log in" schema={z.object({ email, password: z.string().min(1, "Enter your password") })}
    fields={[["email", "College email", "email"], ["password", "Password", "password"]]} send={async (v) => { await login(v); go("/home"); }} />;
}
export function Register() {
  const schema = z.object({
    fullName: z.string().min(1, "Enter your name"), email, username: z.string().regex(/^\w{3,20}$/, "3–20 letters, numbers or _"),
    password, confirm: z.string(), course: z.string().min(1, "Enter your course"),
    studyYear: z.coerce.number<unknown>().int().min(1, "Enter 1 to 6").max(6, "Enter 1 to 6"), adult: z.boolean().refine(Boolean, "You must be 18 or older"),
  }).refine((v) => v.password === v.confirm, { path: ["confirm"], message: "Passwords don’t match" });
  return <AuthForm title="Create an account" action="Create account" schema={schema}
    fields={[["fullName", "Full name", "text"], ["email", "College email", "email"], ["username", "Username", "text"], ["password", "Password", "password"], ["confirm", "Confirm password", "password"], ["course", "Course", "text"], ["studyYear", "Year of study", "number"], ["adult", "I am 18 or older", "checkbox"]]}
    send={async (v) => { await post("/auth/register", v); return "If that email can be registered, a verification link is on its way."; }} />;
}
export function Verify() {
  const go = useNavigate();
  const token = window.location.hash.slice(1);
  return <AuthForm title="Verify your email" action="Verify account" schema={z.object({ password: z.string().min(1, "Enter your password") })}
    fields={[["password", "The password you signed up with", "password"]]} send={async (v) => { await post("/auth/verify", { ...v, token }); go("/login"); }} />;
}
export function Protected() {
  const { token, ready } = useAuth();
  useEffect(() => {
    if (!ready) void restore();
    const timer = setInterval(() => void restore(), 14 * 60 * 1000);
    return () => clearInterval(timer);
  }, [ready]);
  if (!ready) return <p className="p-6">Loading…</p>;
  return token ? <Outlet /> : <Navigate to="/login" replace />;
}
