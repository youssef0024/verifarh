"""schemas.py — Validation des requêtes et réponses (Pydantic)."""

from pydantic import BaseModel, Field
from typing import Optional, List, Dict, Any


# ═══════════════════════════════════════════════════════════════════════════
# REQUÊTE — /process
# ═══════════════════════════════════════════════════════════════════════════

class Documents(BaseModel):
    """Chemins des documents (écrits par Spring dans le volume partagé)."""
    cin_recto: str = Field(..., description="Chemin vers la CIN recto")
    cin_verso: Optional[str] = Field(None, description="Chemin vers la CIN verso (optionnel)")
    diplome: str = Field(..., description="Chemin vers le diplôme")
    cv: str = Field(..., description="Chemin vers le CV")

    model_config = {
        "json_schema_extra": {
            "example": {
                "cin_recto": "/data/documents/CAND-2041/cin_recto.png",
                "cin_verso": "/data/documents/CAND-2041/cin_verso.png",
                "diplome": "/data/documents/CAND-2041/diplome.png",
                "cv": "/data/documents/CAND-2041/cv.png",
            }
        }
    }


class SaisieFormulaire(BaseModel):
    """Données saisies par le candidat dans le formulaire."""
    nom: str
    prenom: str
    cin: str
    date_naissance: str
    diplome: Optional[str] = None
    specialite: Optional[str] = None
    annee_obtention: Optional[str] = None

    model_config = {
        "json_schema_extra": {
            "example": {
                "nom": "EL AMRANI",
                "prenom": "Yasmine",
                "cin": "BK449213",
                "date_naissance": "1996-04-12",
                "diplome": "Diplôme d'Ingénieur d'État",
                "specialite": "Génie Informatique",
                "annee_obtention": "2023",
            }
        }
    }


class Poste(BaseModel):
    """Exigences du poste auquel le candidat postule."""
    titre: str
    niveau_requis: str = Field(..., description="BAC+2 | BAC+3 | BAC+5 | BAC+5_ING | BAC+8")
    specialites_acceptees: List[str]

    model_config = {
        "json_schema_extra": {
            "example": {
                "titre": "Ingénieur Développement IT",
                "niveau_requis": "BAC+5",
                "specialites_acceptees": ["informatique"],
            }
        }
    }


class CandidatureRequest(BaseModel):
    """Requête complète envoyée par le backend Spring."""
    candidature_id: str = Field(..., description="Identifiant unique de la candidature")
    documents: Documents
    saisie_formulaire: SaisieFormulaire
    poste: Poste


# ═══════════════════════════════════════════════════════════════════════════
# RÉPONSE — DÉTAIL DES 3 AXES
# ═══════════════════════════════════════════════════════════════════════════

class Ecart(BaseModel):
    """Un écart détecté entre la CIN (référence) et une autre source."""
    source: str = Field(..., description="diplome | cv | formulaire")
    champ: str = Field(..., description="nom | prenom | date_naissance")
    cin: Optional[str] = Field(None, description="Valeur sur la CIN (référence)")
    valeur: Optional[str] = Field(None, description="Valeur trouvée dans la source")
    score: float = Field(..., description="Similarité 0.0 à 1.0")
    gravite: str = Field(..., description="MINEUR | MAJEUR")


class AxeIdentite(BaseModel):
    """AXE A — cohérence d'identité entre CIN, diplôme, CV et formulaire (poids 35%)."""
    score: float
    ecarts: List[Ecart] = []


class AxeConformite(BaseModel):
    """AXE B — conformité du diplôme aux exigences du poste (poids 45%, éliminatoire)."""
    score: float
    conforme: bool
    raisons: List[str] = []


class AxeDeclaratif(BaseModel):
    """AXE C — cohérence entre niveau déclaré et niveau réel (poids 20%, fraude)."""
    score: float
    raisons: List[str] = []


class Details(BaseModel):
    """Détail des 3 axes — permet à l'agent de comprendre la décision."""
    axe_identite: AxeIdentite
    axe_conformite: AxeConformite
    axe_declaratif: AxeDeclaratif


