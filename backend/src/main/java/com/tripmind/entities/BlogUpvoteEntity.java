package com.tripmind.entities;

import com.tripmind.entities.id.PrefixedId;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/**
 * Lượt bình chọn (upvote) của người dùng cho bài viết cộng đồng hoặc bình luận.
 */
@Entity
@Table(name = "blog_upvotes")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlogUpvoteEntity {

    @Id
    @PrefixedId(prefix = "UPV", sequence = "seq_blog_upvotes")
    @Column(length = 20)
    private String id;

    @Column(name = "user_id", nullable = false, length = 20)
    private String userId;

    @Column(name = "post_id", length = 20)
    private String postId;

    @Column(name = "comment_id", length = 20)
    private String commentId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
