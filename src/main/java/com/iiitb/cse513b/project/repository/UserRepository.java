package com.iiitb.cse513b.project.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.iiitb.cse513b.project.entity.User;
import com.iiitb.cse513b.project.entity.Role;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndUserIdNot(String email, Long userId);

    long countByRole(Role role);

    java.util.List<User> findAllByOrderByRoleAscFirstNameAsc();
}
