package com.example;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/chat")
public class ChatController {

    private final StudentCourseResource studentCourseResource;
    private final InvoiceResource invoiceResource;


    private final ImportFullReportResource importFullReportResource;


    public ChatController(
            StudentCourseResource studentCourseResource,
            InvoiceResource invoiceResource,
            ImportFullReportResource importFullReportResource
    ) {
        this.studentCourseResource = studentCourseResource;
        this.invoiceResource = invoiceResource;
        this.importFullReportResource = importFullReportResource;
    }

    /* ==========================================================
       STUDENT / COURSE BOT
       ========================================================== */

    @GetMapping(value = "/student", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> askStudent(@RequestParam String question) {
        return ResponseEntity.ok(studentCourseResource.processQuestion(question));
    }

    /* ==========================================================
       INVOICE BOT
       ========================================================== */

    @GetMapping(value = "/invoice", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> askInvoice(@RequestParam String question) {
        return ResponseEntity.ok(invoiceResource.processQuestion(question));
    }

    /* ==========================================================
       ⚠️ LEGACY BOT (OPTIONAL – DEPRECATED)
       ========================================================== */

    @GetMapping(value = "/import/user", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> askImportUser(@RequestParam String question) {
        return ResponseEntity.ok(
                importFullReportResource.processQuestion(question, false)
        );
    }

    @GetMapping(value = "/import/admin", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> askImportAdmin(@RequestParam String question) {
        return ResponseEntity.ok(
                importFullReportResource.processQuestion(question, true)
        );
    }
}
