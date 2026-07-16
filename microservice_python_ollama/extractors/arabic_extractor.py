"""arabic_extractor.py — Extraction dédiée des informations en arabe (appel séparé)."""

from extractors.base_extractor import BaseExtractor
from core.json_parser import parser_json_llm
from config.settings import TEMP_JUSTIFICATION


class ArabicExtractor(BaseExtractor):
    """
    Extrait les infos en lettres arabes SANS perturber l'extraction française.
    Appel séparé = fiabilité préservée sur les champs critiques.
    """

    def __init__(self, client=None, type_doc: str = "document"):
        super().__init__(client)
        self.type_doc = type_doc

    def _nom_contexte(self) -> str:
        return f"extraction arabe {self.type_doc}"

    def _construire_prompt(self, texte_ocr: str) -> str:
        return f"""Tu analyses le texte OCR d'un {self.type_doc} marocain bilingue.

Extrais UNIQUEMENT les informations écrites en LETTRES ARABES.
Garde les mots en lettres arabes (ne translittère pas en latin).

Retourne UNIQUEMENT un JSON valide, sans texte avant/après, sans ```json``` :
{{
  "nom_ar": "nom de famille en arabe, ou null",
  "prenom_ar": "prénom en arabe, ou null",
  "mots_cles_ar": ["liste des mots arabes importants"]
}}

Si aucun texte arabe lisible : null et liste vide.

Texte OCR :
{texte_ocr}

JSON :"""

    def extraire(self, texte_ocr: str) -> dict:
        """Surcharge : température plus élevée (rédaction arabe plus naturelle)."""
        prompt = self._construire_prompt(texte_ocr)
        reponse = self.client.generer(prompt, temperature=TEMP_JUSTIFICATION)
        return parser_json_llm(reponse, self._nom_contexte())
