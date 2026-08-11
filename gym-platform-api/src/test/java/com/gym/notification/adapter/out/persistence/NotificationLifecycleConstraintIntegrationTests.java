package com.gym.notification.adapter.out.persistence;

import com.gym.notification.api.NotificationRecorder;
import com.gym.notification.api.NotificationRequest;
import com.gym.notification.api.NotificationChannel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
class NotificationLifecycleConstraintIntegrationTests {
    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private NotificationRecorder notificationRecorder;

    @Test
    void recorderRequiresAnExistingBusinessTransaction() {
        assertThrows(IllegalTransactionStateException.class, () ->
                notificationRecorder.enqueue(new NotificationRequest(
                        "BR-TEST",
                        null,
                        NotificationChannel.SMS,
                        "TEST_TEMPLATE",
                        Map.of(),
                        null
                ))
        );
    }

    @Test
    void databaseRejectsFalselySentMessageWithoutDeliveryTimestamp() {
        RuntimeException failure = assertThrows(RuntimeException.class, () ->
                transactions.executeWithoutResult(ignored -> {
                    String code = "NTF-TEST-"
                            + UUID.randomUUID().toString().substring(0, 8);
                    jdbc.update(
                            """
                            INSERT INTO notification.notification_message(
                                message_code,
                                branch_id,
                                channel,
                                template_code,
                                payload,
                                status,
                                scheduled_at
                            ) VALUES (?, 999999999, 'SMS', 'TEST_TEMPLATE',
                                      '{}'::jsonb, 'PENDING', now())
                            """,
                            code
                    );
                    jdbc.update(
                            """
                            UPDATE notification.notification_message
                            SET status = 'SENT'
                            WHERE message_code = ?
                            """,
                            code
                    );
                })
        );

        assertTrue(allMessages(failure).contains(
                "ck_notification_delivery_lifecycle"
        ));
    }

    private static String allMessages(Throwable throwable) {
        StringBuilder messages = new StringBuilder();
        for (Throwable cause = throwable; cause != null; cause = cause.getCause()) {
            messages.append(cause.getMessage()).append('\n');
        }
        return messages.toString();
    }
}
