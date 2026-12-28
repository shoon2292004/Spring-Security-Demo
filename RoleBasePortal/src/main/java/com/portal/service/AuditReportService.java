package com.portal.service;

import java.io.InputStream;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.portal.dto.AuditLogReportRow;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

@Service
public class AuditReportService {

	private final DataSource dataSource;
	private volatile JasperReport compiledTemplate;

	public AuditReportService(DataSource dataSource) {
		this.dataSource = dataSource;
	}

	/**
	 * Calls MySQL stored procedure sp_audit_log_report and renders a PDF via JasperReports.
	 */
	public byte[] generateAuditReportPdf(
			String actorQuery,
			String actionFilter,
			LocalDate fromDate,
			LocalDate toDate,
			String generatedBy) throws Exception {

		String safeActor = (actorQuery != null) ? actorQuery.trim() : "";
		String safeAction = (actionFilter != null && !actionFilter.isBlank())
				? actionFilter.trim().toUpperCase()
				: "ALL";

		// 1. Fetch rows from MySQL Stored Procedure
		List<AuditLogReportRow> rows = fetchRowsFromStoredProcedure(safeActor, safeAction, fromDate, toDate);

		// 2. Compile (and cache) the .jrxml template
		JasperReport report = getCompiledReport();

		// 3. Build header parameters
		String dateRangeLabel;
		if (fromDate != null && toDate != null) {
			dateRangeLabel = fromDate + " to " + toDate;
		} else if (fromDate != null) {
			dateRangeLabel = "From " + fromDate;
		} else if (toDate != null) {
			dateRangeLabel = "Up to " + toDate;
		} else {
			dateRangeLabel = "All Time";
		}

		Map<String, Object> params = new HashMap<>();
		params.put("GENERATED_BY", (generatedBy != null && !generatedBy.isBlank()) ? generatedBy : "SUPERADMIN");
		params.put("GENERATED_AT", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
		params.put("FILTER_ACTOR", safeActor.isEmpty() ? "All Users" : safeActor);
		params.put("FILTER_ACTION", safeAction);
		params.put("FILTER_DATE_RANGE", dateRangeLabel);

		// 4. Fill report and export to PDF bytes
		JRBeanCollectionDataSource ds = new JRBeanCollectionDataSource(rows);
		JasperPrint print = JasperFillManager.fillReport(report, params, ds);
		return JasperExportManager.exportReportToPdf(print);
	}

	private List<AuditLogReportRow> fetchRowsFromStoredProcedure(
			String actor,
			String action,
			LocalDate fromDate,
			LocalDate toDate) throws Exception {
		List<AuditLogReportRow> rows = new ArrayList<>();
		String sql = "{call sp_audit_log_report(?, ?, ?, ?)}";

		try (Connection conn = dataSource.getConnection();
				CallableStatement stmt = conn.prepareCall(sql)) {

			stmt.setString(1, actor);
			stmt.setString(2, action);
			if (fromDate != null) {
				stmt.setDate(3, Date.valueOf(fromDate));
			} else {
				stmt.setNull(3, Types.DATE);
			}
			if (toDate != null) {
				stmt.setDate(4, Date.valueOf(toDate));
			} else {
				stmt.setNull(4, Types.DATE);
			}

			try (ResultSet rs = stmt.executeQuery()) {
				while (rs.next()) {
					rows.add(new AuditLogReportRow(
							rs.getLong("id"),
							rs.getString("created_at_str"),
							rs.getString("actor_email"),
							rs.getString("action"),
							rs.getString("target"),
							rs.getInt("status_code"),
							rs.getString("ip_address"),
							rs.getString("user_agent"),
							rs.getString("details")
					));
				}
			}
		}
		return rows;
	}

	private JasperReport getCompiledReport() throws Exception {
		if (compiledTemplate == null) {
			synchronized (this) {
				if (compiledTemplate == null) {
					try (InputStream is = new ClassPathResource("reports/audit_log_report.jrxml").getInputStream()) {
						compiledTemplate = JasperCompileManager.compileReport(is);
					}
				}
			}
		}
		return compiledTemplate;
	}
}
