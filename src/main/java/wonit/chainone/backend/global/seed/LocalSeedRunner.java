package wonit.chainone.backend.global.seed;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import wonit.chainone.backend.domain.account.entity.Account;
import wonit.chainone.backend.domain.account.repository.AccountRepository;
import wonit.chainone.backend.domain.company.entity.Company;
import wonit.chainone.backend.domain.company.entity.CreditInfo;
import wonit.chainone.backend.domain.company.enums.CompanyStatus;
import wonit.chainone.backend.domain.company.enums.Industry;
import wonit.chainone.backend.domain.company.repository.CompanyRepository;
import wonit.chainone.backend.domain.company.repository.CreditInfoRepository;
import wonit.chainone.backend.domain.credit.entity.Grade;
import wonit.chainone.backend.domain.credit.enums.GradeStatus;
import wonit.chainone.backend.domain.credit.enums.GradeTriggerType;
import wonit.chainone.backend.domain.credit.repository.GradeRepository;
import wonit.chainone.backend.domain.employee.entity.Employee;
import wonit.chainone.backend.domain.employee.enums.EmployeeRole;
import wonit.chainone.backend.domain.employee.repository.EmployeeRepository;
import wonit.chainone.backend.domain.term.entity.Term;
import wonit.chainone.backend.domain.term.repository.TermRepository;

