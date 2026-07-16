"""test_arabic_utils.py — Tests des utilitaires arabes."""

from core.arabic_utils import contient_arabe, afficher_arabe, extraire_mots_arabes


class TestDetectionArabe:
    def test_detecte_arabe(self):
        assert contient_arabe("العمراني") is True
        assert contient_arabe("المملكة المغربية") is True

    def test_texte_latin_pas_arabe(self):
        assert contient_arabe("EL AMRANI") is False
        assert contient_arabe("ROYAUME DU MAROC") is False

    def test_texte_mixte_detecte(self):
        assert contient_arabe("Nom : العمراني") is True

    def test_texte_vide(self):
        assert contient_arabe("") is False
        assert contient_arabe(None) is False


class TestExtractionMotsArabes:
    def test_extrait_mots_arabes(self):
        texte = "ROYAUME DU MAROC المملكة المغربية Nom EL AMRANI العمراني"
        mots = extraire_mots_arabes(texte)
        assert len(mots) == 3
        assert all(contient_arabe(m) for m in mots)

    def test_aucun_arabe(self):
        assert extraire_mots_arabes("ROYAUME DU MAROC") == []

    def test_texte_vide(self):
        assert extraire_mots_arabes("") == []


class TestAffichageArabe:
    def test_latin_inchange(self):
        assert afficher_arabe("EL AMRANI") == "EL AMRANI"

    def test_arabe_transforme(self):
        original = "العمراني"
        affiche = afficher_arabe(original)
        assert affiche != ""
        assert isinstance(affiche, str)

    def test_none_gere(self):
        assert afficher_arabe(None) == ""
