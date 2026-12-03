package wonit.chainone.backend.domain.credit.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import wonit.chainone.backend.domain.credit.enums.ReviewResult;

public record ReviewDecisionRequest(
        @NotNull ReviewResult reviewResult,
        @Size(max = 500) String reason
) {
}
