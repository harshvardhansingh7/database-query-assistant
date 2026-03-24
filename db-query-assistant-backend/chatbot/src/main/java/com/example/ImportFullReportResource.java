package com.example;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ImportFullReportResource {

    private static final Logger log = LoggerFactory.getLogger(ImportFullReportResource.class);

    private final OllamaChatModel chatModel;
    private final JdbcTemplate jdbcTemplate;

    private static final Set<String> ALLOWED_COLUMNS = Set.of(
            "id","job_no","invoice_no","invoice_serial_no","item_sl_no","invoice_date",
            "invoice_value","inco_terms","pd_bond_no","pd_bond_debit",
            "installation_certificate_no","po_no","description_of_goods",
            "cargo_category","material_code","hsn_code","invoice_currency",
            "unit_price","quantity","unit_of_measurement","amount_fc","exchange_rate",
            "amount_inr","other_charges_allocation","adjustment","assessable_value",
            "license_no","license_serial_no","bond_no","qty_consumption_from_license",
            "uom_as_per_license","rate_sl_no","rate_structure",
            "effective_rate_of_duty","creditable_tax_percent","creditable_tax_amount",
            "non_creditable_tax_percent","non_creditable_tax_amount","customs_duty",
            "anti_dumping_duty","additional_tax_1","additional_tax_2","additional_tax_3",
            "total_duties","mode_of_duty_payment","merit","scrip","epcg","aa","check","remarks"
    );

    public ImportFullReportResource(
            OllamaChatModel chatModel,
            JdbcTemplate jdbcTemplate
    ) {
        this.chatModel = chatModel;
        this.jdbcTemplate = jdbcTemplate;
    }

    /* ================= ENTRY ================= */

    public String processQuestion(String question, boolean isAdmin) {

        if (isForbidden(question)) {
            return "❌ Only read-only queries are allowed.";
        }

        List<String> questions = splitQuestions(question);
        StringBuilder finalResponse = new StringBuilder();

        for (String q : questions) {

            String sql = generateSql(q);

            log.info("Q: {}", q);
            log.info("SQL: {}", sql);

            if (!isValidSql(sql)) {
                finalResponse.append("👉 ").append(q).append("\n");
                finalResponse.append("❌ Invalid query generated.\n\n");
                continue;
            }

            try {
                List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);

                finalResponse.append("👉 ").append(q).append("\n");
                finalResponse.append(formatResponse(rows)).append("\n\n");

            } catch (Exception e) {
                log.error("SQL execution failed", e);
                finalResponse.append("👉 ").append(q).append("\n");
                finalResponse.append("❌ Error executing query.\n\n");
            }
        }

        finalResponse.append("What more help do you want?");
        return finalResponse.toString();
    }

    /* ================= QUESTION SPLIT ================= */

    private List<String> splitQuestions(String question) {
        return Arrays.stream(question.split("[?.]"))
                .map(String::trim)
                .filter(q -> !q.isEmpty())
                .collect(Collectors.toList());
    }

    /* ================= SQL GENERATION ================= */

    private String generateSql(String question) {

        String prompt = """
You are a strict MySQL query generator.

Table: import_full_report

Columns:
%s

STRICT RULES:
- Output ONLY SQL
- NO explanation
- NO markdown
- ONLY one SELECT statement
- ALWAYS end with semicolon
- Prefer explicit columns instead of SELECT *
- Use LIMIT 50 for large results

LOGIC RULES:
- Use ORDER BY ... DESC LIMIT 1 for highest/latest
- Use GROUP BY for aggregation queries
- Use correct column names ONLY

Question:
"%s"
""".formatted(ALLOWED_COLUMNS, question);

        ChatResponse response = chatModel.call(new Prompt(prompt));
        return extractSql(response.getResult().getOutput().getText());
    }

    /* ================= SQL CLEANING ================= */

    private String extractSql(String raw) {

        if (raw == null) return null;

        raw = raw.replace("```sql", "")
                .replace("```", "")
                .trim();

        int start = raw.toLowerCase().indexOf("select");
        if (start == -1) return null;

        String sql = raw.substring(start);

        int end = sql.indexOf(";");
        if (end != -1) {
            sql = sql.substring(0, end + 1);
        }

        return sql.trim();
    }

    /* ================= VALIDATION ================= */

    private boolean isValidSql(String sql) {

        if (sql == null) return false;

        String s = sql.toLowerCase().trim();

        if (!s.startsWith("select")) return false;

        if (!s.contains("from import_full_report")) return false;

        if (s.contains("update") || s.contains("delete") ||
                s.contains("insert") || s.contains("drop") ||
                s.contains("alter")) return false;

        if (s.contains("this query") || s.contains("explain")) return false;

        return true;
    }

    /* ================= SAFETY ================= */

    private boolean isForbidden(String q) {
        String s = q.toLowerCase();
        return s.contains("update") || s.contains("delete") ||
                s.contains("insert") || s.contains("drop") ||
                s.contains("alter") || s.contains("create");
    }

    /* ================= RESPONSE ================= */

    private String formatResponse(List<Map<String, Object>> rows) {

        if (rows == null || rows.isEmpty()) {
            return "No matching records found.";
        }

        StringBuilder sb = new StringBuilder();

        for (Map<String, Object> row : rows) {
            sb.append("• ");
            row.forEach((k, v) -> {
                sb.append(k).append(": ").append(v).append(" | ");
            });
            sb.append("\n");
        }

        return sb.toString();
    }
}