package wonit.chainone.backend.domain.company.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record CompanyProfileResponse(
        Long companyId,
        String loginId,
        String companyName,
        String businessNo,
        String ceoName,
        String industry,
        String postalCode,
        String address,
        String addressDetail,
        String contactName,
        String contactPhone,
        String contactEmail,
        LocalDateTime createdAt,
        List<TermItem> terms
) {
    public record TermItem(Long termId, String termType, String termTitle, boolean required,
                           boolean agreed, LocalDateTime agreedAt) {
    }
}
