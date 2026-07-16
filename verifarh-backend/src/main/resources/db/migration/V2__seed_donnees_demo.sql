-- =============================================================================
-- V2__seed_donnees_demo.sql - Donnees de demonstration pour tester le
-- projet de bout en bout immediatement apres le premier lancement.
--
-- A SUPPRIMER (ou remplacer par une vraie procedure d'administration) avant
-- une mise en production reelle - ce fichier existe uniquement pour valider
-- que toute la chaine fonctionne avec un vrai poste et de vrais comptes.
-- =============================================================================

-- Un poste ouvert, avec les memes criteres que les dossiers de test DOS-1..6
-- du microservice Python (BAC+5, informatique) - permet de reutiliser tels
-- quels les documents deja generes dans test_documents/.
INSERT INTO postes (id, titre, niveau_requis, actif, created_at) VALUES
    ('47b7e99c-4435-404f-8161-c75464683afe', 'Ingenieur Developpement IT', 'BAC+5', TRUE, now());

INSERT INTO poste_specialites (poste_id, specialite) VALUES
    ('47b7e99c-4435-404f-8161-c75464683afe', 'informatique');

-- Compte AGENT RH de demonstration.
-- Identifiants de connexion : CIN = AGENT001 / mot de passe = AgentRH2026!
INSERT INTO users (id, cin, nom, prenom, email, password_hash, role, actif, created_at) VALUES
    ('080dc655-6fd2-4e3e-a8d5-0a626bb1c9b8', 'AGENT001', 'Bennani', 'Salma',
     'agent@verifarh.ma', '$2b$12$A.tmxGfWLC09o2hZK52aVOu.4PdcN47rzPCR1gnrCFbxOR/XQkUIS',
     'AGENT_RH', TRUE, now());

-- Compte CANDIDAT de demonstration - CIN identique a DOS-1 (Yasmine El Amrani)
-- du microservice Python, pour reutiliser directement ses documents de test.
-- Identifiants de connexion : CIN = BK449213 / mot de passe = Candidat2026!
INSERT INTO users (id, cin, nom, prenom, email, password_hash, role, actif, created_at) VALUES
    ('5cfc6856-880a-48ca-ad61-a294ccbeb38e', 'BK449213', 'EL AMRANI', 'Yasmine',
     'yasmine@candidat.ma', '$2b$12$fQcdwPv2UtUVxRf9H4eNV.GX78CNE0LGzsqn3gFy3dKMeecDCfGeC',
     'CANDIDAT', TRUE, now());
