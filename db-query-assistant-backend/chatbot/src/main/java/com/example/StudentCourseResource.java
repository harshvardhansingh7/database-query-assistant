package com.example;

import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class StudentCourseResource {

    private final OllamaChatModel ollamaChatModel;
    private final JdbcTemplate jdbcTemplate;

    public StudentCourseResource(OllamaChatModel ollamaChatModel, JdbcTemplate jdbcTemplate) {
        this.ollamaChatModel = ollamaChatModel;
        this.jdbcTemplate = jdbcTemplate;
    }

    public String processQuestion(String question) {

        /* ---------- STEP 1: SQL GENERATION ---------- */
        String sqlPrompt = """
You have access to a MySQL database with tables:

student(id, name)
course(id, name)
student_course(id, student_id, course_id)

Rules:
- Use ONLY these tables and columns
- Use SIMPLE queries whenever possible
- DO NOT use unnecessary JOINs
- ALWAYS use correct table aliases
- NEVER invent column names
- ONLY return a valid SQL SELECT query
- No explanation, no markdown

User question: "%s"
""".formatted(question);

        ChatResponse sqlResponse = ollamaChatModel.call(new Prompt(sqlPrompt));
        String sql = cleanSql(sqlResponse.getResult().getOutput().getText());

        if (!sql.toLowerCase().startsWith("select")) {
            throw new IllegalArgumentException("Only SELECT queries are allowed.");
        }

        /* ---------- STEP 2: EXECUTE SQL ---------- */
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);

        /* ---------- STEP 3: HUMAN ANSWER GENERATION ---------- */
        return generateHumanAnswer(question, rows);
    }

    private String generateHumanAnswer(String question, List<Map<String, Object>> rows) {

        if (rows == null || rows.isEmpty()) {
            return "I couldn't find any matching records. What more help do you want?";
        }

        String prompt = """
            You are a helpful assistant.

            User question:
            "%s"

            Database result:
            %s

            Convert this data into a short, friendly, human-like response.
            Do NOT mention SQL, database, tables, or columns.
            End with:
            "What more help do you want?"
            """.formatted(question, rows.toString());

        ChatResponse response = ollamaChatModel.call(new Prompt(prompt));
        return response.getResult().getOutput().getText();
    }

    private String cleanSql(String raw) {
        return raw.replace("```sql", "")
                .replace("```", "")
                .trim();
    }
}
