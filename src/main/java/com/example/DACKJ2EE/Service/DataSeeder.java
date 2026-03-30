package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Role;
import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Repository.RoleRepository;
import com.example.DACKJ2EE.Repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder; // Assuming you use BCrypt
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        createRoleIfNotFound("ADMIN");
        createRoleIfNotFound("USER");

        createUserIfNotFound("admin", "admin123", "admin@example.com", "ADMIN");
        createUserIfNotFound("manager", "manager123", "manager@example.com", "ADMIN");
        createUserIfNotFound("user", "user123", "user@example.com", "USER");
    }

    private Role createRoleIfNotFound(String name) {
        Optional<Role> role = roleRepository.findByName(name);
        if (role.isEmpty()) {
            Role newRole = new Role();
            newRole.setName(name);
            return roleRepository.save(newRole);
        }
        return role.get();
    }

    private void createUserIfNotFound(String username, String password, String email, String roleName) {
        if (userRepository.findByUsername(username).isPresent()) {
            return;
        }
        if (userRepository.findByEmail(email).isPresent()) {
            System.out.println("User with email " + email + " already exists. Skipping.");
            return;
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setEmail(email);
        user.setEnabled(true);

        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role != null) {
            Set<Role> roles = new HashSet<>();
            roles.add(role);
            user.setRoles(roles);
        }

        userRepository.save(user);
        System.out.println("Created user: " + username);
    }
}
