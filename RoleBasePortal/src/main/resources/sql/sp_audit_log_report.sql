
USE rolebase_portal;

DROP PROCEDURE IF EXISTS sp_audit_log_report;

DELIMITER $$

CREATE PROCEDURE sp_audit_log_report(
    IN p_actor  VARCHAR(100),
    IN p_action VARCHAR(40),
    IN p_from   DATE,
    IN p_to     DATE
)
BEGIN
    SELECT
        id,
        actor_email,
        action,
        COALESCE(target, '-')                               AS target,
        status_code,
        COALESCE(details, '-')                              AS details,
        COALESCE(ip_address, '-')                           AS ip_address,
        COALESCE(user_agent, '-')                           AS user_agent,
        DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s')        AS created_at_str
    FROM audit_logs
    WHERE (p_actor IS NULL OR p_actor = ''
           OR LOWER(actor_email) LIKE CONCAT('%', LOWER(p_actor), '%'))
      AND (p_action IS NULL OR p_action = '' OR UPPER(p_action) = 'ALL'
           OR UPPER(action) = UPPER(p_action))
      AND (p_from IS NULL OR DATE(created_at) >= p_from)
      AND (p_to   IS NULL OR DATE(created_at) <= p_to)
    ORDER BY created_at DESC;
END$$

DELIMITER ;
