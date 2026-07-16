"""conformity_evaluator.py — AXE B : conformité du diplôme au poste (éliminatoire)."""

from evaluators.base_evaluator import BaseEvaluator
from core.normalizers import niveau_vers_rang, normaliser_niveau, normaliser_specialite


class ConformityEvaluator(BaseEvaluator):
    """Vérifie niveau et spécialité du diplôme vs exigences du poste."""

    def evaluer(self, diplome: dict, poste: dict) -> dict:
        diplome = diplome or {}
        poste = poste or {}

        niveau_diplome     = diplome.get("niveau")
        specialite_diplome = normaliser_specialite(diplome.get("specialite"))
        niveau_requis  = poste.get("niveau_requis")
        specialites_ok = [normaliser_specialite(s) for s in poste.get("specialites_acceptees", [])]

        raisons = []
        rang_d = niveau_vers_rang(niveau_diplome)
        rang_r = niveau_vers_rang(niveau_requis)
        niveau_ok = rang_d >= 0 and rang_r >= 0 and rang_d >= rang_r
        if not niveau_ok:
            raisons.append(
                f"Niveau insuffisant : diplôme {normaliser_niveau(niveau_diplome) or 'inconnu'}, "
                f"requis {normaliser_niveau(niveau_requis)} minimum"
            )

        specialite_ok = specialite_diplome in specialites_ok
        if not specialite_ok:
            raisons.append(
                f"Spécialité non conforme : '{diplome.get('specialite')}' "
                f"hors domaine {poste.get('specialites_acceptees')}"
            )

        conforme = niveau_ok and specialite_ok
        return {"score": 1.0 if conforme else 0.0, "conforme": conforme, "raisons": raisons}
