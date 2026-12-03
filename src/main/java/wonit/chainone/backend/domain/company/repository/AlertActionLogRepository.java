package wonit.chainone.backend.domain.company.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import wonit.chainone.backend.domain.log.entity.Log;

/** 경보 조치 기록(log.action_type = ALERT_ACTION, target_id = 경보 ID, reason = 조치 종류) 조회 */
public interface AlertActionLogRepository extends JpaRepository<Log, Long> {
    @Query("""
            select l from Log l join fetch l.employee
            where l.actionType = wonit.chainone.backend.domain.log.enums.LogActionType.ALERT_ACTION
              and l.targetId in :alertIds
            order by l.createdAt asc, l.id asc
            """)
    List<Log> findActions(@Param("alertIds") Collection<Long> alertIds);
}
