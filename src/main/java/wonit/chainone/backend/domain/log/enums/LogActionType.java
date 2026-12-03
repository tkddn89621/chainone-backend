package wonit.chainone.backend.domain.log.enums;

public enum LogActionType {
    VIEW_EVALUATION, APPROVE, REJECT,
    // 기업 심사 정보 수정 (target_id = 새 credit_info.id)
    UPDATE_CREDIT_INFO,
    NOTICE, READ_MESSAGE,
    // 이벤트 신호 등록 (target_id = company_event.id)
    REGISTER_EVENT,
    // 경보 조치 기록 (target_id = alert.id, reason = 조치 종류)
    ALERT_ACTION
}
