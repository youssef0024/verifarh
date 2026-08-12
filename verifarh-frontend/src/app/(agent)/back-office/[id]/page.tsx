"use client";

import { useEffect, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import { apiClient } from "@/lib/api";
import type { Candidature, TypeDocument } from "@/lib/types";
import { Badge } from "@/components/ui/Badge";
import { Button } from "@/components/ui/Button";
import { Card } from "@/components/ui/Card";
import { DocumentViewer } from "@/components/features/DocumentViewer";
import { CinDocumentCard } from "@/components/features/CinDocumentCard";
import { DecisionDetail } from "@/components/features/DecisionDetail";
import { AppShell } from "@/components/layout/AppShell";
import { useRequireAuth } from "@/hooks/useRequireAuth";

// 3 champs, pas 4 - meme regroupement CIN recto+verso que cote candidat
// (voir CinDocumentCard) ; les deux faces restent visibles pour permettre
// une verification visuelle complete de la carte avant validation manuelle.
const AUTRES_CHAMPS: TypeDocument[] = ["DIPLOME", "CV"];

/**
 * Vue complete d'un dossier pour l'agent RH : identite du candidat, tous
 * les documents consultables (jamais juste une liste de noms de fichiers),
 * detail des 3 axes de decision, et actions de validation manuelle.
 */
export default function BackOfficeDetailPage() {
  useRequireAuth();
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const [candidature, setCandidature] = useState<Candidature | null>(null);
  const [enCours, setEnCours] = useState(false);

  useEffect(() => {
    apiClient.getCandidature(id).then(setCandidature);
  }, [id]);

  async function valider(decision: "VALIDE" | "REJETE") {
    setEnCours(true);
    try {
      const maj = await apiClient.validerCandidature(id, decision);
      setCandidature(maj);
    } finally {
      setEnCours(false);
    }
  }

  if (!candidature) {
    return (
      <AppShell>
        <p className="p-8 text-center text-[#a9b8cc]">Chargement...</p>
      </AppShell>
    );
  }

  const documentsParType = Object.fromEntries(candidature.documents.map((d) => [d.type, d]));
  const necessiteValidation = candidature.statut.startsWith("A_VERIFIER");

  return (
    <AppShell>
      <div className="mx-auto max-w-2xl p-6">
        <button onClick={() => router.push("/back-office")} className="mb-4 text-xs text-[#a9b8cc] hover:underline">
          &larr; Retour au back-office
        </button>

        <div className="mb-1 flex items-center justify-between">
          <h1 className="text-xl font-medium text-white">
            {candidature.candidat.prenom} {candidature.candidat.nom}
          </h1>
          <Badge statut={candidature.statut} />
        </div>
        <p className="mb-6 text-sm text-[#a9b8cc]">
          {candidature.poste.titre} · CIN {candidature.candidat.cin}
        </p>

        <p className="mb-3 text-sm font-medium text-white">Documents</p>
        <div className="mb-6 grid grid-cols-2 gap-3 sm:grid-cols-3">
          {documentsParType.CIN_RECTO && documentsParType.CIN_VERSO ? (
            <CinDocumentCard rectoId={documentsParType.CIN_RECTO.id} versoId={documentsParType.CIN_VERSO.id} />
          ) : (
            <div className="flex aspect-[4/3] items-center justify-center rounded-lg bg-[#16345c] text-xs text-[#a9b8cc]">
              CIN non deposee
            </div>
          )}
          {AUTRES_CHAMPS.map((type) =>
            documentsParType[type] ? (
              <DocumentViewer key={type} documentId={documentsParType[type].id} type={type} />
            ) : (
              <div key={type} className="flex aspect-[4/3] items-center justify-center rounded-lg bg-[#16345c] text-xs text-[#a9b8cc]">
                Non depose
              </div>
            )
          )}
        </div>

        {candidature.details && (
          <Card className="mb-4">
            <p className="mb-2 text-sm font-medium text-white">Detail de la decision automatique</p>
            <DecisionDetail details={candidature.details} />
          </Card>
        )}

        {candidature.justificationLlm && (
          <Card className="mb-4">
            <p className="mb-2 text-sm font-medium text-white">Justification du modele</p>
            <p className="text-sm text-[#c3cee0]">{candidature.justificationLlm}</p>
          </Card>
        )}

        {necessiteValidation && (
          <div className="flex gap-3">
            <Button variant="primary" loading={enCours} onClick={() => valider("VALIDE")}>Valider le dossier</Button>
            <Button variant="danger" loading={enCours} onClick={() => valider("REJETE")}>Rejeter le dossier</Button>
          </div>
        )}
      </div>
    </AppShell>
  );
}
