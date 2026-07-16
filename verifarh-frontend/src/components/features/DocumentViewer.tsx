"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api";
import type { TypeDocument } from "@/lib/types";

const LABELS: Record<TypeDocument, string> = {
  CIN_RECTO: "CIN recto",
  CIN_VERSO: "CIN verso",
  DIPLOME: "Diplome",
  CV: "CV",
};

/**
 * Affiche l'image d'un document deja depose, en la recuperant via un appel
 * authentifie (voir ApiClient.getDocumentUrl) plutot qu'un simple <img src>
 * statique - necessaire car GET /api/documents/{id} exige un JWT valide et
 * verifie les droits d'acces cote serveur a chaque consultation.
 */
export function DocumentViewer({ documentId, type }: { documentId: string; type: TypeDocument }) {
  const [url, setUrl] = useState<string | null>(null);
  const [erreur, setErreur] = useState(false);
  const [agrandi, setAgrandi] = useState(false);

  useEffect(() => {
    let urlCourante: string | null = null;
    apiClient
      .getDocumentUrl(documentId)
      .then((u) => {
        urlCourante = u;
        setUrl(u);
      })
      .catch(() => setErreur(true));

    // Libere la memoire du navigateur associee au blob quand le composant
    // disparait - sans ca, chaque consultation de document accumule de la
    // memoire non liberee (fuite classique avec URL.createObjectURL).
    return () => {
      if (urlCourante) URL.revokeObjectURL(urlCourante);
    };
  }, [documentId]);

  return (
    <>
      <div className="overflow-hidden rounded-lg bg-[#16345c]">
        <div className="border-b border-[#2a4a75] px-3 py-2">
          <p className="text-xs font-medium text-white">{LABELS[type]}</p>
        </div>
        <div
          className="flex aspect-[4/3] items-center justify-center bg-[#0c2340]"
          onClick={() => url && setAgrandi(true)}
          style={{ cursor: url ? "zoom-in" : "default" }}
        >
          {erreur && <p className="text-xs text-[#f09595]">Impossible de charger</p>}
          {!erreur && !url && <p className="text-xs text-[#a9b8cc]">Chargement...</p>}
          {url && <img src={url} alt={LABELS[type]} className="max-h-full max-w-full object-contain" />}
        </div>
      </div>

      {agrandi && url && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-6"
          onClick={() => setAgrandi(false)}
        >
          <img src={url} alt={LABELS[type]} className="max-h-full max-w-full rounded-lg object-contain" />
        </div>
      )}
    </>
  );
}
