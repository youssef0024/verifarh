// src/lib/api/mockClient.ts
//
// Implémentation factice de ApiClient. Simule volontairement une latence
// réseau réaliste (300-600ms) pour que les états de chargement de l'UI
// soient développés et testés MAINTENANT, pas découverts au moment du
// branchement sur la vraie API (erreur classique : UI qui "flash" sans
// jamais avoir géré d'état intermédiaire).

import type { ApiClient } from "./client";
import { mockCandidatures, mockPostes } from "./mockData";
import type {
  Candidature,
  ChatRequest,
  ChatResponse,
  LoginRequest,
  LoginResponse,
  Poste,
  PosteCreation,
  RegisterRequest,
  Stats,
  TypeDocument,
  User,
} from "@/lib/types";

function delai(ms = 300 + Math.random() * 300): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

// État en mémoire (perdu au rechargement — normal pour un mock de dev)
let candidatures: Candidature[] = [...mockCandidatures];

// Suit l'utilisateur actuellement "connecte" cote mock, pour rattacher une
// candidature nouvellement creee au bon profil (sinon le typage TS exige
// un champ "candidat" qu'on ne saurait pas remplir).
let utilisateurCourant: User = {
  id: "user-1", cin: "BK449213", nom: "EL AMRANI", prenom: "Yasmine",
  email: "yasmine@candidat.ma", role: "CANDIDAT",
};
let postes: Poste[] = [...mockPostes];

// Etat du mock "mot de passe oublie" - un seul code actif a la fois, comme cote backend.
let resetCin: string | null = null;
let resetCode: string | null = null;
let resetExpiresAt = 0;
let resetAttempts = 0;
const RESET_CODE_VALIDITE_MS = 120_000;
const RESET_TENTATIVES_MAX = 5;

// Image de substitution neutre (SVG encode en data URI) - evite d'avoir a
// livrer de vrais fichiers binaires dans le mock, tout en restant affichable
// par un <img>.
const IMAGE_FACTICE =
  "data:image/svg+xml;utf8," +
  encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="300" height="200"><rect width="300" height="200" fill="%2316345c"/><text x="150" y="100" fill="%23a9b8cc" text-anchor="middle" font-family="sans-serif" font-size="14">Document (mock)</text></svg>'
  );

export class MockApiClient implements ApiClient {
  async login({ cin, password }: LoginRequest): Promise<LoginResponse> {
    await delai();

    if (!cin || !password) {
      throw new Error("CIN et mot de passe requis");
    }
    // Mock volontairement permissif : accepte tout couple non vide.
    // Le CIN determine le role simule, pratique pour tester les 3 vues
    // (candidat/agent/admin) sans backend reel.
    const role = cin === "AGENT001" ? "AGENT_RH" : cin === "ADMIN001" ? "ADMIN" : "CANDIDAT";
    utilisateurCourant = { id: "user-1", cin, nom: "El Amrani", prenom: "Yasmine", email: `${cin}@candidat.ma`, role };
    return {
      accessToken: "mock-jwt-token-" + Date.now(),
      user: utilisateurCourant,
    };
  }

  async register(payload: RegisterRequest): Promise<LoginResponse> {
    await delai();
    utilisateurCourant = {
      id: "user-" + Date.now(), cin: payload.cin, nom: payload.nom,
      prenom: payload.prenom, email: payload.email, role: "CANDIDAT",
    };
    return {
      accessToken: "mock-jwt-token-" + Date.now(),
      user: utilisateurCourant,
    };
  }

  async logout(): Promise<void> {
    await delai(150);
  }

  async restaurerSession(): Promise<LoginResponse | null> {
    // Le mock ne persiste aucune session au rechargement (etat en memoire,
    // voir commentaire sur `candidatures` plus haut) - toujours deconnecte.
    await delai(150);
    return null;
  }

  async demanderReinitialisation(cin: string): Promise<void> {
    await delai();
    resetCin = cin;
    resetCode = String(Math.floor(Math.random() * 100_000_000)).padStart(8, "0");
    resetExpiresAt = Date.now() + RESET_CODE_VALIDITE_MS;
    resetAttempts = 0;
    // eslint-disable-next-line no-console
    console.info(`[mock] Code de reinitialisation pour ${cin} : ${resetCode}`);
  }

  async reinitialiserMotDePasse(cin: string, code: string, _nouveauMotDePasse: string): Promise<void> {
    await delai();
    const codeValide =
      resetCin === cin &&
      resetCode !== null &&
      Date.now() < resetExpiresAt &&
      resetAttempts < RESET_TENTATIVES_MAX;

    if (!codeValide || code !== resetCode) {
      resetAttempts += 1;
      throw new Error("Code invalide ou expire");
    }
    resetCode = null;
  }

  async listerPostesOuverts(): Promise<Poste[]> {
    await delai();
    return postes.filter((p) => p.actif);
  }

