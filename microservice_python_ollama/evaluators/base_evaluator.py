"""base_evaluator.py — Classe abstraite pour les axes d'évaluation."""

from abc import ABC, abstractmethod


class BaseEvaluator(ABC):
    """
    Contrat commun aux 3 axes d'évaluation (SOLID : Liskov).
    Chaque axe retourne un dict avec au minimum une clé 'score'.
    """

    @abstractmethod
    def evaluer(self, *args, **kwargs) -> dict:
        """Évalue et retourne un dict contenant 'score' et les détails."""
        ...
