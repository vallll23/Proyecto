package cl.duoc.psicoevalua.identity.service;

import cl.duoc.psicoevalua.identity.api.dto.AuthResponse;
import cl.duoc.psicoevalua.identity.api.dto.LoginRequest;
import cl.duoc.psicoevalua.identity.api.dto.ProfileResponse;
import cl.duoc.psicoevalua.identity.api.dto.RegisterStudentRequest;
import cl.duoc.psicoevalua.identity.domain.UserAccount;
import cl.duoc.psicoevalua.identity.domain.UserRole;
import cl.duoc.psicoevalua.identity.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.List;

@Service
public class AuthService {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final Duration tokenLifetime;

    public AuthService(
            UserAccountRepository users,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.jwt.expiration}") Duration tokenLifetime) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.tokenLifetime = tokenLifetime;
    }

    @Transactional
    public ProfileResponse registerStudent(RegisterStudentRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }

        UserAccount user = new UserAccount(
                request.name().trim(),
                email,
                passwordEncoder.encode(request.password()),
                UserRole.STUDENT);
        try {
            return toProfile(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException exception) {
            throw new EmailAlreadyRegisteredException();
        }
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserAccount user = users.findByEmail(normalizeEmail(request.email()))
                .filter(account -> passwordEncoder.matches(request.password(), account.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return issueToken(user);
    }

    @Transactional(readOnly = true)
    public ProfileResponse profile(long userId) {
        UserAccount user = users.findById(userId)
                .orElseThrow(InvalidCredentialsException::new);
        return toProfile(user);
    }

    @Transactional(readOnly = true)
    public List<ProfileResponse> students() {
        return users.findAll().stream()
                .filter(user -> user.getRole() == UserRole.STUDENT)
                .map(this::toProfile)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProfileResponse student(long id) {
        UserAccount user = users.findById(id)
                .filter(account -> account.getRole() == UserRole.STUDENT)
                .orElseThrow(() -> new StudentNotFoundException());
        return toProfile(user);
    }

    private AuthResponse issueToken(UserAccount user) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(tokenLifetime);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(user.getId().toString())
                .claim("role", user.getRole().name())
                .claim("email", user.getEmail())
                .claim("name", user.getName())
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new AuthResponse(token, "Bearer", expiresAt, toProfile(user));
    }

    private ProfileResponse toProfile(UserAccount user) {
        return new ProfileResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
