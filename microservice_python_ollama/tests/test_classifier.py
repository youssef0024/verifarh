"""test_classifier.py — Tests du tri et de la classification des résultats."""

import pytest
from decision.classifier import Classifier


@pytest.fixture
def classifier():
    return Classifier()


@pytest.fixture
def resultats_varies():
    return [
        {"id": "DOS-1", "decision": "VALIDE", "score_global": 1.0},
        {"id": "DOS-2", "decision": "A_VERIFIER_MINEUR", "score_global": 0.97},
        {"id": "DOS-3", "decision": "A_VERIFIER_MAJEUR", "score_global": 0.93},
        {"id": "DOS-4", "decision": "REJETE_NIVEAU", "score_global": 0.0},
        {"id": "DOS-5", "decision": "REJETE_SPECIALITE", "score_global": 0.0},
        {"id": "DOS-6", "decision": "REJETE_FRAUDE", "score_global": 0.1},
    ]


class TestClassification:
    def test_regroupement_par_categorie(self, classifier, resultats_varies):
        classes = classifier.classifier(resultats_varies)
        assert "VALIDE" in classes
        assert "REJETE_FRAUDE" in classes
        assert len(classes["VALIDE"]) == 1

    def test_tri_par_gravite(self, classifier, resultats_varies):
        classes = classifier.classifier(resultats_varies)
        cles = list(classes.keys())
        assert cles.index("REJETE_FRAUDE") < cles.index("VALIDE")

    def test_plusieurs_dossiers_meme_categorie(self, classifier):
        resultats = [
            {"id": "A", "decision": "VALIDE"},
            {"id": "B", "decision": "VALIDE"},
        ]
        classes = classifier.classifier(resultats)
        assert len(classes["VALIDE"]) == 2


class TestComptage:
    def test_compteurs_corrects(self, classifier, resultats_varies):
        c = classifier.compter(resultats_varies)
        assert c["valides"] == 1
        assert c["a_verifier"] == 2
        assert c["rejetes"] == 3

    def test_illisible_compte_comme_rejet(self, classifier):
        resultats = [{"id": "X", "decision": "ILLISIBLE"}]
        c = classifier.compter(resultats)
        assert c["rejetes"] == 1

    def test_liste_vide(self, classifier):
        c = classifier.compter([])
        assert c == {"valides": 0, "a_verifier": 0, "rejetes": 0}
