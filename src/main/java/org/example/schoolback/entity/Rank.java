package org.example.schoolback.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ranks")
public class Rank {
    @Id
    private Integer level;

    @Column(name = "min_exp", nullable = false)
    private long minExp;
}
