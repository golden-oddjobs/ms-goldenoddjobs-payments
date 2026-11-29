package cl.goldenoddjobs.payments.controller;

import cl.goldenoddjobs.payments.dto.PaymentRequest;
import cl.goldenoddjobs.payments.dto.PaymentResult;
import cl.goldenoddjobs.payments.dto.PurchaseView;
import cl.goldenoddjobs.payments.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pagos")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('SOLICITANTE')")
    public ResponseEntity<PaymentResult> pay(@Valid @RequestBody PaymentRequest payment,
                                             @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.pay(payment, jwt));
    }

    @GetMapping("/mis-compras")
    @PreAuthorize("hasRole('SOLICITANTE')")
    public ResponseEntity<List<PurchaseView>> myPurchases(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.myPurchases(jwt));
    }
}
