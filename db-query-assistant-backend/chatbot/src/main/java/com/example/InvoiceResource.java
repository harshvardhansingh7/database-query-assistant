package com.example;

import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InvoiceResource {

    private final OllamaChatModel chatModel;
    private final JdbcTemplate jdbcTemplate;

    public InvoiceResource(OllamaChatModel chatModel, JdbcTemplate jdbcTemplate) {
        this.chatModel = chatModel;
        this.jdbcTemplate = jdbcTemplate;
    }

    /* ================= ENTRY ================= */

    public String processQuestion(String question) {

        if (isWriteOperation(question)) {
            return "❌ Only read-only queries are allowed. What more help do you want?";
        }

        List<String> questions = splitQuestions(question);

        StringBuilder finalResponse = new StringBuilder();

        for (String q : questions) {

            String sql = generateSql(q);

            System.out.println("Q: " + q);
            System.out.println("SQL: " + sql);

            if (!isValidSql(sql)) {
                finalResponse.append("👉 ").append(q).append("\n");
                finalResponse.append("❌ Could not generate valid query.\n\n");
                continue;
            }

            try {
                List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);

                finalResponse.append("👉 ").append(q).append("\n");
                finalResponse.append(formatResponse(rows)).append("\n\n");

            } catch (Exception e) {
                e.printStackTrace();
                finalResponse.append("👉 ").append(q).append("\n");
                finalResponse.append("❌ Error executing query.\n\n");
            }
        }

        finalResponse.append("What more help do you want?");
        return finalResponse.toString();
    }

    /* ================= SAFE SPLIT (NO AI) ================= */

    private List<String> splitQuestions(String question) {
        return Arrays.stream(question.split("[?.]"))
                .map(String::trim)
                .filter(q -> !q.isEmpty())
                .collect(Collectors.toList());
    }

    /* ================= SQL GENERATION (ONLY AI PART) ================= */

    private String generateSql(String question) {

        String prompt = """
You are a strict MySQL generator.

Table:
import_details(
invoice_id INT,
exchange_rate FLOAT,
invoice_date DATE,
invoice_no VARCHAR,
invoice_value VARCHAR,
inco_terms INT,
invoice_currency INT
)

STRICT RULES:
- Output ONLY SQL
- NO explanation
- NO extra text
- ONLY one SELECT statement
- ALWAYS end with semicolon

LOGIC RULES:
- Use GROUP BY when using COUNT/SUM
- Use ORDER BY ... LIMIT 1 for highest/latest
- invoice_value is VARCHAR → CAST to DECIMAL when comparing

Question:
"%s"
""".formatted(question);

        ChatResponse response = chatModel.call(new Prompt(prompt));
        return extractSql(response.getResult().getOutput().getText());
    }

    /* ================= SQL EXTRACTION ================= */

    private String extractSql(String raw) {

        if (raw == null) return null;

        raw = raw.replace("```sql", "").replace("```", "").trim();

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

        String s = sql.toLowerCase();

        if (!s.startsWith("select")) return false;

        if (s.contains("update") || s.contains("delete") ||
                s.contains("insert") || s.contains("drop") ||
                s.contains("alter")) return false;

        if (s.contains("explain") || s.contains("this query"))
            return false;

        return true;
    }

    /* ================= WRITE BLOCK ================= */

    private boolean isWriteOperation(String question) {
        String q = question.toLowerCase();
        return q.contains("update") ||
                q.contains("delete") ||
                q.contains("insert") ||
                q.contains("drop") ||
                q.contains("alter") ||
                q.contains("create");
    }

    /* ================= CLEAN RESPONSE ================= */

    private String formatResponse(List<Map<String, Object>> rows) {

        if (rows == null || rows.isEmpty()) {
            return "No data found.";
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