package com.example.demo.UserEntity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "login_users")
public class loginEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String plan;

    @Column(unique = true)
    private String email;

    private String password;

    // Profile photo stored as Base64 data-URL (e.g. "data:image/png;base64,...")
    @Column(columnDefinition = "TEXT")
    private String photoBase64;

    private LocalDateTime createdDate;
    private LocalDateTime lastLogin;

    // ── Lifecycle: stamp createdDate on first save ──
    @PrePersist
    public void prePersist() {
        if (createdDate == null) createdDate = LocalDateTime.now();
    }

    // ──────────────── Getters & Setters ────────────────

    public String getPlan() {
        return plan;
    }

    public void setPlan(String plan) {
        this.plan = plan;
    }
    public Long getId()                         { return id; }
    public void setId(Long id)                  { this.id = id; }

    public String getName()                     { return name; }
    public void setName(String name)            { this.name = name; }

    public String getEmail()                    { return email; }
    public void setEmail(String email)          { this.email = email; }

    public String getPassword()                 { return password; }
    public void setPassword(String password)    { this.password = password; }

    public String getPhotoBase64()              { return photoBase64; }
    public void setPhotoBase64(String photoBase64) { this.photoBase64 = photoBase64; }

    public LocalDateTime getCreatedDate()       { return createdDate; }
    public void setCreatedDate(LocalDateTime d) { this.createdDate = d; }

    public LocalDateTime getLastLogin()         { return lastLogin; }
    public void setLastLogin(LocalDateTime d)   { this.lastLogin = d; }
}
