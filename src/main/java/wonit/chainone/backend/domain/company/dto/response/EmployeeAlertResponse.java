package wonit.chainone.backend.domain.company.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record EmployeeAlertResponse(
        Long alertId,
        Long companyId,
        String companyName,
        String industry,
        BigDecimal totalScore,
        String stage,
        List<String> reasons,
        LocalDateTime createdAt,
        LocalDateTime endAt,
        List<Action> actions
) {
    public record Action(String actionType, String employeeName, LocalDateTime createdAt) {
    }
}
