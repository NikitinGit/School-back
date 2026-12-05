package org.example.schoolback.repository;

import org.example.schoolback.entity.Rank;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface RankRepository extends Repository<Rank, Integer> {
    @Query("SELECT COALESCE(MAX(r.level), 1) FROM Rank r WHERE r.minExp <= :experience")
    int levelForExperience(@Param("experience") long experience);
}
