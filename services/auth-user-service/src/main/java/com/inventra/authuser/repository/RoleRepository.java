package com.inventra.authuser.repository;

import com.inventra.authuser.entity.Role;
import com.inventra.authuser.entity.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    boolean existsByName(RoleName name);

    Optional<Role> findByName(RoleName name);
}
