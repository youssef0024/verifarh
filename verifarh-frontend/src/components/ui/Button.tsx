// src/components/ui/Button.tsx
// Bouton generique reutilisable partout dans l'app - centralise le style
// pour ne jamais avoir a repeter les classes Tailwind dans chaque page.

import type { ButtonHTMLAttributes } from "react";

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: "primary" | "secondary" | "danger";
  loading?: boolean;
}

export function Button({ variant = "primary", loading, disabled, children, className = "", ...props }: ButtonProps) {
  const base = "w-full rounded-lg px-4 py-2.5 text-sm font-medium transition-colors disabled:opacity-50 disabled:cursor-not-allowed";
  const variants = {
    primary: "bg-[#1d9e75] text-white hover:bg-[#177f5e]",
    secondary: "bg-[#16345c] border border-[#2a4a75] text-[#e8edf5] hover:bg-[#1c3f6d]",
    danger: "bg-[#a32d2d] text-white hover:bg-[#872424]",
  };

  return (
    <button className={`${base} ${variants[variant]} ${className}`} disabled={disabled || loading} {...props}>
      {loading ? "Chargement..." : children}
    </button>
  );
}
