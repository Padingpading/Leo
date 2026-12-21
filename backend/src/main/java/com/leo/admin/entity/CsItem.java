package com.leo.admin.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "cs_items")
public class CsItem extends TimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "market_hash_name", length = 255)
    private String marketHashName;

    @Column(nullable = false, length = 64)
    private String category = "其他";

    @Column(length = 32)
    private String wear;

    @Column(name = "image_url", length = 512)
    private String imageUrl;

    @Column(nullable = false)
    private Integer quantity = 0;

    @Column(name = "buff_ask_price", precision = 12, scale = 2)
    private BigDecimal buffAskPrice;

    @Column(name = "buff_bid_price", precision = 12, scale = 2)
    private BigDecimal buffBidPrice;

    @Column(name = "youpin_price", precision = 12, scale = 2)
    private BigDecimal youpinPrice;

    @Column(name = "steam_price", precision = 12, scale = 2)
    private BigDecimal steamPrice;

    @Column(name = "cost_price", precision = 12, scale = 2)
    private BigDecimal costPrice;

    @Column(length = 512)
    private String remark;

    @Column(name = "price_synced_at")
    private LocalDateTime priceSyncedAt;
}
