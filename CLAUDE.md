# VerifaRH V3 — contexte et retour d'experience complet (Claude Code)

## Ce que c'est

V3 est un clone isole de `verifarh-projet-complet-v2` (meme architecture : Next.js
+ Spring Boot + FastAPI/OCR/Ollama + PostgreSQL + Redis + nginx), congu pour
tourner **simultanement** avec V2 sur la meme machine, avec trois fonctionnalites
supplementaires demandees explicitement par le porteur du projet. V2 reste la
reference stable ; V3 est l'endroit ou ces fonctionnalites ont ete ajoutees et
**validees en conditions reelles** (pas seulement en tests mockes) avant,
eventuellement, d'etre reportees dans V2.

Ce document consigne non seulement l'architecture, mais aussi les bugs reels
trouves pendant les tests, les decisions de conception et pourquoi elles ont
ete prises, et les changements de comportement demandes apres coup par
l'utilisateur — utile pour quiconque (humain ou agent) reprend ce projet.

## Isolation vis-a-vis de V2

Meme hote, coexistence complete sans collision :

| | V2 | V3 |
|---|---|---|
| Compose project | `verifarh-final` (defaut) | `verifarh-v3` (`-p verifarh-v3`) |
| HTTP (nginx) | 80 | 8081 |
| Backend direct | (interne uniquement) | 8082 |
| OCR/NLP direct | (interne uniquement) | 8083 |
| PostgreSQL | (interne uniquement) | 5433 |
| Redis | (interne uniquement) | 6380 |
| DB | `verifarh` | `verifarh_v3` |
| JWT_SECRET / DB_PASSWORD | propres a V2 | propres a V3 (`.env` distinct) |
| Containers/reseaux/volumes Docker | prefixe `verifarh-final_*` | prefixe `verifarh-v3_*` |

Seul point commun : **Ollama**, qui tourne sur l'hote (`ollama serve`, port 11434)
et est appele par les deux stacks via `host.docker.internal`. Demarrer V3 sans
Ollama lance produit un service OCR degrade (health check `ollama_status: down`),
mais ne bloque pas le demarrage des conteneurs.

Demarrage simultane :
```bash
# Ollama (partage, une seule fois)
ollama serve

# V2 (depuis verifarh-projet-complet-v2/verifarh-final)
docker compose up -d

# V3 (depuis verifarh-projet-complet-v3/verifarh-final)
docker compose -p verifarh-v3 up -d --build
```
`docker-compose.yml` publie ici des ports directs sur backend/postgres/redis/ocr
(commentes "casse le zero-trust d'origine, assume pour dev/test local") — a ne
jamais faire en production.

## Fonctionnalites ajoutees par rapport a V2

