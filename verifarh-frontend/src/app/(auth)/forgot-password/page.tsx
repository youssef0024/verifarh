"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { apiClient } from "@/lib/api";
import { Input } from "@/components/ui/Input";
import { Button } from "@/components/ui/Button";

export default function ForgotPasswordPage() {
  const router = useRouter();
  const [cin, setCin] = useState("");
  const [erreur, setErreur] = useState<string | null>(null);
  const [chargement, setChargement] = useState(false);

  async function gererSoumission(e: React.FormEvent) {
    e.preventDefault();
    setErreur(null);
    setChargement(true);
    try {
      // La reponse est toujours la meme, que le CIN existe ou non (voir
      // AuthServiceImpl cote backend) - on redirige donc systematiquement.
      await apiClient.demanderReinitialisation(cin);
      router.push(`/reset-password?cin=${encodeURIComponent(cin)}`);
    } catch (err) {
      setErreur(err instanceof Error ? err.message : "Une erreur est survenue");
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
          <p className="text-base font-medium text-white">Mot de passe oublie</p>
          <p className="text-xs text-[#a9b8cc]">
            Un code a 8 chiffres vous sera envoye par email, valable 2 minutes.
          </p>
        </div>

        <form onSubmit={gererSoumission}>
          <Input label="Numero de CIN" value={cin} onChange={(e) => setCin(e.target.value)} placeholder="BK449213" required />

          {erreur && <p className="mb-3 text-xs text-[#f09595]">{erreur}</p>}

          <Button type="submit" loading={chargement}>Recevoir le code</Button>
        </form>

        <div className="mt-5 border-t border-[#2a4a75] pt-4 text-center">
          <p className="text-xs text-[#a9b8cc]">
            <Link href="/login" className="text-[#f2a623]">Retour a la connexion</Link>
          </p>
        </div>
      </div>
    </div>
  );
}
