package wonit.chainone.backend.domain.log.enums;

public enum LogActionType {
    VIEW_EVALUATION, APPROVE, REJECT, UPDATE_CREDIT_INFO
    VIEW_EVALUATION, APPROVE, REJECT, NOTICE, READ_MESSAGE
    VIEW_EVALUATION, APPROVE, REJECT,
    // 이벤트 신호 등록 (target_id = company_event.id)
    REGISTER_EVENT,
    // 경보 조치 기록 (target_id = alert.id, reason = 조치 종류)
    ALERT_ACTION
}
