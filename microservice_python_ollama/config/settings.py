"""settings.py — Paramètres techniques globaux du système."""

import os

# ═══════════════════════════════════════════════════════════════════════════
# OLLAMA — configurable par variable d'environnement
# ═══════════════════════════════════════════════════════════════════════════
# Local (WSL)              : http://localhost:11434/api/generate
# Docker, Ollama sur hôte  : http://host.docker.internal:11434/api/generate
# Docker, Ollama conteneur : http://ollama:11434/api/generate
OLLAMA_URL     = os.getenv("OLLAMA_URL", "http://localhost:11434/api/generate")
OLLAMA_MODEL   = os.getenv("OLLAMA_MODEL", "qwen2.5:7b")
OLLAMA_TIMEOUT = float(os.getenv("OLLAMA_TIMEOUT", "90.0"))

# Températures LLM
TEMP_EXTRACTION    = 0.1   # extraction de données : quasi-déterministe
TEMP_JUSTIFICATION = 0.2   # rédaction : légèrement plus libre
TEMP_CHAT          = 0.3   # chatbot : naturel mais pas trop créatif

# ═══════════════════════════════════════════════════════════════════════════
# OCR
# ═══════════════════════════════════════════════════════════════════════════
OCR_LANG = "fra+ara"
OCR_CONFIG = "--psm 6 --oem 3"
OCR_SEUIL_MOTS = 5          # minimum de mots pour considérer l'OCR valide
OCR_MRZ_CROP_PX = 55        # pixels à couper en bas de la CIN (bande MRZ)

# ═══════════════════════════════════════════════════════════════════════════
# SCORING — pondération des 3 axes
# ═══════════════════════════════════════════════════════════════════════════
POIDS = {
    "identite":   0.35,
    "conformite": 0.45,
    "declaratif": 0.20,
}

SEUIL_FRAUDE = 0.15               # score axe C sous lequel = fraude
SEUIL_SIMILARITE_MINEUR = 0.75    # au-dessus = écart mineur, en-dessous = majeur

# ═══════════════════════════════════════════════════════════════════════════
# API
# ═══════════════════════════════════════════════════════════════════════════
API_TITLE   = "VerifaRH — Service OCR + NLP"
API_VERSION = "1.0.0"
DOCUMENTS_DIR = os.getenv("DOCUMENTS_DIR", "/data/documents")
