package wonit.chainone.backend.domain.credit.dto.response;

import wonit.chainone.backend.domain.credit.enums.LimitApplicationStatus;
import wonit.chainone.backend.domain.credit.enums.ReviewResult;

public record ReviewDecisionResponse(
        Long limitApplicationId,
        LimitApplicationStatus status,
        ReviewResult systemResult,
        ReviewResult reviewResult
) {
}
