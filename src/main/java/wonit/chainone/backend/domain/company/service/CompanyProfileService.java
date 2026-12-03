package wonit.chainone.backend.domain.company.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wonit.chainone.backend.domain.account.repository.AccountRepository;
import wonit.chainone.backend.domain.company.dto.request.PasswordChangeRequest;
import wonit.chainone.backend.domain.company.dto.response.CompanyProfileResponse;
import wonit.chainone.backend.domain.company.entity.Company;
import wonit.chainone.backend.domain.company.exception.CompanyProfileErrorCode;
import wonit.chainone.backend.domain.company.repository.CompanyRepository;
import wonit.chainone.backend.domain.term.repository.CompanyTermRepository;
import wonit.chainone.backend.global.exception.GeneralException;
import wonit.chainone.backend.global.security.CurrentCompany;

/** 기업 - 내 정보: 내 기업 정보 조회, 비밀번호 변경 */
@Service
@RequiredArgsConstructor
public class CompanyProfileService {
    private final CompanyRepository companyRepository;
    private final CompanyTermRepository companyTermRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public CompanyProfileResponse me(Jwt jwt) {
        Company company = requireCompany(jwt);
        List<CompanyProfileResponse.TermItem> terms = companyTermRepository
                .findAllByCompanyWithTerm(company.getId()).stream()
                .map(companyTerm -> new CompanyProfileResponse.TermItem(
                        companyTerm.getTerm().getId(),
                        companyTerm.getTerm().getTermType(),
                        companyTerm.getTerm().getTermTitle(),
                        Boolean.TRUE.equals(companyTerm.getTerm().getRequired()),
                        Boolean.TRUE.equals(companyTerm.getAgreed()),
                        companyTerm.getUpdatedAt() == null ? companyTerm.getCreatedAt() : companyTerm.getUpdatedAt()))
                .toList();
        return new CompanyProfileResponse(company.getId(), company.getLoginId(), company.getCompanyName(),
                company.getBusinessNumber(), company.getCeoName(),
                company.getIndustry() == null ? null : company.getIndustry().getLabel(),
                company.getPostalCode(), company.getAddress(), company.getAddressDetail(),
                company.getContactName(), company.getContactPhone(), company.getContactEmail(),
                company.getCreatedAt(), terms,
                accountRepository.findByCompanyIdOrderByIdAsc(company.getId()).stream()
                        .map(account -> new CompanyProfileResponse.AccountItem(
                                account.getId(), account.getBankCode(), account.getAccountCode()))
                        .toList());
    }

    @Transactional
    public void changePassword(PasswordChangeRequest request, Jwt jwt) {
        Company company = requireCompany(jwt);
        if (!passwordEncoder.matches(request.currentPassword(), company.getPassword())) {
            throw new GeneralException(CompanyProfileErrorCode.PASSWORD_MISMATCH);
        }
        if (passwordEncoder.matches(request.newPassword(), company.getPassword())) {
            throw new GeneralException(CompanyProfileErrorCode.PASSWORD_UNCHANGED);
        }
        company.changePassword(passwordEncoder.encode(request.newPassword()));
    }

    private Company requireCompany(Jwt jwt) {
        return companyRepository.findById(CurrentCompany.id(jwt))
                .orElseThrow(() -> new GeneralException(CompanyProfileErrorCode.COMPANY_NOT_FOUND));
    }
}
