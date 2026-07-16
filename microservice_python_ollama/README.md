# microservice_python_ollama — VerifaRH

Service OCR + NLP + Chatbot pour la vérification automatique de candidatures
de la fonction publique marocaine. Traite CIN + diplôme + CV (bilingue
arabe/français) et produit une décision motivée selon 3 axes de scoring.

## Architecture (SOLID)

```
config/       Paramètres et référentiels métier
core/         Briques réutilisables (Ollama, normalisation, arabe, JSON)
extractors/   Extraction par type de document (CIN, diplôme, CV, arabe)
evaluators/   Les 3 axes de scoring (identité, conformité, déclaratif)
decision/     Moteur de décision + classification
ocr/          Service OCR bilingue
pipeline/     Orchestrateur (DossierProcessor)
chat/         Assistant conversationnel (explique les décisions)
fixtures/     Génération des documents de test
api/          Service FastAPI (health, process, upload, chat)
tests/        83+ tests unitaires (sans GPU) + tests d'intégration

main.py       Lance le pipeline CLI sur les 6 dossiers de test
generer.py    Génère les 6 dossiers de test
```

## Installation locale (sans Docker)

```bash
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt

# Vérifie que Tesseract + langues sont installés (Ubuntu/WSL) :
sudo apt install -y tesseract-ocr tesseract-ocr-fra tesseract-ocr-ara
sudo apt install -y fonts-freefont-ttf fonts-dejavu   # pour generer.py

# Ollama doit tourner en local avec le modèle :
ollama pull qwen2.5:7b
```

## Tests unitaires (rapides, sans GPU)

```bash
pytest tests/ -v
```

~90 tests, moins de 2 secondes, aucune dépendance externe (Ollama mocké).

## Pipeline CLI (avec GPU, test de non-régression)

```bash
python3 generer.py     # génère les 6 dossiers de test
python3 main.py        # traite les 6 dossiers, affiche décisions + classification
```

## Lancer le service API en local (sans Docker)

```bash
uvicorn api.app:app --reload --host 0.0.0.0 --port 8000
```

Puis http://localhost:8000/docs (Swagger).

## Lancer avec Docker (recommandé)

Prérequis : Ollama doit écouter sur toutes les interfaces (pas seulement 127.0.0.1) :

```bash
sudo systemctl edit ollama
```

Ajouter :
```ini
[Service]
Environment="OLLAMA_HOST=0.0.0.0:11434"
```

Puis :
```bash
sudo systemctl daemon-reload
sudo systemctl restart ollama
```

Vérifier que le modèle est disponible :
```bash
ollama pull qwen2.5:7b
```

Enfin :
```bash
docker compose up -d --build
docker compose logs -f     # pour suivre les logs
```

Swagger : http://localhost:8000/docs
(Sous WSL2 en mode networkingMode=mirrored, si localhost ne répond pas
depuis Windows à cause du pare-feu Hyper-V, ajouter une entrée dans le
fichier hosts Windows : `<IP_WSL> verifarh.local`, puis utiliser
`http://verifarh.local:8000/docs`.)

## Endpoints de l'API

| Méthode | Route            | Rôle                                              |
|---------|-------------------|---------------------------------------------------|
| GET     | /health           | État du service, d'Ollama et de Tesseract          |
| POST    | /process          | Traite un dossier (chemins de fichiers) — production |
| POST    | /process/upload   | Traite un dossier (upload direct) — tests          |
| POST    | /chat             | Assistant conversationnel sur un dossier           |

## Principes SOLID appliqués

- **S** — Chaque fichier a une seule responsabilité.
- **O** — Ajouter un extracteur/évaluateur = nouvelle classe, sans toucher l'existant.
- **L** — Tous les extracteurs respectent `BaseExtractor`, tous les axes `BaseEvaluator`.
- **I** — Interfaces minimales (`extraire`, `evaluer`, `decider`).
- **D** — `DossierProcessor` reçoit ses dépendances par injection (voir `tests/conftest.py`
  pour le `FakeOllamaClient` utilisé dans les tests).

## Le chatbot — anti-hallucination

Le contexte (dossier réel : décision, score, écarts détectés, champs extraits)
est construit par `chat/context_builder.py` et injecté dans le prompt. Le LLM
répond UNIQUEMENT à partir de ce contexte — il ne peut pas inventer de score,
de date ou de décision. Si l'information demandée n'y figure pas, il l'indique
et invite à contacter un agent. Fonctionne en français et en arabe.

## Prochaine étape

Intégration avec le backend Spring Boot (`core-api`) :
- Spring écrit les documents dans le volume Docker partagé `documents`
- Spring appelle `POST /process` en transmettant les chemins (pas les images)
- Spring stocke le dossier complet (avec `details` et `champs_extraits`) en base
- Le back-office agent et le chatbot candidat rechargent ce dossier pour
  appeler `POST /chat` avec le contexte réel
