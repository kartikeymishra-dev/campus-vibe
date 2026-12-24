import { Link } from "react-router";
import { ThemeToggle } from "@/components/ThemeToggle";
export function Landing() {
  return (
    <main className="flex min-h-dvh flex-col bg-plum p-6 text-white md:p-16">
      <div className="flex justify-between"><span className="font-display text-xl font-extrabold">Campus Vibe</span><ThemeToggle /></div>
      <div className="my-auto max-w-3xl">
        <h1 className="text-6xl font-extrabold leading-none md:text-8xl">Your campus. Your people. Your vibe.</h1>
        <p className="mt-10 max-w-sm -rotate-2 bg-pink p-5 text-lg text-plum">A social network for college students aged 18 and over.</p>
        <p className="mt-8 flex gap-6 text-lg underline"><Link to="/register">Create an account</Link><Link to="/login">Log in</Link></p>
      </div>
    </main>
  );
}
export function ComingSoon({ title }: { title: string }) {
  return (<section><h1 className="text-3xl font-extrabold">{title}</h1><p className="mt-2">This page isn’t built yet.</p></section>);
}
export function NotFound() {
  return (<main className="p-6"><h1 className="text-3xl font-extrabold">Page not found</h1><Link className="underline" to="/">Go to the start page</Link></main>);
}
