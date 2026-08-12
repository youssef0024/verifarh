"use client";

import { useState } from "react";
import { useParams } from "next/navigation";
import { apiClient } from "@/lib/api";
import type { ChatMessage } from "@/lib/types";
import { ChatBubble } from "@/components/features/ChatBubble";
import { Button } from "@/components/ui/Button";
import { AppShell } from "@/components/layout/AppShell";
import { useRequireAuth } from "@/hooks/useRequireAuth";

export default function ChatPage() {
  useRequireAuth();
  const { id } = useParams<{ id: string }>();
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [question, setQuestion] = useState("");
  const [envoiEnCours, setEnvoiEnCours] = useState(false);

  async function envoyer(e: React.FormEvent) {
    e.preventDefault();
    if (!question.trim()) return;

    const messageCandidat: ChatMessage = { role: "user", content: question };
    setMessages((m) => [...m, messageCandidat]);
    setQuestion("");
    setEnvoiEnCours(true);

    try {
      const reponse = await apiClient.poserQuestion(id, { question: messageCandidat.content });
      setMessages((m) => [...m, { role: "assistant", content: reponse.reponse }]);
    } catch {
      setMessages((m) => [...m, { role: "assistant", content: "Une erreur est survenue, reessayez." }]);
    } finally {
      setEnvoiEnCours(false);
    }
  }

  return (
    <AppShell>
    <div className="mx-auto flex max-w-2xl flex-col p-6">
      <p className="mb-4 text-sm font-medium text-white">Assistant VerifaRH</p>

      <div className="mb-4 flex flex-1 flex-col gap-3">
        {messages.length === 0 && (
          <p className="text-sm text-[#a9b8cc]">
            Posez une question sur votre dossier - les reponses se basent uniquement sur vos donnees reelles.
          </p>
        )}
        {messages.map((m, i) => (
          <ChatBubble key={i} message={m} />
        ))}
      </div>

      <form onSubmit={envoyer} className="flex gap-2">
        <input
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder="Poser une question sur votre dossier"
          className="flex-1 rounded-lg border border-[#2a4a75] bg-[#16345c] px-3 py-2 text-sm text-white placeholder:text-[#5a6f8c]"
        />
        <Button type="submit" loading={envoiEnCours} className="w-auto px-4">
          Envoyer
        </Button>
      </form>
    </div>
    </AppShell>
  );
}
