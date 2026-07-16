-- =============================================================================
-- V3__seed_compte_admin.sql - Compte administrateur de demonstration
-- pour tester la Gestion des postes (V2 de l'interface).
-- A SUPPRIMER avant une vraie mise en production, comme V2.
-- =============================================================================

-- Identifiants de connexion : CIN = ADMIN001 / mot de passe = Admin2026!
INSERT INTO users (id, cin, nom, prenom, email, password_hash, role, actif, created_at) VALUES
    ('b22b65c0-6cb7-4f99-8ac0-8d54a9f23ef0', 'ADMIN001', 'Tazi', 'Karim',
     'admin@verifarh.ma', '$2b$12$Y23V4MJ1AbMVfECYXpdDJuACFiozCHFQGhdUyTzLXeeVO7IW.soTe',
     'ADMIN', TRUE, now());
