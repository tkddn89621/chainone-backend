package wonit.chainone.backend.domain.term.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import wonit.chainone.backend.domain.company.dto.response.SignupTermResponse;
import wonit.chainone.backend.domain.company.service.CompanySignupService;
import wonit.chainone.backend.global.apiPayload.ApiResponse;

@RestController
@RequestMapping("/api/v1/terms")
@RequiredArgsConstructor
@Tag(name = "약관 API")
public class TermController {
    private final CompanySignupService companySignupService;

    @GetMapping
    @Operation(summary = "약관 목록 조회", description = "사용 중인 약관 목록입니다. 가입 화면의 /companies/signup/terms와 같은 내용입니다.")
    public ApiResponse<List<SignupTermResponse>> terms() {
        return ApiResponse.onSuccess("약관 목록을 조회했습니다.", companySignupService.activeTerms());
    }
}
