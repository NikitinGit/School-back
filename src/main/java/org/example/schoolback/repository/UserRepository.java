package org.example.schoolback.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.example.schoolback.entity.Role;
import org.example.schoolback.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
	Optional<User> findByLogin(String login);

    Optional<User> findByIdAndRole(Long id, Role role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findForUpdateByIdAndRole(Long id, Role role);

    @Query("SELECT u FROM User u WHERE u.role = :role")
    Page<User> findByRole(@Param("role") Role role, Pageable pageable);

	Optional<User> findByEmail(String email);
}


