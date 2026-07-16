"""dossier_processor.py — Orchestrateur du pipeline complet (SOLID : Dependency Injection)."""

import time
from ocr.ocr_service import OcrService
from extractors.cin_extractor import CinExtractor
from extractors.diplome_extractor import DiplomeExtractor
from extractors.cv_extractor import CvExtractor
from extractors.arabic_extractor import ArabicExtractor
from evaluators.identity_evaluator import IdentityEvaluator
from evaluators.conformity_evaluator import ConformityEvaluator
from evaluators.declarative_evaluator import DeclarativeEvaluator
from decision.decision_engine import DecisionEngine
from pipeline.justification_service import JustificationService
from core.arabic_utils import afficher_arabe, extraire_mots_arabes, contient_arabe


class DossierProcessor:
    """
    Orchestre le traitement d'un dossier complet.
    Les dépendances sont injectables (facilite les tests et le remplacement).
    """

    def __init__(self, ocr=None, cin_ext=None, diplome_ext=None, cv_ext=None,
                 id_eval=None, conf_eval=None, decl_eval=None,
                 engine=None, justif=None):
        self.ocr = ocr or OcrService()
        self.cin_ext = cin_ext or CinExtractor()
        self.diplome_ext = diplome_ext or DiplomeExtractor()
        self.cv_ext = cv_ext or CvExtractor()
        self.arabe_cin_ext = ArabicExtractor(type_doc="carte d'identité")
        self.arabe_dip_ext = ArabicExtractor(type_doc="diplôme")
        self.id_eval = id_eval or IdentityEvaluator()
        self.conf_eval = conf_eval or ConformityEvaluator()
        self.decl_eval = decl_eval or DeclarativeEvaluator()
        self.engine = engine or DecisionEngine()
        self.justif = justif or JustificationService()

    def traiter(self, meta: dict) -> dict:
        t0 = time.time()
        print(f"\n{'='*74}")
        print(f"  {meta['id']} — {meta.get('description', '')}")
        if meta.get("attendu") and meta["attendu"] != "—":
            print(f"  Attendu : {meta['attendu']}")
        print(f"{'='*74}")

        docs, saisie, poste = meta["documents"], meta["saisie_formulaire"], meta["poste"]

        # ── [1] OCR ──────────────────────────────────────────────────────────
        print("\n[1] OCR bilingue (fra+ara)...")
        txt_cin = self.ocr.lire(docs["cin_recto"], couper_mrz=True)
        txt_dip = self.ocr.lire(docs["diplome"])
        txt_cv  = self.ocr.lire(docs["cv"])
        self._afficher_arabe_ocr(txt_cin, txt_dip)

        if not self.ocr.est_valide(txt_cin) or not self.ocr.est_valide(txt_dip):
            return self._illisible(meta, "Document illisible", t0)

        # ── [2] Extraction française (focalisée) ─────────────────────────────
        print("\n[2] Extraction LLM (français)...")
        cin = self.cin_ext.extraire(txt_cin)
        dip = self.diplome_ext.extraire(txt_dip)
        cv  = self.cv_ext.extraire(txt_cv) if self.ocr.est_valide(txt_cv) else {}

        # ── [3] Extraction arabe dédiée ──────────────────────────────────────
        print("[3] Extraction LLM (arabe, dédiée)...")
        ar_cin = self.arabe_cin_ext.extraire(txt_cin)
        ar_dip = self.arabe_dip_ext.extraire(txt_dip)
        self._montrer("CIN (fr)   ", cin)
        self._montrer("CIN (ar)   ", ar_cin)
        self._montrer("Diplôme(fr)", dip)
        self._montrer("Diplôme(ar)", ar_dip)
        if cv:
            self._montrer("CV (fr)    ", cv)

        if not cin or not dip:
            return self._illisible(meta, "Échec extraction LLM", t0)

        # ── [4] Évaluation des 3 axes ────────────────────────────────────────
        print("\n[4] Évaluation des 3 axes...")
        axe_a = self.id_eval.evaluer(cin, dip, cv, saisie)
        axe_b = self.conf_eval.evaluer(dip, poste)
        axe_c = self.decl_eval.evaluer(dip, cv, saisie) if cv else {"score": 1.0, "raisons": []}
        print(f"  Axe A (identité)   : score={axe_a['score']}  écarts={len(axe_a['ecarts'])}")
        print(f"  Axe B (conformité) : conforme={axe_b['conforme']}  {axe_b['raisons']}")
        print(f"  Axe C (déclaratif) : score={axe_c['score']}  {axe_c['raisons']}")

        # ── [5] Décision + justification ─────────────────────────────────────
        resultat = self.engine.decider(axe_a, axe_b, axe_c)
        print("\n[5] Justification (LLM, français + arabe)...")
        justif_llm = self.justif.generer(resultat["decision"], cin, ar_cin, resultat["justification"])

        duree = round(time.time() - t0, 1)
        resultat.update({
            "id": meta["id"],
            "attendu": meta.get("attendu", "—"),
            "justification_llm": justif_llm,
            "duree_sec": duree,
            "nom_ar": ar_cin.get("nom_ar"),
            "prenom_ar": ar_cin.get("prenom_ar"),

            # Détail des 3 axes — permet à l'agent de comprendre la décision
            "details": {
                "axe_identite":   axe_a,
                "axe_conformite": axe_b,
                "axe_declaratif": axe_c,
            },

            # Ce que l'OCR + LLM ont extrait de chaque document
            "champs_extraits": {
                "cin":           cin,
                "cin_arabe":     ar_cin,
                "diplome":       dip,
                "diplome_arabe": ar_dip,
                "cv":            cv,
            },
        })

        print(f"\n[6] DÉCISION : {resultat['decision']}  (score={resultat['score_global']})")
        nom_aff = f"{cin.get('nom')} {cin.get('prenom')}"
        if ar_cin.get("nom_ar"):
            nom_aff += f"  ({afficher_arabe(ar_cin['nom_ar'])})"
        print(f"    Candidat    : {nom_aff}")
        print(f"    Technique   : {resultat['justification']}")
        print(f"    Justif. LLM : {afficher_arabe(justif_llm)}")
        print(f"    ⏱  Durée     : {duree} s")
        return resultat

    def _afficher_arabe_ocr(self, txt_cin, txt_dip):
        ar_cin = extraire_mots_arabes(txt_cin)
        ar_dip = extraire_mots_arabes(txt_dip)
        print(f"  CIN     : {len(txt_cin.split())} mots  |  arabe OCR : ", end="")
        print(" ".join(afficher_arabe(m) for m in ar_cin[:8]) if ar_cin else "(aucun)")
        print(f"  Diplôme : {len(txt_dip.split())} mots  |  arabe OCR : ", end="")
        print(" ".join(afficher_arabe(m) for m in ar_dip[:8]) if ar_dip else "(aucun)")

    @staticmethod
    def _montrer(label, champs):
        print(f"  {label} :")
        for k, v in (champs or {}).items():
            if v and contient_arabe(str(v)):
                print(f"      {k:18} : {afficher_arabe(str(v))}   [{v}]")
            else:
                print(f"      {k:18} : {v}")

    @staticmethod
    def _illisible(meta, motif, t0):
        duree = round(time.time() - t0, 1)
        print(f"  ⚠️  {motif}  (⏱ {duree}s)")
        return {
            "id": meta["id"],
            "attendu": meta.get("attendu", "—"),
            "decision": "ILLISIBLE",
            "score_global": 0.0,
            "justification": motif,
            "justification_llm": motif,
            "duree_sec": duree,
            "nom_ar": None,
            "prenom_ar": None,
            "details": None,
            "champs_extraits": None,
        }
