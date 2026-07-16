"""decision_engine.py — Moteur de décision finale à partir des 3 axes."""

from config.settings import POIDS, SEUIL_FRAUDE


class DecisionEngine:
    """
    Applique les règles de décision dans l'ordre de priorité métier :
    1. Spécialité non conforme → REJETE_SPECIALITE (rédhibitoire absolu)
    2. Fraude déclarative      → REJETE_FRAUDE
    3. Niveau insuffisant      → REJETE_NIVEAU
    4. Identité incohérente    → A_VERIFIER_MAJEUR
    5. Écart mineur            → A_VERIFIER_MINEUR
    6. Tout conforme           → VALIDE
    """

    def decider(self, axe_a: dict, axe_b: dict, axe_c: dict) -> dict:
        raisons_b = axe_b.get("raisons", [])
        niveau_ko     = any("Niveau insuffisant" in r for r in raisons_b)
        specialite_ko = any("Spécialité non conforme" in r for r in raisons_b)

        if specialite_ko:
            return self._rejet("REJETE_SPECIALITE", 0.0, " ; ".join(raisons_b))
        if axe_c["score"] <= SEUIL_FRAUDE:
            return self._rejet("REJETE_FRAUDE", round(axe_c["score"], 2), " ; ".join(axe_c["raisons"]))
        if niveau_ko:
            return self._rejet("REJETE_NIVEAU", 0.0, " ; ".join(raisons_b))

        score_global = round(
            axe_a["score"] * POIDS["identite"] +
            axe_b["score"] * POIDS["conformite"] +
            axe_c["score"] * POIDS["declaratif"], 2
        )
        majeurs = [e for e in axe_a["ecarts"] if e["gravite"] == "MAJEUR"]
        mineurs = [e for e in axe_a["ecarts"] if e["gravite"] == "MINEUR"]

        if majeurs:
            return {"decision": "A_VERIFIER_MAJEUR", "score_global": score_global,
                    "justification": "Incohérence d'identité : " + self._fmt(majeurs)}
        if mineurs:
            return {"decision": "A_VERIFIER_MINEUR", "score_global": score_global,
                    "justification": "Écart mineur probable (faute de frappe) : " + self._fmt(mineurs)}
        return {"decision": "VALIDE", "score_global": score_global,
                "justification": "Dossier conforme sur les 3 axes"}

    @staticmethod
    def _rejet(decision, score, justification):
        return {"decision": decision, "score_global": score, "justification": justification}

    @staticmethod
    def _fmt(ecarts):
        return " ; ".join(
            f"{e['champ']} ({e['source']}: '{e['valeur']}' vs CIN: '{e['cin']}')"
            for e in ecarts
        )
