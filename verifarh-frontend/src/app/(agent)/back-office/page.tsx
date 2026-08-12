"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { apiClient } from "@/lib/api";
import type { Candidature, Stats, StatutCandidature } from "@/lib/types";
import { Badge } from "@/components/ui/Badge";
import { Card } from "@/components/ui/Card";
import { AppShell } from "@/components/layout/AppShell";
import { useRequireAuth } from "@/hooks/useRequireAuth";

const ONGLETS: { label: string; statuts: StatutCandidature[] | null }[] = [
  { label: "Toutes", statuts: null },
  { label: "A verifier", statuts: ["A_VERIFIER_MINEUR", "A_VERIFIER_MAJEUR"] },
  { label: "Validees", statuts: ["VALIDE"] },
  { label: "Rejetees", statuts: ["REJETE"] },
];

export default function BackOfficePage() {
  useRequireAuth();
  const [ongletActif, setOngletActif] = useState(0);
  const [candidatures, setCandidatures] = useState<Candidature[]>([]);
  const [stats, setStats] = useState<Stats | null>(null);
  const [chargement, setChargement] = useState(true);

  useEffect(() => {
    apiClient.statistiques().then(setStats);
  }, []);

  useEffect(() => {
    setChargement(true);
    const onglet = ONGLETS[ongletActif];
    const requete = onglet.statuts
      ? apiClient.listerCandidaturesParStatut(onglet.statuts, 0)
      : apiClient.listerToutesCandidatures(0);
    requete.then((res) => setCandidatures(res.contenu)).finally(() => setChargement(false));
  }, [ongletActif]);

  return (
    <AppShell>
      <div className="mx-auto max-w-3xl p-6">
        <h1 className="mb-1 text-xl font-medium text-white">Tableau de bord — Back-office</h1>
        <p className="mb-5 text-sm text-[#a9b8cc]">Pilotage des candidatures et validation manuelle</p>

        {stats && (
          <div className="mb-6 grid grid-cols-2 gap-3 sm:grid-cols-4">
            <Card><p className="text-2xl font-medium text-white">{stats.total}</p><p className="text-xs text-[#a9b8cc]">Total</p></Card>
            <Card><p className="text-2xl font-medium text-[#f2a623]">{stats.aVerifierMineur + stats.aVerifierMajeur}</p><p className="text-xs text-[#a9b8cc]">A verifier</p></Card>
            <Card><p className="text-2xl font-medium text-[#5dcaa5]">{stats.valide}</p><p className="text-xs text-[#a9b8cc]">Validees</p></Card>
            <Card><p className="text-2xl font-medium text-[#f09595]">{stats.rejete}</p><p className="text-xs text-[#a9b8cc]">Rejetees</p></Card>
          </div>
        )}

        <div className="mb-5 flex gap-2">
          {ONGLETS.map((onglet, i) => (
            <button
              key={onglet.label}
              onClick={() => setOngletActif(i)}
              className={`rounded-md px-3.5 py-1.5 text-xs ${
                i === ongletActif ? "bg-[#1d9e75] text-white" : "border border-[#2a4a75] bg-[#16345c] text-[#e8edf5]"
              }`}
            >
              {onglet.label}
            </button>
          ))}
        </div>

        {chargement && <p className="text-sm text-[#a9b8cc]">Chargement...</p>}
        {!chargement && candidatures.length === 0 && (
          <p className="text-sm text-[#a9b8cc]">Aucun dossier dans cette categorie.</p>
        )}

        <div className="flex flex-col">
          {candidatures.map((c) => (
            <Link
              key={c.id}
              href={`/back-office/${c.id}`}
              className="flex items-center justify-between border-b border-[#2a4a75] py-3 transition-colors hover:bg-[#16345c]"
            >
              <div>
                <p className="text-sm font-medium text-white">
                  {c.candidat.prenom} {c.candidat.nom} <span className="text-[#a9b8cc]">— {c.poste.titre}</span>
                </p>
                <p className="text-xs text-[#a9b8cc]">{c.justification ?? "Traitement non termine"}</p>
              </div>
              <Badge statut={c.statut} />
            </Link>
          ))}
        </div>
      </div>
    </AppShell>
  );
}
