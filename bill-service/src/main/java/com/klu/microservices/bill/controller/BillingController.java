package com.klu.microservices.bill.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.klu.microservices.bill.dto.BillingSummaryResponse;
import com.klu.microservices.bill.dto.GenerateInvoiceRequest;
import com.klu.microservices.bill.dto.InvoiceResponse;
import com.klu.microservices.bill.dto.UpdateInvoiceRequest;
import com.klu.microservices.bill.service.BillingService;
import com.klu.microservices.bill.service.InvoicePdfService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Base64;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/billing")
public class BillingController {

    @Autowired
    private BillingService billingService;

    @Autowired
    private InvoicePdfService pdfService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping
    public String getBilling() {
        return "Welcome to Billing Service – Certified Auto Maintenance Invoicing.";
    }

    @GetMapping("/pricing")
    public ResponseEntity<Map<String, Object>> getServicePricingRates() {
        Map<String, Object> rates = new java.util.LinkedHashMap<>();
        rates.put("taxPercentage", 10.00);
        rates.put("services", Map.of(
                "General Maintenance", Map.of("labor", 80.00, "parts", 70.00),
                "Oil & Fluid Service", Map.of("labor", 60.00, "parts", 90.00),
                "Brake Services", Map.of("labor", 120.00, "parts", 130.00),
                "Tyre Services", Map.of("labor", 50.00, "parts", 200.00),
                "Engine Repair", Map.of("labor", 300.00, "parts", 250.00),
                "Electrical Systems", Map.of("labor", 150.00, "parts", 100.00),
                "Body & Paint", Map.of("labor", 200.00, "parts", 300.00)
        ));
        return ResponseEntity.ok(rates);
    }

