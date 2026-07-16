"""test_chat.py — Tests du chatbot : construction du contexte + anti-hallucination."""

import json
from chat.context_builder import ContextBuilder
from chat.chat_service import ChatService
from tests.conftest import FakeOllamaClient


class TestContextBuilder:
    """Le contexte doit refléter fidèlement le dossier, sans rien inventer."""

    def test_dossier_minimal(self):
        builder = ContextBuilder()
        dossier = {"id": "DOS-1", "decision": "VALIDE", "score_global": 1.0,
                   "justification": "Dossier conforme sur les 3 axes"}
        contexte = builder.construire(dossier)
        assert "DOS-1" in contexte
        assert "VALIDE" in contexte
        assert "Dossier conforme sur les 3 axes" in contexte

    def test_ecarts_identite_inclus(self):
        builder = ContextBuilder()
        dossier = {
            "id": "DOS-3", "decision": "A_VERIFIER_MAJEUR", "score_global": 0.79,
            "justification": "Incohérence d'identité",
            "details": {
                "axe_identite": {
                    "score": 0.79,
                    "ecarts": [{"source": "diplome", "champ": "nom",
                                "cin": "SAIDI", "valeur": "SAIDA",
                                "score": 0.75, "gravite": "MAJEUR"}]
                },
                "axe_conformite": {"score": 1.0, "conforme": True, "raisons": []},
                "axe_declaratif": {"score": 1.0, "raisons": []},
            }
        }
        contexte = builder.construire(dossier)
        assert "SAIDI" in contexte
        assert "SAIDA" in contexte
        assert "MAJEUR" in contexte

    def test_raisons_conformite_incluses(self):
        builder = ContextBuilder()
        dossier = {
            "id": "DOS-4", "decision": "REJETE_NIVEAU", "score_global": 0.0,
            "justification": "Niveau insuffisant",
            "details": {
                "axe_identite": {"score": 1.0, "ecarts": []},
                "axe_conformite": {
                    "score": 0.0, "conforme": False,
                    "raisons": ["Niveau insuffisant : diplôme BAC+3, requis BAC+5 minimum"]
                },
                "axe_declaratif": {"score": 1.0, "raisons": []},
            }
        }
        contexte = builder.construire(dossier)
        assert "BAC+3" in contexte
        assert "BAC+5" in contexte

    def test_champs_extraits_inclus(self):
        builder = ContextBuilder()
        dossier = {
            "id": "DOS-1", "decision": "VALIDE", "score_global": 1.0,
            "justification": "OK",
            "champs_extraits": {
                "diplome": {"niveau": "BAC+5_ING", "specialite": "informatique",
                            "etablissement": "ENSA Rabat", "annee": "2023"}
            }
        }
        contexte = builder.construire(dossier)
        assert "ENSA Rabat" in contexte
        assert "2023" in contexte

    def test_dossier_vide_ne_plante_pas(self):
        """Un dossier incomplet ne doit jamais faire planter le builder."""
        builder = ContextBuilder()
        contexte = builder.construire({})
        assert isinstance(contexte, str)

    def test_dossier_none_ne_plante_pas(self):
        builder = ContextBuilder()
        contexte = builder.construire(None)
        assert isinstance(contexte, str)


class TestChatService:
    """Le chatbot doit utiliser le contexte réel, jamais inventer."""

    def test_reponse_generee_via_mock(self):
        fake = FakeOllamaClient({
            "assistant virtuel": "Votre candidature a été rejetée car le niveau est insuffisant."
        })
        service = ChatService(client=fake)
        dossier = {"id": "DOS-4", "decision": "REJETE_NIVEAU", "score_global": 0.0,
                   "justification": "Niveau insuffisant"}
        reponse = service.repondre(dossier, "Pourquoi ai-je été rejeté ?")
        assert "rejetée" in reponse or "insuffisant" in reponse

    def test_prompt_contient_le_dossier(self):
        """Vérifie que le contexte du dossier est bien injecté dans le prompt envoyé au LLM."""
        fake = FakeOllamaClient({})
        service = ChatService(client=fake)
        dossier = {"id": "DOS-99-UNIQUE", "decision": "VALIDE", "score_global": 1.0,
                   "justification": "test"}
        service.repondre(dossier, "Une question")
        assert len(fake.appels) == 1
        assert "DOS-99-UNIQUE" in fake.appels[0]

    def test_historique_inclus_dans_prompt(self):
        fake = FakeOllamaClient({})
        service = ChatService(client=fake)
        dossier = {"id": "DOS-1", "decision": "VALIDE", "score_global": 1.0, "justification": "ok"}
        historique = [
            {"role": "user", "contenu": "Bonjour"},
            {"role": "assistant", "contenu": "Bonjour, comment puis-je vous aider ?"},
        ]
        service.repondre(dossier, "Ma question", historique=historique)
        assert "Bonjour" in fake.appels[0]
