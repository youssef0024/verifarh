"""test_ocr_service.py — Tests de la garde OCR (protection anti-hallucination)."""

import pytest
from ocr.ocr_service import OcrService


@pytest.fixture
def ocr():
    return OcrService()


class TestGardeOcr:
    """
    La garde OCR est CRITIQUE : sans elle, un document illisible produit
    un texte vide, et le LLM HALLUCINE des données inventées.
    """

    def test_texte_valide_accepte(self, ocr):
        texte = "ROYAUME DU MAROC CARTE NATIONALE IDENTITE NOM DUPONT PRENOM Jean"
        assert ocr.est_valide(texte) is True

    def test_texte_vide_rejete(self, ocr):
        assert ocr.est_valide("") is False

    def test_texte_trop_court_rejete(self, ocr):
        assert ocr.est_valide("ROYAUME DU") is False

    def test_bruit_seul_rejete(self, ocr):
        assert ocr.est_valide("a b c d e f g") is False

    def test_seuil_exact(self, ocr):
        assert ocr.est_valide("ROYAUME MAROC CARTE NOM DUPONT") is True
