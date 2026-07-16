"""base_extractor.py — Classe abstraite pour tous les extracteurs (contrat commun)."""

from abc import ABC, abstractmethod
from core.ollama_client import OllamaClient
from core.json_parser import parser_json_llm


class BaseExtractor(ABC):
    """
    Contrat commun à tous les extracteurs (SOLID : Open/Closed).
    Pour ajouter un nouveau type de document, on crée une sous-classe
    sans modifier les extracteurs existants.
    """

    def __init__(self, client: OllamaClient = None):
        self.client = client or OllamaClient()

    @abstractmethod
    def _construire_prompt(self, texte_ocr: str) -> str:
        """Chaque extracteur définit son propre prompt."""
        ...

    @abstractmethod
    def _nom_contexte(self) -> str:
        """Nom du contexte pour les logs d'erreur."""
        ...

    def extraire(self, texte_ocr: str) -> dict:
        """Méthode commune : construit le prompt, appelle le LLM, parse le JSON."""
        prompt = self._construire_prompt(texte_ocr)
        reponse = self.client.generer(prompt)
        return parser_json_llm(reponse, self._nom_contexte())
