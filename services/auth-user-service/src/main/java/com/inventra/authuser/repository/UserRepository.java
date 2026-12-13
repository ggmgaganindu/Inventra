package com.inventra.authuser.repository;

import com.inventra.authuser.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "role")
    Optional<User> findByEmail(String email);

    @Query("select u from User u join fetch u.role")
    List<User> findAllWithRole();

    @Query("select u from User u join fetch u.role where u.id = :id")
    Optional<User> findByIdWithRole(Long id);
}
