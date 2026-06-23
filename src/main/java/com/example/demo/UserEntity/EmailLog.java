package com.example.demo.UserEntity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "email_log")
public class EmailLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_name",  nullable = false)
    private String recipientName;

    @Column(name = "recipient_email", nullable = false)
    private String recipientEmail;

    @Column(name = "subject",  nullable = false, length = 500)
    private String subject;

    @Column(name = "body",     nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "email_type", nullable = false)
    private String emailType;

    @Column(name = "status",  nullable = false)
    private String status;        // "Sent" or "Failed"

    @Column(name = "sent_by", nullable = false)
    private String sentBy;

    @Column(name = "sent_at", nullable = false)
    private LocalDateTime sentAt;

    // ── Constructors ────────────────────────────────────────────
    public EmailLog() {}

    // ── Getters & Setters ────────────────────────────────────────
    public Long getId()                           { return id; }
    public void setId(Long id)                    { this.id = id; }

    public String getRecipientName()              { return recipientName; }
    public void setRecipientName(String v)        { this.recipientName = v; }

    public String getRecipientEmail()             { return recipientEmail; }
    public void setRecipientEmail(String v)       { this.recipientEmail = v; }

    public String getSubject()                    { return subject; }
    public void setSubject(String v)              { this.subject = v; }

    public String getBody()                       { return body; }
    public void setBody(String v)                 { this.body = v; }

    public String getEmailType()                  { return emailType; }
    public void setEmailType(String v)            { this.emailType = v; }

    public String getStatus()                     { return status; }
    public void setStatus(String v)               { this.status = v; }

    public String getSentBy()                     { return sentBy; }
    public void setSentBy(String v)               { this.sentBy = v; }

    public LocalDateTime getSentAt()              { return sentAt; }
    public void setSentAt(LocalDateTime v)        { this.sentAt = v; }
}