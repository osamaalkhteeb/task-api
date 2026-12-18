package dev.osama.taskapi.auth;

import java.util.Locale;

import dev.osama.taskapi.user.AppUser;
import dev.osama.taskapi.user.AppUserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AuthService {

	private final AppUserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	/** Compared against when the email is unknown, so login takes the same time either way. */
	private final String dummyHash;

	AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.dummyHash = passwordEncoder.encode("not-a-real-password");
	}

	@Transactional
	TokenResponse register(RegisterRequest request) {
		String email = normalize(request.email());
		if (users.existsByEmail(email)) {
			throw new EmailAlreadyUsedException();
		}
		try {
			AppUser user = users.saveAndFlush(new AppUser(email, passwordEncoder.encode(request.password())));
			return jwtService.issueFor(user);
		}
		catch (DataIntegrityViolationException ex) {
			// Two concurrent sign-ups with the same email: the unique index decides.
			throw new EmailAlreadyUsedException();
		}
	}

	@Transactional(readOnly = true)
	TokenResponse login(LoginRequest request) {
		AppUser user = users.findByEmail(normalize(request.email())).orElse(null);
		String hash = user != null ? user.getPasswordHash() : dummyHash;
		boolean passwordMatches = passwordEncoder.matches(request.password(), hash);
		if (user == null || !passwordMatches) {
			throw new BadCredentialsException("Invalid email or password");
		}
		return jwtService.issueFor(user);
	}

	private static String normalize(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
