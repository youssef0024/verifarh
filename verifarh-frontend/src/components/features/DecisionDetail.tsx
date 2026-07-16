import type { AxeDetail, DetailsDecision, Ecart } from "@/lib/types";

function formaterEcart(e: Ecart): string {
  return `Champ '${e.champ}' : sur la CIN il est ecrit '${e.cin}', mais sur le ${e.source} il est ecrit '${e.valeur}' (gravite ${e.gravite})`;
}

function LigneAxe({ titre, axe }: { titre: string; axe: AxeDetail }) {
  const problemes = [...(axe.ecarts ?? []).map(formaterEcart), ...(axe.raisons ?? [])];
  return (
    <div className="border-b border-[#2a4a75] py-3 last:border-0">
      <div className="flex items-center justify-between">
        <p className="text-sm font-medium text-white">{titre}</p>
        <p className="text-sm text-[#a9b8cc]">{Math.round(axe.score * 100)}%</p>
      </div>
      {problemes.length > 0 && (
        <ul className="mt-1 list-inside list-disc text-xs text-[#a9b8cc]">
          {problemes.map((p, i) => (
            <li key={i}>{p}</li>
          ))}
        </ul>
      )}
    </div>
  );
}

export function DecisionDetail({ details }: { details: DetailsDecision }) {
  return (
    <div>
      <LigneAxe titre="Coherence identitaire" axe={details.axe_identite} />
      <LigneAxe titre="Conformite au poste" axe={details.axe_conformite} />
      <LigneAxe titre="Declaratif (anti-fraude)" axe={details.axe_declaratif} />
    </div>
  );
}
