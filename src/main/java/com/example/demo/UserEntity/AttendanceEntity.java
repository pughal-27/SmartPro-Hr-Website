package com.example.demo.UserEntity;


import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(
    name = "attendance",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_attendance_emp_date",
        columnNames = {"employee_id", "date"}   // prevents duplicate records per day
    )
)
public class AttendanceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(nullable = false)
    private LocalDate date;

    /**
     * Values: PRESENT | ABSENT | HALF_DAY | LEAVE
     * These must exactly match the <option value="..."> attributes in attendance.html
     */
    @Column(nullable = false, length = 20)
    private String status;

    /** Name of the HR user who last saved this record. */
    @Column(name = "marked_by", length = 100)
    private String markedBy;

    // ── Getters & Setters ────────────────────────────────────────────────

    public Long getId()                  { return id; }
    public void setId(Long id)           { this.id = id; }

    public Long getEmployeeId()          { return employeeId; }
    public void setEmployeeId(Long v)    { this.employeeId = v; }

    public LocalDate getDate()           { return date; }
    public void setDate(LocalDate v)     { this.date = v; }

    public String getStatus()            { return status; }
    public void setStatus(String v)      { this.status = v; }

    public String getMarkedBy()          { return markedBy; }
    public void setMarkedBy(String v)    { this.markedBy = v; }
}
