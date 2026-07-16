# VerifaRH

**Vérification automatique des candidatures par OCR + IA locale — plateforme de recrutement pour la fonction publique marocaine.**

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-6DB33F?logo=springboot&logoColor=white)
![Next.js](https://img.shields.io/badge/Next.js-App%20Router-000000?logo=nextdotjs&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?logo=typescript&logoColor=white)
![FastAPI](https://img.shields.io/badge/FastAPI-Python%203.12-009688?logo=fastapi&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7-DC382D?logo=redis&logoColor=white)
![Docker](https://img.shields.io/badge/Docker%20Compose-2496ED?logo=docker&logoColor=white)
![Ollama](https://img.shields.io/badge/Ollama-Qwen%202.5%207B-black)

---

## Le problème traité

Un candidat à un concours de la fonction publique saisit ses informations (nom, CIN, diplôme...) et
dépose des documents scannés (CIN, diplôme, CV). Une saisie erronée, une faute de frappe ou une
véritable tentative de fraude peuvent se glisser entre ce qui est déclaré et ce qui figure réellement
sur les documents. Vérifier cette cohérence manuellement, pour chaque dossier, est long et sujet à
l'erreur humaine.

**VerifaRH automatise ce contrôle de bout en bout**, entièrement **on-premise** (aucune donnée
candidat n'est envoyée à un service cloud tiers) :

1. Le candidat dépose sa CIN, son diplôme et son CV.
2. Un moteur OCR (Tesseract, bilingue français/arabe) extrait le texte des documents.
3. Un LLM local (Qwen 2.5 7B via Ollama) structure ce texte brut en champs exploitables.
4. Le système évalue le dossier sur **3 axes pondérés** — cohérence d'identité, conformité au
   poste, cohérence déclarative — et rend une décision motivée : **validé**, **à vérifier**
   (mineur/majeur) ou **rejeté** (niveau insuffisant, spécialité non conforme, ou fraude détectée).
5. Un agent RH consulte le dossier, le détail de la décision, et peut valider ou corriger
   manuellement — le système ne prononce jamais seul une exclusion définitive.
6. Un chatbot contextualisé permet au candidat de poser des questions sur son propre dossier, sans
   jamais halluciner de donnée (le contexte transmis est exclusivement celui réellement extrait des
   documents).

## Architecture

Architecture microservices "zero-trust" : aucun service métier n'est directement joignable depuis
l'extérieur, seul le reverse proxy est exposé.

```mermaid
flowchart TB
    U(["Candidat / Agent RH"]) -->|HTTP| NGINX["nginx — reverse proxy"]

    subgraph frontend-net [Réseau Docker : frontend-net]
        NGINX --> FE["frontend — Next.js"]
        NGINX --> BE["backend — Spring Boot"]
    end

    subgraph backend-net [Réseau Docker : backend-net]
        BE --> PG[("postgres")]
        BE --> RD[("redis")]
        BE -->|multipart HTTP/1.1| OCR["ocr-nlp-service — FastAPI"]
    end

    OCR -->|inférence LLM| OLLAMA(["Ollama · Qwen 2.5 7B\n(hôte, GPU)"])
    BE -.->|volume partagé| VOL[("documents")]
    OCR -.->|volume partagé| VOL
```

| Service | Techno | Rôle |
|---|---|---|
| `reverse-proxy` | Nginx | Unique point d'entrée public, routage `/api/*` → backend, reste → frontend |
| `frontend` | Next.js (App Router) + TypeScript | Espace candidat, back-office agent RH, back-office admin |
| `backend` | Spring Boot 3 / Java 17 | Authentification JWT, RBAC, logique métier, orchestration du pipeline |
| `ocr-nlp-service` | FastAPI (Python 3.12) | OCR Tesseract + structuration LLM + scoring 3 axes |
| `postgres` | PostgreSQL 16 | Persistance (utilisateurs, candidatures, postes, documents) |
| `redis` | Redis 7 | Cache / blacklist JWT (infrastructure prête) |
| Ollama | Qwen 2.5 7B (Q4_K_M) | Inférence LLM 100 % locale, aucune API externe |

## Fonctionnalités

- **Authentification JWT** avec rôles CANDIDAT / AGENT_RH / ADMIN, refresh token à rotation en
  cookie `httpOnly`.
- **Dépôt de candidature** avec upload de documents (CIN recto/verso, diplôme, CV) et traitement
  **asynchrone** : le candidat reçoit une réponse immédiate, le pipeline OCR + LLM tourne en
  arrière-plan.
- **Extraction bilingue français/arabe** des documents d'identité et diplômes marocains.
- **Scoring à 3 axes pondérés** (identité 35 % · conformité au poste 45 %, éliminatoire ·
  cohérence déclarative 20 %) avec gradation des écarts (mineur / majeur / rejet).
- **Chatbot contextualisé** par dossier, dont le contexte factuel provient exclusivement des
  données réellement extraites (aucune hallucination possible sur des faits inventés).
- **Back-office agent RH** : tableau de bord, filtres par statut, validation/correction manuelle.
- **Back-office administrateur** : gestion des postes ouverts au recrutement.
- **Consultation sécurisée des documents** déposés (chaque accès est vérifié et authentifié, jamais
  d'URL statique publique).

## Démarrage rapide

### Prérequis

- Docker Desktop
- [Ollama](https://ollama.com) installé sur la machine hôte, avec le modèle `qwen2.5:7b` :
  ```bash
  ollama pull qwen2.5:7b
  ```

### Lancement

```bash
git clone https://github.com/youssef0024/verifarh.git
cd verifarh
cp .env.example .env        # renseigner DB_PASSWORD et JWT_SECRET (voir commentaires du fichier)
docker compose up -d
docker compose ps           # tous les services doivent passer "healthy"
```

L'application est accessible sur **http://localhost**.

### Comptes de démonstration

| Rôle | CIN | Mot de passe |
|---|---|---|
| Candidat | `BK449213` | `Candidat2026!` |
| Agent RH | `AGENT001` | `AgentRH2026!` |
| Administrateur | `ADMIN001` | `Admin2026!` |

Des documents de test (CIN, diplôme, CV — cas conforme et cas frauduleux) sont fournis dans
`microservice_python_ollama/test_documents/`.

## Structure du dépôt

```
verifarh-final/
├── verifarh-backend/          Spring Boot — API REST, sécurité, persistance
├── verifarh-frontend/         Next.js — interfaces candidat / agent / admin
├── microservice_python_ollama/ FastAPI — pipeline OCR + LLM + scoring
├── nginx/                     Configuration du reverse proxy
├── docs/                      Rapports techniques détaillés (architecture, anomalies, exploitation)
└── docker-compose.yml         Orchestration complète
```

Le dossier [`docs/`](./docs) contient une documentation technique approfondie : rapports de phase
(environnement IA, pipeline OCR/NLP, extension multi-documents), un dossier technique détaillant les
anomalies rencontrées lors de l'intégration et leurs corrections, ainsi qu'un guide d'exploitation
des commandes Docker.

## Limites connues et pistes d'amélioration

Documentées en détail dans `docs/Dossier_Technique_Approfondi_*.docx` :

- Le pipeline OCR/LLM a été validé sur des documents générés programmatiquement ; une confrontation
  à de vrais scans reste à faire avant toute mise en production.
- Pas de terminaison TLS sur le reverse proxy à ce stade (déploiement HTTP simple) — le cookie de
  session est configuré en conséquence (`Secure=false`, activable via variable d'environnement).
- La blacklist Redis des tokens révoqués (déconnexion forcée) est prévue à l'infrastructure mais pas
  encore exploitée par le code applicatif.

## Licence

Projet développé dans un cadre d'étude technique. Code fourni à titre de démonstration.
