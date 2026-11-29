package com.tripmind.repositories;

import com.tripmind.entities.BlogUpvoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Set;

public interface BlogUpvoteRepository extends JpaRepository<BlogUpvoteEntity, String> {

    boolean existsByUserIdAndPostId(String userId, String postId);

    @Modifying
    @Query(value = "INSERT INTO blog_upvotes (user_id, post_id) VALUES (:userId, :postId) "
            + "ON CONFLICT (user_id, post_id) DO NOTHING", nativeQuery = true)
    int insertPostVoteIfAbsent(@Param("userId") String userId, @Param("postId") String postId);

    @Modifying
    @Query("DELETE FROM BlogUpvoteEntity u WHERE u.userId = :userId AND u.postId = :postId")
    int deletePostVote(@Param("userId") String userId, @Param("postId") String postId);

    long countByPostId(String postId);

    @Query("SELECT u.postId FROM BlogUpvoteEntity u WHERE u.userId = :userId AND u.postId IN :postIds")
    Set<String> findUpvotedPostIds(@Param("userId") String userId, @Param("postIds") Iterable<String> postIds);

    @Modifying
    @Query(value = "INSERT INTO blog_upvotes (user_id, comment_id) VALUES (:userId, :commentId) "
            + "ON CONFLICT (user_id, comment_id) DO NOTHING", nativeQuery = true)
    int insertCommentVoteIfAbsent(@Param("userId") String userId, @Param("commentId") String commentId);

    @Modifying
    @Query("DELETE FROM BlogUpvoteEntity u WHERE u.userId = :userId AND u.commentId = :commentId")
    int deleteCommentVote(@Param("userId") String userId, @Param("commentId") String commentId);

    long countByCommentId(String commentId);

    @Query("SELECT u.commentId FROM BlogUpvoteEntity u WHERE u.userId = :userId AND u.commentId IN :commentIds")
    Set<String> findUpvotedCommentIds(@Param("userId") String userId, @Param("commentIds") Iterable<String> commentIds);
}
