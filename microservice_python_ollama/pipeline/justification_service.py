"""justification_service.py — Génère la justification LLM enrichie (français + arabe)."""

from core.ollama_client import OllamaClient
from config.settings import TEMP_JUSTIFICATION


class JustificationService:
    """Rédige une justification lisible avec le nom en arabe entre parenthèses."""

    def __init__(self, client: OllamaClient = None):
        self.client = client or OllamaClient()

    def generer(self, decision: str, cin: dict, arabe_cin: dict, justif_technique: str) -> str:
        cin = cin or {}
        nom_ar = (arabe_cin or {}).get("nom_ar")
        prompt = f"""Tu es un système de vérification de candidatures pour la fonction publique marocaine.

Rédige une justification claire et courte (1 à 2 phrases) en français pour cette décision.
Quand tu mentionnes le nom du candidat, ajoute sa forme arabe entre parenthèses si fournie.

Décision : {decision}
Candidat : {cin.get('nom')} {cin.get('prenom')}
Nom en arabe : {nom_ar or 'non disponible'}
Raison technique : {justif_technique}

Réponds UNIQUEMENT avec la phrase de justification (français, arabe entre parenthèses
si disponible), sans JSON, sans guillemets."""
        try:
            return self.client.generer(prompt, temperature=TEMP_JUSTIFICATION).strip()
        except Exception:
            return justif_technique
