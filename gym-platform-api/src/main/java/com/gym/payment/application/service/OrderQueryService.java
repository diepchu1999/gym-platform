package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.contract.api.ContractDirectory;
import com.gym.contract.api.ContractRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.massage.api.MassagePayableBookingRef;
import com.gym.massage.api.MassagePaymentDirectory;
import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.application.port.in.GetOrderUseCase;
import com.gym.payment.application.port.in.SearchOrdersUseCase;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.query.GetOrderQuery;
import com.gym.payment.application.query.SearchOrdersQuery;
import com.gym.payment.application.view.OrderDetail;
import com.gym.payment.application.view.OrderListItem;
import com.gym.payment.api.PaymentOrderDirectory;
import com.gym.payment.api.PaymentOrderRef;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderType;
import com.gym.privateroom.api.PrivateRoomPayableBookingRef;
import com.gym.privateroom.api.PrivateRoomPaymentDirectory;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
class OrderQueryService implements GetOrderUseCase, SearchOrdersUseCase, PaymentOrderDirectory {
    private final ReadCustomerOrderPort readCustomerOrderPort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final PackagePlanDirectory packagePlanDirectory;
    private final ContractDirectory contractDirectory;
    private final PrivateRoomPaymentDirectory privateRoomDirectory;
    private final MassagePaymentDirectory massageDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OrderDetailAssembler assembler;

    OrderQueryService(
            ReadCustomerOrderPort readCustomerOrderPort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            PackagePlanDirectory packagePlanDirectory,
            ContractDirectory contractDirectory,
            PrivateRoomPaymentDirectory privateRoomDirectory,
            MassagePaymentDirectory massageDirectory,
            BranchAuthorizationService authorizationService,
            OrderDetailAssembler assembler
    ) {
        this.readCustomerOrderPort = readCustomerOrderPort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.packagePlanDirectory = packagePlanDirectory;
        this.contractDirectory = contractDirectory;
        this.privateRoomDirectory = privateRoomDirectory;
        this.massageDirectory = massageDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
    }

