"""test_evaluators.py — Tests des 3 axes d'évaluation."""

import pytest
from evaluators.identity_evaluator import IdentityEvaluator
from evaluators.conformity_evaluator import ConformityEvaluator
from evaluators.declarative_evaluator import DeclarativeEvaluator


class TestIdentityEvaluator:

    @pytest.fixture
    def eval_id(self):
        return IdentityEvaluator()

    def test_identite_parfaite(self, eval_id, cin_conforme, diplome_ingenieur_info,
                                cv_conforme, saisie_conforme):
        r = eval_id.evaluer(cin_conforme, diplome_ingenieur_info, cv_conforme, saisie_conforme)
        assert r["score"] == 1.0
        assert r["ecarts"] == []

    def test_faute_de_frappe_ecart_mineur(self, eval_id, cin_conforme,
                                           diplome_ingenieur_info, saisie_conforme):
        cv_faute = {"nom": "EL AMRANI", "prenom": "Yasmin"}
        r = eval_id.evaluer(cin_conforme, diplome_ingenieur_info, cv_faute, saisie_conforme)
        assert len(r["ecarts"]) >= 1
        ecart_prenom = next(e for e in r["ecarts"] if e["champ"] == "prenom")
        assert ecart_prenom["gravite"] == "MINEUR"

    def test_nom_different_ecart_majeur(self, eval_id, cin_conforme,
                                          cv_conforme, saisie_conforme):
        diplome_autre = {"nom": "BENALI", "prenom": "Yasmine"}
        r = eval_id.evaluer(cin_conforme, diplome_autre, cv_conforme, saisie_conforme)
        ecart_nom = next(e for e in r["ecarts"] if e["champ"] == "nom" and e["source"] == "diplome")
        assert ecart_nom["gravite"] == "MAJEUR"

    def test_prefixe_el_pas_un_ecart(self, eval_id, diplome_ingenieur_info,
                                       cv_conforme, saisie_conforme):
        cin_sans_prefixe = {"nom": "AMRANI", "prenom": "Yasmine",
                             "date_naissance": "12/04/1996"}
        r = eval_id.evaluer(cin_sans_prefixe, diplome_ingenieur_info, cv_conforme, saisie_conforme)
        ecarts_nom = [e for e in r["ecarts"] if e["champ"] == "nom"]
        assert ecarts_nom == [], "Le préfixe EL ne doit PAS créer un écart"

    def test_formats_date_differents_pas_un_ecart(self, eval_id, diplome_ingenieur_info,
                                                    cv_conforme):
        cin = {"nom": "EL AMRANI", "prenom": "Yasmine", "date_naissance": "12/04/1996"}
        saisie = {"nom": "EL AMRANI", "prenom": "Yasmine", "date_naissance": "1996-04-12"}
        r = eval_id.evaluer(cin, diplome_ingenieur_info, cv_conforme, saisie)
        ecarts_date = [e for e in r["ecarts"] if e["champ"] == "date_naissance"]
        assert ecarts_date == [], "Deux formats de la même date ne sont PAS un écart"

    def test_date_reellement_differente_detectee(self, eval_id, diplome_ingenieur_info,
                                                   cv_conforme):
        cin = {"nom": "EL AMRANI", "prenom": "Yasmine", "date_naissance": "12/04/1996"}
        saisie = {"nom": "EL AMRANI", "prenom": "Yasmine", "date_naissance": "1990-04-12"}
        r = eval_id.evaluer(cin, diplome_ingenieur_info, cv_conforme, saisie)
        ecart_date = next(e for e in r["ecarts"] if e["champ"] == "date_naissance")
        assert ecart_date["gravite"] == "MAJEUR"


class TestConformityEvaluator:

    @pytest.fixture
    def eval_conf(self):
        return ConformityEvaluator()

    def test_diplome_conforme(self, eval_conf, diplome_ingenieur_info, poste_it_bac5):
        r = eval_conf.evaluer(diplome_ingenieur_info, poste_it_bac5)
        assert r["conforme"] is True
        assert r["score"] == 1.0
        assert r["raisons"] == []

    def test_ingenieur_accepte_pour_poste_bac5(self, eval_conf, poste_it_bac5):
        diplome_ing = {"niveau": "BAC+5_ING", "specialite": "informatique"}
        r = eval_conf.evaluer(diplome_ing, poste_it_bac5)
        assert r["conforme"] is True, "BAC+5_ING doit satisfaire une exigence BAC+5"

    def test_niveau_insuffisant_rejete(self, eval_conf, diplome_licence_info, poste_it_bac5):
        r = eval_conf.evaluer(diplome_licence_info, poste_it_bac5)
        assert r["conforme"] is False
        assert r["score"] == 0.0
        assert any("Niveau insuffisant" in raison for raison in r["raisons"])

    def test_specialite_non_conforme_rejete(self, eval_conf, poste_it_bac5):
        diplome_marketing = {"niveau": "BAC+5", "specialite": "marketing"}
        r = eval_conf.evaluer(diplome_marketing, poste_it_bac5)
        assert r["conforme"] is False
        assert any("Spécialité non conforme" in raison for raison in r["raisons"])

    def test_variante_specialite_acceptee(self, eval_conf, poste_it_bac5):
        diplome = {"niveau": "BAC+5", "specialite": "Génie Informatique"}
        r = eval_conf.evaluer(diplome, poste_it_bac5)
        assert r["conforme"] is True, "'Génie Informatique' doit être accepté"

    def test_niveau_superieur_accepte(self, eval_conf, poste_it_bac5):
        diplome_doctorat = {"niveau": "BAC+8", "specialite": "informatique"}
        r = eval_conf.evaluer(diplome_doctorat, poste_it_bac5)
        assert r["conforme"] is True


class TestDeclarativeEvaluator:

    @pytest.fixture
    def eval_decl(self):
        return DeclarativeEvaluator()

    def test_declaration_honnete(self, eval_decl, diplome_ingenieur_info, cv_conforme):
        r = eval_decl.evaluer(diplome_ingenieur_info, cv_conforme, {})
        assert r["score"] == 1.0
        assert r["raisons"] == []

    def test_fraude_detectee(self, eval_decl, diplome_licence_info):
        cv_menteur = {"niveau_declare": "BAC+5"}
        r = eval_decl.evaluer(diplome_licence_info, cv_menteur, {})
        assert r["score"] <= 0.15, "Une fraude doit avoir un score très bas"
        assert any("Fraude" in raison for raison in r["raisons"])

    def test_master_vs_ingenieur_pas_une_fraude(self, eval_decl):
        """POINT CRITIQUE : déclarer 'Ingénieur' avec un Master n'est PAS une fraude."""
        diplome_master = {"niveau": "BAC+5"}
        cv_ingenieur = {"niveau_declare": "BAC+5_ING"}
        r = eval_decl.evaluer(diplome_master, cv_ingenieur, {})
        assert r["score"] > 0.15, "BAC+5 et BAC+5_ING sont équivalents, pas une fraude"

    def test_sous_declaration_anomalie_mineure(self, eval_decl, diplome_ingenieur_info):
        cv_modeste = {"niveau_declare": "BAC+3"}
        r = eval_decl.evaluer(diplome_ingenieur_info, cv_modeste, {})
        assert 0.15 < r["score"] < 1.0, "Sous-déclaration = anomalie mineure"
