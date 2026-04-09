package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Role;
import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Repository.RoleRepository;
import com.example.DACKJ2EE.Repository.UserRepository;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final com.example.DACKJ2EE.Repository.ProductRepository productRepository;

    @org.springframework.beans.factory.annotation.Value("${app.admin1.username:admin}")
    private String adminUsername;

    @org.springframework.beans.factory.annotation.Value("${app.admin1.password:admin123}")
    private String adminPassword;

    @org.springframework.beans.factory.annotation.Value("${app.admin2.username:admin2}")
    private String admin2Username;

    @org.springframework.beans.factory.annotation.Value("${app.admin2.password:admin123}")
    private String admin2Password;

    public UserService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder, com.example.DACKJ2EE.Repository.ProductRepository productRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.productRepository = productRepository;
    }

    @PostConstruct
    public void init() {
        try {
            Role userRole = ensureRole("USER");
            Role adminRole = ensureRole("ADMIN");

            ensureAdminAccount(adminUsername, adminPassword, adminUsername + "@example.com", "0123456789", adminRole, userRole);
            ensureAdminAccount(admin2Username, admin2Password, admin2Username + "@example.com", "0987654322", adminRole, userRole);

            if (userRepository.findByUsername("user").isEmpty() && userRepository.findByEmail("user@example.com").isEmpty()) {
                User user = new User();
                user.setUsername("user");
                user.setPassword(passwordEncoder.encode("user123"));
                user.setEmail("user@example.com");
                user.setPhone("0987654321");
                Set<Role> roles = new HashSet<>();
                roles.add(userRole);
                user.setRoles(roles);
                userRepository.save(user);
                log.info("Default user created: user/user123");
            }

            // Ensure loyalty fields are always initialized for legacy users.
            userRepository.findAll().forEach(existingUser -> {
                boolean changed = false;
                if (existingUser.getMemberTier() == null) {
                    existingUser.setMemberTier(com.example.DACKJ2EE.Model.MemberTier.BRONZE);
                    changed = true;
                }
                if (existingUser.getLoyaltyPoints() < 0) {
                    existingUser.setLoyaltyPoints(0);
                    changed = true;
                }
                if (existingUser.getLoyaltyLifetimePoints() < 0) {
                    existingUser.setLoyaltyLifetimePoints(0);
                    changed = true;
                }
                if (changed) {
                    userRepository.save(existingUser);
                }
            });
        } catch (Exception e) {
            log.error("Error during initialization: ", e);
        }
    }

    public void save(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        Set<Role> roles = new HashSet<>();
        // Default role is USER for registration
        Role userRole = roleRepository.findByName("USER").orElseThrow(() -> new RuntimeException("Error: Role 'USER' is not found."));
        roles.add(userRole);

        user.setRoles(roles);
        userRepository.save(user);
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User Not Found with username: " + username));

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword())
                .disabled(!user.isEnabled()) // Check if enabled
                .roles(user.getRoles().stream().map(Role::getName).toArray(String[]::new))
                .build();
    }

    @org.springframework.transaction.annotation.Transactional
    public void toggleUserStatus(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        user.setEnabled(!user.isEnabled());
        userRepository.save(user);
    }

    public java.util.List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @org.springframework.transaction.annotation.Transactional
    public void toggleFavorite(String username, Long productId) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        com.example.DACKJ2EE.Model.Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (user.getFavorites().contains(product)) {
            user.getFavorites().remove(product);
        } else {
            user.getFavorites().add(product);
        }
        userRepository.save(user);
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public boolean isFavorite(String username, Long productId) {
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return false;

        // This initializes the collection within the transaction
        return user.getFavorites().stream().anyMatch(p -> p.getId().equals(productId));
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public Set<Long> getFavoriteProductIds(String username) {
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return new HashSet<>();

        // Initialize within transaction
        return user.getFavorites().stream()
                .map(com.example.DACKJ2EE.Model.Product::getId)
                .collect(java.util.stream.Collectors.toSet());
    }

    public void updateUser(User user) {
        userRepository.save(user);
    }

    public boolean checkPassword(User user, String rawPassword) {
        return passwordEncoder.matches(rawPassword, user.getPassword());
    }

    public void changePassword(User user, String newPassword) {
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null); // Clear token after change
        userRepository.save(user);
    }

    public String generateResetToken(String identifier) {
        // Ho tro nguoi dung nhap email hoac username de khoi phuc mat khau.
        User user = findUserForPasswordReset(identifier);
        if (user != null) {
            String token = UUID.randomUUID().toString();
            user.setResetToken(token);
            userRepository.save(user);
            return token;
        }
        return null;
    }

    public User findByResetToken(String token) {
        return userRepository.findByResetToken(token).orElse(null);
    }

    @Transactional
    public String provisionOAuth2User(String email, String fullName) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Google account does not provide a valid email");
        }

        Optional<User> existing = userRepository.findByEmail(email);
        if (existing.isPresent()) {
            User user = existing.get();
            if (fullName != null && !fullName.isBlank() && (user.getFullName() == null || user.getFullName().isBlank())) {
                user.setFullName(fullName);
            }
            if (!user.isEnabled()) {
                user.setEnabled(true);
            }
            userRepository.save(user);
            return user.getUsername();
        }

        String baseUsername = email.substring(0, email.indexOf('@'))
                .replaceAll("[^a-zA-Z0-9._-]", "")
                .toLowerCase();
        if (baseUsername.isBlank()) {
            baseUsername = "google_user";
        }

        String finalUsername = baseUsername;
        int counter = 1;
        while (userRepository.findByUsername(finalUsername).isPresent()) {
            finalUsername = baseUsername + counter++;
        }

        User user = new User();
        user.setUsername(finalUsername);
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setEnabled(true);

        Set<Role> roles = new HashSet<>();
        Role userRole = roleRepository.findByName("USER")
                .orElseThrow(() -> new RuntimeException("Error: Role 'USER' is not found."));
        roles.add(userRole);
        user.setRoles(roles);

        userRepository.save(user);
        return user.getUsername();
    }

    private Role ensureRole(String roleName) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(new Role(roleName)));
    }

    private void ensureAdminAccount(String username,
                                    String rawPassword,
                                    String email,
                                    String phone,
                                    Role adminRole,
                                    Role userRole) {
        Set<Role> roles = new HashSet<>();
        roles.add(adminRole);
        roles.add(userRole);

        User admin = userRepository.findByUsername(username).orElseGet(User::new);
        admin.setUsername(username);
        admin.setPassword(passwordEncoder.encode(rawPassword));
        admin.setEmail(email);
        admin.setPhone(phone);
        admin.setEnabled(true);
        admin.setRoles(roles);

        userRepository.save(admin);
        log.info("Admin account ready: {}", username);
    }

    private User findUserForPasswordReset(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return null;
        }

        String normalized = identifier.trim();
        if (normalized.contains("@")) {
            // Email dang nhap co the khac hoa thuong, uu tien so khop khong phan biet hoa thuong.
            String normalizedEmail = normalized.toLowerCase();
            return userRepository.findAll().stream()
                    .filter(u -> u.getEmail() != null && u.getEmail().equalsIgnoreCase(normalizedEmail))
                    .findFirst()
                    .orElse(null);
        }

        return userRepository.findByUsername(normalized).orElse(null);
    }
}
