import { redirect } from "next/navigation";

// La racine "/" ne sert jamais de contenu elle-meme - elle redirige
// systematiquement vers la connexion. Une amelioration future pourrait
// distinguer selon que l'utilisateur a deja une session active ou non.
export default function HomePage() {
  redirect("/login");
}
