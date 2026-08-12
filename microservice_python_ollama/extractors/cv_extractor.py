"""cv_extractor.py — Extraction des champs déclarés d'un CV (anti-hallucination)."""

from extractors.base_extractor import BaseExtractor


class CvExtractor(BaseExtractor):
    """Extrait ce que le candidat DÉCLARE (pour détecter les incohérences)."""

    def _nom_contexte(self) -> str:
        return "extraction CV"

    def _construire_prompt(self, texte_ocr: str) -> str:
        return f"""Tu es un système d'extraction de données de CV.

Retourne UNIQUEMENT un JSON valide, sans texte avant/après, sans ```json```.

Clés (minuscules) :
- nom (garde préfixes EL/BEN/AIT), prenom, date_naissance
- niveau_declare : choisis STRICTEMENT selon le diplôme ÉCRIT dans le CV :
    "Licence" → "BAC+3"
    "Master" → "BAC+5"
    "Ingénieur" ou "Ingénieur d'État" → "BAC+5_ING"
    "Doctorat" → "BAC+8 " 
    N'INVENTE JAMAIS un niveau non écrit. "Ingénieur" = BAC+5_ING, jamais BAC+8.
- specialite_declaree : informatique, marketing, genie_civil, gestion
- etablissement_declare, annee_declaree (4 chiffres)
- experience_annees (nombre, 0 si absent)

Champ illisible ou absent : null

Texte OCR :
{texte_ocr}

JSON :"""
