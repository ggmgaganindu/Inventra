package com.inventra.authuser.config;

import com.inventra.authuser.entity.Role;
import com.inventra.authuser.entity.RoleName;
import com.inventra.authuser.entity.User;
import com.inventra.authuser.repository.RoleRepository;
import com.inventra.authuser.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);

    public DataInitializer(RoleRepository roleRepository, UserRepository userRepository) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {
        Arrays.stream(RoleName.values())
                .filter(roleName -> !roleRepository.existsByName(roleName))
                .map(Role::new)
                .forEach(roleRepository::save);

        if (!userRepository.existsByEmail("admin@inventra.com")) {
            Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                    .orElseThrow(() -> new IllegalStateException("Admin role was not initialized"));
            userRepository.save(new User(
                    "admin@inventra.com",
                    passwordEncoder.encode("Admin@123"),
                    "Admin",
                    adminRole
            ));
        }
    }
}
