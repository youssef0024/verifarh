import Link from "next/link";
import type { Candidature } from "@/lib/types";
import { Card } from "@/components/ui/Card";
import { Badge } from "@/components/ui/Badge";

export function CandidatureCard({ candidature }: { candidature: Candidature }) {
  return (
    <Link href={`/candidatures/${candidature.id}`}>
      <Card className="flex items-center justify-between transition-colors hover:bg-[#1c3f6d]">
        <div>
          <p className="text-sm font-medium text-white">{candidature.poste.titre}</p>
          <p className="text-xs text-[#a9b8cc]">
            Deposee le {new Date(candidature.createdAt).toLocaleDateString("fr-FR")}
          </p>
        </div>
        <Badge statut={candidature.statut} />
      </Card>
    </Link>
  );
}
