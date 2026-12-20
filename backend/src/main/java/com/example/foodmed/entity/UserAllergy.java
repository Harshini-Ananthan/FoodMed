package com.example.foodmed.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "user_allergies", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "allergy_id"}))
public class UserAllergy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "allergy_id", nullable = false)
    private Allergy allergy;

    protected UserAllergy() {}

    public UserAllergy(User user, Allergy allergy) {
        this.user = user;
        this.allergy = allergy;
    }
}
