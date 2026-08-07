package com.gym.groupclass.application.service;

import com.gym.groupclass.api.ClassPassRef;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.messaging.api.OutboxRecorder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassPassProvisioningServiceTests {
    private static final OffsetDateTime FROM = OffsetDateTime.of(
            2026, 8, 6, 10, 0, 0, 0, ZoneOffset.UTC
    );
    private static final OffsetDateTime TO = FROM.plusDays(30);

    private ReadGroupClassPort readPort;
    private WriteGroupClassPort writePort;
    private OutboxRecorder outboxRecorder;
    private ClassPassProvisioningService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadGroupClassPort.class);
        writePort = mock(WriteGroupClassPort.class);
        outboxRecorder = mock(OutboxRecorder.class);
        service = new ClassPassProvisioningService(readPort, writePort, outboxRecorder);
    }

    @Test
    void createsOneActivePassWithAllSessionsAvailable() {
        when(writePort.insertPaidClassPass(any())).thenReturn(Optional.of(
                new WriteGroupClassPort.InsertedClassPass(11L, "GCP-000011")
        ));

        ClassPassRef result = service.activatePaidOrder(2L, 10, FROM, TO, 7L);

        assertEquals("GCP-000011", result.code());
        assertEquals(10, result.remainingSessions());
        assertEquals("ACTIVE", result.status());
        verify(outboxRecorder).record(
                eq("class_pass"),
                eq(11L),
                eq("ClassPassActivated"),
                anyMap()
        );
    }

    @Test
    void sourceOrderReplayReturnsExistingPassWithoutSecondOutboxEvent() {
        when(writePort.insertPaidClassPass(any())).thenReturn(Optional.empty());
        when(readPort.findPassBySourceOrderId(7L)).thenReturn(Optional.of(
                new ReadGroupClassPort.ClassPassProvisioningSource(
                        11L,
                        "GCP-000011",
                        2L,
                        10,
                        10,
                        FROM,
                        TO,
                        "ACTIVE",
                        7L
                )
        ));

        ClassPassRef result = service.activatePaidOrder(2L, 10, FROM, TO, 7L);

        assertEquals("GCP-000011", result.code());
        verify(outboxRecorder, never()).record(
                anyString(),
                anyLong(),
                anyString(),
                anyMap()
        );
    }
}
