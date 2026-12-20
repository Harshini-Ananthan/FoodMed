package com.example.foodmed.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "allergen_terms", uniqueConstraints = @UniqueConstraint(
        name = "uk_allergen_term_normalized", columnNames = "normalized_term"))
public class AllergenTerm {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String term;

    @Column(name = "normalized_term", nullable = false, length = 100)
    private String normalizedTerm;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "allergy_id", nullable = false)
    private Allergy allergy;

    protected AllergenTerm() {}

    public AllergenTerm(String term, String normalizedTerm, Allergy allergy) {
        update(term, normalizedTerm, allergy);
    }

    public void update(String term, String normalizedTerm, Allergy allergy) {
        this.term = term;
        this.normalizedTerm = normalizedTerm;
        this.allergy = allergy;
    }

    public Long getId() { return id; }
    public String getTerm() { return term; }
    public String getNormalizedTerm() { return normalizedTerm; }
    public Allergy getAllergy() { return allergy; }
}
