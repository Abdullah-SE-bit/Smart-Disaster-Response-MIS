package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Patient admission record - UC-16, UC-17.
 * Linked to a disaster report and a hospital.
 * Admission and bed-count update are wrapped in one ACID transaction.
 */
@Entity
@Table(name = "PatientAdmissions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PatientAdmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "admission_id")
    private Long admissionId;

    @Column(name = "hospital_id", nullable = false)
    private Long hospitalId;

    @Column(name = "report_id", nullable = false)
    private Long reportId;

    @Column(name = "admitted_at")
    private LocalDateTime admittedAt;

    @Column(name = "discharged_at")
    private LocalDateTime dischargedAt;

    @Column(name = "is_critical")
    private boolean isCritical = false;

    @Column(nullable = false, length = 50)
    private String status = "ADMITTED";

    @PrePersist
    protected void onCreate() {
        this.admittedAt = LocalDateTime.now();
    }
}
