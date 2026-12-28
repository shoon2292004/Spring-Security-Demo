package com.portal.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.portal.entity.UserSessionEntity;

public interface UserSessionRepository extends JpaRepository<UserSessionEntity, Long> {

	Optional<UserSessionEntity> findByRefreshToken(String refreshTokenHash);

	List<UserSessionEntity> findByUserEmailAndRevokedFalseAndExpiresAtAfterOrderByCreatedAtDesc(
			String userEmail,
			Instant now
	);

	List<UserSessionEntity> findByRevokedFalseAndExpiresAtAfterOrderByCreatedAtDesc(Instant now);

	List<UserSessionEntity> findByUserEmailAndDeviceLabelAndIpAddressAndRevokedFalse(
			String userEmail,
			String deviceLabel,
			String ipAddress
	);

	@Modifying
	@Transactional
	@Query("UPDATE UserSessionEntity s SET s.revoked = true WHERE LOWER(s.userEmail) = LOWER(:email) AND s.revoked = false")
	int revokeAllByUserEmail(@Param("email") String email);

	@Modifying
	@Transactional
	long deleteByRevokedTrueOrExpiresAtBefore(Instant now);
}
