"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api";
import type { Poste } from "@/lib/types";
import { Button } from "@/components/ui/Button";
import { Input } from "@/components/ui/Input";
import { Card } from "@/components/ui/Card";
import { AppShell } from "@/components/layout/AppShell";
import { useRequireAuth } from "@/hooks/useRequireAuth";

/** Reservee au role ADMIN - la vraie protection est cote serveur (@PreAuthorize),
 *  cette page suppose un acces deja legitime. */
export default function AdminPostesPage() {
  useRequireAuth();
  const [postes, setPostes] = useState<Poste[]>([]);
  const [form, setForm] = useState({ titre: "", niveauRequis: "BAC+5", specialites: "informatique" });
  const [creation, setCreation] = useState(false);

  function charger() {
    apiClient.listerTousLesPostes().then(setPostes);
  }

  useEffect(() => {
    charger();
  }, []);

  async function gererCreation(e: React.FormEvent) {
    e.preventDefault();
    setCreation(true);
    try {
      await apiClient.creerPoste({
        titre: form.titre,
        niveauRequis: form.niveauRequis,
        specialitesAcceptees: form.specialites.split(",").map((s) => s.trim()),
        dateLimite: null,
      });
      setForm({ titre: "", niveauRequis: "BAC+5", specialites: "informatique" });
      charger();
    } finally {
      setCreation(false);
    }
  }

  async function fermer(id: string) {
    await apiClient.fermerPoste(id);
    charger();
  }

  return (
    <AppShell>
      <div className="mx-auto max-w-2xl p-6">
        <h1 className="mb-1 text-xl font-medium text-white">Gestion des postes</h1>
        <p className="mb-6 text-sm text-[#a9b8cc]">Ouvrir ou fermer des concours de recrutement</p>

        <Card className="mb-6">
          <p className="mb-3 text-sm font-medium text-white">Ouvrir un nouveau poste</p>
          <form onSubmit={gererCreation}>
            <Input
              label="Titre du poste"
              value={form.titre}
              onChange={(e) => setForm((f) => ({ ...f, titre: e.target.value }))}
              required
            />
            <Input
              label="Niveau requis"
              value={form.niveauRequis}
              onChange={(e) => setForm((f) => ({ ...f, niveauRequis: e.target.value }))}
              placeholder="BAC+5"
              required
            />
            <Input
              label="Specialites acceptees (separees par des virgules)"
              value={form.specialites}
              onChange={(e) => setForm((f) => ({ ...f, specialites: e.target.value }))}
              placeholder="informatique, reseaux"
              required
            />
            <Button type="submit" loading={creation}>Ouvrir le poste</Button>
          </form>
        </Card>

        <p className="mb-3 text-sm font-medium text-white">Tous les postes</p>
        <div className="flex flex-col gap-2">
          {postes.map((poste) => (
            <Card key={poste.id} className="flex items-center justify-between">
              <div>
                <p className="text-sm font-medium text-white">{poste.titre}</p>
                <p className="text-xs text-[#a9b8cc]">{poste.niveauRequis} · {poste.specialitesAcceptees.join(", ")}</p>
              </div>
              {poste.actif ? (
                <Button variant="danger" className="w-auto px-3" onClick={() => fermer(poste.id)}>Fermer</Button>
              ) : (
                <span className="text-xs text-[#a9b8cc]">Ferme</span>
              )}
            </Card>
          ))}
        </div>
      </div>
    </AppShell>
  );
}
