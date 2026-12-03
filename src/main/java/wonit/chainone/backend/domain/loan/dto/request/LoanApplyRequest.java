package wonit.chainone.backend.domain.loan.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record LoanApplyRequest(
        @NotNull @Positive Long orderId,
        // 신청 금액(원). 비우면 받을 수 있는 최대 금액(발주금액의 80%와 한도 잔액 중 작은 값)으로 신청한다
        @Positive BigDecimal amount
) {
}
