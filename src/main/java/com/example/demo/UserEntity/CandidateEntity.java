package com.example.demo.UserEntity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "candidates")
public class CandidateEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String candidateName;
    private String email;
    private String mobile;
    private String appliedFor;
    private int totalExperience;
    private double currentSalary;
    private double expectedSalary;
    private String currentCompany;
    private String skills;
    private String highestQualification;
    
    // Resume management
    @Column(name = "resume_path")
    private String resumePath;
    
    // Status: Application Received, Under Review, Shortlisted, Interview Scheduled,
    //         Technical Assessment Completed, HR Discussion Completed, Selected, 
    //         Offer Released, Joined, Rejected
    private String status = "Application Received";
    private LocalDate applicationDate = LocalDate.now();
    
    // Constructors
    public CandidateEntity() {}
    
    public CandidateEntity(String candidateName, String email, String mobile) {
        this.candidateName = candidateName;
        this.email = email;
        this.mobile = mobile;
        this.status = "Application Received";
        this.applicationDate = LocalDate.now();
    }
    
    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getCandidateName() { return candidateName; }
    public void setCandidateName(String candidateName) { this.candidateName = candidateName; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }
    
    public String getAppliedFor() { return appliedFor; }
    public void setAppliedFor(String appliedFor) { this.appliedFor = appliedFor; }
    
    public int getTotalExperience() { return totalExperience; }
    public void setTotalExperience(int totalExperience) { this.totalExperience = totalExperience; }
    
    public double getCurrentSalary() { return currentSalary; }
    public void setCurrentSalary(double currentSalary) { this.currentSalary = currentSalary; }
    
    public double getExpectedSalary() { return expectedSalary; }
    public void setExpectedSalary(double expectedSalary) { this.expectedSalary = expectedSalary; }
    
    public String getCurrentCompany() { return currentCompany; }
    public void setCurrentCompany(String currentCompany) { this.currentCompany = currentCompany; }
    
    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }
    
    public String getHighestQualification() { return highestQualification; }
    public void setHighestQualification(String highestQualification) { 
        this.highestQualification = highestQualification; 
    }
    
    public String getResumePath() { return resumePath; }
    public void setResumePath(String resumePath) { this.resumePath = resumePath; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public LocalDate getApplicationDate() { return applicationDate; }
    public void setApplicationDate(LocalDate applicationDate) { this.applicationDate = applicationDate; }
}
