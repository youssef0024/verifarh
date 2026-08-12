// src/lib/api/realClient.ts
//
// Vraie implementation de ApiClient - parle au backend Spring Boot par de
// vrais appels fetch(). C'est le SEUL fichier qui sait que Spring Boot
// existe ; tout le reste de l'application ne connait que l'interface
// ApiClient (voir client.ts).
//
// GESTION DU REFRESH TOKEN : le refresh token vit dans un cookie httpOnly
// pose par Spring - ce fichier ne le voit JAMAIS (protection XSS). Le
// navigateur l'envoie automatiquement grace a `credentials: "include"`.
// Quand une requete echoue en 401 (access token expire), on tente UNE FOIS
// un refresh automatique puis on rejoue la requete d'origine - transparent
// pour le composant appelant.

import type { ApiClient } from "./client";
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

export class RealApiClient implements ApiClient {
  private baseUrl: string;
  private accessToken: string | null = null;
  private rafraichissementEnCours: Promise<void> | null = null;

  constructor(baseUrl: string) {
    this.baseUrl = baseUrl;
  }

  /** Appele par AuthContext apres un login/refresh reussi, pour que les appels suivants soient authentifies. */
  setAccessToken(token: string | null): void {
    this.accessToken = token;
  }

  private async fetchAvecRefresh(
    chemin: string,
    options: RequestInit = {},
    dejaReessaye = false
  ): Promise<Response> {
    const headers: HeadersInit = { ...(options.headers ?? {}) };
    if (this.accessToken) {
      (headers as Record<string, string>)["Authorization"] = `Bearer ${this.accessToken}`;
    }
    if (!(options.body instanceof FormData) && options.body) {
      (headers as Record<string, string>)["Content-Type"] = "application/json";
    }

    const reponse = await fetch(`${this.baseUrl}${chemin}`, {
      ...options,
      headers,
      credentials: "include",
    });

    if (reponse.status === 401 && !dejaReessaye && chemin !== "/api/auth/refresh") {
      await this.rafraichirToken();
      return this.fetchAvecRefresh(chemin, options, true);
    }
    return reponse;
  }

  private async requete<T>(chemin: string, options: RequestInit = {}): Promise<T> {
    const reponse = await this.fetchAvecRefresh(chemin, options);

    if (!reponse.ok) {
      const corps = await reponse.json().catch(() => ({ message: reponse.statusText }));
      throw new Error(corps.message ?? `Erreur HTTP ${reponse.status}`);
    }

    if (reponse.status === 204 || reponse.status === 202) {
      return undefined as T;
    }
    return reponse.json();
  }

  /** Mutualise les tentatives de refresh concurrentes - evite d'appeler /refresh plusieurs fois en parallele. */
  private async rafraichirToken(): Promise<void> {
    if (!this.rafraichissementEnCours) {
      this.rafraichissementEnCours = (async () => {
        const reponse = await fetch(`${this.baseUrl}/api/auth/refresh`, {
          method: "POST",
          credentials: "include",
        });
        if (!reponse.ok) {
          this.accessToken = null;
          // Session irrecuperable en cours d'utilisation (refresh token
          // expire/revoque) - sans redirection ici, chaque page qui ne
          // catch pas cette erreur reste bloquee indefiniment sur son etat
          // "Chargement..." (aucune ne gere ce cas individuellement).
          if (typeof window !== "undefined") {
            window.location.href = "/login";
          }
          throw new Error("Session expiree");
        }
        const data: LoginResponse = await reponse.json();
        this.accessToken = data.accessToken;
      })().finally(() => {
        this.rafraichissementEnCours = null;
      });
    }
    return this.rafraichissementEnCours;
  }

  async login(payload: LoginRequest): Promise<LoginResponse> {
    const reponse = await this.requete<LoginResponse>("/api/auth/login", {
      method: "POST",
      body: JSON.stringify(payload),
    });
    this.accessToken = reponse.accessToken;
    return reponse;
  }

  async register(payload: RegisterRequest): Promise<LoginResponse> {
    const reponse = await this.requete<LoginResponse>("/api/auth/register", {
      method: "POST",
      body: JSON.stringify(payload),
    });
    this.accessToken = reponse.accessToken;
    return reponse;
  }

