"""ocr_service.py — Service OCR bilingue avec prétraitement et garde."""

import pytesseract
from PIL import Image, ImageFilter, ImageEnhance
from config.settings import OCR_LANG, OCR_CONFIG, OCR_SEUIL_MOTS, OCR_MRZ_CROP_PX


class OcrService:
    """Encapsule l'OCR : prétraitement image + Tesseract + garde de validité."""

    def lire(self, image_path: str, couper_mrz: bool = False) -> str:
        """OCR bilingue avec prétraitement. couper_mrz=True pour les CIN."""
        image = Image.open(image_path)
        if couper_mrz:
            w, h = image.size
            image = image.crop((0, 0, w, h - OCR_MRZ_CROP_PX))
        image = self._pretraiter(image)
        texte = pytesseract.image_to_string(image, lang=OCR_LANG, config=OCR_CONFIG)
        return "\n".join(l.strip() for l in texte.split("\n") if l.strip())

    def est_valide(self, texte: str) -> bool:
        """Vérifie qu'un minimum de mots lisibles a été extrait (garde anti-hallucination)."""
        return len([m for m in texte.split() if len(m) > 1]) >= OCR_SEUIL_MOTS

    @staticmethod
    def _pretraiter(image):
        image = image.convert("L")
        w, h = image.size
        image = image.resize((w * 2, h * 2), Image.LANCZOS)
        image = ImageEnhance.Contrast(image).enhance(2.0)
        return image.filter(ImageFilter.SHARPEN)
