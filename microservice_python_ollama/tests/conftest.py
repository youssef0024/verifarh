"""conftest.py — Fixtures partagées + mock d'Ollama pour tester sans GPU."""

import pytest
import json


class FakeOllamaClient:
    """
    Faux client Ollama pour les tests.
    Retourne des réponses prédéfinies au lieu d'appeler le vrai LLM.
    Permet de tester tout le pipeline sans GPU, en millisecondes.
    """

    def __init__(self, reponses: dict = None):
        self.reponses = reponses or {}
        self.appels = []

    def generer(self, prompt: str, temperature: float = 0.1) -> str:
        self.appels.append(prompt)
        for mot_cle, reponse in self.reponses.items():
            if mot_cle.lower() in prompt.lower():
                return json.dumps(reponse, ensure_ascii=False) if isinstance(reponse, dict) else reponse
        return "{}"


@pytest.fixture
def cin_conforme():
    return {"nom": "EL AMRANI", "prenom": "Yasmine", "cin": "BK449213",
            "date_naissance": "12/04/1996", "lieu_naissance": "RABAT"}


@pytest.fixture
def diplome_ingenieur_info():
    return {"nom": "EL AMRANI", "prenom": "Yasmine", "niveau": "BAC+5_ING",
            "specialite": "informatique", "etablissement": "ENSA Rabat",
            "annee": "2023", "mention": "Bien"}


@pytest.fixture
def diplome_licence_info():
    return {"nom": "DUPONT", "prenom": "Jean", "niveau": "BAC+3",
            "specialite": "informatique", "etablissement": "Univ Hassan II",
            "annee": "2015", "mention": "Passable"}


@pytest.fixture
def cv_conforme():
    return {"nom": "EL AMRANI", "prenom": "Yasmine", "date_naissance": "12/04/1996",
            "niveau_declare": "BAC+5_ING", "specialite_declaree": "informatique",
            "etablissement_declare": "ENSA Rabat", "annee_declaree": "2023",
            "experience_annees": 1}


@pytest.fixture
def saisie_conforme():
    return {"nom": "EL AMRANI", "prenom": "Yasmine", "cin": "BK449213",
            "date_naissance": "1996-04-12", "diplome": "Diplôme d'Ingénieur d'État",
            "specialite": "Génie Informatique", "annee_obtention": "2023"}


@pytest.fixture
def poste_it_bac5():
    return {"titre": "Ingénieur Développement IT", "niveau_requis": "BAC+5",
            "specialites_acceptees": ["informatique"]}
