package com.leo.admin.dto.movie;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class MovieOut {
    private Integer id;
    private String title;
    private String director;
    private String genre;
    private Integer releaseYear;
    private Integer durationMinutes;
    private BigDecimal rating;
    private String description;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
