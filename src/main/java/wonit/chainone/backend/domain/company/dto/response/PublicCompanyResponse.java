package wonit.chainone.backend.domain.company.dto.response;

import java.time.LocalDate;
import wonit.chainone.backend.domain.company.enums.Industry;

public record PublicCompanyResponse(
        Long companyId, String companyName, String ceoName, String industry, String businessNo,
        LocalDate establishedOn, String address, String phone, String companyUrl, String stockCode
) {
    // 조회 쿼리(JPQL)에서 쓰는 생성자. 업종은 화면에 보이는 이름(label)으로 내려준다.
    public PublicCompanyResponse(
            Long companyId, String companyName, String ceoName, Industry industry, String businessNo,
            LocalDate establishedOn, String address, String phone, String companyUrl, String stockCode) {
        this(companyId, companyName, ceoName, industry == null ? null : industry.getLabel(), businessNo,
                establishedOn, address, phone, companyUrl, stockCode);
    }
}
