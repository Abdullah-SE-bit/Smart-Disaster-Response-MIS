package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Hospital with real-time bed tracking — UC-15 to UC-17.
 * available_beds is decremented on patient admission and
 * incremented on discharge (both atomic transactions).
 */
@Entity
@Table(name = "Hospitals")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Hospital {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "hospital_id")
    private Long hospitalId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 255)
    private String location;

    @Column(name = "total_beds", nullable = false)
    private int totalBeds;

    @Column(name = "available_beds", nullable = false)
    private int availableBeds;
}
