package wonit.chainone.backend.domain.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import wonit.chainone.backend.domain.auth.dto.response.BankNetworkResponse;
import wonit.chainone.backend.global.apiPayload.ApiResponse;

/**
 * 은행 로그인 화면이 열릴 때 접속 망을 확인한다.
 * BANK_ALLOWED_IP_PREFIXES(쉼표 구분, 예: "10.,192.168.")가 비어 있으면 모든 주소를 내부망으로 본다.
 */
@RestController
@RequestMapping("/api/v1/auth/employees")
@Tag(name = "Auth API")
public class BankNetworkController {
    private final List<String> allowedPrefixes;

    public BankNetworkController(@Value("${BANK_ALLOWED_IP_PREFIXES:}") String allowedPrefixes) {
        this.allowedPrefixes = Arrays.stream(allowedPrefixes.split(","))
                .map(String::trim).filter(prefix -> !prefix.isEmpty()).toList();
    }

    @GetMapping("/network")
    @Operation(summary = "은행 접속 망 확인", description = "요청 주소가 은행 내부망인지 알려줍니다. 로그인 전에 호출합니다.")
    public ApiResponse<BankNetworkResponse> network(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = forwarded == null || forwarded.isBlank()
                ? request.getRemoteAddr() : forwarded.split(",")[0].trim();
        boolean allowed = allowedPrefixes.isEmpty() || allowedPrefixes.stream().anyMatch(ip::startsWith);
        return ApiResponse.onSuccess("접속 망을 확인했습니다.",
                new BankNetworkResponse(allowed, allowed ? "우리은행 내부망" : "외부망 (인터넷)", ip));
    }
}
