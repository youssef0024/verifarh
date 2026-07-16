"""
test_pipeline_integration.py — Test d'intégration du pipeline SANS Ollama ni GPU.

Simule les 6 scénarios de la matrice de scoring en injectant directement
les données extraites (comme si l'OCR + LLM les avaient produites).
Teste la chaîne : 3 axes → décision.
"""

import pytest
from extractors.cin_extractor import CinExtractor
from extractors.diplome_extractor import DiplomeExtractor
from evaluators.identity_evaluator import IdentityEvaluator
from evaluators.conformity_evaluator import ConformityEvaluator
from evaluators.declarative_evaluator import DeclarativeEvaluator
from decision.decision_engine import DecisionEngine
from tests.conftest import FakeOllamaClient


class TestFluxCompletMocke:

    @pytest.fixture
    def chaine(self):
        return {
            "id": IdentityEvaluator(),
            "conf": ConformityEvaluator(),
            "decl": DeclarativeEvaluator(),
            "engine": DecisionEngine(),
        }

    def _evaluer(self, chaine, cin, diplome, cv, saisie, poste):
        a = chaine["id"].evaluer(cin, diplome, cv, saisie)
        b = chaine["conf"].evaluer(diplome, poste)
        c = chaine["decl"].evaluer(diplome, cv, saisie)
        return chaine["engine"].decider(a, b, c)

    def test_dos1_valide(self, chaine, poste_it_bac5):
        cin     = {"nom": "EL AMRANI", "prenom": "Yasmine", "date_naissance": "12/04/1996"}
        diplome = {"nom": "EL AMRANI", "prenom": "Yasmine", "niveau": "BAC+5_ING",
                   "specialite": "informatique"}
        cv      = {"nom": "EL AMRANI", "prenom": "Yasmine", "niveau_declare": "BAC+5_ING"}
        saisie  = {"nom": "EL AMRANI", "prenom": "Yasmine", "date_naissance": "1996-04-12"}
        r = self._evaluer(chaine, cin, diplome, cv, saisie, poste_it_bac5)
        assert r["decision"] == "VALIDE"
        assert r["score_global"] == 1.0

    def test_dos2_ecart_mineur(self, chaine, poste_it_bac5):
        cin     = {"nom": "HADDAD", "prenom": "Youssef", "date_naissance": "05/06/1994"}
        diplome = {"nom": "HADDAD", "prenom": "Youssef", "niveau": "BAC+5_ING",
                   "specialite": "informatique"}
        cv      = {"nom": "HADDAD", "prenom": "Yousse", "niveau_declare": "BAC+5_ING"}
        saisie  = {"nom": "HADDAD", "prenom": "Youssef", "date_naissance": "1994-06-05"}
        r = self._evaluer(chaine, cin, diplome, cv, saisie, poste_it_bac5)
        assert r["decision"] == "A_VERIFIER_MINEUR"

    def test_dos3_ecart_majeur(self, chaine, poste_it_bac5):
        cin     = {"nom": "SAIDI", "prenom": "Leila", "date_naissance": "19/07/1992"}
        diplome = {"nom": "BENALI", "prenom": "Leila",
                   "niveau": "BAC+5", "specialite": "informatique"}
        cv      = {"nom": "SAIDI", "prenom": "Leila", "niveau_declare": "BAC+5"}
        saisie  = {"nom": "SAIDI", "prenom": "Leila", "date_naissance": "1992-07-19"}
        r = self._evaluer(chaine, cin, diplome, cv, saisie, poste_it_bac5)
        assert r["decision"] == "A_VERIFIER_MAJEUR"

    def test_dos4_niveau_insuffisant(self, chaine, poste_it_bac5):
        cin     = {"nom": "DUPONT", "prenom": "Jean", "date_naissance": "28/02/1990"}
        diplome = {"nom": "DUPONT", "prenom": "Jean", "niveau": "BAC+3",
                   "specialite": "informatique"}
        cv      = {"nom": "DUPONT", "prenom": "Jean", "niveau_declare": "BAC+3"}
        saisie  = {"nom": "DUPONT", "prenom": "Jean", "date_naissance": "1990-02-28"}
        r = self._evaluer(chaine, cin, diplome, cv, saisie, poste_it_bac5)
        assert r["decision"] == "REJETE_NIVEAU"

    def test_dos5_specialite_non_conforme(self, chaine, poste_it_bac5):
        cin     = {"nom": "TOURE", "prenom": "Ibrahim", "date_naissance": "30/09/1998"}
        diplome = {"nom": "TOURE", "prenom": "Ibrahim", "niveau": "BAC+5",
                   "specialite": "marketing"}
        cv      = {"nom": "TOURE", "prenom": "Ibrahim", "niveau_declare": "BAC+5"}
        saisie  = {"nom": "TOURE", "prenom": "Ibrahim", "date_naissance": "1998-09-30"}
        r = self._evaluer(chaine, cin, diplome, cv, saisie, poste_it_bac5)
        assert r["decision"] == "REJETE_SPECIALITE"

    def test_dos6_fraude(self, chaine, poste_it_bac5):
        cin     = {"nom": "ALAOUI", "prenom": "Hassan", "date_naissance": "14/01/1993"}
        diplome = {"nom": "ALAOUI", "prenom": "Hassan", "niveau": "BAC+3",
                   "specialite": "informatique"}
        cv      = {"nom": "ALAOUI", "prenom": "Hassan", "niveau_declare": "BAC+5"}
        saisie  = {"nom": "ALAOUI", "prenom": "Hassan", "date_naissance": "1993-01-14"}
        r = self._evaluer(chaine, cin, diplome, cv, saisie, poste_it_bac5)
        assert r["decision"] == "REJETE_FRAUDE"


class TestExtracteursAvecMock:
    def test_cin_extractor_parse_json(self):
        fake = FakeOllamaClient({
            "cartes d'identité": {"nom": "EL AMRANI", "prenom": "Yasmine",
                                   "cin": "BK449213", "date_naissance": "12/04/1996",
                                   "lieu_naissance": "RABAT"}
        })
        extractor = CinExtractor(client=fake)
        r = extractor.extraire("texte OCR fictif")
        assert r["nom"] == "EL AMRANI"
        assert r["cin"] == "BK449213"

    def test_diplome_extractor_parse_json(self):
        fake = FakeOllamaClient({
            "diplômes": {"nom": "EL AMRANI", "niveau": "BAC+5_ING",
                          "specialite": "informatique", "annee": "2023"}
        })
        extractor = DiplomeExtractor(client=fake)
        r = extractor.extraire("texte OCR fictif")
        assert r["niveau"] == "BAC+5_ING"

    def test_json_invalide_retourne_dict_vide(self):
        fake = FakeOllamaClient({"cartes": "ceci n'est pas du JSON"})
        extractor = CinExtractor(client=fake)
        r = extractor.extraire("texte")
        assert r == {}

    def test_json_avec_backticks_nettoye(self):
        fake = FakeOllamaClient({
            "cartes": '```json\n{"nom": "DUPONT"}\n```'
        })
        extractor = CinExtractor(client=fake)
        r = extractor.extraire("texte")
        assert r["nom"] == "DUPONT"
