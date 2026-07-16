"""identity_evaluator.py — AXE A : cohérence d'identité entre les sources."""

from evaluators.base_evaluator import BaseEvaluator
from core.normalizers import (
    normaliser_nom, normaliser_valeur, normaliser_date, similarite_chaines
)
from config.settings import SEUIL_SIMILARITE_MINEUR


class IdentityEvaluator(BaseEvaluator):
    """Compare nom/prénom/date entre CIN (référence), diplôme, CV, formulaire."""

    def evaluer(self, cin: dict, diplome: dict, cv: dict, saisie: dict) -> dict:
        cin = cin or {}
        diplome = diplome or {}
        cv = cv or {}
        saisie = saisie or {}

        sources = {
            "cin":        {"nom": cin.get("nom"), "prenom": cin.get("prenom")},
            "diplome":    {"nom": diplome.get("nom"), "prenom": diplome.get("prenom")},
            "cv":         {"nom": cv.get("nom"), "prenom": cv.get("prenom")},
            "formulaire": {"nom": saisie.get("nom"), "prenom": saisie.get("prenom")},
        }
        ref_nom    = normaliser_nom(sources["cin"]["nom"] or "")
        ref_prenom = normaliser_valeur(sources["cin"]["prenom"] or "")

        ecarts, scores = [], []
        for source, valeurs in sources.items():
            if source == "cin":
                continue
            nom_norm    = normaliser_nom(valeurs["nom"] or "")
            prenom_norm = normaliser_valeur(valeurs["prenom"] or "")
            s_nom    = 1.0 if (nom_norm and nom_norm == ref_nom) else similarite_chaines(nom_norm, ref_nom)
            s_prenom = 1.0 if (prenom_norm and prenom_norm == ref_prenom) else similarite_chaines(prenom_norm, ref_prenom)
            scores.extend([s_nom, s_prenom])

            if ref_nom and nom_norm and nom_norm != ref_nom:
                ecarts.append(self._ecart(source, "nom", sources["cin"]["nom"], valeurs["nom"], s_nom))
            if ref_prenom and prenom_norm and prenom_norm != ref_prenom:
                ecarts.append(self._ecart(source, "prenom", sources["cin"]["prenom"], valeurs["prenom"], s_prenom))

        # Date de naissance CIN vs formulaire
        d_cin = normaliser_date(cin.get("date_naissance"))
        d_saisie = normaliser_date(saisie.get("date_naissance"))
        if d_cin and d_saisie and d_cin != d_saisie:
            ecarts.append(self._ecart("formulaire", "date_naissance",
                                      cin.get("date_naissance"), saisie.get("date_naissance"), 0.2))
            scores.append(0.2)

        score = round(sum(scores) / len(scores), 2) if scores else 1.0
        return {"score": score, "ecarts": ecarts}

    @staticmethod
    def _ecart(source, champ, val_cin, val_source, score):
        return {
            "source": source, "champ": champ, "cin": val_cin, "valeur": val_source,
            "score": round(score, 2),
            "gravite": "MINEUR" if score >= SEUIL_SIMILARITE_MINEUR else "MAJEUR",
        }
