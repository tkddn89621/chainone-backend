package wonit.chainone.backend.domain.loan.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import wonit.chainone.backend.domain.loan.enums.LoanStatus;

public record CompanyLoanResponse(
        Long loanId,
        Long orderId,
        String orderNumber,
        String itemName,
        BigDecimal loanAmount,
        LoanStatus status,
        LocalDateTime createdAt,
        LocalDate loanExecutionDate,
        LocalDate loanExpirationDate,
        LocalDateTime repaidAt,
        // 보류 사유 (status가 HOLD일 때만 값이 있음)
        String reviewReason
) {
}
