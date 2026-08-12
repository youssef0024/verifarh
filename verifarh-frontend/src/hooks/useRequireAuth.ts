"use client";

import { useEffect } from "react";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "@/context/AuthContext";

/**
 * Protege une page cote client : redirige vers /login des qu'on sait avec
 * certitude qu'aucune session n'est active (isLoading termine, user null).
 *
 * Complementaire (pas redondant) avec le mecanisme deja present dans
 * RealApiClient : celui-ci ne reagit qu'APRES l'echec d'un appel API (401 +
 * refresh rate), donc une fois la page deja affichee un court instant. Ce
 * hook coupe court des le premier rendu si l'etat d'auth (deja connu via
 * AuthContext) indique clairement qu'il n'y a personne - jamais de flash de
 * contenu protege.
 *
 * Le chemin courant est transmis en parametre "redirect" pour renvoyer
 * l'utilisateur exactement ou il voulait aller une fois reconnecte.
 */
export function useRequireAuth(): void {
  const { user, isLoading } = useAuth();
  const router = useRouter();
  const pathname = usePathname();

  useEffect(() => {
    if (!isLoading && !user) {
      router.replace(`/login?redirect=${encodeURIComponent(pathname)}`);
    }
  }, [isLoading, user, pathname, router]);
}
