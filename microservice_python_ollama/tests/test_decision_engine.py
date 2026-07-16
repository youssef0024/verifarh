"""test_decision_engine.py — Tests des règles de décision (les 6 chemins possibles)."""

import pytest
from decision.decision_engine import DecisionEngine


@pytest.fixture
def engine():
    return DecisionEngine()


def axe_a(score=1.0, ecarts=None):
    return {"score": score, "ecarts": ecarts or []}

def axe_b(conforme=True, raisons=None):
    return {"score": 1.0 if conforme else 0.0, "conforme": conforme, "raisons": raisons or []}

def axe_c(score=1.0, raisons=None):
    return {"score": score, "raisons": raisons or []}

def ecart(champ="nom", gravite="MINEUR", source="cv"):
    return {"source": source, "champ": champ, "cin": "DUPONT", "valeur": "DUPOND",
            "score": 0.8 if gravite == "MINEUR" else 0.3, "gravite": gravite}


class TestPrioriteSpecialite:
    def test_specialite_ko_rejette(self, engine):
        r = engine.decider(
            axe_a(),
            axe_b(conforme=False, raisons=["Spécialité non conforme : 'marketing'"]),
            axe_c()
        )
        assert r["decision"] == "REJETE_SPECIALITE"
        assert r["score_global"] == 0.0

    def test_specialite_prime_sur_fraude(self, engine):
        r = engine.decider(
            axe_a(),
            axe_b(conforme=False, raisons=["Spécialité non conforme : 'marketing'",
                                            "Niveau insuffisant : diplôme BAC+3"]),
            axe_c(score=0.1, raisons=["Fraude potentielle"])
        )
        assert r["decision"] == "REJETE_SPECIALITE"


class TestPrioriteFraude:
    def test_fraude_detectee(self, engine):
        r = engine.decider(
            axe_a(),
            axe_b(conforme=True),
            axe_c(score=0.1, raisons=["Fraude : BAC+5 déclaré vs BAC+3 réel"])
        )
        assert r["decision"] == "REJETE_FRAUDE"

    def test_fraude_prime_sur_niveau_insuffisant(self, engine):
        r = engine.decider(
            axe_a(),
            axe_b(conforme=False, raisons=["Niveau insuffisant : diplôme BAC+3"]),
            axe_c(score=0.1, raisons=["Fraude potentielle"])
        )
        assert r["decision"] == "REJETE_FRAUDE"

    def test_sous_declaration_pas_une_fraude(self, engine):
        r = engine.decider(axe_a(), axe_b(), axe_c(score=0.7, raisons=["Sous-déclaration"]))
        assert r["decision"] != "REJETE_FRAUDE"


class TestPrioriteNiveau:
    def test_niveau_insuffisant_sans_mensonge(self, engine):
        r = engine.decider(
            axe_a(),
            axe_b(conforme=False, raisons=["Niveau insuffisant : diplôme BAC+3, requis BAC+5"]),
            axe_c(score=1.0)
        )
        assert r["decision"] == "REJETE_NIVEAU"
        assert r["score_global"] == 0.0


class TestPrioriteIdentite:
    def test_ecart_majeur(self, engine):
        r = engine.decider(
            axe_a(score=0.6, ecarts=[ecart(gravite="MAJEUR", source="diplome")]),
            axe_b(), axe_c()
        )
        assert r["decision"] == "A_VERIFIER_MAJEUR"

    def test_ecart_mineur(self, engine):
        r = engine.decider(
            axe_a(score=0.95, ecarts=[ecart(gravite="MINEUR", source="cv")]),
            axe_b(), axe_c()
        )
        assert r["decision"] == "A_VERIFIER_MINEUR"

    def test_majeur_prime_sur_mineur(self, engine):
        r = engine.decider(
            axe_a(score=0.6, ecarts=[ecart(gravite="MINEUR"), ecart(gravite="MAJEUR")]),
            axe_b(), axe_c()
        )
        assert r["decision"] == "A_VERIFIER_MAJEUR"


class TestValide:
    def test_dossier_parfait(self, engine):
        r = engine.decider(axe_a(), axe_b(), axe_c())
        assert r["decision"] == "VALIDE"
        assert r["score_global"] == 1.0

    def test_score_pondere_correct(self, engine):
        r = engine.decider(axe_a(score=0.8), axe_b(conforme=True), axe_c(score=1.0))
        attendu = round(0.8 * 0.35 + 1.0 * 0.45 + 1.0 * 0.20, 2)
        assert r["score_global"] == attendu