  async logout(): Promise<void> {
    await this.requete<void>("/api/auth/logout", { method: "POST" });
    this.accessToken = null;
  }

  async restaurerSession(): Promise<LoginResponse | null> {
    const reponse = await fetch(`${this.baseUrl}/api/auth/refresh`, {
      method: "POST",
      credentials: "include",
    });
    if (!reponse.ok) {
      return null;
    }
    const data: LoginResponse = await reponse.json();
    this.accessToken = data.accessToken;
    return data;
  }

  async demanderReinitialisation(cin: string): Promise<void> {
    await this.requete<void>("/api/auth/forgot-password", {
      method: "POST",
      body: JSON.stringify({ cin }),
    });
  }

  async reinitialiserMotDePasse(cin: string, code: string, nouveauMotDePasse: string): Promise<void> {
    await this.requete<void>("/api/auth/reset-password", {
      method: "POST",
      body: JSON.stringify({ cin, code, nouveauMotDePasse }),
    });
  }

  async listerPostesOuverts(): Promise<Poste[]> {
    return this.requete<Poste[]>("/api/postes");
  }

  async listerTousLesPostes(): Promise<Poste[]> {
    return this.requete<Poste[]>("/api/postes/tous");
  }

  async creerPoste(dto: PosteCreation): Promise<Poste> {
    return this.requete<Poste>("/api/postes", {
      method: "POST",
      body: JSON.stringify(dto),
    });
  }

  async fermerPoste(id: string): Promise<void> {
    await this.requete<void>(`/api/postes/${id}/fermer`, { method: "PATCH" });
  }

  async listerMesCandidatures(): Promise<Candidature[]> {
    return this.requete<Candidature[]>("/api/candidatures/mes-candidatures");
  }

  async getCandidature(id: string): Promise<Candidature> {
    return this.requete<Candidature>(`/api/candidatures/${id}`);
  }

  async creerCandidature(posteId: string): Promise<Candidature> {
    return this.requete<Candidature>("/api/candidatures", {
      method: "POST",
      body: JSON.stringify({ posteId }),
    });
  }

  async uploaderDocument(candidatureId: string, type: TypeDocument, fichier: File): Promise<void> {
    const formData = new FormData();
    formData.append("fichier", fichier);
    await this.requete<void>(`/api/candidatures/${candidatureId}/documents?type=${type}`, {
      method: "POST",
      body: formData,
    });
  }

  async getDocumentUrl(documentId: string): Promise<string> {
    // Les images sont protegees par JWT - impossible d'utiliser <img src="...">
    // directement (le navigateur n'ajoute pas le header Authorization sur les
    // requetes d'image). On recupere le blob nous-memes puis on cree une URL
    // objet locale que <img> peut afficher normalement.
    const reponse = await this.fetchAvecRefresh(`/api/documents/${documentId}`);
    if (!reponse.ok) {
      throw new Error("Impossible de charger le document");
    }
    const blob = await reponse.blob();
    return URL.createObjectURL(blob);
  }

  async poserQuestion(candidatureId: string, payload: ChatRequest): Promise<ChatResponse> {
    return this.requete<ChatResponse>(`/api/candidatures/${candidatureId}/chat`, {
      method: "POST",
      body: JSON.stringify(payload),
    });
  }

  async listerCandidaturesParStatut(
    statuts: string[],
    page: number
  ): Promise<{ contenu: Candidature[]; totalPages: number }> {
    return this.requete(`/api/candidatures/statuts/${statuts.join(",")}?page=${page}`);
  }

  async listerToutesCandidatures(page: number): Promise<{ contenu: Candidature[]; totalPages: number }> {
    return this.requete(`/api/candidatures/toutes?page=${page}`);
  }

  async statistiques(): Promise<Stats> {
    return this.requete<Stats>("/api/candidatures/statistiques");
  }

  async validerCandidature(id: string, decision: "VALIDE" | "REJETE"): Promise<Candidature> {
    return this.requete<Candidature>(`/api/candidatures/${id}/validation`, {
      method: "PATCH",
      body: JSON.stringify({ decision }),
    });
  }
}
