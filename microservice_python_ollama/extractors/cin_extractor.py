"""cin_extractor.py — Extraction des champs français d'une CIN marocaine."""

from extractors.base_extractor import BaseExtractor


class CinExtractor(BaseExtractor):
    """Extrait nom, prénom, CIN, date/lieu de naissance depuis le français."""

    def _nom_contexte(self) -> str:
        return "extraction CIN"

    def _construire_prompt(self, texte_ocr: str) -> str:
        return f"""Tu es un système d'extraction pour cartes d'identité marocaines.

Le texte provient d'un OCR sur une CIN (français, arabe, et une ligne MRZ en bas).

RÈGLES STRICTES :
- Extrais UNIQUEMENT depuis la partie française lisible.
- IGNORE totalement la ligne MRZ (commence par IDMAR ou contient <<).
- IGNORE les caractères arabes.
- Conserve les préfixes de nom réels (EL, BEN, AIT) : "EL AMRANI" reste "EL AMRANI".
- N'ajoute JAMAIS "LE", "LA", "DELL", ni des fragments MRZ dans le nom.
- Le numéro CIN = 1 à 2 lettres suivies de 6 chiffres (ex: BK449213).
  Prends-le depuis le champ "CIN :", jamais depuis la ligne MRZ.

Retourne UNIQUEMENT un JSON valide, sans texte avant/après, sans ```json```.

Clés : nom, prenom, cin, date_naissance, lieu_naissance
Champ illisible ou absent : null

Texte OCR :
{texte_ocr}

JSON :"""
