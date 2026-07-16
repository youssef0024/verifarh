"""
context_builder.py — Transforme un dossier traité en contexte lisible pour le LLM.

Le chatbot ne doit JAMAIS inventer de données. Ce module formate les
informations réelles du dossier (décision, axes, champs extraits) en un
bloc de texte que le LLM utilisera comme unique source de vérité.
"""

from typing import Optional


class ContextBuilder:
    """Construit le contexte factuel d'un dossier pour le prompt du chatbot."""

    def construire(self, dossier: dict) -> str:
        """
        dossier : le dict retourné par DossierProcessor.traiter()
                  (ou rechargé depuis la base par Spring)
        """
        dossier = dossier or {}
        lignes = []

        # ── Identité du dossier ──────────────────────────────────────────────
        lignes.append("=== DOSSIER DU CANDIDAT ===")
        lignes.append(f"Numéro de dossier : {dossier.get('id', 'inconnu')}")

        poste = dossier.get("poste") or {}
        if poste:
            lignes.append(f"Poste visé        : {poste.get('titre', 'non précisé')}")
            lignes.append(f"Niveau requis     : {poste.get('niveau_requis', 'non précisé')}")
            specs = poste.get("specialites_acceptees") or []
            if specs:
                lignes.append(f"Spécialités acceptées : {', '.join(specs)}")

        # ── Décision ─────────────────────────────────────────────────────────
        lignes.append("")
        lignes.append("=== DÉCISION DU SYSTÈME ===")
        lignes.append(f"Statut       : {dossier.get('decision', 'inconnu')}")
        lignes.append(f"Score global : {dossier.get('score_global', 0)} sur 1.0")
        lignes.append(f"Justification: {dossier.get('justification', 'aucune')}")

        # ── Détail des 3 axes ────────────────────────────────────────────────
        details = dossier.get("details") or {}
        if details:
            lignes.append("")
            lignes.append("=== DÉTAIL DE L'ANALYSE (3 axes) ===")
            lignes.extend(self._formater_axe_identite(details.get("axe_identite")))
            lignes.extend(self._formater_axe_conformite(details.get("axe_conformite")))
            lignes.extend(self._formater_axe_declaratif(details.get("axe_declaratif")))

        # ── Documents analysés ───────────────────────────────────────────────
        champs = dossier.get("champs_extraits") or {}
        if champs:
            lignes.append("")
            lignes.append("=== DOCUMENTS ANALYSÉS ===")
            lignes.extend(self._formater_documents(champs))

        return "\n".join(lignes)

    # ── Formatage des axes ───────────────────────────────────────────────────

    @staticmethod
    def _formater_axe_identite(axe: Optional[dict]) -> list:
        if not axe:
            return []
        out = [f"\nAXE 1 — Cohérence d'identité (poids 35%) : score {axe.get('score', 0)}"]
        ecarts = axe.get("ecarts") or []
        if not ecarts:
            out.append("  Aucun écart détecté : l'identité est cohérente sur tous les documents.")
        else:
            for e in ecarts:
                out.append(
                    f"  - Champ '{e.get('champ')}' : sur la CIN il est écrit "
                    f"'{e.get('cin')}', mais sur le {e.get('source')} il est écrit "
                    f"'{e.get('valeur')}'. Gravité : {e.get('gravite')}."
                )
        return out

    @staticmethod
    def _formater_axe_conformite(axe: Optional[dict]) -> list:
        if not axe:
            return []
        conforme = axe.get("conforme")
        out = [f"\nAXE 2 — Conformité au poste (poids 45%, ÉLIMINATOIRE) : "
               f"{'CONFORME' if conforme else 'NON CONFORME'}"]
        raisons = axe.get("raisons") or []
        if conforme:
            out.append("  Le diplôme satisfait le niveau et la spécialité exigés par le poste.")
        else:
            for r in raisons:
                out.append(f"  - {r}")
        return out

    @staticmethod
    def _formater_axe_declaratif(axe: Optional[dict]) -> list:
        if not axe:
            return []
        score = axe.get("score", 1.0)
        out = [f"\nAXE 3 — Cohérence déclarative (poids 20%) : score {score}"]
        raisons = axe.get("raisons") or []
        if not raisons:
            out.append("  Le niveau déclaré dans le CV correspond au diplôme réel. Aucune fraude détectée.")
        else:
            for r in raisons:
                out.append(f"  - {r}")
        return out

    # ── Formatage des documents ──────────────────────────────────────────────

    @staticmethod
    def _formater_documents(champs: dict) -> list:
        out = []

        cin = champs.get("cin") or {}
        if cin:
            out.append("CIN (carte d'identité) :")
            out.append(f"  Nom     : {cin.get('nom')}")
            out.append(f"  Prénom  : {cin.get('prenom')}")
            out.append(f"  Numéro  : {cin.get('cin')}")
            out.append(f"  Né(e) le: {cin.get('date_naissance')}")

        dip = champs.get("diplome") or {}
        if dip:
            out.append("\nDiplôme déposé :")
            out.append(f"  Niveau        : {dip.get('niveau')}")
            out.append(f"  Spécialité    : {dip.get('specialite')}")
            out.append(f"  Établissement : {dip.get('etablissement')}")
            out.append(f"  Année         : {dip.get('annee')}")
            if dip.get("mention"):
                out.append(f"  Mention       : {dip.get('mention')}")

        cv = champs.get("cv") or {}
        if cv:
            out.append("\nCV déposé (ce que le candidat déclare) :")
            out.append(f"  Niveau déclaré     : {cv.get('niveau_declare')}")
            out.append(f"  Spécialité déclarée: {cv.get('specialite_declaree')}")
            out.append(f"  Établissement      : {cv.get('etablissement_declare')}")
            if cv.get("experience_annees") is not None:
                out.append(f"  Expérience         : {cv.get('experience_annees')} an(s)")

        return out
