package com.schoolparent.backend.score;

import com.schoolparent.backend.audit.OperationLogService;
import com.schoolparent.backend.auth.UserPrincipal;
import com.schoolparent.backend.common.BusinessException;
import com.schoolparent.backend.common.RoleGuard;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class ScoreService {

    private final ScoreRepository repository;
    private final OperationLogService operationLogService;

    public ScoreService(ScoreRepository repository, OperationLogService operationLogService) {
        this.repository = repository;
        this.operationLogService = operationLogService;
    }

    @Transactional
    public Map<String, Object> createExam(UserPrincipal user, Long classId, String examName, String subjectName, String termLabel, LocalDate examDate, HttpServletRequest request) {
        RoleGuard.requireTeacherOrAdmin(user);
        repository.createExam(user.schoolId(), classId, examName, subjectName, termLabel, examDate, user.userId());
        Long examId = repository.lastId();
        operationLogService.log(user, "score", "create_exam", "exam", examId, "success", "{\"subject\":\"" + subjectName + "\"}", request);
        return Map.of("examId", examId);
    }

    @Transactional
    public void saveScore(UserPrincipal user, Long examId, Long studentId, Double scoreValue, String commentText, HttpServletRequest request) {
        RoleGuard.requireTeacherOrAdmin(user);
        repository.upsertScore(examId, studentId, scoreValue, commentText, user.userId());
        operationLogService.log(user, "score", "save_score", "exam", examId, "success", "{\"studentId\":" + studentId + "}", request);
    }

    @Transactional
    public void publishExam(UserPrincipal user, Long examId, HttpServletRequest request) {
        RoleGuard.requireAny(user, "school_admin", "homeroom_teacher");
        repository.markExamReviewing(examId);
        int updated = repository.publishExam(examId, user.userId());
        repository.markScoresPublishedByExam(examId, user.userId());
        if (updated == 0) {
            throw BusinessException.notFound("考试不存在");
        }
        operationLogService.log(user, "score", "publish_exam", "exam", examId, "success", "{}", request);
    }

    @Transactional
    public void reviseScore(UserPrincipal user, Long scoreId, Double scoreValue, String comment, String reason, HttpServletRequest request) {
        RoleGuard.requireAny(user, "school_admin", "homeroom_teacher");
        int updated = repository.updateScoreWithRevision(scoreId, scoreValue, comment, reason, user.userId());
        if (updated == 0) {
            throw BusinessException.notFound("成绩记录不存在");
        }
        operationLogService.log(user, "score", "revise_score", "score", scoreId, "success", "{\"reason\":\"" + reason + "\"}", request);
    }

    public List<Map<String, Object>> listScores(UserPrincipal user, Long examId, Long studentId) {
        if ("parent".equals(user.roleCode())) {
            return repository.listScoresForParent(user.userId(), examId, studentId);
        }
        return repository.listScoresForStaff(user.schoolId(), examId, studentId);
    }

    public Map<String, Object> addAccessLog(UserPrincipal user, Long scoreId, String actionType, HttpServletRequest request) {
        if ("parent".equals(user.roleCode())) {
            Integer visible = repository.countScoreVisibleToParent(scoreId, user.userId());
            if (visible == null || visible == 0) {
                throw BusinessException.forbidden("无权访问该成绩记录");
            }
        }
        String watermark = user.realName() + "-" + user.userId() + "-" + java.time.LocalDateTime.now();
        repository.insertAccessLog(
                user.schoolId(),
                scoreId,
                user.userId(),
                actionType,
                watermark,
                request.getRemoteAddr(),
                request.getHeader("User-Agent")
        );
        return Map.of("watermarkText", watermark);
    }
}
