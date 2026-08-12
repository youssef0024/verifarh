"use client";

import { useEffect, useState, useCallback } from "react";
import { useParams } from "next/navigation";
import Link from "next/link";
import { apiClient } from "@/lib/api";
import type { Candidature, TypeDocument } from "@/lib/types";
import { Badge } from "@/components/ui/Badge";
import { DocumentUploadSlot } from "@/components/features/DocumentUploadSlot";
import { DocumentViewer } from "@/components/features/DocumentViewer";
import { CinDocumentCard } from "@/components/features/CinDocumentCard";
import { DecisionDetail } from "@/components/features/DecisionDetail";
import { Card } from "@/components/ui/Card";
import { AppShell } from "@/components/layout/AppShell";
import { useRequireAuth } from "@/hooks/useRequireAuth";

// 3 champs cote candidat (CIN, DIPLOME, CV) - pas 4 : la CIN est deposee en
// UN seul PDF (1 ou 2 pages, recto/verso dans n'importe quel ordre), que le
// backend scinde lui-meme en 2 documents (CIN_RECTO + CIN_VERSO, toujours
// crees ensemble - voir CandidatureServiceImpl.traiterUploadPdf). Le champ
// "CIN" envoie donc systematiquement type=CIN_RECTO a l'upload.
const AUTRES_CHAMPS: TypeDocument[] = ["DIPLOME", "CV"];

export default function CandidatureDetailPage() {
  useRequireAuth();
  const { id } = useParams<{ id: string }>();
  const [candidature, setCandidature] = useState<Candidature | null>(null);

  const charger = useCallback(() => {
    apiClient.getCandidature(id).then(setCandidature);
  }, [id]);

  useEffect(() => {
    charger();
  }, [charger]);

  // Polling : tant que le traitement est en cours, on reinterroge le
  // backend toutes les 3 secondes pour detecter le passage au statut final.
  // C'est ce mecanisme qui permet au candidat de voir la reponse s'afficher
  // des que Python/Ollama ont fini leur travail, sans avoir a rafraichir
  // la page lui-meme.
  useEffect(() => {
    if (candidature?.statut !== "EN_TRAITEMENT") return;
    const intervalle = setInterval(charger, 3000);
    return () => clearInterval(intervalle);
  }, [candidature?.statut, charger]);

  async function gererUpload(type: TypeDocument, fichier: File) {
    await apiClient.uploaderDocument(id, type, fichier);
    charger();
  }

  if (!candidature) {
    return (
      <AppShell>
        <p className="p-8 text-center text-[#a9b8cc]">Chargement...</p>
      </AppShell>
    );
  }

  const documentsParType = Object.fromEntries(candidature.documents.map((d) => [d.type, d]));
  const enTraitement = candidature.statut === "EN_TRAITEMENT";

  return (
    <AppShell>
      <div className="mx-auto max-w-2xl p-6">
        <p className="mb-1 text-xs text-[#a9b8cc]">Candidature</p>
        <div className="mb-1 flex items-center justify-between">
          <h1 className="text-xl font-medium text-white">{candidature.poste.titre}</h1>
          <Badge statut={candidature.statut} />
        </div>
        <p className="mb-6 text-xs text-[#a9b8cc]">{candidature.poste.niveauRequis}</p>

        {enTraitement && (
          <Card className="mb-6 flex items-center gap-3">
            <div className="h-4 w-4 animate-spin rounded-full border-2 border-[#1d9e75] border-t-transparent" />
            <p className="text-sm text-[#e8edf5]">
              Traitement en cours (OCR + analyse) — la reponse s&apos;affichera automatiquement ici des que l&apos;analyse sera terminee.
            </p>
          </Card>
        )}

        <p className="mb-3 text-sm font-medium text-white">Documents</p>
        <div className="mb-6 grid grid-cols-2 gap-3 sm:grid-cols-3">
          {documentsParType.CIN_RECTO && documentsParType.CIN_VERSO ? (
            <CinDocumentCard rectoId={documentsParType.CIN_RECTO.id} versoId={documentsParType.CIN_VERSO.id} />
          ) : (
            <DocumentUploadSlot
              type="CIN_RECTO"
              label="CIN"
              accept="application/pdf"
              onUpload={(fichier) => gererUpload("CIN_RECTO", fichier)}
            />
          )}
          {AUTRES_CHAMPS.map((type) => {
            const document = documentsParType[type];
            return document ? (
              <DocumentViewer key={type} documentId={document.id} type={type} />
            ) : (
              <DocumentUploadSlot key={type} type={type} onUpload={(fichier) => gererUpload(type, fichier)} />
            );
          })}
        </div>

        {candidature.details && (
          <Card className="mb-4">
            <p className="mb-2 text-sm font-medium text-white">Detail de la decision</p>
            <DecisionDetail details={candidature.details} />
          </Card>
        )}

        {candidature.justificationLlm && (
          <Card className="mb-4">
            <p className="mb-2 text-sm font-medium text-white">Justification</p>
            <p className="text-sm text-[#c3cee0]">{candidature.justificationLlm}</p>
          </Card>
        )}

        <Link href={`/candidatures/${id}/chat`} className="text-sm text-[#f2a623]">
          Poser une question sur ce dossier &rarr;
        </Link>
      </div>
    </AppShell>
  );
}
