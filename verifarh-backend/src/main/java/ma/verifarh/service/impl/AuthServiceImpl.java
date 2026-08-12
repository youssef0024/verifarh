package ma.verifarh.service.impl;

import ma.verifarh.config.JwtProperties;
import ma.verifarh.config.MailProperties;
import ma.verifarh.dto.ForgotPasswordRequestDto;
import ma.verifarh.dto.LoginRequestDto;
import ma.verifarh.dto.LoginResponseDto;
import ma.verifarh.dto.RegisterRequestDto;
import ma.verifarh.dto.ResetPasswordRequestDto;
import ma.verifarh.dto.UserDto;
import ma.verifarh.entity.PasswordResetToken;
import ma.verifarh.entity.RefreshToken;
import ma.verifarh.entity.User;
import ma.verifarh.exception.AuthenticationFailedException;
import ma.verifarh.exception.ConflictException;
import ma.verifarh.repository.PasswordResetTokenRepository;
import ma.verifarh.repository.RefreshTokenRepository;
import ma.verifarh.repository.UserRepository;
import ma.verifarh.service.AuthService;
import ma.verifarh.service.EmailService;
import ma.verifarh.service.JwtService;
import ma.verifarh.service.TokenBlacklistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * Implementation de l'authentification. Toute la logique sensible
 * (verification de mot de passe, emission/rotation de tokens) est
 * concentree ici et nulle part ailleurs dans le projet.
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordResetAttemptRecorder passwordResetAttemptRecorder;
    private final JwtService jwtService;
    private final TokenBlacklistService blacklistService;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final long refreshTokenExpirationDays;
    private final long resetCodeValiditeSecondes;
    private final SecureRandom random = new SecureRandom();

    public AuthServiceImpl(UserRepository userRepository,
                            RefreshTokenRepository refreshTokenRepository,
                            PasswordResetTokenRepository passwordResetTokenRepository,
                            PasswordResetAttemptRecorder passwordResetAttemptRecorder,
                            JwtService jwtService,
                            TokenBlacklistService blacklistService,
                            EmailService emailService,
                            PasswordEncoder passwordEncoder,
                            JwtProperties jwtProperties,
                            MailProperties mailProperties) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordResetAttemptRecorder = passwordResetAttemptRecorder;
        this.jwtService = jwtService;
        this.blacklistService = blacklistService;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenExpirationDays = jwtProperties.refreshTokenExpirationDays();
        this.resetCodeValiditeSecondes = mailProperties.resetPassword().codeValiditeSecondes();
    }

    @Override
    @Transactional
    public ConnexionResultat login(LoginRequestDto dto) {
        User user = userRepository.findByCin(dto.cin())
                .orElseThrow(() -> new AuthenticationFailedException("CIN ou mot de passe incorrect"));

        // BCrypt.matches compare le hash, jamais de comparaison de chaines en
        // clair - meme en cas de faute de frappe d'un seul caractere, le
        // hash resultant est completement different (effet avalanche).
        if (!passwordEncoder.matches(dto.password(), user.getPasswordHash())) {
            throw new AuthenticationFailedException("CIN ou mot de passe incorrect");
        }
        if (!user.isActif()) {
            throw new AuthenticationFailedException("Ce compte a ete desactive");
        }

        String accessToken = jwtService.genererAccessToken(user);
        String refreshTokenBrut = genererRefreshTokenPersiste(user);
        return new ConnexionResultat(new LoginResponseDto(accessToken, UserDto.fromEntity(user)), refreshTokenBrut);
    }

    @Override
    @Transactional
    public InscriptionResultat inscrire(RegisterRequestDto dto) {
        if (userRepository.existsByCin(dto.cin())) {
            throw new ConflictException("Ce numero de CIN est deja enregistre");
        }
        if (userRepository.existsByEmail(dto.email())) {
            throw new ConflictException("Cette adresse email est deja utilisee");
        }

        User user = User.builder()
                .cin(dto.cin())
                .nom(dto.nom())
                .prenom(dto.prenom())
                .email(dto.email())
                .dateNaissance(dto.dateNaissance())
                .passwordHash(passwordEncoder.encode(dto.password()))
                .role(User.Role.CANDIDAT)
                .actif(true)
                .build();
        user = userRepository.save(user);

        String accessToken = jwtService.genererAccessToken(user);
        String refreshTokenBrut = genererRefreshTokenPersiste(user);

        return new InscriptionResultat(
                new LoginResponseDto(accessToken, UserDto.fromEntity(user)), refreshTokenBrut
        );
    }

    @Override
    @Transactional
    public RafraichissementResultat rafraichir(String refreshTokenBrut) {
        if (refreshTokenBrut == null) {
            throw new AuthenticationFailedException("Session expiree, veuillez vous reconnecter");
        }
        String hash = hacher(refreshTokenBrut);
        RefreshToken existant = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new AuthenticationFailedException("Session expiree, veuillez vous reconnecter"));

        if (!existant.estValide()) {
            throw new AuthenticationFailedException("Session expiree, veuillez vous reconnecter");
        }

        // Rotation : l'ancien refresh token est immediatement revoque, un
        // nouveau est emis. Si un refresh token vole est utilise APRES que
        // le legitime proprietaire l'ait deja utilise, cette rotation rend
        // le vol detectable (le token vole devient invalide des le premier usage).
        existant.setRevoked(true);
        refreshTokenRepository.save(existant);

        User user = existant.getUser();
        String nouvelAccessToken = jwtService.genererAccessToken(user);
        String nouveauRefreshTokenBrut = genererRefreshTokenPersiste(user);

        return new RafraichissementResultat(
                new LoginResponseDto(nouvelAccessToken, UserDto.fromEntity(user)), nouveauRefreshTokenBrut
        );
    }

    @Override
    @Transactional
    public void deconnexion(String accessToken, String refreshTokenBrut) {
        if (accessToken != null) {
            long ttl = jwtService.dureeRestanteSecondes(accessToken);
            blacklistService.blacklister(accessToken, ttl);
        }
        if (refreshTokenBrut != null) {
            refreshTokenRepository.findByTokenHash(hacher(refreshTokenBrut))
                    .ifPresent(rt -> {
                        rt.setRevoked(true);
                        refreshTokenRepository.save(rt);
                    });
        }
    }

    @Override
    @Transactional
    public void demanderReinitialisationMotDePasse(ForgotPasswordRequestDto dto) {
        Optional<User> userOpt = userRepository.findByCin(dto.cin());
        if (userOpt.isEmpty()) {
            // Ne jamais reveler si le CIN existe (evite l'enumeration de comptes) -
            // le controller renvoie toujours la meme reponse generique.
            log.debug("Demande de reinitialisation pour un CIN inconnu");
            return;
        }
        User user = userOpt.get();

        // Un seul code actif a la fois : toute demande precedente est invalidee.
        passwordResetTokenRepository.invaliderTousLesCodesActifsDe(user.getId());

        String codeBrut = genererCodeReinitialisation();
        PasswordResetToken token = PasswordResetToken.builder()
                .user(user)
                .tokenHash(hacher(codeBrut))
                .expiresAt(Instant.now().plusSeconds(resetCodeValiditeSecondes))
                .used(false)
                .attemptsFailed(0)
                .build();
        passwordResetTokenRepository.save(token);

        try {
            // Le code est deja persiste a ce stade : un SMTP en panne ne doit
            // ni faire echouer cette requete, ni casser l'invariant anti-
            // enumeration (reponse 204 identique, CIN connu ou non - voir
            // AuthController.forgotPassword).
            emailService.envoyerCodeReinitialisation(user, codeBrut);
        } catch (Exception e) {
            log.warn("Echec de l'envoi du code de reinitialisation pour l'utilisateur {}", user.getId(), e);
        }
    }

    @Override
    @Transactional
    public void reinitialiserMotDePasse(ResetPasswordRequestDto dto) {
        User user = userRepository.findByCin(dto.cin())
                .orElseThrow(() -> new AuthenticationFailedException("Code invalide ou expire"));

        PasswordResetToken token = passwordResetTokenRepository
                .findTopByUserIdAndUsedFalseOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new AuthenticationFailedException("Code invalide ou expire"));

        if (!token.estValide()) {
            throw new AuthenticationFailedException("Code invalide ou expire");
        }

        if (!hacher(dto.code()).equals(token.getTokenHash())) {
            // REQUIRES_NEW (voir PasswordResetAttemptRecorder) : sans ca, le
            // rollback automatique declenche par l'exception ci-dessous
            // annulerait AUSSI cette incrementation, rendant la limite de
            // tentatives inoperante.
            passwordResetAttemptRecorder.enregistrerTentativeEchouee(token.getId());
            throw new AuthenticationFailedException("Code invalide ou expire");
        }

        token.setUsed(true);
        passwordResetTokenRepository.save(token);

        user.setPasswordHash(passwordEncoder.encode(dto.nouveauMotDePasse()));
        userRepository.save(user);

        // Le mot de passe a change : toutes les sessions existantes doivent
        // etre invalidees, sinon un acces deja compromis resterait valide.
        refreshTokenRepository.revoquerTousLesTokensDe(user.getId());
    }

    /** Genere un code numerique a 8 chiffres (zero-padded), cryptographiquement aleatoire. */
    private String genererCodeReinitialisation() {
        int valeur = random.nextInt(100_000_000);
        return String.format("%08d", valeur);
    }

    /** Genere un refresh token opaque aleatoire et persiste uniquement son hash (jamais le token en clair). */
    private String genererRefreshTokenPersiste(User user) {
        byte[] octets = new byte[64];
        random.nextBytes(octets);
        String tokenBrut = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(hacher(tokenBrut))
                .expiresAt(Instant.now().plusSeconds(refreshTokenExpirationDays * 24 * 3600))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshToken);

        return tokenBrut;
    }

    private String hacher(String valeur) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(valeur.getBytes());
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 non disponible sur cette JVM", e);
        }
    }
}
