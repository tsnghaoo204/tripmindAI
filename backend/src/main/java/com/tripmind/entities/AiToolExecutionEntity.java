package com.tripmind.entities;

import com.fasterxml.jackson.databind.JsonNode;
import com.tripmind.entities.id.PrefixedId;
import com.tripmind.enums.ToolExecutionStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** Một lần trợ lý chạy công cụ. Ghi cả khi lỗi hoặc quá hạn (BR-505). */
@Entity
@Table(name = "ai_tool_executions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiToolExecutionEntity {

    @Id
    @PrefixedId(prefix = "TOOL", sequence = "seq_ai_tool_executions")
    @Column(length = 20)
    private String id;

    @Column(name = "conversation_id", length = 20)
    private String conversationId;

    @Column(name = "message_id", length = 20)
    private String messageId;

    @Column(name = "trip_id", length = 20)
    private String tripId;

    @Column(name = "user_id", length = 20)
    private String userId;

    @Column(name = "tool_name", nullable = false, length = 64)
    private String toolName;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private JsonNode arguments;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private JsonNode result;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private ToolExecutionStatus status;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "execution_time_ms", nullable = false)
    private int executionTimeMs;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
