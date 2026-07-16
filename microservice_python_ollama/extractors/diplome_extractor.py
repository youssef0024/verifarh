"""diplome_extractor.py — Extraction des champs français d'un diplôme."""

from extractors.base_extractor import BaseExtractor


class DiplomeExtractor(BaseExtractor):
    """Extrait nom, niveau normalisé, spécialité, établissement, année."""

    def _nom_contexte(self) -> str:
        return "extraction diplôme"

    def _construire_prompt(self, texte_ocr: str) -> str:
        return f"""Tu es un système d'extraction pour diplômes universitaires marocains.

Extrais UNIQUEMENT depuis la partie française. IGNORE les caractères arabes.

Retourne UNIQUEMENT un JSON valide, sans texte avant/après, sans ```json```.

Clés (minuscules) :
- nom (nom de famille, garde préfixes EL/BEN/AIT, sans fragments parasites)
- prenom
- niveau : EXACTEMENT une valeur (MAJUSCULES) selon l'intitulé :
    "BAC+2" (DUT/BTS/DEUST), "BAC+3" (Licence), "BAC+5" (Master/DESA/DESS),
    "BAC+5_ING" (Diplôme d'Ingénieur d'État), "BAC+8" (Doctorat)
- specialite : mot-clé simple (informatique, marketing, genie_civil, gestion).
    "informatique" pour tout ce qui touche informatique/génie info/logiciel.
- etablissement, annee (4 chiffres), mention (ou null)

Champ illisible ou absent : null

Texte OCR :
{texte_ocr}

JSON :"""