    @Override
    @Transactional(readOnly = true)
    public OrderDetail handle(GetOrderQuery query) {
        CustomerOrder order = readCustomerOrderPort.findByCode(query.orderCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Order not found: " + query.orderCode()
                ));
        BranchRef branch = branchDirectory.findRefById(order.branchId())
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found for order: " + order.code()
                ));
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                branch.code(),
                SecurityPermission.ORDER_VIEW
        );
        return assembler.toDetail(
                order,
                readCustomerOrderPort.listItems(order.id()),
                branch
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OrderListItem> handle(SearchOrdersQuery query) {
        BranchRef branch = branchDirectory.findRefByCode(query.branchCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found: " + query.branchCode()
                ));
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                branch.code(),
                SecurityPermission.ORDER_VIEW
        );
        Long memberId = null;
        if (query.memberCode() != null) {
            memberId = memberDirectory.findRefByCode(query.memberCode())
                    .orElseThrow(() -> DomainException.notFound(
                            "Member not found: " + query.memberCode()
                    ))
                    .id();
        }

        Map<Long, MemberRef> memberCache = new HashMap<>();
        Map<Long, BranchRef> branchCache = new HashMap<>();
        Map<Long, PackagePlanRef> packagePlanCache = new HashMap<>();
        Map<Long, ContractRef> contractCache = new HashMap<>();
        Map<Long, PrivateRoomPayableBookingRef> privateRoomCache = new HashMap<>();
        Map<Long, MassagePayableBookingRef> massageCache = new HashMap<>();
        branchCache.put(branch.id(), branch);

        return readCustomerOrderPort.search(new ReadCustomerOrderPort.SearchCriteria(
                        branch.id(),
                        memberId,
                        query.status(),
                        query.pageIndex(),
                        query.size()
                ))
                .map(source -> toListItem(
                        source,
                        memberCache,
                        branchCache,
                        packagePlanCache,
                        contractCache,
                        privateRoomCache,
                        massageCache
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentOrderRef> findRefByCode(String orderCode) {
        if (orderCode == null || orderCode.isBlank()) {
            return Optional.empty();
        }
        return readCustomerOrderPort.findByCode(orderCode.trim())
                .map(OrderQueryService::toRef);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentOrderRef> findRefById(long orderId) {
        if (orderId <= 0) {
            return Optional.empty();
        }
        return readCustomerOrderPort.findById(orderId)
                .map(OrderQueryService::toRef);
    }

    private OrderListItem toListItem(
            ReadCustomerOrderPort.OrderListSource source,
            Map<Long, MemberRef> memberCache,
            Map<Long, BranchRef> branchCache,
            Map<Long, PackagePlanRef> packagePlanCache,
            Map<Long, ContractRef> contractCache,
            Map<Long, PrivateRoomPayableBookingRef> privateRoomCache,
            Map<Long, MassagePayableBookingRef> massageCache
    ) {
        MemberRef member = memberCache.computeIfAbsent(
                source.memberId(),
                this::findRequiredMember
        );
        BranchRef branch = branchCache.computeIfAbsent(
                source.branchId(),
                this::findRequiredBranch
        );
        boolean bookingItemOrder = source.orderType() == OrderType.PRIVATE_ROOM
                || source.orderType() == OrderType.MASSAGE;
        PackagePlanRef packagePlan = bookingItemOrder
                ? null
                : packagePlanCache.computeIfAbsent(
                        source.itemReferenceId(),
                        this::findRequiredPackagePlan
                );
        PrivateRoomPayableBookingRef privateRoomBooking =
                source.orderType() != OrderType.PRIVATE_ROOM
                        ? null
                        : privateRoomCache.computeIfAbsent(
                                source.itemReferenceId(),
                                this::findRequiredPrivateRoomBooking
                        );
        MassagePayableBookingRef massageBooking = source.orderType() != OrderType.MASSAGE
                ? null
                : massageCache.computeIfAbsent(
                        source.itemReferenceId(),
                        this::findRequiredMassageBooking
                );
        ContractRef contract = source.contractId() == null
                ? null
                : contractCache.computeIfAbsent(
                        source.contractId(),
                        this::findRequiredContract
                );
        return new OrderListItem(
                source.orderCode(),
                source.orderType().name(),
                member.code(),
                member.fullName(),
                branch.code(),
                branch.name(),
                packagePlan == null ? null : packagePlan.code(),
                packagePlan == null ? null : packagePlan.name(),
                privateRoomBooking != null
                        ? privateRoomBooking.bookingCode()
                        : massageBooking == null ? null : massageBooking.bookingCode(),
                contract == null ? null : contract.code(),
                source.status().name(),
                source.totalAmount(),
                source.currency(),
                source.createdAt()
        );
    }

    private MemberRef findRequiredMember(long id) {
        return memberDirectory.findRefById(id)
                .orElseThrow(() -> DomainException.notFound(
                        "Member not found for order list: " + id
                ));
    }

    private BranchRef findRequiredBranch(long id) {
        return branchDirectory.findRefById(id)
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found for order list: " + id
                ));
    }

    private PackagePlanRef findRequiredPackagePlan(long id) {
        return packagePlanDirectory.findRefById(id)
                .orElseThrow(() -> DomainException.notFound(
                        "Package plan not found for order list: " + id
                ));
    }

    private ContractRef findRequiredContract(long id) {
        return contractDirectory.findRefById(id)
                .orElseThrow(() -> DomainException.notFound(
                        "Contract not found for order list: " + id
                ));
    }

    private MassagePayableBookingRef findRequiredMassageBooking(long id) {
        return massageDirectory.findPayableByBookingId(id)
                .orElseThrow(() -> DomainException.notFound(
                        "Massage booking not found for order list: " + id
                ));
    }

    private PrivateRoomPayableBookingRef findRequiredPrivateRoomBooking(long id) {
        return privateRoomDirectory.findPayableByBookingId(id)
                .orElseThrow(() -> DomainException.notFound(
                        "Private-room booking not found for order list: " + id
                ));
    }

    private static PaymentOrderRef toRef(CustomerOrder order) {
        return new PaymentOrderRef(
                order.id(),
                order.code(),
                order.branchId(),
                order.status().name(),
                order.totalAmount(),
                order.currency()
        );
    }
}
