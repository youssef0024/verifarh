"""
test_ordre_pages_cin.py — Robustesse de l'extraction CIN à l'ordre des pages.

Un candidat peut déposer sa CIN recto-puis-verso, verso-puis-recto (ordre non
garanti selon comment il scanne), ou en une seule page combinant les deux
faces. Ces tests valident que dossier_processor.py fusionne le texte OCR des
deux images et extrait les champs par reconnaissance de libellé, jamais par
position - donc que le résultat final ne dépend jamais de cet ordre.

Aucun GPU ni serveur Ollama requis : le LLM est simulé par FakeOllamaClient
(voir conftest.py), l'OCR par FakeOcrService (défini ci-dessous).
"""

from pipeline.dossier_processor import DossierProcessor
from extractors.cin_extractor import CinExtractor
from extractors.diplome_extractor import DiplomeExtractor
from extractors.cv_extractor import CvExtractor
from extractors.arabic_extractor import ArabicExtractor
from evaluators.identity_evaluator import IdentityEvaluator
from evaluators.conformity_evaluator import ConformityEvaluator
from evaluators.declarative_evaluator import DeclarativeEvaluator
from decision.decision_engine import DecisionEngine
from pipeline.justification_service import JustificationService
from tests.conftest import FakeOllamaClient


class FakeOcrService:
    """OCR factice : renvoie un texte prédéfini pour chaque chemin, sans lire de vrai fichier."""

    def __init__(self, textes: dict):
        self.textes = textes

    def lire(self, chemin, couper_mrz: bool = False) -> str:
        return self.textes.get(chemin, "")

    def est_valide(self, texte: str) -> bool:
        return len([m for m in texte.split() if len(m) > 1]) >= 5


TEXTE_RECTO = (
    "ROYAUME DU MAROC\nCARTE NATIONALE D'IDENTITE\n"
    "Nom : EL AMRANI\nPrenom : Yasmine\n"
    "IDMARBK449213<<EL<AMRANI<<YASMINE<<<<<<<<<<<<<<<<"
)
TEXTE_VERSO = "Ne le : 12/04/1996\nCIN : BK449213\nA : RABAT"
TEXTE_DIPLOME = (
    "Diplome d'Ingenieur d'Etat\nEL AMRANI Yasmine\nSpecialite informatique\n"
    "Ecole Nationale des Sciences Appliquees Rabat\nAnnee 2023"
)


def _construire_processor(ocr: FakeOcrService) -> DossierProcessor:
    fake_llm = FakeOllamaClient({
        "cartes d'identité": {"nom": "EL AMRANI", "prenom": "Yasmine",
                               "cin": "BK449213", "date_naissance": "12/04/1996",
                               "lieu_naissance": "RABAT"},
        "diplômes": {"nom": "EL AMRANI", "prenom": "Yasmine", "niveau": "BAC+5_ING",
                     "specialite": "informatique", "etablissement": "ENSA Rabat", "annee": "2023"},
    })
    return DossierProcessor(
        ocr=ocr,
        cin_ext=CinExtractor(client=fake_llm),
        diplome_ext=DiplomeExtractor(client=fake_llm),
        cv_ext=CvExtractor(client=fake_llm),
        arabe_cin_ext=ArabicExtractor(client=fake_llm, type_doc="carte d'identité"),
        arabe_dip_ext=ArabicExtractor(client=fake_llm, type_doc="diplôme"),
        id_eval=IdentityEvaluator(),
        conf_eval=ConformityEvaluator(),
        decl_eval=DeclarativeEvaluator(),
        engine=DecisionEngine(),
        justif=JustificationService(client=fake_llm),
    )


def _meta(cin_recto: str, cin_verso: str) -> dict:
    return {
        "id": "TEST-ORDRE",
        "documents": {
            "cin_recto": cin_recto,
            "cin_verso": cin_verso,
            "diplome": "diplome.png",
            "cv": "cv.png",
        },
        "saisie_formulaire": {
            "nom": "EL AMRANI", "prenom": "Yasmine",
            "cin": "BK449213", "date_naissance": "1996-04-12",
        },
        "poste": {
            "titre": "Ingenieur Developpement IT",
            "niveau_requis": "BAC+5",
            "specialites_acceptees": ["informatique"],
        },
    }


