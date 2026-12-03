package wonit.chainone.backend.domain.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 로그인 응답. 토큰과 함께 화면 머리글에 쓸 계정 정보를 내려준다.
 * accountType: COMPANY | EMPLOYEE, role: COMPANY | ADMIN | REVIEWER | LOAN
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LoginResponse(
        String accessToken,
        String accountType,
        Long accountId,
        String loginId,
        String name,
        String role
) {
    public LoginResponse(String accessToken) {
        this(accessToken, null, null, null, null, null);
    }
}
