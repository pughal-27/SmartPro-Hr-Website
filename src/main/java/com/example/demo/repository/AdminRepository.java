package com.example.demo.repository;


import com.example.demo.UserEntity.UserEntity;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdminRepository extends JpaRepository<UserEntity, Long> {

    @Query("SELECT e FROM UserEntity e WHERE " +
           "LOWER(e.name)        LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "LOWER(e.email)       LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "LOWER(e.department)  LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "LOWER(e.designation) LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "LOWER(e.phone)       LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
           "LOWER(e.address)     LIKE LOWER(CONCAT('%', :kw, '%'))")
    Page<UserEntity> searchEmployees(@Param("kw") String keyword, Pageable pageable);

    @Query("SELECT COUNT(DISTINCT e.department) FROM UserEntity e")
    long countDistinctDepartments();

    long countByActiveTrue();

    long countByActiveFalse();
    
    @Query("SELECT e.department, COUNT(e) " +
            "FROM UserEntity e " +
            "GROUP BY e.department")
     List<Object[]> findDepartmentCounts();

     // Department count with search
     @Query("SELECT e.department, COUNT(e) " +
            "FROM UserEntity e " +
            "WHERE LOWER(e.department) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "GROUP BY e.department")
     List<Object[]> findDepartmentCountsByKeyword(@Param("keyword") String keyword);

     // All departments for dropdown
     @Query("SELECT DISTINCT e.department " +
            "FROM UserEntity e " +
            "ORDER BY e.department")
     List<String> findAllDepartments();
   
}
