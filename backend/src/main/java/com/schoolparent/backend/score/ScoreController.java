package com.schoolparent.backend.score;

import com.schoolparent.backend.auth.AuthController;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/scores")
public class ScoreController {

    private final ScoreService service;

    public ScoreController(ScoreService service) {
        this.service = service;
    }

    @PostMapping("/exams")
    public ApiResponse<Map<String, Object>> createExam(@RequestBody @Validated CreateExamRequest request, HttpServletRequest servletRequest) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok("考试已创建", service.createExam(
                user,
                request.classId(),
                request.examName(),
                request.subjectName(),
                request.termLabel(),
                request.examDate(),
                servletRequest
        ));
    }

    @PostMapping("/entries")
    public ApiResponse<Void> saveScore(@RequestBody @Validated SaveScoreRequest request, HttpServletRequest servletRequest) {
        UserPrincipal user = AuthController.currentUser();
        service.saveScore(user, request.examId(), request.studentId(), request.scoreValue(), request.commentText(), servletRequest);
        return ApiResponse.ok("成绩已保存", null);
    }

    @PostMapping("/exams/{examId}/publish")
    public ApiResponse<Void> publish(@PathVariable Long examId, HttpServletRequest servletRequest) {
        UserPrincipal user = AuthController.currentUser();
        service.publishExam(user, examId, servletRequest);
        return ApiResponse.ok("成绩已发布", null);
    }

    @PostMapping("/{scoreId}/revise")
    public ApiResponse<Void> revise(@PathVariable Long scoreId, @RequestBody @Validated ReviseScoreRequest request, HttpServletRequest servletRequest) {
        UserPrincipal user = AuthController.currentUser();
        service.reviseScore(user, scoreId, request.scoreValue(), request.commentText(), request.reason(), servletRequest);
        return ApiResponse.ok("成绩更正已完成", null);
    }

    @GetMapping("/list")
    public ApiResponse<List<Map<String, Object>>> list(
            @RequestParam(required = false) Long examId,
            @RequestParam(required = false) Long studentId
    ) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok(service.listScores(user, examId, studentId));
    }

    @PostMapping("/{scoreId}/access-log")
    public ApiResponse<Map<String, Object>> accessLog(
            @PathVariable Long scoreId,
            @RequestBody @Validated AccessLogRequest request,
            HttpServletRequest servletRequest
    ) {
        UserPrincipal user = AuthController.currentUser();
        return ApiResponse.ok(service.addAccessLog(user, scoreId, request.actionType(), servletRequest));
    }

    public record CreateExamRequest(
            @NotNull Long classId,
            @NotBlank String examName,
            @NotBlank String subjectName,
            @NotBlank String termLabel,
            @NotNull LocalDate examDate
    ) {
    }

    public record SaveScoreRequest(
            @NotNull Long examId,
            @NotNull Long studentId,
            @NotNull Double scoreValue,
            String commentText
    ) {
    }

    public record ReviseScoreRequest(
            @NotNull Double scoreValue,
            String commentText,
            @NotBlank @Size(max = 255) String reason
    ) {
    }

    public record AccessLogRequest(
            @NotBlank String actionType
    ) {
    }
}
