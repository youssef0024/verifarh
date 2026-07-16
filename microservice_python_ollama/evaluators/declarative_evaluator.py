"""declarative_evaluator.py — AXE C : cohérence déclarative (détection de fraude)."""

from evaluators.base_evaluator import BaseEvaluator
from core.normalizers import niveau_vers_rang, normaliser_niveau


class DeclarativeEvaluator(BaseEvaluator):
    """Compare le niveau RÉEL (diplôme) au niveau DÉCLARÉ (CV)."""

    def evaluer(self, diplome: dict, cv: dict, saisie: dict) -> dict:
        diplome = diplome or {}
        cv = cv or {}

        niveau_reel    = diplome.get("niveau")
        niveau_declare = cv.get("niveau_declare")
        raisons, score = [], 1.0

        rang_reel    = niveau_vers_rang(niveau_reel)
        rang_declare = niveau_vers_rang(niveau_declare)
        if rang_reel >= 0 and rang_declare >= 0:
            if rang_declare > rang_reel:
                score = 0.1
                raisons.append(
                    f"Fraude potentielle : niveau déclaré ({normaliser_niveau(niveau_declare)}) "
                    f"supérieur au diplôme réel ({normaliser_niveau(niveau_reel)})"
                )
            elif rang_declare < rang_reel:
                score = 0.7
                raisons.append(
                    f"Le CV sous-déclare le niveau ({normaliser_niveau(niveau_declare)} "
                    f"vs {normaliser_niveau(niveau_reel)} réel) — anomalie mineure"
                )
        return {"score": score, "raisons": raisons}
