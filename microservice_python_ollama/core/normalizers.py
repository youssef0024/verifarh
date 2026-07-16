"""normalizers.py — Fonctions de normalisation déterministes (comparaison fiable)."""

import re
import unicodedata
from config.referentiels import RANGS_NIVEAUX, FAMILLES_SPECIALITES, PREFIXES_NOMS


def normaliser_valeur(valeur) -> str:
    """Minuscules + suppression accents. Pour comparaison insensible casse/accents."""
    if not valeur:
        return ""
    valeur = str(valeur).lower().strip()
    valeur = unicodedata.normalize('NFKD', valeur)
    return valeur.encode('ascii', 'ignore').decode('ascii')


def normaliser_nom(nom) -> str:
    """Retire préfixes marocains + espaces. 'EL AMRANI', 'AMRANI' → 'amrani'."""
    if not nom:
        return ""
    n = normaliser_valeur(nom).replace("-", " ").replace(",", " ")
    mots = n.split()
    while mots and mots[0] in PREFIXES_NOMS:
        mots = mots[1:]
    return "".join(mots)


def normaliser_niveau(niveau) -> str:
    """Met le niveau en majuscules sans espaces ('bac+3' → 'BAC+3')."""
    if not niveau:
        return ""
    return str(niveau).strip().upper().replace(" ", "")


def niveau_vers_rang(niveau) -> int:
    """Convertit un niveau en rang comparable. BAC+5 et BAC+5_ING = même rang."""
    return RANGS_NIVEAUX.get(normaliser_niveau(niveau), -1)


def normaliser_specialite(specialite) -> str:
    """Ramène une spécialité à sa famille canonique."""
    if not specialite:
        return ""
    s = normaliser_valeur(specialite).replace("_", " ").replace("-", " ").strip()
    for famille, variantes in FAMILLES_SPECIALITES.items():
        for v in variantes:
            v_norm = normaliser_valeur(v).replace("_", " ")
            if v_norm in s or s in v_norm:
                return famille
    return s


def normaliser_date(date_str) -> str:
    """Normalise une date vers une forme comparable indépendante du format."""
    if not date_str:
        return ""
    nums = re.findall(r'\d+', str(date_str))
    if len(nums) != 3:
        return "".join(nums)
    annee = next((n for n in nums if len(n) == 4), None)
    if not annee:
        return "".join(n.zfill(2) for n in nums)
    autres = sorted((n.zfill(2) for n in nums if n != annee))
    return annee + "".join(autres)


def similarite_chaines(a, b) -> float:
    """Ratio de similarité par intersection de caractères uniques (0.0 à 1.0)."""
    a, b = normaliser_valeur(a), normaliser_valeur(b)
    if not a or not b:
        return 0.0
    if a == b:
        return 1.0
    set_a, set_b = set(a), set(b)
    union = set_a | set_b
    inter = set_a & set_b
    return len(inter) / len(union) if union else 0.0
