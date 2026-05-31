package com.schoolparent.backend.classpost;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.ApiResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/class-posts")
public class ClassPostController {

    private final JdbcTemplate jdbcTemplate;

    public ClassPostController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(required = false) Long classId) {
        UserPrincipal user = AuthController.currentUser();
        List<Map<String, Object>> rows;
        if ("parent".equals(user.roleCode())) {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT cp.id, cp.class_id, c.class_name, cp.publisher_user_id, pu.real_name AS publisher_name,
                           cp.post_content, cp.allow_comment, cp.status, cp.published_at,
                           COALESCE((SELECT COUNT(1) FROM class_post_likes l WHERE l.post_id = cp.id), 0) AS like_count,
                           COALESCE((SELECT COUNT(1) FROM class_post_comments cc WHERE cc.post_id = cp.id AND cc.status = 'normal'), 0) AS comment_count
                    FROM class_posts cp
                    JOIN classes c ON c.id = cp.class_id
                    JOIN users pu ON pu.id = cp.publisher_user_id
                    WHERE cp.status = 'published'
                      AND cp.class_id IN (
                        SELECT DISTINCT s.class_id
                        FROM student_guardians sg
                        JOIN students s ON s.id = sg.student_id
                        WHERE sg.guardian_user_id = ? AND sg.verified_status = 'approved'
                      )
                      AND (? IS NULL OR cp.class_id = ?)
                    ORDER BY cp.published_at DESC
                    LIMIT 200
                    """,
                    user.userId(),
                    classId,
                    classId
            );
        } else {
            rows = jdbcTemplate.queryForList(
                    """
                    SELECT cp.id, cp.class_id, c.class_name, cp.publisher_user_id, pu.real_name AS publisher_name,
                           cp.post_content, cp.allow_comment, cp.status, cp.published_at,
                           COALESCE((SELECT COUNT(1) FROM class_post_likes l WHERE l.post_id = cp.id), 0) AS like_count,
                           COALESCE((SELECT COUNT(1) FROM class_post_comments cc WHERE cc.post_id = cp.id AND cc.status = 'normal'), 0) AS comment_count
                    FROM class_posts cp
                    JOIN classes c ON c.id = cp.class_id
                    JOIN users pu ON pu.id = cp.publisher_user_id
                    WHERE cp.school_id = ?
                      AND cp.status <> 'deleted'
                      AND (? IS NULL OR cp.class_id = ?)
                    ORDER BY cp.published_at DESC
                    LIMIT 200
                    """,
                    user.schoolId(),
                    classId,
                    classId
            );
        }
        return ApiResponse.ok(rows);
    }

    @GetMapping("/{postId}/comments")
    public ApiResponse<List<Map<String, Object>>> comments(@PathVariable Long postId) {
        UserPrincipal user = AuthController.currentUser();
        verifyCanAccessPost(postId, user);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT cc.id, cc.user_id, u.real_name, cc.comment_content, cc.status, cc.created_at
                FROM class_post_comments cc
                JOIN users u ON u.id = cc.user_id
                WHERE cc.post_id = ? AND cc.status = 'normal'
                ORDER BY cc.created_at ASC
                LIMIT 500
                """,
                postId
        );
        return ApiResponse.ok(rows);
    }

    @GetMapping("/{postId}/media")
    public ApiResponse<List<Map<String, Object>>> media(@PathVariable Long postId) {
        UserPrincipal user = AuthController.currentUser();
        verifyCanAccessPost(postId, user);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                """
                SELECT id, media_type, media_url, sort_no
                FROM class_post_media
                WHERE post_id = ?
                ORDER BY sort_no ASC, id ASC
                """,
                postId
        );
        return ApiResponse.ok(rows);
    }

    @PostMapping
    public ApiResponse<Void> create(@RequestBody @Validated CreatePostRequest request) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能发布班级动态");
        }
        jdbcTemplate.update(
                """
                INSERT INTO class_posts
                (school_id, class_id, publisher_user_id, post_content, visible_scope, allow_comment, status, published_at, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'class_only', ?, 'published', NOW(), NOW(), NOW())
                """,
                user.schoolId(),
                request.classId(),
                user.userId(),
                request.postContent(),
                request.allowComment() ? 1 : 0
        );
        Long postId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        List<String> mediaUrls = request.mediaUrls() == null ? Collections.emptyList() : request.mediaUrls();
        int sort = 1;
        for (String mediaUrl : mediaUrls) {
            jdbcTemplate.update(
                    """
                    INSERT INTO class_post_media (post_id, media_type, media_url, sort_no, created_at)
                    VALUES (?, 'image', ?, ?, NOW())
                    """,
                    postId,
                    mediaUrl,
                    sort++
            );
        }
        return ApiResponse.ok("班级动态已发布", null);
    }

    @PostMapping("/{postId}/like")
    public ApiResponse<Map<String, Object>> like(@PathVariable Long postId) {
        UserPrincipal user = AuthController.currentUser();
        verifyCanAccessPost(postId, user);
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM class_post_likes WHERE post_id = ? AND user_id = ?",
                Integer.class,
                postId,
                user.userId()
        );
        boolean liked;
        if (exists != null && exists > 0) {
            jdbcTemplate.update("DELETE FROM class_post_likes WHERE post_id = ? AND user_id = ?", postId, user.userId());
            liked = false;
        } else {
            jdbcTemplate.update(
                    "INSERT INTO class_post_likes (post_id, user_id, created_at) VALUES (?, ?, NOW())",
                    postId,
                    user.userId()
            );
            liked = true;
        }
        Integer likeCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM class_post_likes WHERE post_id = ?",
                Integer.class,
                postId
        );
        return ApiResponse.ok(Map.of("liked", liked, "likeCount", likeCount == null ? 0 : likeCount));
    }

    @PostMapping("/{postId}/comments")
    public ApiResponse<Void> comment(@PathVariable Long postId, @RequestBody @Validated CommentRequest request) {
        UserPrincipal user = AuthController.currentUser();
        verifyCanAccessPost(postId, user);
        Integer allowComment = jdbcTemplate.queryForObject(
                "SELECT allow_comment FROM class_posts WHERE id = ?",
                Integer.class,
                postId
        );
        if (allowComment == null || allowComment == 0) {
            throw new IllegalArgumentException("当前动态不允许评论");
        }
        jdbcTemplate.update(
                """
                INSERT INTO class_post_comments (post_id, user_id, comment_content, status, created_at, updated_at)
                VALUES (?, ?, ?, 'normal', NOW(), NOW())
                """,
                postId,
                user.userId(),
                request.commentContent()
        );
        return ApiResponse.ok("评论成功", null);
    }

    @PostMapping("/{postId}/comments/{commentId}/moderate")
    public ApiResponse<Void> moderateComment(
            @PathVariable Long postId,
            @PathVariable Long commentId,
            @RequestBody @Validated ModerateCommentRequest request
    ) {
        UserPrincipal user = AuthController.currentUser();
        if ("parent".equals(user.roleCode())) {
            throw new IllegalArgumentException("家长不能管理评论");
        }
        verifyCanAccessPost(postId, user);
        jdbcTemplate.update(
                """
                UPDATE class_post_comments
                SET status = ?, updated_at = NOW()
                WHERE id = ? AND post_id = ?
                """,
                request.status(),
                commentId,
                postId
        );
        return ApiResponse.ok("评论状态已更新", null);
    }

    private void verifyCanAccessPost(Long postId, UserPrincipal user) {
        Integer count;
        if ("parent".equals(user.roleCode())) {
            count = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(1)
                    FROM class_posts cp
                    WHERE cp.id = ?
                      AND cp.class_id IN (
                        SELECT DISTINCT s.class_id
                        FROM student_guardians sg
                        JOIN students s ON s.id = sg.student_id
                        WHERE sg.guardian_user_id = ? AND sg.verified_status = 'approved'
                      )
                    """,
                    Integer.class,
                    postId,
                    user.userId()
            );
        } else {
            count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM class_posts WHERE id = ? AND school_id = ?",
                    Integer.class,
                    postId,
                    user.schoolId()
            );
        }
        if (count == null || count == 0) {
            throw new IllegalArgumentException("无权访问该班级动态");
        }
    }

    public record CreatePostRequest(
            @NotNull Long classId,
            @NotBlank String postContent,
            @NotNull Boolean allowComment,
            List<String> mediaUrls
    ) {
    }

    public record CommentRequest(
            @NotBlank String commentContent
    ) {
    }

    public record ModerateCommentRequest(
            @NotBlank String status
    ) {
    }
}
