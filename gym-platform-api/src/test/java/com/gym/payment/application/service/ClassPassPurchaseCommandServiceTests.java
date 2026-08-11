package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.application.command.CreateClassPassPurchaseCommand;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.application.view.OrderDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.security.api.BranchAuthorizationService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassPassPurchaseCommandServiceTests {
    @Test
    void createsContractFreeClassPassOrderWithOneSessionItem() {
        CreateClassPassPurchaseCommand command = CreateClassPassPurchaseCommand.from(
                "MEM-001",
                "HCM-Q1",
                "PASS-10",
                1,
                "class-pass-order-1",
                "subject"
        );
        BranchRef branch = new BranchRef(1L, "HCM-Q1", "District 1", true);
        MemberRef member = new MemberRef(
                2L,
                "MEM-001",
                "Member",
                "0900000000",
                branch.id(),
                MemberStatus.ACTIVE
        );
        PackagePlanRef plan = new PackagePlanRef(
                3L,
                "PASS-10",
                "10 class sessions",
                "CLASS_PASS",
                30,
                10,
                new BigDecimal("300000.00"),
                "VND",
                false,
                false,
                true
        );
        OffsetDateTime now = OffsetDateTime.of(
                2026, 8, 6, 10, 0, 0, 0, ZoneOffset.UTC
        );
        CustomerOrder created = CustomerOrder.of(
                4L,
                "ORD-000004",
                member.id(),
                branch.id(),
                OrderType.CLASS_PASS,
                null,
                null,
                OrderStatus.PENDING_PAYMENT,
                plan.price(),
                plan.currency(),
                command.idempotencyKey(),
                command.requestFingerprint(),
                now,
                now
        );
        ReadCustomerOrderPort readPort = mock(ReadCustomerOrderPort.class);
        WriteCustomerOrderPort writePort = mock(WriteCustomerOrderPort.class);
        MemberDirectory members = mock(MemberDirectory.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        PackagePlanDirectory plans = mock(PackagePlanDirectory.class);
        BranchAuthorizationService authorization = mock(BranchAuthorizationService.class);
        OrderDetailAssembler assembler = mock(OrderDetailAssembler.class);
        OrderDetail expected = mock(OrderDetail.class);
        when(branches.findRefByCode(branch.code())).thenReturn(Optional.of(branch));
        when(readPort.findByIdempotencyKey(command.idempotencyKey()))
                .thenReturn(Optional.empty());
        when(members.findRefByCode(member.code())).thenReturn(Optional.of(member));
        when(plans.findRefByCode(plan.code())).thenReturn(Optional.of(plan));
        when(writePort.insertDraft(any())).thenReturn(Optional.of(
                new WriteCustomerOrderPort.InsertedOrder(created.id(), created.code())
        ));
        when(writePort.recalculateDraftTotal(created.id())).thenReturn(Optional.of(plan.price()));
        when(writePort.moveClassPassDraftToPendingPayment(created.code())).thenReturn(1);
        when(readPort.findById(created.id())).thenReturn(Optional.of(created));
        when(readPort.listItems(created.id())).thenReturn(List.of());
        when(assembler.toDetail(created, List.of(), branch)).thenReturn(expected);
        ClassPassPurchaseCommandService service = new ClassPassPurchaseCommandService(
                readPort,
                writePort,
                members,
                branches,
                plans,
                authorization,
                assembler,
                mock(OrderCouponPricingService.class),
                Clock.fixed(Instant.parse("2026-08-06T10:00:00Z"), ZoneOffset.UTC)
        );

        OrderDetail result = service.handle(command);

        assertSame(expected, result);
        verify(writePort).insertDraft(argThat(order ->
                order.orderType() == OrderType.CLASS_PASS
                        && order.memberId() == member.id()
        ));
        verify(writePort).insertItems(eq(created.id()), argThat(items ->
                items.size() == 1
                        && items.getFirst().itemType() == OrderItemType.SESSION
                        && items.getFirst().quantity() == 1
                        && items.getFirst().referenceId() == plan.id()
        ));
    }
}
