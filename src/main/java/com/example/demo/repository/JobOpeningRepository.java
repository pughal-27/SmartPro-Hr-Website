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
public interface JobOpeningRepository extends JpaRepository<JobOpeningEntity, Long> {
    List<JobOpeningEntity> findByActive(boolean active);
    @Query("SELECT COUNT(j) FROM JobOpeningEntity j WHERE j.active = true")
    long countActiveJobs();
    @Query("SELECT COALESCE(SUM(j.vacancies), 0) FROM JobOpeningEntity j WHERE j.active = true")
    long countTotalVacancies();
}