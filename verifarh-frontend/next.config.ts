import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // "standalone" produit un dossier .next/standalone autonome (avec son
  // propre node_modules minimal) - permet une image Docker finale bien
  // plus legere qu'en copiant tout node_modules.
  output: "standalone",
};

export default nextConfig;
