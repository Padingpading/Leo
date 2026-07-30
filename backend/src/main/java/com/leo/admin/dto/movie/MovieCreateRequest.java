package com.leo.admin.dto.movie;

import javax.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MovieCreateRequest {
    @NotBlank
    @Size(min = 1, max = 128)
    private String title;

    @Size(max = 64)
    private String director;

    @Size(max = 64)
    private String genre;

    @Min(1888)
    @Max(2100)
    private Integer releaseYear;

    @Min(1)
    @Max(1000)
    private Integer durationMinutes;

    @DecimalMin("0")
    @DecimalMax("10")
    private BigDecimal rating;

    private String description;

    private Boolean isActive = true;
}
