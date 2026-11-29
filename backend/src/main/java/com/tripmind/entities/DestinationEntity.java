package com.tripmind.entities;

import com.fasterxml.jackson.databind.JsonNode;
import com.tripmind.entities.id.PrefixedId;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "destinations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@com.fasterxml.jackson.annotation.JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class DestinationEntity {

    @Id
    @PrefixedId(prefix = "DEST", sequence = "seq_destinations")
    @Column(length = 20)
    private String id;

    /**
     * Nguồn của bản ghi: MANUAL (gieo sẵn hoặc người dùng tự nhập), GOOGLE, MAPBOX.
     */
    @Column(nullable = false, length = 24)
    @Builder.Default
    private String provider = "MANUAL";

    /**
     * Mã của nhà cung cấp (Google {@code place_id}). NULL với bản ghi MANUAL.
     */
    @Column(name = "external_id")
    private String externalId;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 80)
    private String country;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(nullable = false, length = 64)
    private String timezone;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private JsonNode metadata;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
