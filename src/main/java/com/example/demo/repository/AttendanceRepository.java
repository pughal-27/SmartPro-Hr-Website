package com.example.demo.repository;






import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.demo.UserEntity.AttendanceEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<AttendanceEntity, Long> {

    /**
     * Used by AttendanceController.saveSingle() and saveSingle()
     * for upsert: find existing record so we can update, not duplicate.
     */
    Optional<AttendanceEntity> findByEmployeeIdAndDate(Long employeeId, LocalDate date);

    /**
     * Used by openHistoryModal() — returns all records for one employee,
     * newest first, so the history modal shows the most recent entries at the top.
     */
    List<AttendanceEntity> findByEmployeeIdOrderByDateDesc(Long employeeId);

    /**
     * Count helpers — used for stat cards on the attendance page.
     * These run against a single date so they stay fast even with many employees.
     */
    @Query("SELECT COUNT(a) FROM AttendanceEntity a WHERE a.date = :date AND a.status = :status")
    long countByDateAndStatus(@Param("date") LocalDate date, @Param("status") String status);

    @Query("SELECT COUNT(a) FROM AttendanceEntity a WHERE a.date = :date")
    long countByDate(@Param("date") LocalDate date);

    /**
     * Fetch all records for a date — useful if you want server-side stats
     * without loading the full employee list.
     */
    List<AttendanceEntity> findByDate(LocalDate date);

    /**
     * Fetch all records for one employee between two dates (e.g. monthly report).
     */
    @Query("SELECT a FROM AttendanceEntity a " +
           "WHERE a.employeeId = :empId " +
           "  AND a.date BETWEEN :from AND :to " +
           "ORDER BY a.date DESC")
    List<AttendanceEntity> findByEmployeeIdAndDateBetween(
            @Param("empId") Long empId,
            @Param("from")  LocalDate from,
            @Param("to")    LocalDate to);
}

