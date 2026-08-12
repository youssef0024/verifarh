"use client";

import { useRef, useState } from "react";
import type { Document, TypeDocument } from "@/lib/types";

const LABELS: Record<TypeDocument, string> = {
  CIN_RECTO: "CIN recto",
  CIN_VERSO: "CIN verso",
  DIPLOME: "Diplome",
  CV: "CV",
};

interface Props {
  type: TypeDocument;
  document?: Document;
  onUpload: (fichier: File) => Promise<void>;
  /** Surcharge le libelle affiche (ex: "CIN" au lieu de "CIN recto" pour le champ fusionne). */
  label?: string;
  /** Surcharge le type de fichier accepte (ex: "application/pdf" seul pour la CIN). */
  accept?: string;
}

/**
 * Un slot d'upload pour un type de document precis. Gere son propre etat de
 * chargement local - pas besoin de faire remonter cet etat au parent,
 * chaque slot est independant (Single Responsibility).
 */
export function DocumentUploadSlot({ type, document, onUpload, label, accept = "image/*,application/pdf" }: Props) {
  const [enCours, setEnCours] = useState(false);
  const inputRef = useRef<HTMLInputElement>(null);

  async function gererSelection(e: React.ChangeEvent<HTMLInputElement>) {
    const fichier = e.target.files?.[0];
    if (!fichier) return;
    setEnCours(true);
    try {
      await onUpload(fichier);
    } finally {
      setEnCours(false);
    }
  }

  const depose = !!document;

  return (
    <div
      className={`rounded-lg p-3 text-center ${depose ? "bg-[#16345c]" : "border border-dashed border-[#2a4a75] bg-[#16345c]"}`}
      onClick={() => !depose && !enCours && inputRef.current?.click()}
      style={{ cursor: depose ? "default" : "pointer" }}
    >
      <input ref={inputRef} type="file" accept={accept} className="hidden" onChange={gererSelection} />
      <p className="text-sm text-white">{label ?? LABELS[type]}</p>
      <p className="mt-1 text-xs text-[#5dcaa5]">
        {enCours ? "Envoi en cours..." : depose ? "Depose" : "En attente"}
      </p>
    </div>
  );
}
