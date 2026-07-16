// src/lib/types.ts
//
// Miroir TypeScript des entités JPA et DTOs Spring Boot.
// Toute modification du contrat REST côté Spring doit être reportée ici
// en premier — ce fichier est la source de vérité du contrat côté frontend.

export type Role = "CANDIDAT" | "AGENT_RH" | "ADMIN";

export type StatutCandidature =
  | "EN_ATTENTE"
  | "EN_TRAITEMENT"
  | "VALIDE"
  | "A_VERIFIER_MINEUR"
  | "A_VERIFIER_MAJEUR"
  | "REJETE"
  | "ERREUR";

export type TypeDocument = "CIN_RECTO" | "CIN_VERSO" | "DIPLOME" | "CV";

export interface Poste {
  id: string;
  titre: string;
  niveauRequis: string;
  specialitesAcceptees: string[];
  dateLimite: string | null; // ISO 8601, sérialisé par Jackson côté Spring
  actif: boolean;
}

export interface Document {
  id: string;
  type: TypeDocument;
  uploadedAt: string;
  // Le "chemin" réel n'est JAMAIS exposé au frontend (principe zero-trust) —
  // seule une URL de consultation signée/temporaire l'est, via GET /api/documents/{id}.
}

export interface Ecart {
  source: string;
  champ: string;
  cin: string;
  valeur: string;
  score: number;
  gravite: string;
}

export interface AxeDetail {
  score: number;
  ecarts?: Ecart[];
  raisons?: string[];
  conforme?: boolean;
}

export interface DetailsDecision {
  axe_identite: AxeDetail;
  axe_conformite: AxeDetail;
  axe_declaratif: AxeDetail;
}

export interface Candidature {
  id: string;
  candidat: User;
  poste: Poste;
  statut: StatutCandidature;
  scoreGlobal: number | null;
  justification: string | null;
  justificationLlm: string | null;
  details: DetailsDecision | null;
  dureeSec: number | null;
  createdAt: string;
  traiteAt: string | null;
  documents: Document[];
}

export interface User {
  id: string;
  cin: string;
  nom: string;
  prenom: string;
  email: string;
  role: Role;
}

export interface LoginRequest {
  cin: string;
  password: string;
}

export interface RegisterRequest {
  cin: string;
  nom: string;
  prenom: string;
  email: string;
  dateNaissance: string; // format ISO "AAAA-MM-JJ"
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  user: User;
  // Le refresh token n'apparaît jamais ici : Spring le pose directement
  // en cookie httpOnly, invisible pour le JavaScript frontend (protection XSS).
}

export interface PosteCreation {
  titre: string;
  niveauRequis: string;
  specialitesAcceptees: string[];
  dateLimite: string | null;
}

export interface Stats {
  total: number;
  enAttente: number;
  enTraitement: number;
  valide: number;
  aVerifierMineur: number;
  aVerifierMajeur: number;
  rejete: number;
}

export interface ChatMessage {
  role: "user" | "assistant";
  content: string;
}

export interface ChatRequest {
  question: string;
}

export interface ChatResponse {
  reponse: string;
}
