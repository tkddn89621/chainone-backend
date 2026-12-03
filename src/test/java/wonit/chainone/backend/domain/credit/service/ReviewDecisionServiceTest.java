package wonit.chainone.backend.domain.credit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import wonit.chainone.backend.domain.company.entity.Company;
import wonit.chainone.backend.domain.credit.dto.request.ReviewDecisionRequest;
import wonit.chainone.backend.domain.credit.dto.response.ReviewDecisionResponse;
import wonit.chainone.backend.domain.credit.entity.LimitApplication;
import wonit.chainone.backend.domain.credit.enums.LimitApplicationStatus;
import wonit.chainone.backend.domain.credit.enums.ReviewResult;
import wonit.chainone.backend.domain.credit.exception.ReviewErrorCode;
import wonit.chainone.backend.domain.credit.repository.LimitApplicationRepository;
import wonit.chainone.backend.domain.employee.entity.Employee;
import wonit.chainone.backend.domain.employee.enums.EmployeeRole;
import wonit.chainone.backend.domain.employee.service.EmployeeResolver;
import wonit.chainone.backend.domain.log.entity.Log;
import wonit.chainone.backend.domain.log.repository.LogRepository;
import wonit.chainone.backend.global.exception.GeneralException;
import wonit.chainone.backend.global.security.exception.AuthErrorCode;

class ReviewDecisionServiceTest {
    private final LimitApplicationRepository applications = mock(LimitApplicationRepository.class);
    private final LogRepository logs = mock(LogRepository.class);
    private final EmployeeResolver employees = mock(EmployeeResolver.class);
    private final Jwt jwt = mock(Jwt.class);
    private final LimitApplication application = mock(LimitApplication.class);
    private final ReviewDecisionService service = new ReviewDecisionService(applications, logs, employees);

    @BeforeEach
    void setUp() {
        when(employees.require(jwt)).thenReturn(employee(EmployeeRole.REVIEWER));
        when(applications.findForGuarantee(31L)).thenReturn(Optional.of(application));
        when(application.getId()).thenReturn(31L);
        when(application.getSupplierCompany()).thenReturn(mock(Company.class));
        when(application.getStatus()).thenReturn(LimitApplicationStatus.SUBMITTED);
        when(application.getSystemResult()).thenReturn(ReviewResult.PASS);
    }

    @Test
    void confirmsSystemResultAndWritesLog() {
        ReviewDecisionResponse response = service.decide(31L, new ReviewDecisionRequest(ReviewResult.PASS, null), jwt);

        verify(application).decide(ReviewResult.PASS, null);
        verify(logs).save(any(Log.class));
        assertEquals(31L, response.limitApplicationId());
    }

    @Test
    void requiresReasonWhenDifferentFromSystemResult() {
        GeneralException error = assertThrows(GeneralException.class,
                () -> service.decide(31L, new ReviewDecisionRequest(ReviewResult.EXCLUDE, " "), jwt));

        assertEquals(ReviewErrorCode.DECISION_REASON_REQUIRED, error.getErrorCode());
        verify(application, never()).decide(any(), any());
    }

    @Test
    void acceptsDifferentResultWithReason() {
        service.decide(31L, new ReviewDecisionRequest(ReviewResult.EXCLUDE, " 세금 체납 "), jwt);

        verify(application).decide(ReviewResult.EXCLUDE, "세금 체납");
    }

    @Test
    void rejectsAlreadyDecidedApplication() {
        when(application.getStatus()).thenReturn(LimitApplicationStatus.PENDING_GUARANTEE);

        GeneralException error = assertThrows(GeneralException.class,
                () -> service.decide(31L, new ReviewDecisionRequest(ReviewResult.PASS, null), jwt));

        assertEquals(ReviewErrorCode.APPLICATION_ALREADY_DECIDED, error.getErrorCode());
    }

    @Test
    void rejectsUnknownApplicationAndNonReviewer() {
        when(applications.findForGuarantee(99L)).thenReturn(Optional.empty());
        assertEquals(ReviewErrorCode.APPLICATION_NOT_FOUND, assertThrows(GeneralException.class,
                () -> service.decide(99L, new ReviewDecisionRequest(ReviewResult.PASS, null), jwt)).getErrorCode());

        when(employees.require(jwt)).thenReturn(employee(EmployeeRole.ADMIN));
        assertEquals(AuthErrorCode.ACCESS_DENIED, assertThrows(GeneralException.class,
                () -> service.decide(31L, new ReviewDecisionRequest(ReviewResult.PASS, null), jwt)).getErrorCode());
    }

    private static Employee employee(EmployeeRole role) {
        return Employee.builder().employeeNumber("E7").name("김심사").password("x").role(role).build();
    }
}
