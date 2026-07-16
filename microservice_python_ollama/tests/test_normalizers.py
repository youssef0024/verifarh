"""test_normalizers.py — Tests des fonctions de normalisation (cœur de la fiabilité)."""

from core.normalizers import (
    normaliser_valeur, normaliser_nom, normaliser_niveau, niveau_vers_rang,
    normaliser_specialite, normaliser_date, similarite_chaines,
)


class TestNormaliserValeur:
    def test_casse_ignoree(self):
        assert normaliser_valeur("MAROC") == normaliser_valeur("Maroc") == "maroc"

    def test_accents_supprimes(self):
        assert normaliser_valeur("Prénom") == "prenom"
        assert normaliser_valeur("État") == "etat"

    def test_espaces_trimmes(self):
        assert normaliser_valeur("  Rabat  ") == "rabat"

    def test_valeur_vide(self):
        assert normaliser_valeur("") == ""
        assert normaliser_valeur(None) == ""


class TestNormaliserNom:
    def test_prefixe_el_optionnel(self):
        assert normaliser_nom("EL AMRANI") == normaliser_nom("AMRANI") == "amrani"

    def test_prefixe_ben_optionnel(self):
        assert normaliser_nom("BEN ALI") == normaliser_nom("ALI") == "ali"

    def test_prefixe_ait_optionnel(self):
        assert normaliser_nom("AIT MOHAMED") == normaliser_nom("MOHAMED")

    def test_variantes_orthographiques(self):
        assert normaliser_nom("EL-IDRISSI") == normaliser_nom("EL IDRISSI")

    def test_fragments_mrz_parasites_nettoyes(self):
        assert "dupont" in normaliser_nom("Le Dell,DUPONT")

    def test_nom_sans_prefixe_inchange(self):
        assert normaliser_nom("HADDAD") == "haddad"


class TestNiveauVersRang:
    def test_equivalence_master_ingenieur(self):
        """POINT CRITIQUE : un Master et un Diplôme d'Ingénieur sont tous deux Bac+5."""
        assert niveau_vers_rang("BAC+5") == niveau_vers_rang("BAC+5_ING") == 5

    def test_hierarchie_croissante(self):
        assert niveau_vers_rang("BAC+3") < niveau_vers_rang("BAC+5")
        assert niveau_vers_rang("BAC+5") < niveau_vers_rang("BAC+8")

    def test_casse_ignoree(self):
        assert niveau_vers_rang("bac+3") == niveau_vers_rang("BAC+3") == 3

    def test_niveau_inconnu_retourne_moins_un(self):
        assert niveau_vers_rang("BAC+42") == -1
        assert niveau_vers_rang(None) == -1


class TestNormaliserSpecialite:
    def test_variantes_informatique(self):
        for variante in ["informatique", "Génie Informatique", "genie_informatique",
                          "génie logiciel", "IT", "développement"]:
            assert normaliser_specialite(variante) == "informatique", f"échec sur '{variante}'"

    def test_variantes_marketing(self):
        assert normaliser_specialite("Marketing et Communication") == "marketing"
        assert normaliser_specialite("marketing") == "marketing"

    def test_familles_distinctes(self):
        assert normaliser_specialite("marketing") != normaliser_specialite("informatique")

    def test_specialite_inconnue_conservee(self):
        assert normaliser_specialite("astrophysique") == "astrophysique"


class TestNormaliserDate:
    def test_formats_equivalents(self):
        assert normaliser_date("12/04/1996") == normaliser_date("1996-04-12")

    def test_dates_differentes_detectees(self):
        assert normaliser_date("03/11/1990") != normaliser_date("03/11/1995")

    def test_date_vide(self):
        assert normaliser_date("") == ""
        assert normaliser_date(None) == ""


class TestSimilariteChaines:
    def test_identiques(self):
        assert similarite_chaines("dupont", "dupont") == 1.0

    def test_faute_de_frappe_score_eleve(self):
        score = similarite_chaines("youssef", "yousse")
        assert score >= 0.75, f"score {score} devrait indiquer un écart MINEUR"

    def test_noms_totalement_differents_score_bas(self):
        score = similarite_chaines("dupont", "elamrani")
        assert score < 0.75, f"score {score} devrait indiquer un écart MAJEUR"

    def test_chaine_vide(self):
        assert similarite_chaines("", "dupont") == 0.0
