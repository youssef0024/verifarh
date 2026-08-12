"use client";

import { Suspense, useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";
import { apiClient } from "@/lib/api";
import { Input } from "@/components/ui/Input";
import { Button } from "@/components/ui/Button";

const VALIDITE_SECONDES = 120;

function formaterCompteAReboursMinutesSecondes(secondes: number): string {
  const min = Math.floor(secondes / 60);
  const sec = secondes % 60;
  return `${min}:${sec.toString().padStart(2, "0")}`;
}

function ResetPasswordForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const cinInitial = searchParams.get("cin") ?? "";

  const [cin, setCin] = useState(cinInitial);
  const [code, setCode] = useState("");
  const [nouveauMotDePasse, setNouveauMotDePasse] = useState("");
  const [erreur, setErreur] = useState<string | null>(null);
  const [chargement, setChargement] = useState(false);
  const [secondesRestantes, setSecondesRestantes] = useState(VALIDITE_SECONDES);

  // Le code expire cote serveur apres 2 minutes - ce compte a rebours purement
  // visuel evite au candidat de tenter un code qu'il sait deja perime.
  useEffect(() => {
    if (secondesRestantes <= 0) return;
    const intervalle = setInterval(() => setSecondesRestantes((s) => Math.max(0, s - 1)), 1000);
    return () => clearInterval(intervalle);
  }, [secondesRestantes]);

  const codeExpire = secondesRestantes <= 0;

  async function gererSoumission(e: React.FormEvent) {
    e.preventDefault();
    setErreur(null);
    setChargement(true);
    try {
      await apiClient.reinitialiserMotDePasse(cin, code, nouveauMotDePasse);
      router.push("/login");
    } catch (err) {
      setErreur(err instanceof Error ? err.message : "Code invalide ou expire");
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
          <p className="text-base font-medium text-white">Nouveau mot de passe</p>
          <p className={`text-xs ${codeExpire ? "text-[#f09595]" : "text-[#a9b8cc]"}`}>
            {codeExpire ? "Code expire - demandez-en un nouveau" : `Code valable encore ${formaterCompteAReboursMinutesSecondes(secondesRestantes)}`}
          </p>
        </div>

        <form onSubmit={gererSoumission}>
          <Input label="Numero de CIN" value={cin} onChange={(e) => setCin(e.target.value)} placeholder="BK449213" required />
          <Input
            label="Code recu par email"
            value={code}
            onChange={(e) => setCode(e.target.value)}
            placeholder="12345678"
            inputMode="numeric"
            maxLength={8}
            required
          />
          <Input
            label="Nouveau mot de passe"
            type="password"
            value={nouveauMotDePasse}
            onChange={(e) => setNouveauMotDePasse(e.target.value)}
            required
          />

          {erreur && <p className="mb-3 text-xs text-[#f09595]">{erreur}</p>}

          <Button type="submit" loading={chargement} disabled={codeExpire}>
            Reinitialiser le mot de passe
          </Button>
        </form>

        <div className="mt-5 border-t border-[#2a4a75] pt-4 text-center">
          <p className="text-xs text-[#a9b8cc]">
            <Link href="/forgot-password" className="text-[#f2a623]">Demander un nouveau code</Link>
          </p>
        </div>
      </div>
    </div>
  );
}

export default function ResetPasswordPage() {
  return (
    <Suspense fallback={null}>
      <ResetPasswordForm />
    </Suspense>
  );
}
