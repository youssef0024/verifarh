import type { Metadata } from "next";
import { AuthProvider } from "@/context/AuthContext";
import "./globals.css";

export const metadata: Metadata = {
  title: "VerifaRH",
  description: "Plateforme de verification des candidatures - fonction publique marocaine",
};

// AuthProvider enveloppe TOUTE l'application ici - c'est ce qui rend
// useAuth() disponible dans absolument toutes les pages sans configuration
// supplementaire.
export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="fr">
      <body className="bg-[#0c2340] min-h-screen">
        <AuthProvider>{children}</AuthProvider>
      </body>
    </html>
  );
}
