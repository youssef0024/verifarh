import type { ReactNode } from "react";
import { Header } from "./Header";
import { Footer } from "./Footer";

/**
 * Enveloppe commune a TOUTES les pages authentifiees (candidat, agent, admin).
 * Centralise la structure Header/contenu/Footer en un seul endroit - si le
 * header doit un jour afficher une notification globale ou un fil d'Ariane,
 * ce fichier est le seul a modifier.
 */
export function AppShell({ children }: { children: ReactNode }) {
  return (
    <div className="flex min-h-screen flex-col">
      <Header />
      <main className="flex-1 bg-[#0a1e3d]">{children}</main>
      <Footer />
    </div>
  );
}
