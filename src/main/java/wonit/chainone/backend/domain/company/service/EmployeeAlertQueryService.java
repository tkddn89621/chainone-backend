package wonit.chainone.backend.domain.company.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wonit.chainone.backend.domain.company.dto.response.CompanyEventResponse;
import wonit.chainone.backend.domain.company.dto.response.EmployeeAlertResponse;
import wonit.chainone.backend.domain.company.entity.Alert;
import wonit.chainone.backend.domain.company.entity.CompanyEvent;
import wonit.chainone.backend.domain.company.enums.AlertStage;
import wonit.chainone.backend.domain.company.exception.LoanMonitoringErrorCode;
import wonit.chainone.backend.domain.company.repository.AlertActionLogRepository;
import wonit.chainone.backend.domain.company.repository.AlertRepository;
import wonit.chainone.backend.domain.company.repository.CompanyEventRepository;
import wonit.chainone.backend.domain.employee.service.EmployeeResolver;
import wonit.chainone.backend.domain.log.entity.Log;
import wonit.chainone.backend.global.exception.GeneralException;

/** 여신: 경보 목록·상세 조회, 이벤트 신호 취소 */
@Service
@RequiredArgsConstructor
public class EmployeeAlertQueryService {
    private static final int MAX_ALERTS = 200;

    private final AlertRepository alertRepository;
    private final AlertActionLogRepository actionLogRepository;
    private final CompanyEventRepository eventRepository;
    private final EmployeeResolver employeeResolver;

    @Transactional(readOnly = true)
    public List<EmployeeAlertResponse> alerts(Jwt jwt) {
        employeeResolver.require(jwt);
        List<Alert> alerts = alertRepository.findActivePreview(LocalDateTime.now(), PageRequest.of(0, MAX_ALERTS));
        return toResponses(alerts);
    }

    @Transactional(readOnly = true)
    public EmployeeAlertResponse alert(Long alertId, Jwt jwt) {
        employeeResolver.require(jwt);
        Alert alert = alertRepository.findWithCompanyById(alertId)
                .orElseThrow(() -> new GeneralException(LoanMonitoringErrorCode.ALERT_NOT_FOUND));
        return toResponses(List.of(alert)).get(0);
    }

    // 잘못 등록한 이벤트 신호를 취소 표시한다. 이미 경보 점수에 반영된 값은 되돌리지 않는다.
    @Transactional
    public CompanyEventResponse cancelEvent(Long eventId, Jwt jwt) {
        employeeResolver.require(jwt);
        CompanyEvent event = eventRepository.findWithCompanyById(eventId)
                .orElseThrow(() -> new GeneralException(LoanMonitoringErrorCode.EVENT_NOT_FOUND));
        if (event.isCancelled()) {
            throw new GeneralException(LoanMonitoringErrorCode.EVENT_ALREADY_CANCELLED);
        }
        event.cancel();
        return CompanyEventResponse.from(event);
    }

    private List<EmployeeAlertResponse> toResponses(List<Alert> alerts) {
        if (alerts.isEmpty()) {
            return List.of();
        }
        Map<Long, List<Log>> actions = actionLogRepository
                .findActions(alerts.stream().map(Alert::getId).toList()).stream()
                .collect(Collectors.groupingBy(Log::getTargetId));
        return alerts.stream().map(alert -> new EmployeeAlertResponse(
                alert.getId(),
                alert.getCompany().getId(),
                alert.getCompany().getCompanyName(),
                alert.getCompany().getIndustry() == null ? null : alert.getCompany().getIndustry().getLabel(),
                alert.getTotalScore(),
                AlertStage.of(alert.getTotalScore()).getLabel(),
                reasons(alert.getReasons()),
                alert.getCreatedAt(),
                alert.getEndAt(),
                actions.getOrDefault(alert.getId(), List.of()).stream()
                        .map(log -> new EmployeeAlertResponse.Action(log.getReason(),
                                log.getEmployee() == null ? null : log.getEmployee().getName(), log.getCreatedAt()))
                        .toList())).toList();
    }

    private static List<String> reasons(String reasons) {
        if (reasons == null || reasons.isBlank()) {
            return List.of();
        }
        return Arrays.stream(reasons.split("\\R")).map(String::trim).filter(reason -> !reason.isEmpty()).toList();
    }
}
