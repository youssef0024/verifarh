"""classifier.py — Tri et classification des résultats en catégories."""

# Ordre de gravité (du plus grave au moins grave)
ORDRE_GRAVITE = {
    "REJETE_FRAUDE": 0, "REJETE_SPECIALITE": 1, "REJETE_NIVEAU": 2,
    "ILLISIBLE": 3, "A_VERIFIER_MAJEUR": 4, "A_VERIFIER_MINEUR": 5, "VALIDE": 6,
}

CATEGORIES = {
    "VALIDE":            "✅ VALIDES",
    "A_VERIFIER_MINEUR": "🟡 À VÉRIFIER (mineur)",
    "A_VERIFIER_MAJEUR": "🟠 À VÉRIFIER (majeur)",
    "REJETE_NIVEAU":     "🔴 REJETÉS — niveau insuffisant",
    "REJETE_SPECIALITE": "🔴 REJETÉS — spécialité non conforme",
    "REJETE_FRAUDE":     "⛔ REJETÉS — fraude déclarative",
    "ILLISIBLE":         "⚫ ILLISIBLES",
}


class Classifier:
    """Regroupe et trie les résultats par catégorie de décision."""

    def classifier(self, resultats: list) -> dict:
        par_categorie = {}
        for r in resultats:
            par_categorie.setdefault(r["decision"], []).append(r)
        return dict(sorted(par_categorie.items(),
                           key=lambda kv: ORDRE_GRAVITE.get(kv[0], 99)))

    def compter(self, resultats: list) -> dict:
        """Retourne les compteurs synthétiques (valides / à vérifier / rejetés)."""
        valides    = [r for r in resultats if r["decision"] == "VALIDE"]
        a_verifier = [r for r in resultats if r["decision"].startswith("A_VERIFIER")]
        rejetes    = [r for r in resultats if r["decision"].startswith("REJETE") or r["decision"] == "ILLISIBLE"]
        return {"valides": len(valides), "a_verifier": len(a_verifier), "rejetes": len(rejetes)}
