package wonit.chainone.backend.domain.credit.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wonit.chainone.backend.domain.credit.dto.request.ReviewDecisionRequest;
import wonit.chainone.backend.domain.credit.dto.response.ReviewDecisionResponse;
import wonit.chainone.backend.domain.credit.entity.LimitApplication;
import wonit.chainone.backend.domain.credit.enums.LimitApplicationStatus;
import wonit.chainone.backend.domain.credit.enums.ReviewResult;
import wonit.chainone.backend.domain.credit.exception.ReviewErrorCode;
import wonit.chainone.backend.domain.credit.repository.LimitApplicationRepository;
import wonit.chainone.backend.domain.employee.entity.Employee;
import wonit.chainone.backend.domain.employee.enums.EmployeeRole;
import wonit.chainone.backend.domain.employee.service.EmployeeResolver;
import wonit.chainone.backend.domain.log.entity.Log;
import wonit.chainone.backend.domain.log.enums.LogActionType;
import wonit.chainone.backend.domain.log.enums.LogOutcome;
import wonit.chainone.backend.domain.log.repository.LogRepository;
import wonit.chainone.backend.global.exception.GeneralException;
import wonit.chainone.backend.global.security.exception.AuthErrorCode;

/**
 * 심사 확정. 통과(PASS)면 신보 심사 중(PENDING_GUARANTEE), 제외(EXCLUDE)면 은행 심사 제외(BANK_REJECTED)로 바꾸고
 * log에 한 줄 남긴다(PASS = APPROVE, EXCLUDE = REJECT). 시스템 판정과 다르게 확정하면 사유가 필수다.
 */
@Service
@RequiredArgsConstructor
public class ReviewDecisionService {
    private final LimitApplicationRepository applicationRepository;
    private final LogRepository logRepository;
    private final EmployeeResolver employeeResolver;

    @Transactional
    public ReviewDecisionResponse decide(Long applicationId, ReviewDecisionRequest request, Jwt jwt) {
        Employee reviewer = employeeResolver.require(jwt);
        if (reviewer.getRole() != EmployeeRole.REVIEWER) {
            throw new GeneralException(AuthErrorCode.ACCESS_DENIED);
        }
        String reason = request.reason() == null || request.reason().isBlank() ? null : request.reason().trim();
        LimitApplication application = applicationRepository.findForGuarantee(applicationId)
                .orElseThrow(() -> new GeneralException(ReviewErrorCode.APPLICATION_NOT_FOUND));
        if (application.getStatus() != LimitApplicationStatus.SUBMITTED
                && application.getStatus() != LimitApplicationStatus.REVIEWING) {
            throw new GeneralException(ReviewErrorCode.APPLICATION_ALREADY_DECIDED);
        }
        ReviewResult systemResult = application.getSystemResult();
        if (systemResult != null && systemResult != request.reviewResult() && reason == null) {
            throw new GeneralException(ReviewErrorCode.DECISION_REASON_REQUIRED);
        }
        application.decide(request.reviewResult(), reason);
        logRepository.save(Log.builder()
                .actionType(request.reviewResult() == ReviewResult.PASS ? LogActionType.APPROVE : LogActionType.REJECT)
                .outcome(LogOutcome.SUCCESS)
                .reason(reason)
                .targetId(application.getId())
                .company(application.getSupplierCompany())
                .employee(reviewer)
                .build());
        return new ReviewDecisionResponse(application.getId(), application.getStatus(),
                application.getSystemResult(), application.getReviewResult());
    }
}
