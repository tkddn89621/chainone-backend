package wonit.chainone.backend.domain.credit.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import wonit.chainone.backend.domain.credit.dto.request.ReviewDecisionRequest;
import wonit.chainone.backend.domain.credit.dto.response.ReviewDecisionResponse;
import wonit.chainone.backend.domain.credit.service.ReviewDecisionService;
import wonit.chainone.backend.global.apiPayload.ApiResponse;

@RestController
@RequestMapping("/api/v1/employees/limit-applications")
@RequiredArgsConstructor
@Tag(name = "행원 심사 API")
public class EmployeeReviewDecisionController {
    private final ReviewDecisionService decisionService;

    @PostMapping("/{id}/decision")
    @Operation(summary = "심사 확정",
            description = "담당자가 한도 심사 판정을 확정합니다. PASS면 신보 심사 중, EXCLUDE면 제외로 바뀝니다. "
                    + "시스템 판정과 다르게 확정하면 reason이 필수입니다. 심사 역할(REVIEWER)만 쓸 수 있습니다.")
    public ApiResponse<ReviewDecisionResponse> decide(@PathVariable Long id,
                                                      @Valid @RequestBody ReviewDecisionRequest request,
                                                      @AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.onSuccess("심사 판정을 확정했습니다.", decisionService.decide(id, request, jwt));
    }
}
