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
public interface InterviewRepository extends JpaRepository<InterviewEntity, Long> {
    @Query("SELECT COUNT(i) FROM InterviewEntity i WHERE i.interviewDate >= CURRENT_DATE")
    long countUpcomingInterviews();
    List<InterviewEntity> findByInterviewDateGreaterThanEqualOrderByInterviewDate(LocalDate date);
}