package org.example.dto;

import org.example.enums.*;

public record BrotherView(Long matchId, MatchStatus status, String fullName,
                          String city, BloodGroup bloodGroup, boolean approvedByMe) {
}