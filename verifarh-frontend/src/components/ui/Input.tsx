import type { InputHTMLAttributes } from "react";

interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
  label: string;
  error?: string;
}

export function Input({ label, error, className = "", ...props }: InputProps) {
  return (
    <div className="mb-3">
      <label className="mb-1 block text-xs text-[#a9b8cc]">{label}</label>
      <input
        className={`w-full rounded-lg border border-[#2a4a75] bg-[#0c2340] px-3 py-2 text-sm text-white placeholder:text-[#5a6f8c] focus:outline-none focus:ring-1 focus:ring-[#1d9e75] ${className}`}
        {...props}
      />
      {error && <p className="mt-1 text-xs text-[#f09595]">{error}</p>}
    </div>
  );
}
