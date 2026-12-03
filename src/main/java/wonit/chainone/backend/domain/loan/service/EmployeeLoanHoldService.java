package wonit.chainone.backend.domain.loan.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wonit.chainone.backend.domain.employee.entity.Employee;
import wonit.chainone.backend.domain.employee.service.EmployeeResolver;
import wonit.chainone.backend.domain.loan.dto.request.LoanHoldRequest;
import wonit.chainone.backend.domain.loan.dto.response.LoanHoldResponse;
import wonit.chainone.backend.domain.loan.entity.Loan;
import wonit.chainone.backend.domain.loan.enums.LoanStatus;
import wonit.chainone.backend.domain.loan.exception.LoanApprovalErrorCode;
import wonit.chainone.backend.domain.loan.repository.LoanRepository;
import wonit.chainone.backend.domain.log.entity.Log;
import wonit.chainone.backend.domain.log.enums.LogActionType;
import wonit.chainone.backend.domain.log.enums.LogOutcome;
import wonit.chainone.backend.domain.log.repository.LogRepository;
import wonit.chainone.backend.global.exception.GeneralException;

/**
 * 대출 보류. 승인 대기(REQUESTED) 대출을 보류(HOLD)로 바꾸고 사유를 남긴다.
 * 보류 전용 기록 종류가 없어 log에는 REJECT로 남기고 reason에 "보류: 사유"를 적는다.
 */
@Service
@RequiredArgsConstructor
public class EmployeeLoanHoldService {
    private final LoanRepository loanRepository;
    private final LogRepository logRepository;
    private final EmployeeResolver employeeResolver;

    @Transactional
    public LoanHoldResponse hold(Long loanId, LoanHoldRequest request, Jwt jwt) {
        Employee employee = employeeResolver.require(jwt);
        Loan loan = loanRepository.findForApproval(loanId)
                .orElseThrow(() -> new GeneralException(LoanApprovalErrorCode.LOAN_NOT_FOUND));
        if (loan.getStatus() != LoanStatus.REQUESTED) {
            throw new GeneralException(LoanApprovalErrorCode.LOAN_NOT_REQUESTED);
        }
        String reason = request.reason().trim();
        loan.hold(employee, reason);
        logRepository.save(Log.builder()
                .actionType(LogActionType.REJECT)
                .outcome(LogOutcome.SUCCESS)
                .reason("보류: " + reason)
                .targetId(loan.getId())
                .company(loan.getOrder().getSupplier())
                .employee(employee)
                .build());
        return new LoanHoldResponse(loan.getId(), loan.getStatus(), loan.getReviewReason(), employee.getName());
    }
}
