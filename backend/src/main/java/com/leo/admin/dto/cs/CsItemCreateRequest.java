package com.leo.admin.dto.cs;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

@Data
public class CsItemCreateRequest {

    @NotBlank(message = "Item name cannot be blank")
    @Size(max = 255)
    private String name;

    @Size(max = 255)
    private String marketHashName;

    @NotBlank(message = "Category cannot be blank")
    @Size(max = 64)
    private String category;

    @Size(max = 32)
    private String wear;

    @Size(max = 512)
    private String imageUrl;

    @NotNull(message = "Quantity cannot be null")
    @Min(value = 0, message = "Quantity must be >= 0")
    private Integer quantity;

    private BigDecimal buffAskPrice;

    private BigDecimal buffBidPrice;

    private BigDecimal youpinPrice;

    private BigDecimal steamPrice;

    private BigDecimal costPrice;

    @Size(max = 512)
    private String remark;
}
