package com.example.demo.repository;

import com.example.demo.UserEntity.EmailLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    // Last 50 logs, newest first — drives the email log table on the page
    List<EmailLog> findTop50ByOrderBySentAtDesc();
}