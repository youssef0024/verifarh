"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useAuth } from "@/context/AuthContext";
import { Input } from "@/components/ui/Input";
import { Button } from "@/components/ui/Button";

export default function RegisterPage() {
  const router = useRouter();
  const { register } = useAuth();
  const [form, setForm] = useState({ cin: "", nom: "", prenom: "", email: "", dateNaissance: "", password: "" });
  const [erreur, setErreur] = useState<string | null>(null);
  const [chargement, setChargement] = useState(false);

  function majChamp(champ: keyof typeof form) {
    return (e: React.ChangeEvent<HTMLInputElement>) => setForm((f) => ({ ...f, [champ]: e.target.value }));
  }

  async function gererSoumission(e: React.FormEvent) {
    e.preventDefault();
    setErreur(null);
    setChargement(true);
    try {
      await register(form.cin, form.nom, form.prenom, form.email, form.dateNaissance, form.password);
      router.push("/dashboard");
    } catch (err) {
      setErreur(err instanceof Error ? err.message : "Inscription impossible");
    } finally {
      setChargement(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-4">
      <div className="w-full max-w-sm rounded-xl bg-[#0c2340] p-8">
        <p className="mb-6 text-center text-base font-medium text-white">Creer un compte candidat</p>
        <form onSubmit={gererSoumission}>
          <Input label="Numero de CIN" value={form.cin} onChange={majChamp("cin")} required />
          <Input label="Nom" value={form.nom} onChange={majChamp("nom")} required />
          <Input label="Prenom" value={form.prenom} onChange={majChamp("prenom")} required />
          <Input label="Email" type="email" value={form.email} onChange={majChamp("email")} required />
          <Input label="Date de naissance" type="date" value={form.dateNaissance} onChange={majChamp("dateNaissance")} required />
          <Input label="Mot de passe" type="password" value={form.password} onChange={majChamp("password")} required minLength={8} />
          {erreur && <p className="mb-3 text-xs text-[#f09595]">{erreur}</p>}
          <Button type="submit" loading={chargement}>Creer mon compte</Button>
        </form>
      </div>
    </div>
  );
}
