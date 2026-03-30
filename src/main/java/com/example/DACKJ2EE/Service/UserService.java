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
            if (roleRepository.findByName("USER").isEmpty()) {
                roleRepository.save(new Role("USER"));
            }
            if (roleRepository.findByName("ADMIN").isEmpty()) {
                roleRepository.save(new Role("ADMIN"));
            }

            if (userRepository.findByUsername(adminUsername).isEmpty()) {
                String adminEmail = adminUsername + "@example.com";
                if (userRepository.findByEmail(adminEmail).isEmpty()) {
                    User admin = new User();
                    admin.setUsername(adminUsername);
                    admin.setPassword(passwordEncoder.encode(adminPassword));
                    admin.setEmail(adminEmail);
                    admin.setPhone("0123456789");
                    Set<Role> roles = new HashSet<>();
                    roles.add(roleRepository.findByName("ADMIN").orElseThrow());
                    roles.add(roleRepository.findByName("USER").orElseThrow());
                    admin.setRoles(roles);
                    userRepository.save(admin);
                    log.info("Default admin created: {}", adminUsername);
                } else {
                    log.info("Admin email already exists");
                }
            } else {
                // Ensure admin password is correct (reset it)
                User admin = userRepository.findByUsername(adminUsername).get();
                admin.setPassword(passwordEncoder.encode(adminPassword));
                userRepository.save(admin);
                log.info("Admin password reset to default: {}", adminPassword);
            }

            // Create backup admin
            if (userRepository.findByUsername("admin_backup").isEmpty()) {
                 User backup = new User();
                 backup.setUsername("admin_backup");
                 backup.setPassword(passwordEncoder.encode("123456"));
                 backup.setEmail("admin_backup@example.com");
                 backup.setPhone("0000000000");
                 Set<Role> roles = new HashSet<>();
                 roles.add(roleRepository.findByName("ADMIN").orElseThrow());
                 roles.add(roleRepository.findByName("USER").orElseThrow());
                 backup.setRoles(roles);
                 userRepository.save(backup);
                 log.info("Backup admin created: admin_backup / 123456");
            }

            if (userRepository.findByUsername(admin2Username).isEmpty()) {
                if (userRepository.findByEmail("admin2@example.com").isEmpty()) {
                    User admin2 = new User();
                    admin2.setUsername(admin2Username);
                    admin2.setPassword(passwordEncoder.encode(admin2Password));
                    admin2.setEmail("admin2@example.com");
                    admin2.setPhone("0987654322");
                    Set<Role> roles = new HashSet<>();
                    roles.add(roleRepository.findByName("ADMIN").orElseThrow());
                    roles.add(roleRepository.findByName("USER").orElseThrow());
                    admin2.setRoles(roles);
                    userRepository.save(admin2);
                    log.info("Default admin2 created: {}", admin2Username);
                }
            }

            if (userRepository.findByUsername("user").isEmpty()) {
                if (userRepository.findByEmail("user@example.com").isEmpty()) {
                    User user = new User();
                    user.setUsername("user");
                    user.setPassword(passwordEncoder.encode("user123"));
                    user.setEmail("user@example.com");
                    user.setPhone("0987654321");
                    Set<Role> roles = new HashSet<>();
                    roles.add(roleRepository.findByName("USER").orElseThrow());
                    user.setRoles(roles);
                    userRepository.save(user);
                    log.info("Default user created: user/user123");
                }
            }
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

    public String generateResetToken(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user != null) {
            String token = UUID.randomUUID().toString();
            user.setResetToken(token);
            userRepository.save(user);
            return token;
        }
        return null; // or throw exception
    }

    public User findByResetToken(String token) {
        return userRepository.findByResetToken(token).orElse(null);
    }
}