class TestRobustesseOrdrePagesCin:

    def test_recto_puis_verso(self):
        ocr = FakeOcrService({
            "recto.png": TEXTE_RECTO, "verso.png": TEXTE_VERSO,
            "diplome.png": TEXTE_DIPLOME, "cv.png": "",
        })
        resultat = _construire_processor(ocr).traiter(_meta("recto.png", "verso.png"))
        assert resultat["decision"] == "VALIDE"
        assert resultat["champs_extraits"]["cin"]["cin"] == "BK449213"
        assert resultat["champs_extraits"]["cin"]["date_naissance"] == "12/04/1996"

    def test_verso_puis_recto_meme_resultat(self):
        """
        Test clé de cette fonctionnalité : les deux images inversées (le
        contenu "verso" arrive dans le slot recto et vice-versa, exactement
        ce qui se produit si le candidat scanne dans l'autre sens) doivent
        produire EXACTEMENT la même décision - la robustesse ne doit jamais
        dépendre de l'ordre d'upload.
        """
        ocr_normal = FakeOcrService({
            "page1.png": TEXTE_RECTO, "page2.png": TEXTE_VERSO,
            "diplome.png": TEXTE_DIPLOME, "cv.png": "",
        })
        ocr_inverse = FakeOcrService({
            "page1.png": TEXTE_VERSO, "page2.png": TEXTE_RECTO,
            "diplome.png": TEXTE_DIPLOME, "cv.png": "",
        })
        resultat_normal = _construire_processor(ocr_normal).traiter(_meta("page1.png", "page2.png"))
        resultat_inverse = _construire_processor(ocr_inverse).traiter(_meta("page1.png", "page2.png"))

        assert resultat_normal["decision"] == resultat_inverse["decision"] == "VALIDE"
        assert resultat_normal["champs_extraits"]["cin"] == resultat_inverse["champs_extraits"]["cin"]

    def test_page_unique_combinee(self):
        """
        PDF à une seule page : CandidatureServiceImpl (côté Spring) enregistre
        la MÊME image comme CIN_RECTO et CIN_VERSO. Le pipeline doit rester
        correct même quand les deux chemins pointent vers un texte identique.
        """
        texte_combine = TEXTE_RECTO + "\n" + TEXTE_VERSO
        ocr = FakeOcrService({
            "page_unique.png": texte_combine,
            "diplome.png": TEXTE_DIPLOME, "cv.png": "",
        })
        resultat = _construire_processor(ocr).traiter(_meta("page_unique.png", "page_unique.png"))
        assert resultat["decision"] == "VALIDE"
        assert resultat["champs_extraits"]["cin"]["cin"] == "BK449213"


class TestFusionOcrCin:
    """Tests unitaires directs de DossierProcessor._fusionner_ocr_cin."""

    def test_fusionne_les_deux_textes(self):
        fusion = DossierProcessor._fusionner_ocr_cin("ligne recto", "ligne verso")
        assert "ligne recto" in fusion
        assert "ligne verso" in fusion

    def test_filtre_ligne_mrz_quelle_que_soit_lorigine(self):
        recto_avec_mrz = "Nom : EL AMRANI\nIDMARBK449213<<EL<AMRANI<<<<<<<<<<<<<<<<<<<<<<<<"
        fusion = DossierProcessor._fusionner_ocr_cin(recto_avec_mrz, "CIN : BK449213")
        assert "IDMAR" not in fusion
        assert "<<" not in fusion
        assert "Nom : EL AMRANI" in fusion
        assert "CIN : BK449213" in fusion

    def test_verso_vide_ne_casse_rien(self):
        fusion = DossierProcessor._fusionner_ocr_cin("seul texte", "")
        assert fusion == "seul texte"
