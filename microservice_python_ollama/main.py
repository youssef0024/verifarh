"""main.py — Point d'entrée : lance le pipeline sur tous les dossiers (CLI)."""

import json
import glob
import time
from pipeline.dossier_processor import DossierProcessor
from decision.classifier import Classifier, CATEGORIES
from core.arabic_utils import afficher_arabe


def main():
    dossiers = sorted(glob.glob("test_documents/DOS-*"))
    if not dossiers:
        print("Aucun dossier. Lance d'abord : python3 generer.py")
        return

    print("╔" + "═" * 72 + "╗")
    print("║  PIPELINE DE VÉRIFICATION DE CANDIDATURE — FONCTION PUBLIQUE MAROC   ║")
    print("╚" + "═" * 72 + "╝")
    print(f"{len(dossiers)} dossiers à traiter")

    processor = DossierProcessor()
    classifier = Classifier()

    t_global = time.time()
    resultats = []
    for d in dossiers:
        with open(f"{d}/meta.json", encoding="utf-8") as f:
            meta = json.load(f)
        resultats.append(processor.traiter(meta))
    duree_totale = round(time.time() - t_global, 1)

    classes = classifier.classifier(resultats)
    compteurs = classifier.compter(resultats)

    print(f"\n\n╔" + "═" * 72 + "╗")
    print("║  CLASSIFICATION DES CANDIDATURES                                     ║")
    print("╚" + "═" * 72 + "╝")
    for decision, titre in CATEGORIES.items():
        if decision not in classes:
            continue
        print(f"\n{titre}  ({len(classes[decision])})")
        print("─" * 74)
        for r in classes[decision]:
            nom_ar = f"  ({afficher_arabe(r['nom_ar'])})" if r.get("nom_ar") else ""
            print(f"  {r['id']}  score={r['score_global']}  ({r['duree_sec']}s){nom_ar}")
            print(f"      Technique : {r['justification']}")
            print(f"      LLM       : {afficher_arabe(r['justification_llm'])}")

    print(f"\n\n╔" + "═" * 72 + "╗")
    print("║  SYNTHÈSE DÉCISIONNELLE                                              ║")
    print("╚" + "═" * 72 + "╝")
    print(f"  ✅ Valides directement      : {compteurs['valides']}")
    print(f"  🟡 À vérifier par un agent  : {compteurs['a_verifier']}")
    print(f"  🔴 Rejetés automatiquement  : {compteurs['rejetes']}")

    print(f"\n{'ID':<8}{'Attendu':<20}{'Obtenu':<20}{'Score':<7}{'Temps':<8}{'OK'}")
    print("─" * 74)
    ok = 0
    for r in resultats:
        v = r["attendu"] == r["decision"]
        ok += v
        print(f"{r['id']:<8}{r['attendu']:<20}{r['decision']:<20}{str(r['score_global']):<7}{str(r['duree_sec'])+'s':<8}{'✅' if v else '⚠️'}")

    print(f"\n  Score global : {ok}/{len(resultats)} cas corrects")
    print(f"  ⏱  Temps total          : {duree_totale} s")
    print(f"  ⏱  Temps moyen / dossier : {round(duree_totale/len(resultats), 1)} s")


if __name__ == "__main__":
    main()
