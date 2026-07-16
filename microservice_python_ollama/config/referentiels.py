"""referentiels.py — Référentiels métier : niveaux, spécialités, préfixes, postes."""

# Rangs des niveaux — BAC+5 et BAC+5_ING sont ÉQUIVALENTS (même rang 5)
RANGS_NIVEAUX = {
    "BAC": 0, "BAC+2": 2, "BAC+3": 3,
    "BAC+5": 5, "BAC+5_ING": 5, "BAC+8": 8,
}

# Familles de spécialités : variantes → famille canonique
FAMILLES_SPECIALITES = {
    "informatique": [
        "informatique", "genie informatique", "genie logiciel", "logiciel",
        "developpement", "info", "systemes", "reseaux", "it",
        "telecommunications", "telecoms", "genie info",
    ],
    "marketing": [
        "marketing", "marketing communication", "communication",
        "marketing et communication",
    ],
    "genie_civil": ["genie civil", "btp", "batiment"],
    "gestion": ["gestion", "management", "sciences de gestion", "finance", "comptabilite"],
}

# Préfixes de noms marocains à traiter comme optionnels
PREFIXES_NOMS = ["el", "al", "ben", "ait", "ou", "bou", "le", "la"]

# Poste de référence (en production : viendrait de la base de données Spring)
POSTE_REFERENCE = {
    "titre": "Ingénieur Développement IT",
    "niveau_requis": "BAC+5",
    "specialites_acceptees": ["informatique"],
}
