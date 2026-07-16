"use client";

// src/context/AuthContext.tsx
//
// Etat d'authentification global. Centralise "qui est connecte" pour eviter
// de faire remonter cette info manuellement a travers chaque composant
// (prop drilling) - n'importe quelle page appelle simplement useAuth().

import { createContext, useContext, useState, useEffect, type ReactNode } from "react";
import { apiClient, definirAccessToken } from "@/lib/api";
import type { User } from "@/lib/types";

interface AuthContextValue {
  user: User | null;
  isLoading: boolean;
  login: (cin: string, password: string) => Promise<User>;
  register: (cin: string, nom: string, prenom: string, email: string, dateNaissance: string, password: string) => Promise<User>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  // isLoading demarre a true : au premier rendu, on ne sait pas encore si
  // une session existe deja (refresh token en cookie) - evite un flash
  // "non connecte" avant la verification.
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    // Tente une reconnexion silencieuse au chargement de l'app via le
    // cookie refresh_token deja pose (persistance de session au rechargement
    // de page). Si ca echoue, l'utilisateur est simplement considere deconnecte.
    apiClient
      .restaurerSession()
      .then((reponse) => {
        if (reponse) {
          definirAccessToken(reponse.accessToken);
          setUser(reponse.user);
        }
      })
      .catch(() => {})
      .finally(() => setIsLoading(false));
  }, []);

  async function login(cin: string, password: string) {
    const reponse = await apiClient.login({ cin, password });
    definirAccessToken(reponse.accessToken);
    setUser(reponse.user);
    return reponse.user;
  }

  async function register(cin: string, nom: string, prenom: string, email: string, dateNaissance: string, password: string) {
    const reponse = await apiClient.register({ cin, nom, prenom, email, dateNaissance, password });
    definirAccessToken(reponse.accessToken);
    setUser(reponse.user);
    return reponse.user;
  }

  async function logout() {
    await apiClient.logout();
    definirAccessToken(null);
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, isLoading, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

/** Hook d'acces a l'authentification - a utiliser dans n'importe quel composant client. */
export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth() doit etre utilise a l'interieur d'un <AuthProvider>");
  }
  return context;
}
