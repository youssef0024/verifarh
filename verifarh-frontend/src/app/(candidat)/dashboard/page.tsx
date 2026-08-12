"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api";
import type { Candidature, Poste } from "@/lib/types";
import { useAuth } from "@/context/AuthContext";
import { useRequireAuth } from "@/hooks/useRequireAuth";
import { CandidatureCard } from "@/components/features/CandidatureCard";
import { Card } from "@/components/ui/Card";
import { Button } from "@/components/ui/Button";
import { AppShell } from "@/components/layout/AppShell";

export default function DashboardPage() {
  useRequireAuth();
  const { user } = useAuth();
  const [postes, setPostes] = useState<Poste[]>([]);
  const [candidatures, setCandidatures] = useState<Candidature[]>([]);
  const [chargement, setChargement] = useState(true);

  useEffect(() => {
    // Les deux appels partent en parallele (Promise.all) plutot qu'en
    // sequence - la page se charge deux fois plus vite.
    Promise.all([apiClient.listerPostesOuverts(), apiClient.listerMesCandidatures()])
      .then(([p, c]) => {
        setPostes(p);
        setCandidatures(c);
      })
      .finally(() => setChargement(false));
  }, []);

  async function postuler(posteId: string) {
    const nouvelle = await apiClient.creerCandidature(posteId);
    setCandidatures((c) => [nouvelle, ...c]);
  }

  if (chargement) {
    return (
      <AppShell>
        <p className="p-8 text-center text-[#a9b8cc]">Chargement...</p>
      </AppShell>
    );
  }

  return (
    <AppShell>
    <div className="mx-auto max-w-2xl p-6">
      <h1 className="mb-1 text-xl font-medium text-white">Bonjour, {user?.prenom}</h1>
      <p className="mb-6 text-sm text-[#a9b8cc]">Suivez vos candidatures et postulez a de nouveaux postes.</p>

      <h2 className="mb-3 text-sm font-medium text-white">Vos candidatures</h2>
      <div className="mb-8 flex flex-col gap-2">
        {candidatures.length === 0 && <p className="text-sm text-[#a9b8cc]">Aucune candidature pour le moment.</p>}
        {candidatures.map((c) => (
          <CandidatureCard key={c.id} candidature={c} />
        ))}
      </div>

      <h2 className="mb-3 text-sm font-medium text-white">Postes ouverts</h2>
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        {postes.map((poste) => (
          <Card key={poste.id}>
            <p className="mb-1 text-sm font-medium text-white">{poste.titre}</p>
            <p className="mb-3 text-xs text-[#a9b8cc]">{poste.niveauRequis} · {poste.specialitesAcceptees.join(", ")}</p>
            <Button onClick={() => postuler(poste.id)}>Postuler</Button>
          </Card>
        ))}
      </div>
    </div>
    </AppShell>
  );
}
