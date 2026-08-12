// src/lib/api/client.ts
//
// Contrat d'accès à l'API VerifaRH. Toute la UI dépend de CETTE interface,
// jamais d'une implémentation concrète (Dependency Inversion — le "D" de SOLID).
//
// Aujourd'hui : implémentée par MockApiClient (données en mémoire).
// Demain : implémentée par RealApiClient (vrais appels fetch vers Spring Boot).
// Le composant React qui utilise apiClient.login(...) ne saura jamais lequel
// des deux répond réellement.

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
} from "@/lib/types";

export interface ApiClient {
  // --- Auth ---
  login(payload: LoginRequest): Promise<LoginResponse>;
  register(payload: RegisterRequest): Promise<LoginResponse>;
  logout(): Promise<void>;
  /** Tente de restaurer la session via le refresh token en cookie (rechargement de page). Null si aucune session valide. */
  restaurerSession(): Promise<LoginResponse | null>;
  /** Declenche l'envoi du code de reinitialisation par email (reponse identique que le CIN existe ou non). */
  demanderReinitialisation(cin: string): Promise<void>;
  /** Verifie le code recu par email et remplace le mot de passe. */
  reinitialiserMotDePasse(cin: string, code: string, nouveauMotDePasse: string): Promise<void>;

  // --- Postes (front office) ---
  listerPostesOuverts(): Promise<Poste[]>;

  // --- Postes (admin) ---
  listerTousLesPostes(): Promise<Poste[]>;
  creerPoste(dto: PosteCreation): Promise<Poste>;
  fermerPoste(id: string): Promise<void>;

  // --- Candidatures (front office) ---
  listerMesCandidatures(): Promise<Candidature[]>;
  getCandidature(id: string): Promise<Candidature>;
  creerCandidature(posteId: string): Promise<Candidature>;
  uploaderDocument(
    candidatureId: string,
    type: TypeDocument,
    fichier: File
  ): Promise<void>;

  /** Recupere l'image d'un document et retourne une URL objet affichable (<img src=...>). */
  getDocumentUrl(documentId: string): Promise<string>;

  // --- Chat ---
  poserQuestion(
    candidatureId: string,
    payload: ChatRequest
  ): Promise<ChatResponse>;

  // --- Back office (agent) ---
  listerCandidaturesParStatut(
    statuts: string[],
    page: number
  ): Promise<{ contenu: Candidature[]; totalPages: number }>;
  listerToutesCandidatures(
    page: number
  ): Promise<{ contenu: Candidature[]; totalPages: number }>;
  statistiques(): Promise<Stats>;
  validerCandidature(
    id: string,
    decision: "VALIDE" | "REJETE"
  ): Promise<Candidature>;
}
