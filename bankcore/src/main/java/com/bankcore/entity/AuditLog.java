package com.bankcore.entity;

import com.bankcore.entity.Enums.ActorType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

@Entity
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    private Long actorId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable=false)
    private ActorType actorType;

    @NotBlank
    @Column(nullable=false,length=50)
    @Size(max=50)
    private String action;

    @NotBlank
    @Column(nullable=false,length=50)
    @Size(max=50)
    private String entityType;

    @NotNull
    @Column(nullable=false)
    private Long entityId;


    @Column(length=500,updatable=false)
    @Size(max=500)
    private String description;

    @Column(length=45,updatable=false)
    @Size(max=45)
    private String ipAddress;

    @NotNull
    @Column(nullable=false,updatable=false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }
}
