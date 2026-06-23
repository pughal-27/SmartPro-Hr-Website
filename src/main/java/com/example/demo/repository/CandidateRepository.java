package com.example.demo.repository;

import com.example.demo.UserEntity.JobOpeningEntity;
import com.example.demo.UserEntity.CandidateEntity;
import com.example.demo.UserEntity.InterviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface CandidateRepository extends JpaRepository<CandidateEntity, Long> {
    @Query("SELECT COUNT(c) FROM CandidateEntity c WHERE c.status = :status")
    long countByStatus(@Param("status") String status);
    List<CandidateEntity> findByStatus(String status);
    @Query("SELECT c FROM CandidateEntity c WHERE LOWER(c.candidateName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(c.email) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(c.appliedFor) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<CandidateEntity> searchCandidates(@Param("keyword") String keyword);
}

