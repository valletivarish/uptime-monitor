package com.varish.uptime.auth;

import com.varish.uptime.auth.AuthDtos.LoginRequest;
import com.varish.uptime.auth.AuthDtos.RegisterRequest;
import com.varish.uptime.auth.AuthDtos.TokenResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class AuthService {

    private final TeamRepository teams;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(TeamRepository teams, UserRepository users, PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.teams = teams;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        Team team = teams.save(new Team(request.teamName().trim(), uniqueSlug(request.teamName())));
        User user = users.save(new User(team, email, passwordEncoder.encode(request.password())));
        return tokenFor(user);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        User user = users.findByEmail(request.email().trim().toLowerCase(Locale.ROOT))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        return tokenFor(user);
    }

    private TokenResponse tokenFor(User user) {
        Team team = user.getTeam();
        return new TokenResponse(jwtService.createToken(user.getId(), team.getId()), team.getName(), team.getSlug());
    }

    // "Acme Inc." -> "acme-inc", then "acme-inc-2", "acme-inc-3"... if taken.
    // Two teams registering the same name at the same moment could still race; the unique
    // constraint on teams.slug catches that and the second request fails.
    String uniqueSlug(String teamName) {
        String base = teamName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (base.isEmpty()) {
            base = "team";
        }
        String slug = base;
        for (int i = 2; teams.existsBySlug(slug); i++) {
            slug = base + "-" + i;
        }
        return slug;
    }
}
