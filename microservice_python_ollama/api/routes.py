"""routes.py — Endpoints du service OCR + NLP."""

import os
import time
import shutil
import tempfile
import httpx
from fastapi import APIRouter, HTTPException, UploadFile, File, Form
from fastapi.responses import JSONResponse

from api.schemas import (
    CandidatureRequest, CandidatureResponse, HealthResponse,
    ChatRequest, ChatResponse,
)
from pipeline.dossier_processor import DossierProcessor
from chat.chat_service import ChatService
from config.settings import OLLAMA_URL, OLLAMA_MODEL, API_TITLE, API_VERSION

router = APIRouter()

# Instances uniques (chargées une seule fois au démarrage du service)
processor = DossierProcessor()
chat_service = ChatService()


# ═══════════════════════════════════════════════════════════════════════════
# GET /health — vérification de l'état du service et de ses dépendances
# ═══════════════════════════════════════════════════════════════════════════

@router.get("/health", response_model=HealthResponse, tags=["Système"])
async def health():
    """
    Vérifie que le service est opérationnel.
    Utilisé par Docker (healthcheck) et par Spring avant d'envoyer un dossier.
    """
    # ── Vérification Ollama ──────────────────────────────────────────────────
    ollama_status = "down"
    try:
        base_url = OLLAMA_URL.replace("/api/generate", "")
        r = httpx.get(f"{base_url}/api/tags", timeout=5.0)
        if r.status_code == 200:
            modeles = [m["name"] for m in r.json().get("models", [])]
            if any(OLLAMA_MODEL in m for m in modeles):
                ollama_status = "up"
            else:
                ollama_status = f"up (modèle {OLLAMA_MODEL} absent)"
    except Exception as e:
        ollama_status = f"down ({type(e).__name__})"

    # ── Vérification Tesseract ───────────────────────────────────────────────
    tesseract_status = "down"
    try:
        import pytesseract
        version = pytesseract.get_tesseract_version()
        langs = pytesseract.get_languages()
        manquantes = [l for l in ("fra", "ara") if l not in langs]
        if not manquantes:
            tesseract_status = f"up (v{version}, fra+ara)"
        else:
            tesseract_status = f"up mais langues manquantes : {', '.join(manquantes)}"
    except Exception as e:
        tesseract_status = f"down ({type(e).__name__})"

    status = "ok" if ollama_status.startswith("up") and tesseract_status.startswith("up") else "degraded"

    return HealthResponse(
        status=status,
        service=API_TITLE,
        version=API_VERSION,
        ollama_url=OLLAMA_URL,
        ollama_status=ollama_status,
        ollama_model=OLLAMA_MODEL,
        tesseract_status=tesseract_status,
    )


# ═══════════════════════════════════════════════════════════════════════════
# POST /process — traitement par chemins (production, appelé par Spring)
# ═══════════════════════════════════════════════════════════════════════════

@router.post("/process", response_model=CandidatureResponse, tags=["Traitement"])
async def process(request: CandidatureRequest):
    """
    Traite un dossier de candidature complet et retourne une décision motivée.

    Spring écrit les documents dans le volume partagé, puis appelle cet endpoint
    en transmettant les CHEMINS (pas les images). Le service lit directement
    depuis le volume — aucune image ne transite par le réseau interne.

    La réponse contient le détail des 3 axes d'évaluation et les champs extraits,
    ce qui permet à l'interface admin d'expliquer précisément chaque décision.
    """
    docs = request.documents.model_dump()

    manquants = [
        f"{cle} → {chemin}"
        for cle, chemin in docs.items()
        if chemin and not os.path.isfile(chemin)
    ]
    if manquants:
        raise HTTPException(
            status_code=400,
            detail={"erreur": "Fichier(s) introuvable(s)", "fichiers_manquants": manquants},
        )

    meta = {
        "id": request.candidature_id,
        "description": f"Candidature {request.candidature_id}",
        "attendu": "—",
        "documents": docs,
        "saisie_formulaire": request.saisie_formulaire.model_dump(),
        "poste": request.poste.model_dump(),
    }

    try:
        resultat = processor.traiter(meta)
    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail={"erreur": "Échec du traitement", "message": str(e)},
        )

    return CandidatureResponse(
        candidature_id=request.candidature_id,
        decision=resultat["decision"],
        score_global=resultat["score_global"],
        justification=resultat["justification"],
        justification_llm=resultat.get("justification_llm", ""),
        duree_sec=resultat.get("duree_sec", 0.0),
        nom_ar=resultat.get("nom_ar"),
        prenom_ar=resultat.get("prenom_ar"),
        details=resultat.get("details"),
        champs_extraits=resultat.get("champs_extraits"),
    )


