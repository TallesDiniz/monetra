package com.financas.user;

import com.financas.account.Account;
import com.financas.account.AccountRepository;
import com.financas.category.Category;
import com.financas.category.CategoryRepository;
import com.financas.category.CategoryType;
import com.financas.exception.BusinessException;
import com.financas.exception.ConflictException;
import com.financas.exception.UnauthorizedException;
import com.financas.security.JwtService;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String DEFAULT_ACCOUNT_NAME = "Carteira";

    private static final List<String> DEFAULT_EXPENSE_CATEGORIES = List.of(
            "Alimentação",
            "Transporte",
            "Moradia",
            "Saúde",
            "Lazer",
            "Educação",
            "Outros"
    );

    private static final List<String> DEFAULT_INCOME_CATEGORIES = List.of(
            "Salário",
            "Renda Extra",
            "Outros"
    );

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;

    public AuthService(
            UserRepository userRepository,
            AccountRepository accountRepository,
            CategoryRepository categoryRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            Clock clock) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("Já existe uma conta cadastrada com este e-mail.");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        String passwordHash = passwordEncoder.encode(request.password());
        User user = userRepository.save(new User(
                request.name().trim(),
                normalizedEmail,
                passwordHash,
                now
        ));

        createDefaultAccount(user.getId(), now);
        createDefaultCategories(user.getId(), now);

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("E-mail ou senha inválidos."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("E-mail ou senha inválidos.");
        }

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Autenticação obrigatória ou token inválido."));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("A senha atual informada está incorreta.");
        }

        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessException("A nova senha deve ser diferente da senha atual.");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.incrementTokenVersion(now);
        userRepository.save(user);

        return buildAuthResponse(user);
    }

    private void createDefaultAccount(Long userId, OffsetDateTime now) {
        Account defaultAccount = new Account(userId, DEFAULT_ACCOUNT_NAME, 0L, now);
        accountRepository.save(defaultAccount);
    }

    private void createDefaultCategories(Long userId, OffsetDateTime now) {
        List<Category> categories = new ArrayList<>();
        for (String name : DEFAULT_EXPENSE_CATEGORIES) {
            categories.add(new Category(userId, name, CategoryType.EXPENSE, now));
        }
        for (String name : DEFAULT_INCOME_CATEGORIES) {
            categories.add(new Category(userId, name, CategoryType.INCOME, now));
        }
        categoryRepository.saveAll(categories);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(user);
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                UserResponse.from(user)
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
