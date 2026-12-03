package wonit.chainone.backend.domain.company.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import wonit.chainone.backend.domain.company.entity.CompanyEvent;

public interface CompanyEventRepository extends JpaRepository<CompanyEvent, Long> {
    @Query("""
            select e from CompanyEvent e join fetch e.company c join fetch e.employee
            where (:companyName is null or lower(c.companyName) like lower(concat('%', :companyName, '%')))
            order by e.createdAt desc, e.id desc
            """)
    List<CompanyEvent> search(@Param("companyName") String companyName);

    @Query("select e from CompanyEvent e join fetch e.company join fetch e.employee where e.id = :id")
    java.util.Optional<CompanyEvent> findWithCompanyById(@Param("id") Long id);
}
