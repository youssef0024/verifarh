"""ollama_client.py — Client HTTP pour Ollama (responsabilité unique : parler au LLM)."""

import httpx
from config.settings import OLLAMA_URL, OLLAMA_MODEL, OLLAMA_TIMEOUT, TEMP_EXTRACTION


class OllamaClient:
    """Encapsule les appels HTTP vers Ollama. Facile à mocker pour les tests."""

    def __init__(self, url: str = OLLAMA_URL, model: str = OLLAMA_MODEL,
                 timeout: float = OLLAMA_TIMEOUT):
        self.url = url
        self.model = model
        self.timeout = timeout

    def generer(self, prompt: str, temperature: float = TEMP_EXTRACTION) -> str:
        """Envoie un prompt et retourne la réponse texte brute."""
        payload = {
            "model": self.model,
            "prompt": prompt,
            "stream": False,
            "options": {"temperature": temperature, "top_p": 0.9},
        }
        response = httpx.post(self.url, json=payload, timeout=self.timeout)
        response.raise_for_status()
        return response.json()["response"]