# ═══════════════════════════════════════════════════════════════════════════
# POST /process/upload — traitement par upload direct (tests sans Spring)
# ═══════════════════════════════════════════════════════════════════════════

@router.post("/process/upload", tags=["Traitement"])
async def process_upload(
    candidature_id: str = Form(...),
    nom: str = Form(...),
    prenom: str = Form(...),
    cin: str = Form(...),
    date_naissance: str = Form(...),
    poste_titre: str = Form("Ingénieur Développement IT"),
    niveau_requis: str = Form("BAC+5"),
    specialites: str = Form("informatique"),
    cin_recto: UploadFile = File(...),
    diplome: UploadFile = File(...),
    cv: UploadFile = File(...),
    cin_verso: UploadFile = File(None),
):
    """
    Version test : accepte l'upload direct des images.

    Utile pour tester le service seul (curl, Postman, Swagger) sans attendre
    que le backend Spring soit prêt. En production, utiliser POST /process.
    """
    tmpdir = tempfile.mkdtemp(prefix=f"{candidature_id}_")

    def sauver(upload: UploadFile, nom_fichier: str) -> str:
        chemin = os.path.join(tmpdir, nom_fichier)
        with open(chemin, "wb") as f:
            shutil.copyfileobj(upload.file, f)
        return chemin

    try:
        docs = {
            "cin_recto": sauver(cin_recto, "cin_recto.png"),
            "cin_verso": sauver(cin_verso, "cin_verso.png") if cin_verso else None,
            "diplome":   sauver(diplome, "diplome.png"),
            "cv":        sauver(cv, "cv.png"),
        }

        meta = {
            "id": candidature_id,
            "description": f"Candidature {candidature_id} (upload)",
            "attendu": "—",
            "documents": docs,
            "saisie_formulaire": {
                "nom": nom, "prenom": prenom, "cin": cin,
                "date_naissance": date_naissance,
            },
            "poste": {
                "titre": poste_titre,
                "niveau_requis": niveau_requis,
                "specialites_acceptees": [s.strip() for s in specialites.split(",")],
            },
        }

        resultat = processor.traiter(meta)

        return JSONResponse({
            "candidature_id": candidature_id,
            "decision": resultat["decision"],
            "score_global": resultat["score_global"],
            "justification": resultat["justification"],
            "justification_llm": resultat.get("justification_llm", ""),
            "duree_sec": resultat.get("duree_sec", 0.0),
            "nom_ar": resultat.get("nom_ar"),
            "prenom_ar": resultat.get("prenom_ar"),
            "details": resultat.get("details"),
            "champs_extraits": resultat.get("champs_extraits"),
        })

    except Exception as e:
        raise HTTPException(status_code=500, detail={"erreur": str(e)})
    finally:
        shutil.rmtree(tmpdir, ignore_errors=True)


# ═══════════════════════════════════════════════════════════════════════════
# POST /chat — assistant conversationnel
# ═══════════════════════════════════════════════════════════════════════════

@router.post("/chat", response_model=ChatResponse, tags=["Assistant"])
async def chat(request: ChatRequest):
    """
    Assistant conversationnel : explique au candidat la décision prise sur son dossier.

    Le contexte (le dossier) est fourni par le backend Spring, jamais par
    l'utilisateur. Le LLM ne peut donc répondre qu'à partir de données réelles :
    aucune hallucination possible sur la décision, le score ou les documents.

    Tout tourne en local (Ollama) — aucune donnée personnelle ne quitte le serveur.
    Répond en français ou en arabe selon la langue de la question.
    """
    t0 = time.time()

    if not request.question.strip():
        raise HTTPException(status_code=400, detail={"erreur": "La question est vide"})

    try:
        historique = [m.model_dump() for m in (request.historique or [])]
        reponse = chat_service.repondre(
            dossier=request.dossier,
            question=request.question,
            historique=historique,
        )
    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail={"erreur": "Échec de la génération de réponse", "message": str(e)},
        )

    return ChatResponse(
        reponse=reponse,
        duree_sec=round(time.time() - t0, 1),
    )
