package com.example.foodmed.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "allergies")
public class Allergy {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100)
    private String name;
    @Column(nullable = false)
    private String description;

    protected Allergy() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
}
