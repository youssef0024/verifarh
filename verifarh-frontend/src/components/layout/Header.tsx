"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "@/context/AuthContext";

/**
 * En-tete applicatif, present sur toutes les pages authentifiees.
 * Les liens affiches dependent du ROLE de l'utilisateur connecte - un
 * candidat ne voit jamais les liens Back-office/Admin, meme si la vraie
 * protection reste TOUJOURS cote serveur (@PreAuthorize) : ceci n'est
 * qu'une commodite d'affichage, jamais un mecanisme de securite.
 */
export function Header() {
  const { user, logout } = useAuth();
  const pathname = usePathname();
  const router = useRouter();

  async function gererDeconnexion() {
    await logout();
    router.push("/login");
  }

  function estActif(chemin: string) {
    return pathname === chemin || pathname?.startsWith(chemin + "/");
  }

  const lienClasse = (chemin: string) =>
    `text-sm px-3 py-1.5 rounded-md transition-colors ${
      estActif(chemin) ? "bg-[#1d9e75] text-white" : "text-[#c3cee0] hover:bg-[#16345c]"
    }`;

  return (
    <header className="border-b border-[#16345c] bg-[#0c2340]">
      <div className="mx-auto flex max-w-5xl items-center justify-between px-6 py-3">
        <Link href="/dashboard" className="flex items-center gap-2">
          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#16345c]">
            <span className="text-sm text-[#1d9e75]">✓</span>
          </div>
          <span className="text-sm font-medium text-white">VerifaRH</span>
        </Link>

        <nav className="flex items-center gap-1">
          {user?.role === "CANDIDAT" && (
            <Link href="/dashboard" className={lienClasse("/dashboard")}>Tableau de bord</Link>
          )}
          {(user?.role === "AGENT_RH" || user?.role === "ADMIN") && (
            <Link href="/back-office" className={lienClasse("/back-office")}>Back-office</Link>
          )}
          {user?.role === "ADMIN" && (
            <Link href="/admin/postes" className={lienClasse("/admin/postes")}>Gestion des postes</Link>
          )}
        </nav>

        <div className="flex items-center gap-3">
          <span className="text-xs text-[#a9b8cc]">{user?.prenom} {user?.nom}</span>
          <button
            onClick={gererDeconnexion}
            className="text-xs text-[#f09595] hover:underline"
          >
            Deconnexion
          </button>
        </div>
      </div>
    </header>
  );
}