    private String resolveUserEmail(String userEmail, String authHeader) {
        if (userEmail != null && !userEmail.isBlank()) {
            return userEmail.trim();
        }
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                String[] parts = token.split("\\.");
                if (parts.length >= 2) {
                    byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
                    JsonNode node = objectMapper.readTree(payloadBytes);
                    if (node.has("sub") && !node.get("sub").asText().isBlank()) {
                        return node.get("sub").asText().trim();
                    }
                    if (node.has("email") && !node.get("email").asText().isBlank()) {
                        return node.get("email").asText().trim();
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String resolveUserRole(String userRole, String authHeader) {
        if (userRole != null && !userRole.isBlank()) {
            return userRole.trim().toUpperCase();
        }
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                String[] parts = token.split("\\.");
                if (parts.length >= 2) {
                    byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
                    JsonNode node = objectMapper.readTree(payloadBytes);
                    if (node.has("role") && !node.get("role").asText().isBlank()) {
                        return node.get("role").asText().trim().toUpperCase();
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    @PostMapping("/internal/invoices/generate")
    public ResponseEntity<?> generateInvoice(
            @Valid @RequestBody GenerateInvoiceRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        String effectiveRole = resolveUserRole(userRole, authHeader);
        if ("CUSTOMER".equalsIgnoreCase(effectiveRole) || "TECHNICIAN".equalsIgnoreCase(effectiveRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden", "message", "Direct invoice generation is restricted to internal service automation"));
        }

        try {
            InvoiceResponse response = billingService.generateInvoice(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Validation Error", "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Invoice Generation Failed", "message", e.getMessage()));
        }
    }

    @PostMapping("/invoices")
    public ResponseEntity<?> createInvoiceAsAdmin(
            @Valid @RequestBody GenerateInvoiceRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String effectiveRole = resolveUserRole(userRole, authHeader);
        if (!"ADMIN".equalsIgnoreCase(effectiveRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden", "message", "Only administrators can create manual invoices"));
        }
        try {
            InvoiceResponse response = billingService.generateInvoice(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Validation Error", "message", e.getMessage()));
        }
    }

    @GetMapping("/invoices")
    public ResponseEntity<?> getAuthorizedInvoices(
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String effectiveEmail = resolveUserEmail(userEmail, authHeader);
        String effectiveRole = resolveUserRole(userRole, authHeader);
        if ("ADMIN".equalsIgnoreCase(effectiveRole)) {
            return ResponseEntity.ok(billingService.getAllInvoices(effectiveRole));
        }
        if (effectiveEmail == null || effectiveEmail.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized", "message", "Missing authenticated credentials"));
        }
        return ResponseEntity.ok(billingService.getMyInvoices(effectiveEmail));
    }

    @GetMapping("/my-invoices")
    public ResponseEntity<?> getMyInvoices(
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String effectiveEmail = resolveUserEmail(userEmail, authHeader);
        if (effectiveEmail == null || effectiveEmail.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized", "message", "Missing authenticated customer credentials"));
        }
        try {
            List<InvoiceResponse> invoices = billingService.getMyInvoices(effectiveEmail);
            return ResponseEntity.ok(invoices);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to retrieve invoices", "message", e.getMessage()));
        }
    }

    @GetMapping("/invoices/{invoiceId}")
    public ResponseEntity<?> getInvoiceById(
            @PathVariable Long invoiceId,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String effectiveEmail = resolveUserEmail(userEmail, authHeader);
        String effectiveRole = resolveUserRole(userRole, authHeader);
        try {
            InvoiceResponse invoice = billingService.getInvoiceById(invoiceId, effectiveEmail, effectiveRole);
            return ResponseEntity.ok(invoice);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden", "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Not Found", "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to fetch invoice", "message", e.getMessage()));
        }
    }

    @RequestMapping(value = "/invoices/{invoiceId}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<?> updateInvoice(
            @PathVariable Long invoiceId,
            @RequestBody UpdateInvoiceRequest request,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String effectiveRole = resolveUserRole(userRole, authHeader);
        try {
            InvoiceResponse updated = billingService.updateInvoice(invoiceId, request, effectiveRole);
            return ResponseEntity.ok(updated);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden", "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            HttpStatus status = e.getMessage() != null && e.getMessage().contains("not found")
                    ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
            return ResponseEntity.status(status)
                    .body(Map.of("error", status == HttpStatus.NOT_FOUND ? "Not Found" : "Validation Error", "message", e.getMessage()));
        }
    }

    @DeleteMapping("/invoices/{invoiceId}")
    public ResponseEntity<?> deleteInvoice(
            @PathVariable Long invoiceId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String effectiveRole = resolveUserRole(userRole, authHeader);
        try {
            billingService.deleteInvoice(invoiceId, effectiveRole);
            return ResponseEntity.ok(Map.of("message", "Invoice deleted successfully", "invoiceId", invoiceId));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden", "message", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Invoice Conflict", "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Not Found", "message", e.getMessage()));
        }
    }

    @GetMapping("/invoices/{invoiceId}/pdf")
    public ResponseEntity<?> downloadInvoicePdf(
            @PathVariable Long invoiceId,
            @RequestHeader(value = "X-User-Email", required = false) String userEmail,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String effectiveEmail = resolveUserEmail(userEmail, authHeader);
        String effectiveRole = resolveUserRole(userRole, authHeader);
        try {
            InvoiceResponse invoice = billingService.getInvoiceById(invoiceId, effectiveEmail, effectiveRole);
            byte[] pdfBytes = pdfService.generatePdf(invoice);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(org.springframework.http.ContentDisposition.inline().filename("Invoice-" + invoice.getInvoiceNumber() + ".pdf").build());
            headers.setContentLength(pdfBytes.length);

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden", "message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Not Found", "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to generate PDF", "message", e.getMessage()));
        }
    }

    @GetMapping("/admin/invoices")
    public ResponseEntity<?> getAllInvoices(
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String effectiveRole = resolveUserRole(userRole, authHeader);
        if (!"ADMIN".equalsIgnoreCase(effectiveRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden", "message", "Only administrators can view all invoices"));
        }
        try {
            List<InvoiceResponse> invoices = billingService.getAllInvoices(effectiveRole);
            return ResponseEntity.ok(invoices);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to fetch invoices", "message", e.getMessage()));
        }
    }

    @GetMapping("/admin/summary")
    public ResponseEntity<?> getAdminSummary(
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String effectiveRole = resolveUserRole(userRole, authHeader);
        if (!"ADMIN".equalsIgnoreCase(effectiveRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden", "message", "Only administrators can view billing summary"));
        }
        try {
            BillingSummaryResponse summary = billingService.getAdminSummary(effectiveRole);
            return ResponseEntity.ok(summary);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to calculate billing summary", "message", e.getMessage()));
        }
    }

    @GetMapping("/admin/invoices/{invoiceId}")
    public ResponseEntity<?> getAdminInvoiceById(
            @PathVariable Long invoiceId,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String effectiveRole = resolveUserRole(userRole, authHeader);
        if (!"ADMIN".equalsIgnoreCase(effectiveRole)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Forbidden", "message", "Only administrators can view invoice details"));
        }
        try {
            InvoiceResponse invoice = billingService.getInvoiceById(invoiceId, null, effectiveRole);
            return ResponseEntity.ok(invoice);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Not Found", "message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Failed to fetch invoice", "message", e.getMessage()));
        }
    }
}
