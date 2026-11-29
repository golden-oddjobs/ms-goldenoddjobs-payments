package cl.goldenoddjobs.payments.controller;

import cl.goldenoddjobs.payments.dto.PaymentRequest;
import cl.goldenoddjobs.payments.dto.PaymentResult;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class PaymentControllerSecurityTest {

    private String ruleOf(String name, Class<?>... types) throws NoSuchMethodException {
        Method method = PaymentController.class.getMethod(name, types);
        PreAuthorize rule = method.getAnnotation(PreAuthorize.class);
        assertNotNull(rule, name + " must be protected with @PreAuthorize");
        return rule.value();
    }

    @Test
    void onlyRequestersCanPayAndSeeTheirPurchases() throws Exception {
        assertEquals("hasRole('SOLICITANTE')", ruleOf("pay", PaymentRequest.class, Jwt.class));
        assertEquals("hasRole('SOLICITANTE')", ruleOf("myPurchases", Jwt.class));
    }

    @Test
    void theCardNumberNeverAppearsInLogs() {
        PaymentRequest request = new PaymentRequest(1L, "4242424242424242", "Ana", "12/28", "123", null);
        assertFalse(request.toString().contains("4242424242424242"));
        assertFalse(request.toString().contains("123"));
        assertNotNull(PaymentResult.APPROVED);
    }
}
