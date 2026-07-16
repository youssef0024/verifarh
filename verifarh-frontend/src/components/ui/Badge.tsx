import type { StatutCandidature } from "@/lib/types";

// Centralise le mapping statut -> couleur : si un statut est ajoute cote
// backend, on l'ajoute ICI une seule fois, jamais dans chaque page qui
// affiche un statut.
const STYLES: Record<StatutCandidature, { bg: string; text: string; label: string }> = {
  EN_ATTENTE: { bg: "bg-[#2a4a75]", text: "text-[#c3cee0]", label: "En attente" },
  EN_TRAITEMENT: { bg: "bg-[#854f0b]", text: "text-[#faeeda]", label: "En traitement" },
  VALIDE: { bg: "bg-[#0f6e56]", text: "text-[#e1f5ee]", label: "Validee" },
  A_VERIFIER_MINEUR: { bg: "bg-[#854f0b]", text: "text-[#faeeda]", label: "A verifier (mineur)" },
  A_VERIFIER_MAJEUR: { bg: "bg-[#993c1d]", text: "text-[#faece7]", label: "A verifier (majeur)" },
  REJETE: { bg: "bg-[#791f1f]", text: "text-[#fcebeb]", label: "Rejetee" },
  ERREUR: { bg: "bg-[#444441]", text: "text-[#f1efe8]", label: "Erreur" },
};

export function Badge({ statut }: { statut: StatutCandidature }) {
  const style = STYLES[statut];
  return (
    <span className={`rounded px-2.5 py-1 text-xs font-medium ${style.bg} ${style.text}`}>
      {style.label}
    </span>
  );
}
