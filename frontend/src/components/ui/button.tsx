import type { ButtonHTMLAttributes } from "react";
export function Button({ className = "", ...props }: ButtonHTMLAttributes<HTMLButtonElement>) {
  return <button type="button" className={`rounded-full p-2 hover:bg-violet/15 ${className}`} {...props} />;
}