### Etape 1 — Upload PDF + robustesse a l'ordre des pages de la CIN
- Backend : `PdfConversionService`/`PdfConversionServiceImpl` (PDFBox, 200 DPI)
  convertit un PDF en images. `CandidatureServiceImpl.uploaderDocument()` route
  vers `traiterUploadPdf()` si `Content-Type: application/pdf` : un PDF depose
  comme `CIN_RECTO` avec 2+ pages est automatiquement scinde en `CIN_RECTO` +
  `CIN_VERSO` (page1/page2, quel que soit l'ordre reel) ; 1 seule page est
  enregistree comme les deux (contenu identique) — couvre aussi le cas d'un
  candidat qui combine recto+verso sur une seule image (cote a cote, empiles,
  peu importe l'agencement, voir tests de robustesse OCR plus bas).
- Python (`dossier_processor.py`) : `_fusionner_ocr_cin()` fusionne le texte OCR
  des deux images CIN avant extraction LLM, et filtre par regex toute ligne
  ressemblant a la bande MRZ (`<<` ou `IDMAR...`) quelle que soit son origine —
  defense en profondeur en plus du rognage pixel existant (`couper_mrz=True`,
  qui ne rogne que l'image *designee* comme recto — inefficace si l'ordre reel
  est invers ou si l'image est tournee). L'extraction reste basee sur la
  reconnaissance de libelle (jamais la position), donc l'ordre des deux images
  n'a **aucun** impact sur le resultat.
- Tests : `microservice_python_ollama/tests/test_ordre_pages_cin.py` (6 tests,
  entierement mockes via `FakeOllamaClient`/`FakeOcrService`) — dont le test cle
  `test_verso_puis_recto_meme_resultat` qui prouve l'invariance a l'ordre.
- Frontend : upload PDF supporte des le depart (`accept="image/*,application/pdf"`
  puis restreint a `application/pdf` seul pour la CIN — voir "Changement de
  format demande apres coup" plus bas).

### Etape 2 — Mot de passe oublie (OTP 8 chiffres)
- Migration `V6__password_reset_tokens.sql` (table `password_reset_tokens`,
  meme structure que `refresh_tokens` : hash SHA-256 du code, jamais le code en
  clair). Entite `PasswordResetToken.estValide()` : non utilise, non expire
  (2 min, `RESET_CODE_VALIDITE_SECONDES`), moins de 5 tentatives ratees.
- `AuthServiceImpl.demanderReinitialisationMotDePasse()` : reponse **toujours
  identique** (204) que le CIN existe ou non (anti-enumeration, meme principe
  que `login()`) ; un seul code actif a la fois (les precedents sont invalides
  a la nouvelle demande) ; l'echec d'envoi email est avale (loggue), jamais
  remonte au candidat — sinon un SMTP en panne romprait l'invariant
  anti-enumeration (CIN inconnu -> 204, CIN connu + SMTP down -> 503, ce qui
  revele indirectement que le CIN existe).
- `AuthServiceImpl.reinitialiserMotDePasse()` : verifie le code, incremente
  `attemptsFailed` **via `PasswordResetAttemptRecorder` (REQUIRES_NEW)** — voir
  "Bug reel trouve #1" ci-dessous —, et revoque tous les refresh tokens
  existants une fois le mot de passe change (une session compromise devient
  invalide des le changement).
- `EmailService`/`EmailServiceImpl` (JavaMailSender, `spring-boot-starter-mail`,
  `SimpleMailMessage` en texte brut). `management.health.mail.enabled=false` —
  voir "Bug reel trouve #2".
- Frontend : `/forgot-password`, `/reset-password` (countdown 2 min, tous deux
  wrappes `<Suspense>` a cause de `useSearchParams()`, sinon `next build` echoue).

### Etape 3 — Email de decision asynchrone isole
- `AsyncConfig` : deux `ThreadPoolTaskExecutor` **nommes et separes** —
  `traitementExecutor` (appels FastAPI/OCR, deja utilise par
  `FastApiClientImpl.lancerTraitement`, desormais explicitement
  `@Async("traitementExecutor")`) et `emailExecutor` (envoi d'emails). Un SMTP
  lent/bloque ne peut jamais retarder ni saturer le traitement des
  candidatures, et inversement — verifie en conditions reelles (voir plus bas).
- `CandidatureDecisionEvent` (record de donnees deja extraites, pas l'entite
  JPA — necessaire car le listener s'execute apres la fin de la transaction,
  sur un autre thread : acceder a une association lazy de l'entite a ce
  moment leverait une `LazyInitializationException`) publie par
  `FastApiClientImpl` juste apres avoir persiste la decision.
  `CandidatureNotificationListener.surDecisionCandidature()` est
  `@TransactionalEventListener(AFTER_COMMIT)` + `@Async("emailExecutor")` :
  l'email ne part qu'apres le commit reel de la decision, sur un thread separe,
  et toute exception y est avalee (loggue) — ne casse jamais le flux appelant,
  qui de toute facon est deja termine.
- Frontend : `useRequireAuth()` (hook, `src/hooks/useRequireAuth.ts`) applique
  aux 6 pages protegees (`dashboard`, `candidatures/[id]`,
  `candidatures/[id]/chat`, `back-office`, `back-office/[id]`,
  `admin/postes`) — redirige vers `/login?redirect=<chemin>` des que
  `AuthContext` confirme l'absence de session. `login/page.tsx` honore ce
  parametre `redirect` (et est donc lui aussi wrappe `<Suspense>`).

## Bugs reels trouves en testant en conditions reelles (pas en mock)

Ces deux bugs n'ont ete decouverts qu'en executant le vrai flux HTTP contre le
vrai backend Dockerise — les tests unitaires mockes (Python) ne pouvaient pas
les detecter puisqu'ils touchent a la configuration Spring et a la gestion des
transactions JPA. Lecon retenue : **toujours valider en conditions reelles en
plus des tests unitaires**, surtout pour tout ce qui touche transactions et
configuration d'infrastructure.

### Bug #1 — Le compteur de tentatives OTP ne se decrementait jamais

`AuthServiceImpl.reinitialiserMotDePasse()` est `@Transactional`. Le code
incrementait `attemptsFailed` puis levait `AuthenticationFailedException` **dans
la meme transaction**. Resultat observe en test reel : apres 5 codes faux
volontaires, le 6e essai avec le VRAI code reussissait quand meme (`204`) — la
limite de tentatives etait totalement inoperante. Cause : Spring effectue un
ROLLBACK complet sur toute `RuntimeException` non interceptee sortant d'une
methode `@Transactional`, ce qui annule l'incrementation en meme temps que le
reste. Exactement la meme classe de bug que celle deja resolue dans V2 par
`CandidatureFailureRecorder`. Remede identique : nouvelle classe
`PasswordResetAttemptRecorder.enregistrerTentativeEchouee()` avec
`@Transactional(propagation = REQUIRES_NEW)`, appelee avant le `throw` — la
persistance de l'echec se fait dans sa propre transaction, independante du
rollback a venir. Reverifie apres correction : 5 codes faux -> le 6e essai,
meme avec le bon code, est bien rejete (`401`).

### Bug #2 — Le healthcheck Docker du backend echouait a cause du SMTP

Des l'ajout de `spring-boot-starter-mail`, le conteneur backend passait
`unhealthy` en boucle (`docker inspect` -> `unhealthy` apres ~2 min). Logs :
`MailHealthIndicator : Mail health check failed — Connection refused
(localhost:25)`. Cause : Spring Boot Actuator auto-configure un indicateur de
sante qui teste une vraie connexion SMTP des qu'un `JavaMailSender` existe, et
l'agrege dans `/actuator/health` (utilise par le `HEALTHCHECK` du Dockerfile).
Comme aucun serveur SMTP local n'existe reellement, ce test echoue toujours et
fait passer TOUT le conteneur "unhealthy", meme si l'application elle-meme
fonctionne parfaitement. Corrige avec
`management.health.mail.enabled=false` — coherent avec le principe de
conception de l'Etape 3 : un SMTP indisponible ne doit **jamais** etre traite
comme une panne de l'application.

## Changement de format demande apres coup : 3 champs au lieu de 4

Version initiale : l'ecran d'upload (candidat) et de consultation
(agent/admin) affichaient 4 cases (`CIN recto`, `CIN verso`, `Diplome`, `CV`),
correspondant 1:1 aux 4 valeurs de l'enum `Document.Type`. Apres avoir vu la
capture d'ecran reelle, l'utilisateur a juge cela incoherent avec l'esprit de
l'Etape 1 (un seul PDF contenant les deux faces) : *"les champs doivent etre
CIN, CV, DIPLOME (3 pas 4)"*, et confirme que meme la vue agent/admin devait
n'afficher que 3 champs (mais en gardant les deux faces visibles pour
permettre une verification visuelle complete de la carte avant validation
manuelle).

Changement **frontend uniquement** (le contrat backend et le modele de donnees
— toujours `CIN_RECTO` + `CIN_VERSO` en base — n'ont pas bouge, seule la
presentation change) :
- `DocumentUploadSlot.tsx` : ajout de props optionnelles `label`/`accept`
  (defauts inchanges) pour permettre de personnaliser le champ CIN sans
  affecter Diplome/CV.
- `CinDocumentCard.tsx` (nouveau) : affiche les deux images (recto + verso)
  cote a cote **dans une seule carte** intitulee "CIN" — 1 champ visuellement,
  2 images consultables a l'interieur.
- `candidatures/[id]/page.tsx` (candidat) et `back-office/[id]/page.tsx`
  (agent/admin) : la grille passe de 4 a 3 elements ; le champ CIN n'accepte
  que `application/pdf` (plus d'upload d'image brute pour la CIN — coherent
  avec "on entre un pdf comme on avait dit"), envoie toujours
  `type=CIN_RECTO` au backend (qui gere le reste, inchange).

## Dossiers de test generes pour la validation manuelle / OCR

En dehors de l'arborescence versionnee (`C:\Projets\verifarh-projet-complet-v3\dossier_yasmine\`,
non commite — fichiers de test binaires, pas du code), a partir des images
sources `microservice_python_ollama/test_documents/DOS-1/` :
- Dossier de base (3 fichiers) : `CIN.pdf` (2 pages, recto puis verso),
  `Diplome.png`, `CV.png` — exactement le format attendu par le formulaire a 3
  champs.
- `tests_ocr_stress/` : 8 variantes du PDF CIN pour stresser l'OCR et la
  robustesse a l'ordre/orientation : ordre normal, ordre inverse, page unique
  (recto|verso cote a cote, puis verso|recto), recto oblique (~15°), verso
  renverse (180°), page unique combinee ET oblique (~10°, cas le plus dur),
  et page unique recto empile au-dessus du verso. Utile pour verifier que le
  filtrage textuel de la bande MRZ (voir Etape 1) tient meme quand le
  rognage pixel (`couper_mrz`) tombe au mauvais endroit a cause d'une rotation.

## Envoi d'email reel (Gmail SMTP)

`.env` (`MAIL_*`) est configure pour utiliser un compte Gmail comme expediteur
(`smtp.gmail.com:587`, STARTTLS, auth activee). Un compte Gmail exige un **mot
de passe d'application** (pas le mot de passe du compte) : Google Account >
Securite > Validation en 2 etapes (a activer d'abord) > Mots de passe des
applications (https://myaccount.google.com/apppasswords). Le mot de passe
genere (16 caracteres) va dans `MAIL_PASSWORD`. Redemarrer le conteneur backend
apres modification (`docker compose -p verifarh-v3 up -d backend`, pas besoin
de rebuild).

Pour tester le flux OTP/email sans depenser un vrai envoi Gmail pendant le
developpement, un conteneur `mailpit` (capteur SMTP + UI web) temporaire a ete
utilise, branche sur `verifarh-v3_backend-net`, avec `MAIL_HOST`/`MAIL_PORT`
pointes dessus le temps du test puis restaures. Technique reutilisable pour
tout futur test d'email sans dependre d'un vrai fournisseur.

## Comptes de demonstration (identiques a V2, DB separee)

- Candidat (DOS-1) : CIN `BK449213` — mot de passe **`NouveauPass2026!`** sur
  V3 (change pendant les tests du flux OTP — reste `Candidat2026!` sur V2)
  (email `yasmine@candidat.ma` — reutilise les images de test
  `microservice_python_ollama/test_documents/DOS-1/`)
- Agent RH : CIN `AGENT001` / mot de passe `AgentRH2026!`
- Admin : CIN `ADMIN001` / mot de passe `Admin2026!`
- Poste seede : "Ingenieur Developpement IT", BAC+5, informatique.

## Validation effectuee

- `mvn clean package -DskipTests` (backend) : OK, a chaque etape.
- `npm run build` (frontend) : OK a chaque etape, 11 routes generees sans erreur.
- `pytest` dans `microservice_python_ollama` (execute en conteneur Docker avec
  Tesseract, code source monte en volume car non copie dans l'image de prod) :
  **98 tests passes** (92 existants + 6 nouveaux `test_ordre_pages_cin.py`).
- V2 et V3 demarres simultanement, isolation verifiee (ports, reseaux `docker
  network ls`, volumes `docker volume ls`, conteneurs `docker compose -p ... ps`).
- Bout en bout reel (vrai Tesseract + vrai Ollama/Qwen2.5, images de test
  DOS-1, via l'API HTTP directement) : PDF CIN 2 pages ordre normal -> VALIDE ;
  PDF 2 pages ordre inverse -> VALIDE (meme decision finale, confirmant
  l'invariance a l'ordre en conditions reelles, pas seulement en tests
  mockes) ; PDF 1 page combinee -> traitement complet sans erreur (decision
  A_VERIFIER_MAJEUR, plausible vu l'image synthetique utilisee pour le test,
  pas un bug). Flux OTP complet (demande -> email recu via mailpit -> reset
  reussi -> login avec le nouveau mot de passe -> code non reutilisable -> 5
  echecs invalident le code, apres correction du Bug #1). Email de decision
  recu apres traitement, sans ralentir celui-ci (confirme aussi indirectement
  plus tot : traitement reussi meme quand le SMTP etait totalement
  injoignable, avant meme la mise en place de mailpit).

## Limites connues / ameliorations possibles

- Le repertoire `microservice_python_ollama;C` (et `test_documents/DOS-1;C`)
  present a la racine est un artefact herite du clone V2 (pas cree par V3),
  non nettoye ici — a investiguer si genant.
- Pas de mecanisme de renvoi/rate-limit sur `/forgot-password` (un utilisateur
  peut redemander un code en boucle) — a ajouter avant une vraie mise en
  production.
- `EmailServiceImpl` utilise `SimpleMailMessage` (texte brut) ; un template
  HTML serait plus soigne pour un vrai environnement candidat.
- Les 8 PDFs de `tests_ocr_stress/` n'ont pas encore ete tous executes
  individuellement contre le pipeline reel (seuls les cas de base — ordre
  normal/inverse/page unique simple — l'ont ete) ; les cas oblique/renverse
  restent a valider un par un si l'OCR doit etre durci davantage.
