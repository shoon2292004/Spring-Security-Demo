package com.portal.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class AuditLogReportRow {
	private long id;
	private String createdAtStr;
	private String actorEmail;
	private String action;
	private String target;
	private int statusCode;
	private String ipAddress;
	private String userAgent;
	private String details;
}
