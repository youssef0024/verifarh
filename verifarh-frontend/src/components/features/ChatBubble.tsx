import type { ChatMessage } from "@/lib/types";

export function ChatBubble({ message }: { message: ChatMessage }) {
  const estCandidat = message.role === "user";
  return (
    <div
      className={`max-w-[80%] rounded-xl px-3.5 py-2.5 text-sm leading-relaxed ${
        estCandidat
          ? "self-end rounded-br-sm bg-[#1d9e75] text-white"
          : "self-start rounded-bl-sm bg-[#16345c] text-[#e8edf5]"
      }`}
    >
      {message.content}
    </div>
  );
}
