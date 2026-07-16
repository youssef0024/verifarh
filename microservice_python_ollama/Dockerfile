# ═══════════════════════════════════════════════════════════════════════════
# Service OCR + NLP + Chatbot — VerifaRH
# Python 3.12 + Tesseract (français + arabe) + FastAPI
#
# Ollama tourne SUR L'HÔTE (option B) — le conteneur l'appelle via
# host.docker.internal. Aucun GPU n'est requis dans ce conteneur.
# ═══════════════════════════════════════════════════════════════════════════

FROM python:3.12-slim

# ── Dépendances système ─────────────────────────────────────────────────────
# tesseract-ocr        : moteur OCR
# tesseract-ocr-fra    : modèle français
# tesseract-ocr-ara    : modèle arabe (exigence client)
# fonts-freefont-ttf   : polices arabes (génération des documents de test)
# fonts-dejavu         : polices latines
RUN apt-get update && apt-get install -y --no-install-recommends \
        tesseract-ocr \
        tesseract-ocr-fra \
        tesseract-ocr-ara \
        fonts-freefont-ttf \
        fonts-dejavu \
        curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# ── Dépendances Python (couche cachée séparément pour accélérer les rebuilds) ─
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# ── Code de l'application ───────────────────────────────────────────────────
COPY config/     ./config/
COPY core/       ./core/
COPY extractors/ ./extractors/
COPY evaluators/ ./evaluators/
COPY decision/   ./decision/
COPY ocr/        ./ocr/
COPY pipeline/   ./pipeline/
COPY fixtures/   ./fixtures/
COPY chat/       ./chat/
COPY api/        ./api/
COPY main.py generer.py ./

# ── Répertoire des documents (monté depuis le volume partagé) ───────────────
RUN mkdir -p /data/documents

EXPOSE 8000

# ── Healthcheck : Docker sait si le service est vraiment prêt ───────────────
HEALTHCHECK --interval=30s --timeout=10s --start-period=15s --retries=3 \
    CMD curl -f http://localhost:8000/health || exit 1

CMD ["uvicorn", "api.app:app", "--host", "0.0.0.0", "--port", "8000"]