/**
 * 로컬·시연용 기본 데이터. 환경변수 LOCAL_SEED=true일 때만 동작한다(기본은 꺼짐).
 * 서버가 뜰 때 "없는 것만" 채운다. 이미 있는 데이터는 건드리지 않으므로 여러 번 실행해도 된다.
 *
 * 채우는 것
 * 1) ENUM 칼럼 값 맞춤 (employee.role, log.action_type) — ddl-auto=update가 새 값을 넣어 주지 않기 때문
 * 2) 행원 3명: review01(심사), loan01(여신), ops01(운영)
 * 3) 약관: 가입용 5개, 한도 신청용 2개
 * 4) 기업이 하나도 없으면 테스트 기업 4곳과 심사 정보·등급
 * 5) 승인된 기업 중 대금 수령 계좌가 없는 곳에 계좌 하나씩
 * 로그인 비밀번호는 모두 test1234
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "seed.local.enabled", havingValue = "true")
public class LocalSeedRunner implements ApplicationRunner {
    private static final String PASSWORD = "test1234";

    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeRepository employeeRepository;
    private final TermRepository termRepository;
    private final CompanyRepository companyRepository;
    private final CreditInfoRepository creditInfoRepository;
    private final GradeRepository gradeRepository;
    private final AccountRepository accountRepository;

    @Override
    public void run(ApplicationArguments args) {
        step("ENUM 칼럼", this::alignEnumColumns);
        step("행원", () -> transactionTemplate.executeWithoutResult(status -> seedEmployees()));
        step("약관", () -> transactionTemplate.executeWithoutResult(status -> seedTerms()));
        step("기업", () -> transactionTemplate.executeWithoutResult(status -> seedCompanies()));
        step("계좌", () -> transactionTemplate.executeWithoutResult(status -> seedAccounts()));
        log.info("[local-seed] 끝. 로그인: 심사 review01 / 여신 loan01 / 운영 ops01, 비밀번호는 모두 {}", PASSWORD);
    }

    // 한 단계가 실패해도 서버는 뜨게 한다 (예: 테이블 구조가 예전 것인 DB)
    private void step(String name, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            log.warn("[local-seed] {} 단계를 건너뜁니다: {}", name, e.getMessage());
        }
    }

    private void alignEnumColumns() {
        jdbcTemplate.execute(
                "ALTER TABLE employee MODIFY COLUMN role ENUM('ADMIN', 'REVIEWER', 'LOAN') NOT NULL");
        jdbcTemplate.execute("ALTER TABLE log MODIFY COLUMN action_type ENUM('VIEW_EVALUATION', 'APPROVE', 'REJECT', "
                + "'UPDATE_CREDIT_INFO', 'NOTICE', 'READ_MESSAGE', 'REGISTER_EVENT', 'ALERT_ACTION') NOT NULL");
    }

    private void seedEmployees() {
        addEmployee("review01", "김심사", EmployeeRole.REVIEWER);
        addEmployee("loan01", "박여신", EmployeeRole.LOAN);
        addEmployee("ops01", "이운영", EmployeeRole.ADMIN);
    }

    private void addEmployee(String employeeNumber, String name, EmployeeRole role) {
        if (employeeRepository.findByEmployeeNumber(employeeNumber).isPresent()) {
            return;
        }
        employeeRepository.save(Employee.builder()
                .employeeNumber(employeeNumber)
                .password(passwordEncoder.encode(PASSWORD))
                .name(name)
                .role(role)
                .build());
        log.info("[local-seed] 행원 추가: {} ({})", employeeNumber, role);
    }

    private void seedTerms() {
        Set<String> existing = termRepository.findAllByActiveTrue().stream()
                .map(term -> term.getTermType() + "|" + term.getTermTitle())
                .collect(Collectors.toSet());
        addTerm(existing, "SERVICE", "체인원 이용약관", true);
        addTerm(existing, "PRIVACY", "개인정보 수집·이용 동의", true);
        addTerm(existing, "PLATFORM_SHARE", "플랫폼 내 거래 정보 공유 동의", true);
        addTerm(existing, "FINANCIAL_INFO", "금융거래정보 제공 동의", false);
        addTerm(existing, "CREDIT_INFO", "신용정보 제공 동의", false);
        addTerm(existing, "LIMIT_APPLICATION", "생산자금 한도 신청 약정", true);
        addTerm(existing, "LIMIT_APPLICATION", "신용보증기금 정보 제공 및 자동 회수 동의", true);
    }

    private void addTerm(Set<String> existing, String type, String title, boolean required) {
        if (existing.contains(type + "|" + title)) {
            return;
        }
        termRepository.save(Term.builder()
                .termType(type).version("1.0").termTitle(title).active(true).required(required).build());
        log.info("[local-seed] 약관 추가: {} / {}", type, title);
    }

    // 기업이 하나도 없는 새 DB에만 테스트 기업을 넣는다
    private void seedCompanies() {
        if (companyRepository.count() > 0) {
            return;
        }
        addCompany("ace", "9010000001", "에이스정밀(주)", Industry.AUTO_PARTS, 12, "5200000000",
                false, false, "0.021", GradeStatus.STABLE);
        addCompany("chungun", "9020000002", "청운테크(주)", Industry.AUTO_PARTS, 7, "2100000000",
                false, false, "0.053", GradeStatus.WATCH);
        addCompany("dongjin", "9030000003", "동진산업(주)", Industry.OTHER_MANUFACTURING, 3, "900000000",
                true, false, "0.094", GradeStatus.EXCLUDED);
        addCompany("woojin", "9040000004", "우진정공(주)", Industry.OTHER_MANUFACTURING, 5, "1500000000",
                false, false, "0.031", GradeStatus.STABLE);
    }

    private void addCompany(String loginId, String businessNumber, String name, Industry industry, int years,
                            String revenue, boolean taxArrears, boolean rehabilitation, String probability,
                            GradeStatus gradeStatus) {
        Company company = companyRepository.save(Company.builder()
                .businessNumber(businessNumber)
                .loginId(loginId)
                .password(passwordEncoder.encode(PASSWORD))
                .companyName(name)
                .ceoName("대표 " + name.charAt(0))
                .industry(industry)
                .status(CompanyStatus.APPROVED)
                .loginFailCount(0)
                .locked(false)
                .establishedOn(LocalDate.now().minusYears(years))
                .address("경기도 화성시 테스트로 1")
                .postalCode("18400")
                .addressDetail("1동")
                .contactName("담당자")
                .contactPhone("010-0000-0000")
                .contactEmail(loginId + "@example.com")
                .orderProgressEmail(true)
                .orderProgressSms(false)
                .supplyChainRiskEmail(true)
                .supplyChainRiskSms(false)
                .build());
        creditInfoRepository.save(CreditInfo.builder()
                .company(company)
                .hasDelinquency(false)
                .hasTaxArrears(taxArrears)
                .hasRehabilitation(rehabilitation)
                .hasBankruptcy(false)
                .businessYears(years)
                .revenue(new BigDecimal(revenue))
                .delinquencyCount(0)
                .totalEquity(new BigDecimal("1000000000"))
                .totalLiabilities(new BigDecimal("1200000000"))
                .build());
        gradeRepository.save(Grade.builder()
                .company(company)
                .defaultProbability(new BigDecimal(probability))
                .gradeStatus(gradeStatus)
                .calculatedAt(LocalDateTime.now())
                .triggerType(GradeTriggerType.MONTHLY)
                .build());
        log.info("[local-seed] 기업 추가: {} ({})", name, loginId);
    }

    private void seedAccounts() {
        List<Company> companies = companyRepository.findAll().stream()
                .filter(company -> company.getStatus() == CompanyStatus.APPROVED)
                .toList();
        for (Company company : companies) {
            if (!accountRepository.findByCompanyIdOrderByIdAsc(company.getId()).isEmpty()) {
                continue;
            }
            // 우리은행(020) 형식의 테스트 계좌번호. 기업 ID로 만들어 겹치지 않게 한다
            String accountCode = String.format("1005-%03d-%06d", company.getId() % 1000, company.getId());
            accountRepository.save(Account.builder()
                    .company(company).bankCode("020").accountCode(accountCode).build());
            log.info("[local-seed] 계좌 추가: {} {}", company.getCompanyName(), accountCode);
        }
    }
}
