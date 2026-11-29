package com.tripmind.entities;

import com.tripmind.entities.id.PrefixedId;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/** Một hội thoại với trợ lý, luôn gắn với đúng một chuyến đi của đúng một người. */
@Entity
@Table(name = "conversations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationEntity {

    @Id
    @PrefixedId(prefix = "CONV", sequence = "seq_conversations")
    @Column(length = 20)
    private String id;

    @Column(name = "user_id", nullable = false, length = 20)
    private String userId;

    @Column(name = "trip_id", nullable = false, length = 20)
    private String tripId;

    @Column(length = 200)
    private String title;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
