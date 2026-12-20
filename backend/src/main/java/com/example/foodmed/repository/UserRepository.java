package com.example.foodmed.repository;

import com.example.foodmed.entity.User;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, Long> {
    interface RegisteredAccount {
        Long getId();
        String getName();
        String getRole();
    }

    @Query("select account.id as id, account.name as name, account.role as role from User account")
    Page<RegisteredAccount> findRegisteredUsers(Pageable pageable);

    boolean existsByIdAndRole(Long id, String role);
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}
