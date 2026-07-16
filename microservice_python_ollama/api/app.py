"""app.py — Application FastAPI du service OCR + NLP + Chatbot."""

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from api.routes import router
from config.settings import API_TITLE, API_VERSION, OLLAMA_URL, OLLAMA_MODEL

app = FastAPI(
    title=API_TITLE,
    version=API_VERSION,
    description=(
        "Service de vérification automatique de candidatures pour la fonction "
        "publique marocaine.\n\n"
        "Traite un dossier complet (CIN + diplôme + CV, bilingue arabe/français) "
        "et retourne une décision motivée selon trois axes : cohérence identitaire, "
        "conformité au poste, et détection de fraude déclarative.\n\n"
        "Inclut un assistant conversationnel qui explique les décisions au candidat, "
        "en français ou en arabe, sans jamais halluciner de données."
    ),
)

# CORS — autorise le frontend Next.js à appeler l'API en développement
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],           # à restreindre en production
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(router)


@app.on_event("startup")
async def au_demarrage():
    print("=" * 70)
    print(f"  {API_TITLE} — v{API_VERSION}")
    print("=" * 70)
    print(f"  Ollama  : {OLLAMA_URL}")
    print(f"  Modèle  : {OLLAMA_MODEL}")
    print(f"  Docs    : http://localhost:8000/docs")
    print("=" * 70)


@app.get("/", tags=["Système"])
async def racine():
    return {
        "service": API_TITLE,
        "version": API_VERSION,
        "documentation": "/docs",
        "health": "/health",
    }
