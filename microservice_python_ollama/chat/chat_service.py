"""
chat_service.py — Assistant conversationnel basé sur Ollama.

Le chatbot répond aux questions du candidat en s'appuyant EXCLUSIVEMENT
sur les données réelles de son dossier. Il ne peut pas inventer de
décision, de score ou de justification.

Sécurité : le contexte est injecté par le backend (jamais par l'utilisateur).
Aucune donnée personnelle ne quitte le serveur — Ollama tourne en local.
"""

from core.ollama_client import OllamaClient
from chat.context_builder import ContextBuilder
from config.settings import TEMP_CHAT


class ChatService:
    """Assistant conversationnel adossé au dossier réel du candidat."""

    def __init__(self, client: OllamaClient = None, builder: ContextBuilder = None):
        self.client = client or OllamaClient()
        self.builder = builder or ContextBuilder()

    def repondre(self, dossier: dict, question: str, historique: list = None) -> str:
        """
        dossier    : le dossier traité (avec details + champs_extraits)
        question   : la question du candidat
        historique : liste de {"role": "user"/"assistant", "contenu": "..."}
                     pour maintenir le fil de la conversation
        """
        contexte = self.builder.construire(dossier)
        prompt = self._construire_prompt(contexte, question, historique or [])
        return self.client.generer(prompt, temperature=TEMP_CHAT).strip()

    # ── Construction du prompt ───────────────────────────────────────────────

    @staticmethod
    def _construire_prompt(contexte: str, question: str, historique: list) -> str:
        fil = ""
        if historique:
            echanges = []
            for msg in historique[-6:]:   # on garde les 6 derniers messages
                role = "Candidat" if msg.get("role") == "user" else "Assistant"
                echanges.append(f"{role} : {msg.get('contenu', '')}")
            fil = "\n=== CONVERSATION PRÉCÉDENTE ===\n" + "\n".join(echanges) + "\n"

        return f"""Tu es l'assistant virtuel de la plateforme de recrutement de la fonction publique marocaine.

Ton rôle : expliquer au candidat, de façon claire et bienveillante, la décision prise sur son dossier.

RÈGLES ABSOLUES :
1. Tu réponds UNIQUEMENT à partir des informations du dossier fourni ci-dessous.
2. Si l'information demandée ne figure pas dans le dossier, dis-le honnêtement et
   invite le candidat à contacter un agent du service de recrutement.
3. N'invente JAMAIS de données : ni date, ni score, ni décision, ni document.
4. Reste factuel, courtois et concis : 3 à 5 phrases maximum.
5. Si la question est posée en arabe, réponds en arabe. Sinon réponds en français.
6. Ne donne aucun conseil juridique et ne promets aucune issue favorable.
7. Si le candidat conteste la décision, explique-lui qu'il peut déposer une
   réclamation auprès d'un agent en indiquant son numéro de dossier.

{contexte}
{fil}
=== QUESTION DU CANDIDAT ===
{question}

=== TA RÉPONSE ===
"""
