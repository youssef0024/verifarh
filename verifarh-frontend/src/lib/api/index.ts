// src/lib/api/index.ts
//
// SEUL point de bascule entre le mock et la vraie API. Le choix se fait
// via une variable d'environnement plutot qu'en dur - permet de tester en
// mock localement (npm run dev sans backend) tout en utilisant la vraie
// API en developpement Docker complet ou en production, sans toucher au code.

import { MockApiClient } from "./mockClient";
import { RealApiClient } from "./realClient";
import type { ApiClient } from "./client";

const UTILISER_MOCK = process.env.NEXT_PUBLIC_USE_MOCK_API === "true";
const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

export const apiClient: ApiClient = UTILISER_MOCK
  ? new MockApiClient()
  : new RealApiClient(API_BASE_URL);

// Expose le setter de token uniquement quand on utilise la vraie API -
// AuthContext l'appelle apres chaque login/refresh reussi.
export function definirAccessToken(token: string | null): void {
  if (apiClient instanceof RealApiClient) {
    apiClient.setAccessToken(token);
  }
}
