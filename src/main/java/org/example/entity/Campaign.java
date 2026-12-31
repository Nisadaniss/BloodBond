package org.example.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "campaigns")
public class Campaign {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long hospitalId;
    private String title;
    private LocalDate eventDate;
    private int capacity;

    protected Campaign() {
    }

    public Campaign(Long hospitalId, String title, LocalDate eventDate, int capacity) {
        this.hospitalId = hospitalId;
        this.title = title;
        this.eventDate = eventDate;
        this.capacity = capacity;
    }

    public Long getId() { return id; }
    public Long getHospitalId() { return hospitalId; }
    public String getTitle() { return title; }
    public LocalDate getEventDate() { return eventDate; }
    public int getCapacity() { return capacity; }
}