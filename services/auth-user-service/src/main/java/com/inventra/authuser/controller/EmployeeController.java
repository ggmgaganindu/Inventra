package com.inventra.authuser.controller;

import com.inventra.authuser.dto.RoleUpdateRequest;
import com.inventra.authuser.dto.StatusUpdateRequest;
import com.inventra.authuser.dto.UserResponseDTO;
import com.inventra.authuser.entity.RoleName;
import com.inventra.authuser.entity.User;
import com.inventra.authuser.repository.RoleRepository;
import com.inventra.authuser.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public EmployeeController(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @GetMapping
    public List<UserResponseDTO> getEmployees() {
        return userRepository.findAllWithRole().stream()
                .map(UserResponseDTO::from)
                .toList();
    }

    @PutMapping("/{id}/role")
    public UserResponseDTO updateRole(@PathVariable Long id, @Valid @RequestBody RoleUpdateRequest request) {
        User user = findUser(id);
        RoleName roleName = request.role();
        var role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role does not exist"));
        user.changeRole(role);
        return UserResponseDTO.from(userRepository.save(user));
    }

    @PatchMapping("/{id}/status")
    public UserResponseDTO updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
        User user = findUser(id);
        user.changeActiveStatus(request.active());
        return UserResponseDTO.from(userRepository.save(user));
    }

    private User findUser(Long id) {
        return userRepository.findByIdWithRole(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
    }
}
