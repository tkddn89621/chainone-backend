package wonit.chainone.backend.domain.company.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import wonit.chainone.backend.domain.company.dto.response.CompanyEventResponse;
import wonit.chainone.backend.domain.company.dto.response.EmployeeAlertResponse;
import wonit.chainone.backend.domain.company.service.EmployeeAlertQueryService;
import wonit.chainone.backend.global.apiPayload.ApiResponse;

@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
@Tag(name = "여신 모니터링 API")
public class EmployeeAlertQueryController {
    private final EmployeeAlertQueryService alertQueryService;

    @GetMapping("/alerts")
    @Operation(summary = "경보 목록 조회", description = "진행 중인 경보를 점수가 높은 순으로 조회합니다.")
    public ApiResponse<List<EmployeeAlertResponse>> alerts(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.onSuccess("경보 목록을 조회했습니다.", alertQueryService.alerts(jwt));
    }

    @GetMapping("/alerts/{id}")
    @Operation(summary = "경보 상세 조회", description = "경보 한 건과 조치 기록을 조회합니다.")
    public ApiResponse<EmployeeAlertResponse> alert(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.onSuccess("경보를 조회했습니다.", alertQueryService.alert(id, jwt));
    }

    @PostMapping("/company-events/{id}/cancel")
    @Operation(summary = "이벤트 신호 취소", description = "잘못 등록한 이벤트 신호를 취소 표시합니다.")
    public ApiResponse<CompanyEventResponse> cancelEvent(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.onSuccess("이벤트 신호를 취소했습니다.", alertQueryService.cancelEvent(id, jwt));
    }
}
