# =============================================================================
# Dockerfile - VerifaRH Frontend (Next.js)
# Build multi-etapes exploitant next.config.ts "output: standalone" - l'image
# finale ne contient que le strict necessaire pour executer le serveur,
# pas les outils de build ni le node_modules complet.
# =============================================================================

FROM node:22-alpine AS deps
WORKDIR /app
COPY package.json package-lock.json* ./
RUN npm ci

FROM node:22-alpine AS build
WORKDIR /app
COPY --from=deps /app/node_modules ./node_modules
COPY . .
# Variables d'environnement necessaires AU MOMENT DU BUILD (NEXT_PUBLIC_*
# sont figees dans le bundle JavaScript cote client - impossible de les
# changer apres coup sans rebuilder, contrairement aux variables serveur).
ARG NEXT_PUBLIC_API_URL=http://localhost:8080
ARG NEXT_PUBLIC_USE_MOCK_API=false
ENV NEXT_PUBLIC_API_URL=$NEXT_PUBLIC_API_URL
ENV NEXT_PUBLIC_USE_MOCK_API=$NEXT_PUBLIC_USE_MOCK_API
RUN npm run build

FROM node:22-alpine AS runtime
WORKDIR /app

RUN addgroup -S verifarh && adduser -S verifarh -G verifarh
USER verifarh

COPY --from=build --chown=verifarh:verifarh /app/.next/standalone ./
COPY --from=build --chown=verifarh:verifarh /app/.next/static ./.next/static
COPY --from=build --chown=verifarh:verifarh /app/public ./public

EXPOSE 3000
ENV PORT=3000
ENV HOSTNAME="0.0.0.0"
CMD ["node", "server.js"]
