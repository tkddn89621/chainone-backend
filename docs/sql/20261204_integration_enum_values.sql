-- 2026-12-04 브랜치 통합 후 이미 만들어진 DB에 한 번 실행한다.
-- ddl-auto=update는 ENUM 칼럼에 새 값을 넣어 주지 않아서, 실행하지 않으면 새 값을 저장할 때 오류가 난다.

-- 1) 행원 역할에 여신(LOAN) 추가: ADMIN = 운영, REVIEWER = 심사, LOAN = 여신
ALTER TABLE employee
    MODIFY COLUMN role ENUM('ADMIN', 'REVIEWER', 'LOAN') NOT NULL;

-- 2) 처리 기록 종류: 브랜치마다 따로 추가한 값을 한 번에 맞춘다
ALTER TABLE log
    MODIFY COLUMN action_type ENUM('VIEW_EVALUATION', 'APPROVE', 'REJECT', 'UPDATE_CREDIT_INFO',
        'NOTICE', 'READ_MESSAGE', 'REGISTER_EVENT', 'ALERT_ACTION') NOT NULL;
