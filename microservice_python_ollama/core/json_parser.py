"""json_parser.py — Nettoyage et parsing robuste des réponses JSON du LLM."""

import json


def nettoyer_json(texte: str) -> str:
    """Extrait le JSON pur d'une réponse LLM (retire ```json``` et texte parasite)."""
    texte = texte.strip()
    if "```json" in texte:
        texte = texte.split("```json")[1].split("```")[0].strip()
    elif "```" in texte:
        texte = texte.split("```")[1].split("```")[0].strip()
    return texte.strip()


def parser_json_llm(reponse_brute: str, contexte: str = "") -> dict:
    """Parse une réponse LLM en dict, avec log d'erreur explicite si échec."""
    json_propre = nettoyer_json(reponse_brute)
    try:
        return json.loads(json_propre)
    except json.JSONDecodeError as e:
        print(f"  ⚠️  Erreur parsing JSON ({contexte}) : {e}")
        print(f"      Texte reçu : {json_propre[:200]}")
        return {}
