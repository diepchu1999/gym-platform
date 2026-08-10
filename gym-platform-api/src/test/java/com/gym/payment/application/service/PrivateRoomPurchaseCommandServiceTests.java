package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.payment.application.command.CreatePrivateRoomPurchaseCommand;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.application.view.OrderDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.privateroom.api.PrivateRoomPayableBookingRef;
import com.gym.privateroom.api.PrivateRoomPaymentDirectory;
import com.gym.privateroom.api.PrivateRoomPaymentProvisioning;
import com.gym.security.api.BranchAuthorizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PrivateRoomPurchaseCommandServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T02:00:00Z");
    private static final BranchRef BRANCH = new BranchRef(
            1L,
            "HCM-Q1",
            "District 1",
            true
    );
    private static final PrivateRoomPayableBookingRef BOOKING =
            new PrivateRoomPayableBookingRef(
                    2L,
                    "BKG-000002",
                    3L,
                    BRANCH.id(),
                    "PENDING_PAYMENT",
                    new BigDecimal("300000.00"),
                    "VND",
                    NOW.plusMinutes(15),
                    null
            );

    private ReadCustomerOrderPort readPort;
    private WriteCustomerOrderPort writePort;
    private PrivateRoomPaymentProvisioning provisioning;
    private OrderDetailAssembler assembler;
    private PrivateRoomPurchaseCommandService service;
    private CreatePrivateRoomPurchaseCommand command;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadCustomerOrderPort.class);
        writePort = mock(WriteCustomerOrderPort.class);
        PrivateRoomPaymentDirectory directory = mock(PrivateRoomPaymentDirectory.class);
        provisioning = mock(PrivateRoomPaymentProvisioning.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        assembler = mock(OrderDetailAssembler.class);
        service = new PrivateRoomPurchaseCommandService(
                readPort,
                writePort,
                directory,
                provisioning,
                branches,
                mock(BranchAuthorizationService.class),
                assembler,
                Clock.fixed(Instant.parse("2026-08-10T02:00:00Z"), ZoneOffset.UTC)
        );
        command = CreatePrivateRoomPurchaseCommand.from(
                BOOKING.bookingCode(),
                "private-room-order-1",
                "subject"
        );
        when(directory.findPayableByBookingCode(BOOKING.bookingCode()))
                .thenReturn(Optional.of(BOOKING));
        when(branches.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(readPort.findByIdempotencyKey(command.idempotencyKey()))
                .thenReturn(Optional.empty());
    }

    @Test
    void createsOnePrivateRoomOrderFromTheServerSideBookingSnapshot() {
        CustomerOrder created = CustomerOrder.of(
                4L,
                "ORD-000004",
                BOOKING.memberId(),
                BOOKING.branchId(),
                OrderType.PRIVATE_ROOM,
                null,
                null,
                OrderStatus.PENDING_PAYMENT,
                BOOKING.paidAmount(),
                BOOKING.currency(),
                command.idempotencyKey(),
                command.requestFingerprint(),
                NOW,
                NOW
        );
        OrderDetail expected = mock(OrderDetail.class);
        when(writePort.insertDraft(any())).thenReturn(Optional.of(
                new WriteCustomerOrderPort.InsertedOrder(created.id(), created.code())
        ));
        when(writePort.recalculateDraftTotal(created.id()))
                .thenReturn(Optional.of(BOOKING.paidAmount()));
        when(writePort.movePrivateRoomDraftToPendingPayment(created.code())).thenReturn(1);
        when(readPort.findById(created.id())).thenReturn(Optional.of(created));
        when(readPort.listItems(created.id())).thenReturn(List.of());
        when(assembler.toDetail(created, List.of(), BRANCH)).thenReturn(expected);

        OrderDetail result = service.handle(command);

        assertSame(expected, result);
        verify(writePort).insertDraft(argThat(order ->
                order.orderType() == OrderType.PRIVATE_ROOM
                        && order.memberId() == BOOKING.memberId()
                        && order.branchId() == BOOKING.branchId()
                        && order.currency().equals(BOOKING.currency())
        ));
        verify(writePort).insertItems(eq(created.id()), argThat(items ->
                items.size() == 1
                        && items.getFirst().itemType() == OrderItemType.SESSION
                        && items.getFirst().referenceId() == BOOKING.bookingId()
                        && items.getFirst().unitPrice().compareTo(BOOKING.paidAmount()) == 0
        ));
        InOrder order = inOrder(provisioning, writePort);
        order.verify(provisioning).claimPaymentOrder(BOOKING.bookingId(), created.id());
        order.verify(writePort).movePrivateRoomDraftToPendingPayment(created.code());
    }
}
