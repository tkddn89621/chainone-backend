package wonit.chainone.backend.domain.company.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import wonit.chainone.backend.domain.company.dto.request.CompanySignupRequest;
import wonit.chainone.backend.domain.company.dto.response.CompanySignupResponse;
import wonit.chainone.backend.domain.company.dto.response.SignupAvailabilityResponse;
import wonit.chainone.backend.domain.company.dto.response.SignupTermResponse;
import wonit.chainone.backend.domain.company.dto.response.IndustryOptionResponse;
import wonit.chainone.backend.domain.company.dto.response.LoginIdCheckResponse;
import wonit.chainone.backend.domain.company.service.CompanySignupService;
import wonit.chainone.backend.global.apiPayload.ApiResponse;
import wonit.chainone.backend.global.code.GeneralSuccessCode;

@RestController
@RequestMapping("/api/v1/companies")
@RequiredArgsConstructor
@Validated
@Tag(name = "기업 가입 API")
public class CompanySignupController {
    private final CompanySignupService companySignupService;

    @GetMapping("/signup/login-id-availability")
    @Operation(summary = "가입 아이디 사용 가능 여부")
    public ApiResponse<SignupAvailabilityResponse> loginIdAvailability(
            @RequestParam @Size(min = 6, max = 20) @Pattern(regexp = "[a-z0-9]+") String loginId) {
        return ApiResponse.onSuccess("아이디 사용 가능 여부를 조회했습니다.",
                companySignupService.loginIdAvailability(loginId));
    }

    @GetMapping("/signup/business-number-availability")
    @Operation(summary = "사업자등록번호 등록 가능 여부")
    public ApiResponse<SignupAvailabilityResponse> businessNumberAvailability(
            @RequestParam @Pattern(regexp = "\\d{10}|\\d{3}-\\d{2}-\\d{5}") String businessNumber) {
        return ApiResponse.onSuccess("사업자등록번호 등록 가능 여부를 조회했습니다.",
                companySignupService.businessNumberAvailability(businessNumber));
    }

    @GetMapping("/signup/terms")
    @Operation(summary = "가입 약관 목록")
    public ApiResponse<List<SignupTermResponse>> terms() {
        return ApiResponse.onSuccess("가입 약관 목록을 조회했습니다.", companySignupService.activeTerms());
    }

    @GetMapping("/signup/industries")
    @Operation(summary = "가입 업종 목록")
    public ApiResponse<List<IndustryOptionResponse>> industries() {
        return ApiResponse.onSuccess("업종 목록을 조회했습니다.", companySignupService.industries());
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "기업 회원가입 신청", description = "기업 정보를 PENDING 상태로 저장하고 약관 동의를 기록합니다.")
    public ApiResponse<CompanySignupResponse> signup(@Valid @RequestBody CompanySignupRequest request) {
        return ApiResponse.onSuccess("기업 가입 신청이 접수되었습니다.", companySignupService.signup(request));
    }

    @GetMapping("/check-id")
    @Operation(summary = "아이디 중복 확인", description = "회원가입 화면에서 입력한 아이디가 이미 쓰이는지 확인합니다. 같은 loginId가 없으면 available이 true입니다.")
    public ApiResponse<LoginIdCheckResponse> checkLoginId(
            @Parameter(description = "확인할 아이디", required = true) @RequestParam @NotBlank String loginId) {
        return ApiResponse.onSuccess(GeneralSuccessCode.OK.getMessage(), companySignupService.checkLoginId(loginId));
    }
}
