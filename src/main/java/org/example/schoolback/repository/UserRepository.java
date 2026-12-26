package org.example.schoolback.repository;

import java.util.Optional;

import org.example.schoolback.entity.Role;
import org.example.schoolback.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
	Optional<User> findByLogin(String login);

    Optional<User> findByIdAndRole(Long id, Role role);

    interface StudentProgress {
        long getExperience();
        int getCoinExpRemainder();
        int getRankLevel();
    }

    /** UPDATE удерживает строку до конца транзакции, пока сервис пересчитывает EXP и записывает историю. */
    @Modifying
    @Query("""
            UPDATE User u SET u.coins = u.coins + :coins
            WHERE u.id = :userId AND u.role = :role
            """)
    int creditCoinsByIdAndRole(@Param("userId") Long userId, @Param("role") Role role, @Param("coins") long coins);

    @Query("""
            SELECT u.experience AS experience, u.coinExpRemainder AS coinExpRemainder, u.rankLevel AS rankLevel
            FROM User u WHERE u.id = :studentId
            """)
    StudentProgress getStudentProgress(@Param("studentId") Long studentId);

    @Modifying
    @Query("""
            UPDATE User u SET u.experience = :experience, u.coinExpRemainder = :remainder, u.rankLevel = :rankLevel
            WHERE u.id = :studentId
            """)
    void updateStudentProgress(@Param("studentId") Long studentId, @Param("experience") long experience,
                               @Param("remainder") int remainder, @Param("rankLevel") int rankLevel);

    @Query("SELECT u FROM User u WHERE u.role = :role")
    Page<User> findByRole(@Param("role") Role role, Pageable pageable);

	Optional<User> findByEmail(String email);
}


