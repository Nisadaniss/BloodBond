package org.example.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "emergency_requests")
public class EmergencyRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long requestId;
    private String description;

    protected EmergencyRequest() {
    }

    public EmergencyRequest(Long requestId, String description) {
        this.requestId = requestId;
        this.description = description;
    }
    public Long getId() { return id; }
}