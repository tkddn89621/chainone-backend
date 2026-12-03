package wonit.chainone.backend.domain.loan.dto.response;

import wonit.chainone.backend.domain.loan.enums.LoanStatus;

public record LoanHoldResponse(
        Long loanId,
        LoanStatus status,
        String reviewReason,
        String employeeName
) {
}
