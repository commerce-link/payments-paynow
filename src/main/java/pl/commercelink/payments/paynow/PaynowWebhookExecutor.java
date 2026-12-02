package pl.commercelink.payments.paynow;

import com.fasterxml.jackson.databind.ObjectMapper;
import pl.commercelink.payments.api.PaymentSource;
import pl.commercelink.payments.api.PaymentWebhookResult;
import pl.commercelink.provider.api.WebhookContext;
import pl.commercelink.provider.api.WebhookExecutor;
import pl.commercelink.provider.api.WebhookOutcome;
import pl.commercelink.provider.api.WebhookStatusResponse;

class PaynowWebhookExecutor implements WebhookExecutor<PaymentWebhookResult> {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final WebhookStatusResponse STATUS_OK = new WebhookStatusResponse("OK");

    @Override
    public WebhookOutcome<PaymentWebhookResult> execute(String payload, WebhookContext ctx) {
        if (payload == null || payload.isBlank()) {
            return WebhookOutcome.of(null, STATUS_OK);
        }
        try {
            PaynowWebhookPayload parsed = OBJECT_MAPPER.readValue(payload, PaynowWebhookPayload.class);
            if (parsed.getStatus() != PaymentStatus.CONFIRMED) {
                return WebhookOutcome.of(new PaymentWebhookResult(null, null, 0, false), STATUS_OK);
            }

            String signingSecret = ctx.providerConfig().get("signingSecret");
            PaynowSecrets secrets = new PaynowSecrets(null, signingSecret);
            PaynowSignature.verify(secrets, payload, ctx.header("Signature"));

            return WebhookOutcome.of(
                    new PaymentWebhookResult(parsed.getExternalId(), parsed.getPaymentId(), 0, true,
                            PaymentSource.OnlinePayment),
                    STATUS_OK);
        } catch (Exception e) {
            throw new RuntimeException("Error processing webhook: " + e.getMessage(), e);
        }
    }
}
