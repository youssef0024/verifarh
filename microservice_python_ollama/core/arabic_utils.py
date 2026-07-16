"""
arabic_utils.py — Utilitaires pour l'arabe : affichage TERMINAL + détection.

IMPORTANT — deux contextes différents, deux traitements différents :

- Pour un TERMINAL (qui ne gère pas nativement le RTL) :
    arabic_reshaper (lie les lettres) + python-bidi (inverse l'ordre de lecture)
    → c'est ce que fait ce module (afficher_arabe).

- Pour une IMAGE Pillow (qui dessine gauche → droite dans l'ordre reçu) :
    arabic_reshaper SEUL, sans bidi — voir fixtures/document_generator.py.
    Appliquer bidi avant Pillow inverserait le texte une seconde fois.
"""

try:
    import arabic_reshaper
    from bidi.algorithm import get_display
    _ARABIC_OK = True
except ImportError:
    _ARABIC_OK = False


def contient_arabe(texte: str) -> bool:
    """Détecte la présence de caractères arabes."""
    if not texte:
        return False
    return any('\u0600' <= c <= '\u06FF' for c in str(texte))


def afficher_arabe(texte: str) -> str:
    """Rend l'arabe lisible dans le TERMINAL (lettres liées, sens RTL)."""
    if not texte or not _ARABIC_OK or not contient_arabe(texte):
        return str(texte) if texte else ""
    try:
        return get_display(arabic_reshaper.reshape(str(texte)))
    except Exception:
        return str(texte)


def extraire_mots_arabes(texte: str) -> list:
    """Liste les mots contenant de l'arabe dans un texte."""
    if not texte:
        return []
    return [m for m in texte.split() if contient_arabe(m)]
