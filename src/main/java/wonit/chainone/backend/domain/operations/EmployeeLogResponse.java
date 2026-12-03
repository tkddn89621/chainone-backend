package wonit.chainone.backend.domain.operations;

import java.time.LocalDateTime;
import wonit.chainone.backend.domain.employee.enums.EmployeeRole;
import wonit.chainone.backend.domain.log.enums.LogActionType;
import wonit.chainone.backend.domain.log.enums.LogOutcome;

public record EmployeeLogResponse(Long logId, LocalDateTime createdAt, String employeeName,
                                  EmployeeRole employeeRole, LogActionType actionType, LogOutcome outcome,
                                  String content, String target, String reason) {
    public static EmployeeLogResponse of(Long logId, LocalDateTime createdAt, String employeeName,
                                         EmployeeRole employeeRole, LogActionType actionType, LogOutcome outcome,
                                         String target, String reason) {
        String content = switch (actionType) {
            case VIEW_EVALUATION -> "조회";
            case APPROVE -> "승인";
            case REJECT -> "반려";
            case UPDATE_CREDIT_INFO -> "심사 정보 수정";
            case NOTICE -> "공지 등록";
            case READ_MESSAGE -> "알림 확인";
            case REGISTER_EVENT -> "이벤트 신호 등록";
            case ALERT_ACTION -> "경보 조치";
        };
        return new EmployeeLogResponse(logId, createdAt, employeeName, employeeRole, actionType, outcome,
                content, target, reason);
    }
}
