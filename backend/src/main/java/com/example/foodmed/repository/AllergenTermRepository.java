package com.example.foodmed.repository;

import com.example.foodmed.entity.AllergenTerm;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AllergenTermRepository extends JpaRepository<AllergenTerm, Long> {
    @Modifying
    @Query("delete from AllergenTerm term where term.id = :id")
    int deleteTerm(long id);

    @Query("select term.normalizedTerm from AllergenTerm term")
    List<String> findNormalizedTerms();

    @Query("""
            select term from AllergenTerm term
            join fetch term.allergy allergy
            where allergy in (select selection.allergy from UserAllergy selection where selection.user.id = :userId)
            order by allergy.name, term.normalizedTerm
            """)
    List<AllergenTerm> findTermsForUser(Long userId);
}
