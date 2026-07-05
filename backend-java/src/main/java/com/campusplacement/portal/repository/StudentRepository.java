package com.campusplacement.portal.repository;

import com.campusplacement.portal.entity.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserId(Long userId);
    Optional<Student> findByRollNumberIgnoreCase(String rollNumber);
    boolean existsByRollNumberIgnoreCase(String rollNumber);

    @Query("SELECT s FROM Student s WHERE " +
            "(:q IS NULL OR LOWER(s.user.fullName) LIKE LOWER(CONCAT('%', :q, '%')) " +
            " OR LOWER(s.rollNumber) LIKE LOWER(CONCAT('%', :q, '%')) " +
            " OR LOWER(s.skills) LIKE LOWER(CONCAT('%', :q, '%')) " +
            " OR LOWER(s.department) LIKE LOWER(CONCAT('%', :q, '%')))")
    Page<Student> search(@Param("q") String q, Pageable pageable);
}