class ChampsExtraits(BaseModel):
    """Ce que l'OCR + LLM ont extrait de chaque document."""
    cin: Optional[Dict[str, Any]] = None
    cin_arabe: Optional[Dict[str, Any]] = None
    diplome: Optional[Dict[str, Any]] = None
    diplome_arabe: Optional[Dict[str, Any]] = None
    cv: Optional[Dict[str, Any]] = None


# ═══════════════════════════════════════════════════════════════════════════
# RÉPONSE PRINCIPALE — /process
# ═══════════════════════════════════════════════════════════════════════════

class CandidatureResponse(BaseModel):
    """Réponse retournée au backend Spring."""
    candidature_id: str
    decision: str = Field(
        ...,
        description="VALIDE | A_VERIFIER_MINEUR | A_VERIFIER_MAJEUR | REJETE_NIVEAU | REJETE_SPECIALITE | REJETE_FRAUDE | ILLISIBLE"
    )
    score_global: float = Field(..., description="Score pondéré 0.0 à 1.0")
    justification: str = Field(..., description="Justification technique déterministe")
    justification_llm: str = Field(..., description="Justification rédigée par le LLM (français + arabe)")
    duree_sec: float
    nom_ar: Optional[str] = Field(None, description="Nom du candidat en lettres arabes")
    prenom_ar: Optional[str] = Field(None, description="Prénom du candidat en lettres arabes")
    details: Optional[Details] = None
    champs_extraits: Optional[ChampsExtraits] = None


# ═══════════════════════════════════════════════════════════════════════════
# HEALTH
# ═══════════════════════════════════════════════════════════════════════════

class HealthResponse(BaseModel):
    status: str = Field(..., description="ok | degraded")
    service: str
    version: str
    ollama_url: str
    ollama_status: str
    ollama_model: str
    tesseract_status: str


# ═══════════════════════════════════════════════════════════════════════════
# CHATBOT
# ═══════════════════════════════════════════════════════════════════════════

class MessageHistorique(BaseModel):
    """Un message dans l'historique de conversation."""
    role: str = Field(..., description="user | assistant")
    contenu: str


class ChatRequest(BaseModel):
    """
    Question du candidat sur son dossier.

    Le 'dossier' est fourni par le backend Spring (chargé depuis PostgreSQL),
    jamais par l'utilisateur — ce qui empêche toute manipulation du contexte.
    """
    question: str = Field(..., description="Question posée par le candidat")
    dossier: Dict[str, Any] = Field(
        ...,
        description="Le dossier traité (decision, score_global, details, champs_extraits...)"
    )
    historique: Optional[List[MessageHistorique]] = Field(
        default=[],
        description="Historique de la conversation (optionnel)"
    )

    model_config = {
        "json_schema_extra": {
            "example": {
                "question": "Pourquoi ma candidature a-t-elle été rejetée ?",
                "dossier": {
                    "id": "DOS-4",
                    "decision": "REJETE_NIVEAU",
                    "score_global": 0.0,
                    "justification": "Niveau insuffisant : diplôme BAC+3, requis BAC+5 minimum",
                    "poste": {
                        "titre": "Ingénieur Développement IT",
                        "niveau_requis": "BAC+5",
                        "specialites_acceptees": ["informatique"]
                    },
                    "details": {
                        "axe_identite": {"score": 1.0, "ecarts": []},
                        "axe_conformite": {
                            "score": 0.0,
                            "conforme": False,
                            "raisons": ["Niveau insuffisant : diplôme BAC+3, requis BAC+5 minimum"]
                        },
                        "axe_declaratif": {"score": 1.0, "raisons": []}
                    },
                    "champs_extraits": {
                        "cin": {"nom": "DUPONT", "prenom": "Jean", "cin": "CX772107"},
                        "diplome": {
                            "niveau": "BAC+3",
                            "specialite": "informatique",
                            "etablissement": "Université Hassan II",
                            "annee": "2015"
                        }
                    }
                },
                "historique": []
            }
        }
    }


class ChatResponse(BaseModel):
    """Réponse de l'assistant."""
    reponse: str = Field(..., description="Réponse générée par le LLM")
    duree_sec: float
