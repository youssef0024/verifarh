"use client";

import { Suspense, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";
import { useAuth } from "@/context/AuthContext";
import { Input } from "@/components/ui/Input";
import { Button } from "@/components/ui/Button";

function LoginForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const redirect = searchParams.get("redirect");
  const { login } = useAuth();
  const [cin, setCin] = useState("");
  const [password, setPassword] = useState("");
  const [erreur, setErreur] = useState<string | null>(null);
  const [chargement, setChargement] = useState(false);

  async function gererSoumission(e: React.FormEvent) {
    e.preventDefault();
    setErreur(null);
    setChargement(true);
    try {
      const utilisateur = await login(cin, password);
      // Si l'utilisateur a ete redirige ici par useRequireAuth (page protegee
      // visitee sans session), on le renvoie exactement ou il voulait aller.
      // Sinon, atterrissage par defaut selon le role : AGENT_RH et ADMIN sur
      // le back-office, CANDIDAT sur son tableau de bord.
      router.push(redirect || (utilisateur.role === "CANDIDAT" ? "/dashboard" : "/back-office"));
    } catch (err) {
      setErreur(err instanceof Error ? err.message : "Connexion impossible");
    } finally {
      setChargement(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-4">
      <div className="w-full max-w-sm rounded-xl bg-[#0c2340] p-8">
        <div className="mb-6 text-center">
          <div className="mx-auto mb-3 flex h-11 w-11 items-center justify-center rounded-xl bg-[#16345c]">
            <span className="text-lg text-[#1d9e75]">✓</span>
          </div>
          <p className="text-base font-medium text-white">VerifaRH</p>
          <p className="text-xs text-[#a9b8cc]">Fonction publique marocaine</p>
        </div>

        <form onSubmit={gererSoumission}>
          <Input label="Numero de CIN" value={cin} onChange={(e) => setCin(e.target.value)} placeholder="BK449213" required />
          <Input label="Mot de passe" type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
          <p className="mb-3 text-right text-xs">
            <Link href="/forgot-password" className="text-[#a9b8cc] hover:text-[#f2a623]">Mot de passe oublie ?</Link>
          </p>

          {erreur && <p className="mb-3 text-xs text-[#f09595]">{erreur}</p>}

          <Button type="submit" loading={chargement}>Se connecter</Button>
        </form>

        <div className="mt-5 border-t border-[#2a4a75] pt-4 text-center">
          <p className="text-xs text-[#a9b8cc]">
            Pas encore de compte <Link href="/register" className="text-[#f2a623]">creer un compte</Link>
          </p>
        </div>
      </div>
    </div>
  );
}

export default function LoginPage() {
  return (
    <Suspense fallback={null}>
      <LoginForm />
    </Suspense>
  );
}