  async listerTousLesPostes(): Promise<Poste[]> {
    await delai();
    return postes;
  }

  async creerPoste(dto: PosteCreation): Promise<Poste> {
    await delai();
    const nouveau: Poste = { id: "poste-" + Date.now(), ...dto, actif: true };
    postes = [nouveau, ...postes];
    return nouveau;
  }

  async fermerPoste(id: string): Promise<void> {
    await delai();
    const poste = postes.find((p) => p.id === id);
    if (poste) poste.actif = false;
  }

  async listerMesCandidatures(): Promise<Candidature[]> {
    await delai();
    return candidatures;
  }

  async getCandidature(id: string): Promise<Candidature> {
    await delai();
    const c = candidatures.find((c) => c.id === id);
    if (!c) throw new Error(`Candidature ${id} introuvable`);
    return c;
  }

  async creerCandidature(posteId: string): Promise<Candidature> {
    await delai();
    const poste = postes.find((p) => p.id === posteId);
    if (!poste) throw new Error(`Poste ${posteId} introuvable`);

    const nouvelle: Candidature = {
      id: "cand-" + Date.now(),
      candidat: utilisateurCourant,
      poste,
      statut: "EN_ATTENTE",
      scoreGlobal: null,
      justification: null,
      justificationLlm: null,
      details: null,
      dureeSec: null,
      createdAt: new Date().toISOString(),
      traiteAt: null,
      documents: [],
    };
    candidatures = [nouvelle, ...candidatures];
    return nouvelle;
  }

  async uploaderDocument(
    candidatureId: string,
    type: TypeDocument,
    _fichier: File
  ): Promise<void> {
    await delai(500); // upload simulé plus long, réaliste pour un fichier image
    const candidature = candidatures.find((c) => c.id === candidatureId);
    if (!candidature) throw new Error("Candidature introuvable");

    candidature.documents = candidature.documents.filter((d) => d.type !== type);
    candidature.documents.push({
      id: "doc-" + Date.now(),
      type,
      uploadedAt: new Date().toISOString(),
    });

    // Simule le déclenchement automatique du traitement une fois les 4
    // documents présents — exactement la logique attendue côté Spring.
    const typesRequis: TypeDocument[] = ["CIN_RECTO", "CIN_VERSO", "DIPLOME", "CV"];
    const typesPresents = candidature.documents.map((d) => d.type);
    const complet = typesRequis.every((t) => typesPresents.includes(t));

    if (complet && candidature.statut === "EN_ATTENTE") {
      candidature.statut = "EN_TRAITEMENT";
      // Simule le traitement asynchrone FastAPI (16s dans la vraie vie) —
      // ici raccourci pour ne pas bloquer le développement frontend.
      setTimeout(() => {
        candidature.statut = "VALIDE";
        candidature.scoreGlobal = 0.95;
        candidature.traiteAt = new Date().toISOString();
      }, 3000);
    }
  }

  async poserQuestion(
    candidatureId: string,
    { question }: ChatRequest
  ): Promise<ChatResponse> {
    await delai(800); // le LLM répond réellement en plusieurs secondes
    const candidature = candidatures.find((c) => c.id === candidatureId);
    return {
      reponse: candidature
        ? `D'après votre dossier (statut : ${candidature.statut}), voici une réponse simulée à votre question : "${question}". Cette réponse mock sera remplacée par un appel réel à /chat une fois FastAPI branché.`
        : "Dossier introuvable.",
    };
  }

  async getDocumentUrl(_documentId: string): Promise<string> {
    await delai(200);
    return IMAGE_FACTICE;
  }

  async listerCandidaturesParStatut(
    statuts: string[],
    _page: number
  ): Promise<{ contenu: Candidature[]; totalPages: number }> {
    await delai();
    const filtrees = candidatures.filter((c) => statuts.includes(c.statut));
    return { contenu: filtrees, totalPages: 1 };
  }

  async listerToutesCandidatures(_page: number): Promise<{ contenu: Candidature[]; totalPages: number }> {
    await delai();
    return { contenu: candidatures, totalPages: 1 };
  }

  async statistiques(): Promise<Stats> {
    await delai();
    const compte = (s: string) => candidatures.filter((c) => c.statut === s).length;
    return {
      total: candidatures.length,
      enAttente: compte("EN_ATTENTE"),
      enTraitement: compte("EN_TRAITEMENT"),
      valide: compte("VALIDE"),
      aVerifierMineur: compte("A_VERIFIER_MINEUR"),
      aVerifierMajeur: compte("A_VERIFIER_MAJEUR"),
      rejete: compte("REJETE"),
    };
  }

  async validerCandidature(
    id: string,
    decision: "VALIDE" | "REJETE"
  ): Promise<Candidature> {
    await delai();
    const candidature = candidatures.find((c) => c.id === id);
    if (!candidature) throw new Error("Candidature introuvable");
    candidature.statut = decision;
    return candidature;
  }
}
