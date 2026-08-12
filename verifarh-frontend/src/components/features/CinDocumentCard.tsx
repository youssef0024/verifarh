"use client";

import { useEffect, useState } from "react";
import { apiClient } from "@/lib/api";

/**
 * Charge l'URL objet d'un document (blob authentifie) - factorise la logique
 * deja presente dans DocumentViewer, reutilisee ici deux fois (recto+verso).
 */
function useDocumentUrl(documentId: string): { url: string | null; erreur: boolean } {
  const [url, setUrl] = useState<string | null>(null);
  const [erreur, setErreur] = useState(false);

  useEffect(() => {
    let urlCourante: string | null = null;
    apiClient
      .getDocumentUrl(documentId)
      .then((u) => {
        urlCourante = u;
        setUrl(u);
      })
      .catch(() => setErreur(true));
    return () => {
      if (urlCourante) URL.revokeObjectURL(urlCourante);
    };
  }, [documentId]);

  return { url, erreur };
}

/**
 * Carte "CIN" unique regroupant les deux faces (recto/verso), issues du meme
 * PDF depose par le candidat (voir CandidatureServiceImpl.traiterUploadPdf -
 * un PDF CIN cree toujours les deux documents ensemble, jamais l'un sans
 * l'autre). Cote UI, la CIN est UN champ (candidat comme agent) ; les deux
 * images restent neanmoins visibles cote a cote, necessaire pour qu'un agent
 * RH puisse verifier visuellement la carte des deux faces avant validation.
 */
export function CinDocumentCard({ rectoId, versoId }: { rectoId: string; versoId: string }) {
  const recto = useDocumentUrl(rectoId);
  const verso = useDocumentUrl(versoId);
  const [agrandi, setAgrandi] = useState<string | null>(null);

  const faces = [
    { label: "Recto", data: recto },
    { label: "Verso", data: verso },
  ];

  return (
    <>
      <div className="overflow-hidden rounded-lg bg-[#16345c]">
        <div className="border-b border-[#2a4a75] px-3 py-2">
          <p className="text-xs font-medium text-white">CIN</p>
        </div>
        <div className="grid grid-cols-2 gap-px bg-[#2a4a75]">
          {faces.map(({ label, data }) => (
            <div
              key={label}
              className="flex aspect-[4/3] items-center justify-center bg-[#0c2340]"
              onClick={() => data.url && setAgrandi(data.url)}
              style={{ cursor: data.url ? "zoom-in" : "default" }}
            >
              {data.erreur && <p className="text-xs text-[#f09595]">Erreur</p>}
              {!data.erreur && !data.url && <p className="text-xs text-[#a9b8cc]">...</p>}
              {data.url && <img src={data.url} alt={`CIN ${label}`} className="max-h-full max-w-full object-contain" />}
            </div>
          ))}
        </div>
      </div>

      {agrandi && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-6"
          onClick={() => setAgrandi(null)}
        >
          <img src={agrandi} alt="CIN" className="max-h-full max-w-full rounded-lg object-contain" />
        </div>
      )}
    </>
  );
}
