package ma.verifarh.service.impl;

import ma.verifarh.config.JwtProperties;
import ma.verifarh.dto.LoginRequestDto;
import ma.verifarh.dto.LoginResponseDto;
import ma.verifarh.dto.RegisterRequestDto;
import ma.verifarh.dto.UserDto;
import ma.verifarh.entity.RefreshToken;
import ma.verifarh.entity.User;
import ma.verifarh.exception.AuthenticationFailedException;
import ma.verifarh.exception.ConflictException;
import ma.verifarh.repository.RefreshTokenRepository;
import ma.verifarh.repository.UserRepository;
import ma.verifarh.service.AuthService;
import ma.verifarh.service.JwtService;
import ma.verifarh.service.TokenBlacklistService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

/**
 * Implementation de l'authentification. Toute la logique sensible
 * (verification de mot de passe, emission/rotation de tokens) est
 * concentree ici et nulle part ailleurs dans le projet.
 */
@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final TokenBlacklistService blacklistService;
    private final PasswordEncoder passwordEncoder;
    private final long refreshTokenExpirationDays;
    private final SecureRandom random = new SecureRandom();

    public AuthServiceImpl(UserRepository userRepository,
                            RefreshTokenRepository refreshTokenRepository,
                            JwtService jwtService,
                            TokenBlacklistService blacklistService,
                            PasswordEncoder passwordEncoder,
                            JwtProperties jwtProperties) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.blacklistService = blacklistService;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenExpirationDays = jwtProperties.refreshTokenExpirationDays();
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
