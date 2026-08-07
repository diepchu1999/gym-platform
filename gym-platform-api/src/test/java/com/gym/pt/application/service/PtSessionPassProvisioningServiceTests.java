package com.gym.pt.application.service;

import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.api.PtSessionPassRef;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PtSessionPassProvisioningServiceTests {
    private static final long MEMBER_ID = 10L;
    private static final long PLAN_ID = 20L;
    private static final long TIER_ID = 30L;
    private static final long ORDER_ID = 40L;
    private static final int TOTAL_SESSIONS = 10;
    private static final OffsetDateTime VALID_FROM = OffsetDateTime.parse(
            "2026-08-10T03:00:00Z"
    );
    private static final OffsetDateTime VALID_TO = VALID_FROM.plusDays(30);
    private static final ReadPtPort.PackagePlanTierSource MAPPING =
            new ReadPtPort.PackagePlanTierSource(
                    PLAN_ID,
                    TIER_ID,
                    "PTT-000001",
                    "Standard",
                    VALID_FROM.minusDays(1),
                    VALID_FROM.minusDays(1)
            );

    private ReadPtPort readPort;
    private WritePtPort writePort;
    private OutboxRecorder outboxRecorder;
    private PtSessionPassProvisioningService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadPtPort.class);
        writePort = mock(WritePtPort.class);
        outboxRecorder = mock(OutboxRecorder.class);
        service = new PtSessionPassProvisioningService(
                readPort,
                writePort,
                outboxRecorder
        );
    }

    @Test
    void activationSnapshotsCurrentPlanTier() {
        when(readPort.findPackagePlanTier(PLAN_ID)).thenReturn(Optional.of(MAPPING));
        when(writePort.insertPaidSessionPass(any())).thenReturn(Optional.of(
                new WritePtPort.InsertedPtSessionPass(50L, "PTP-000050")
        ));

        PtSessionPassRef result = activate();

        assertEquals(TIER_ID, result.trainerTierId());
        assertEquals(MAPPING.trainerTierCode(), result.trainerTierCode());
        assertEquals(TOTAL_SESSIONS, result.remainingSessions());
        verify(writePort).insertPaidSessionPass(new WritePtPort.NewPaidPtSessionPass(
                MEMBER_ID,
                TIER_ID,
                TOTAL_SESSIONS,
                VALID_FROM,
                VALID_TO,
                ORDER_ID
        ));
    }

    @Test
    void sourceOrderReplayReturnsExistingPassWithoutSecondOutboxEvent() {
        when(readPort.findPackagePlanTier(PLAN_ID)).thenReturn(Optional.of(MAPPING));
        when(writePort.insertPaidSessionPass(any())).thenReturn(Optional.empty());
        when(readPort.findSessionPassBySourceOrderId(ORDER_ID)).thenReturn(Optional.of(
                existingSource()
        ));

        PtSessionPassRef result = activate();

        assertEquals("PTP-000050", result.code());
        verify(outboxRecorder, never()).record(any(), anyLong(), any(), any());
    }

    @Test
    void activationFailsDefensivelyWhenPlanMappingIsMissing() {
        when(readPort.findPackagePlanTier(PLAN_ID)).thenReturn(Optional.empty());

        DomainException exception = assertThrows(DomainException.class, this::activate);

        assertEquals(
                "PT package plan tier mapping is missing during activation",
                exception.getMessage()
        );
        verify(writePort, never()).insertPaidSessionPass(any());
    }

    private PtSessionPassRef activate() {
        return service.activatePaidOrder(
                MEMBER_ID,
                PLAN_ID,
                TOTAL_SESSIONS,
                VALID_FROM,
                VALID_TO,
                ORDER_ID
        );
    }

    private static ReadPtPort.PtSessionPassProvisioningSource existingSource() {
        return new ReadPtPort.PtSessionPassProvisioningSource(
                50L,
                "PTP-000050",
                MEMBER_ID,
                TIER_ID,
                MAPPING.trainerTierCode(),
                TOTAL_SESSIONS,
                TOTAL_SESSIONS,
                VALID_FROM,
                VALID_TO,
                "ACTIVE",
                ORDER_ID
        );
    }
}
