package com.example.foodmed.repository;

import com.example.foodmed.entity.Allergy;
import com.example.foodmed.entity.UserAllergy;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserAllergyRepository extends JpaRepository<UserAllergy, Long> {
    @Query("select selection.allergy from UserAllergy selection where selection.user.id = :userId order by selection.allergy.name")
    List<Allergy> findAllergies(Long userId);

    boolean existsByUserIdAndAllergyId(Long userId, Long allergyId);

    @Modifying
    @Query("delete from UserAllergy selection where selection.user.id = :userId and selection.allergy.id = :allergyId")
    int removeAllergy(Long userId, Long allergyId);
}
