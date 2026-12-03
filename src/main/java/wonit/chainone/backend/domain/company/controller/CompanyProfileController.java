package wonit.chainone.backend.domain.company.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import wonit.chainone.backend.domain.company.dto.request.PasswordChangeRequest;
import wonit.chainone.backend.domain.company.dto.response.CompanyProfileResponse;
import wonit.chainone.backend.domain.company.service.CompanyProfileService;
import wonit.chainone.backend.global.apiPayload.ApiResponse;

@RestController
@RequestMapping("/api/v1/companies")
@RequiredArgsConstructor
@Tag(name = "기업 내 정보 API")
public class CompanyProfileController {
    private final CompanyProfileService profileService;

    @GetMapping("/me")
    @Operation(summary = "내 기업 정보 조회", description = "로그인한 기업의 기본 정보와 약관 동의 현황입니다.")
    public ApiResponse<CompanyProfileResponse> me(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.onSuccess("내 기업 정보를 조회했습니다.", profileService.me(jwt));
    }

    @PatchMapping("/password")
    @Operation(summary = "비밀번호 변경", description = "현재 비밀번호를 확인한 뒤 새 비밀번호로 바꿉니다.")
    public ApiResponse<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request,
                                            @AuthenticationPrincipal Jwt jwt) {
        profileService.changePassword(request, jwt);
        return ApiResponse.onSuccess("비밀번호를 변경했습니다.");
    }
}
