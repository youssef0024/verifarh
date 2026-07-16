// src/lib/api/mockData.ts
//
// Données factices réalistes, calquées sur test_documents/tous_dossiers.json
// du microservice Python — pour que le mock reflète des cas métier réels,
// pas des valeurs inventées au hasard.

import type { Candidature, Poste } from "@/lib/types";

export const mockPostes: Poste[] = [
  {
    id: "poste-1",
    titre: "Ingénieur Développement IT",
    niveauRequis: "BAC+5",
    specialitesAcceptees: ["informatique"],
    dateLimite: "2026-07-30T23:59:59Z",
    actif: true,
  },
  {
    id: "poste-2",
    titre: "Analyste financier",
    niveauRequis: "BAC+5",
    specialitesAcceptees: ["finance"],
    dateLimite: "2026-06-01T23:59:59Z",
    actif: false,
  },
];

export const mockCandidatures: Candidature[] = [
  {
    id: "cand-1",
    candidat: { id: "user-1", cin: "BK449213", nom: "EL AMRANI", prenom: "Yasmine", email: "yasmine@candidat.ma", role: "CANDIDAT" },
    poste: mockPostes[0],
    statut: "VALIDE",
    scoreGlobal: 1,
    justification: "Dossier conforme sur les 3 axes",
    justificationLlm:
      "Décision valide pour Mme Yasmine El Amrani car le dossier est conforme sur les 3 axes.",
    details: {
      axe_identite: { score: 1, ecarts: [] },
      axe_conformite: { score: 1, conforme: true, raisons: [] },
      axe_declaratif: { score: 1, raisons: [] },
    },
    dureeSec: 16.2,
    createdAt: "2026-07-12T09:00:00Z",
    traiteAt: "2026-07-12T09:00:16Z",
    documents: [
      { id: "doc-1", type: "CIN_RECTO", uploadedAt: "2026-07-12T08:58:00Z" },
      { id: "doc-2", type: "CIN_VERSO", uploadedAt: "2026-07-12T08:58:10Z" },
      { id: "doc-3", type: "DIPLOME", uploadedAt: "2026-07-12T08:58:20Z" },
      { id: "doc-4", type: "CV", uploadedAt: "2026-07-12T08:58:30Z" },
    ],
  },
  {
    id: "cand-2",
    candidat: { id: "user-2", cin: "AB556234", nom: "HADDAD", prenom: "Youssef", email: "youssef@candidat.ma", role: "CANDIDAT" },
    poste: mockPostes[0],
    statut: "A_VERIFIER_MINEUR",
    scoreGlobal: 0.85,
    justification: "Écart mineur détecté sur l'axe identité",
    justificationLlm:
      "Le prénom saisi sur le CV (Youseff) diffère légèrement de celui de la CIN (Youssef).",
    details: {
      axe_identite: {
        score: 0.7,
        ecarts: [
          { source: "cv", champ: "prenom", cin: "Youssef", valeur: "Youseff", score: 0.7, gravite: "MINEUR" },
        ],
      },
      axe_conformite: { score: 1, conforme: true, raisons: [] },
      axe_declaratif: { score: 1, raisons: [] },
    },
    dureeSec: 14.8,
    createdAt: "2026-07-10T10:00:00Z",
    traiteAt: "2026-07-10T10:00:15Z",
    documents: [
      { id: "doc-5", type: "CIN_RECTO", uploadedAt: "2026-07-10T09:58:00Z" },
      { id: "doc-6", type: "CIN_VERSO", uploadedAt: "2026-07-10T09:58:10Z" },
      { id: "doc-7", type: "DIPLOME", uploadedAt: "2026-07-10T09:58:20Z" },
      { id: "doc-8", type: "CV", uploadedAt: "2026-07-10T09:58:30Z" },
    ],
  },
  {
    id: "cand-3",
    candidat: { id: "user-3", cin: "EE118075", nom: "ALAOUI", prenom: "Hassan", email: "hassan@candidat.ma", role: "CANDIDAT" },
    poste: mockPostes[1],
    statut: "REJETE",
    scoreGlobal: 0.1,
    justification: "Fraude déclarative détectée",
    justificationLlm:
      "Le CV revendique un Master alors que le diplôme réel est une Licence.",
    details: {
      axe_identite: { score: 1, ecarts: [] },
      axe_conformite: { score: 0.5, conforme: false, raisons: ["Niveau insuffisant réel"] },
      axe_declaratif: {
        score: 0,
        raisons: ["Sur-déclaration du niveau de diplôme sur le CV"],
      },
    },
    dureeSec: 15.1,
    createdAt: "2026-07-05T11:00:00Z",
    traiteAt: "2026-07-05T11:00:15Z",
    documents: [
      { id: "doc-9", type: "CIN_RECTO", uploadedAt: "2026-07-05T10:58:00Z" },
      { id: "doc-10", type: "CIN_VERSO", uploadedAt: "2026-07-05T10:58:10Z" },
      { id: "doc-11", type: "DIPLOME", uploadedAt: "2026-07-05T10:58:20Z" },
      { id: "doc-12", type: "CV", uploadedAt: "2026-07-05T10:58:30Z" },
    ],
  },
];
