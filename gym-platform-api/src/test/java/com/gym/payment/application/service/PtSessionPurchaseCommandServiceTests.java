package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.application.command.CreatePtSessionPurchaseCommand;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.application.view.OrderDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.pt.api.PtPackagePlanTierDirectory;
import com.gym.pt.api.PtPackagePlanTierRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PtSessionPurchaseCommandServiceTests {
    private static final BranchRef BRANCH = new BranchRef(
            1L,
            "HCM-Q1",
            "District 1",
            true
    );
    private static final MemberRef MEMBER = new MemberRef(
            2L,
            "MEM-001",
            "Member",
            "0900000000",
            BRANCH.id(),
            MemberStatus.ACTIVE
    );
    private static final PackagePlanRef PLAN = new PackagePlanRef(
            3L,
            "PT-10",
            "10 PT sessions",
            "PT_SESSION",
            30,
            10,
            new BigDecimal("3000000.00"),
            "VND",
            false,
            false,
            true
    );

    private ReadCustomerOrderPort readPort;
    private WriteCustomerOrderPort writePort;
    private PtPackagePlanTierDirectory tierDirectory;
    private OrderDetailAssembler assembler;
    private PtSessionPurchaseCommandService service;
    private CreatePtSessionPurchaseCommand command;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadCustomerOrderPort.class);
        writePort = mock(WriteCustomerOrderPort.class);
        MemberDirectory members = mock(MemberDirectory.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        PackagePlanDirectory plans = mock(PackagePlanDirectory.class);
        tierDirectory = mock(PtPackagePlanTierDirectory.class);
        BranchAuthorizationService authorization = mock(BranchAuthorizationService.class);
        assembler = mock(OrderDetailAssembler.class);
        service = new PtSessionPurchaseCommandService(
                readPort,
                writePort,
                members,
                branches,
                plans,
                tierDirectory,
                authorization,
                assembler,
                mock(OrderCouponPricingService.class),
                Clock.fixed(Instant.parse("2026-08-10T03:00:00Z"), ZoneOffset.UTC)
        );
        command = CreatePtSessionPurchaseCommand.from(
                MEMBER.code(),
                BRANCH.code(),
                PLAN.code(),
                1,
                "pt-session-order-1",
                "subject"
        );
        when(branches.findRefByCode(BRANCH.code())).thenReturn(Optional.of(BRANCH));
        when(readPort.findByIdempotencyKey(command.idempotencyKey()))
                .thenReturn(Optional.empty());
        when(members.findRefByCode(MEMBER.code())).thenReturn(Optional.of(MEMBER));
        when(plans.findRefByCode(PLAN.code())).thenReturn(Optional.of(PLAN));
    }

    @Test
    void createsContractFreePtSessionOrderWithOneSessionItem() {
        OffsetDateTime now = OffsetDateTime.parse("2026-08-10T03:00:00Z");
        CustomerOrder created = CustomerOrder.of(
                4L,
                "ORD-000004",
                MEMBER.id(),
                BRANCH.id(),
                OrderType.PT_SESSION,
                null,
                null,
                OrderStatus.PENDING_PAYMENT,
                PLAN.price(),
                PLAN.currency(),
                command.idempotencyKey(),
                command.requestFingerprint(),
                now,
                now
        );
        OrderDetail expected = mock(OrderDetail.class);
        when(tierDirectory.findByPackagePlanId(PLAN.id())).thenReturn(Optional.of(
                new PtPackagePlanTierRef(PLAN.id(), 5L, "PTT-000001", "Standard")
        ));
        when(writePort.insertDraft(any())).thenReturn(Optional.of(
                new WriteCustomerOrderPort.InsertedOrder(created.id(), created.code())
        ));
        when(writePort.recalculateDraftTotal(created.id())).thenReturn(Optional.of(
                PLAN.price()
        ));
        when(writePort.movePtSessionDraftToPendingPayment(created.code())).thenReturn(1);
        when(readPort.findById(created.id())).thenReturn(Optional.of(created));
        when(readPort.listItems(created.id())).thenReturn(List.of());
        when(assembler.toDetail(created, List.of(), BRANCH)).thenReturn(expected);

        OrderDetail result = service.handle(command);

        assertSame(expected, result);
        verify(writePort).insertDraft(argThat(order ->
                order.orderType() == OrderType.PT_SESSION
                        && order.memberId() == MEMBER.id()
        ));
        verify(writePort).insertItems(eq(created.id()), argThat(items ->
                items.size() == 1
                        && items.getFirst().itemType() == OrderItemType.SESSION
                        && items.getFirst().quantity() == 1
                        && items.getFirst().referenceId() == PLAN.id()
        ));
    }

    @Test
    void rejectsPurchaseBeforeWritingWhenTierMappingIsMissing() {
        when(tierDirectory.findByPackagePlanId(PLAN.id())).thenReturn(Optional.empty());

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.handle(command)
        );

        assertEquals(
                "PT package plan has no trainer tier mapping: " + PLAN.code(),
                exception.getMessage()
        );
        verify(writePort, never()).insertDraft(any());
    }
}
