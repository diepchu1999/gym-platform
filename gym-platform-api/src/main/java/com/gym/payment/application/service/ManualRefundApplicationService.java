package com.gym.payment.application.service;

import com.gym.payment.api.ManualRefundRef;
import com.gym.payment.api.ManualRefundService;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.ReadRefundPort;
import com.gym.payment.application.port.out.WriteRefundPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderStatus;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
class ManualRefundApplicationService implements ManualRefundService {
    private final ReadCustomerOrderPort orderPort;
    private final ReadRefundPort readPort;
    private final WriteRefundPort writePort;

    ManualRefundApplicationService(
            ReadCustomerOrderPort orderPort,
            ReadRefundPort readPort,
            WriteRefundPort writePort
    ) {
        this.orderPort = orderPort;
        this.readPort = readPort;
        this.writePort = writePort;
    }

    @Override
    @Transactional
    public ManualRefundRef createPending(CreateManualRefund request) {
        validate(request);
        Optional<ManualRefundRef> replay = readPort.findBySourceInterruption(
                request.sourceInterruptionCode()
        );
        if (replay.isPresent()) {
            return requireSameRequest(replay.get(), request);
        }
        CustomerOrder order = orderPort.findById(request.orderId())
                .orElseThrow(() -> DomainException.conflict(
                        "Refund order no longer exists"
                ));
        if (order.branchId() != request.branchId()) {
            throw DomainException.conflict("Refund order belongs to another branch");
        }
        if (!order.currency().equals(request.currency())) {
            throw DomainException.conflict("Refund currency does not match the order currency");
        }
        if (order.status() != OrderStatus.PAID
                && order.status() != OrderStatus.PARTIALLY_REFUNDED) {
            throw DomainException.conflict(
                    "Only a paid order can create a manual refund (status="
                            + order.status() + ")"
            );
        }

        List<WriteRefundPort.NewAllocation> allocations = allocate(
                readPort.lockAvailablePayments(order.id()),
                request.amount(),
                request.currency()
        );
        Optional<WriteRefundPort.InsertedRefund> insertedResult = writePort.insertPending(
                        new WriteRefundPort.NewRefund(
                                order.id(),
                                order.branchId(),
                                request.sourceInterruptionCode(),
                                request.approvedByStaffId(),
                                request.amount(),
                                request.reason()
                        )
                );
        if (insertedResult.isEmpty()) {
            return requireSameRequest(
                    readPort.findBySourceInterruption(request.sourceInterruptionCode())
                            .orElseThrow(() -> DomainException.conflict(
                                    "A refund was created concurrently; retry the request"
                            )),
                    request
            );
        }
        WriteRefundPort.InsertedRefund inserted = insertedResult.get();
        writePort.insertAllocations(inserted.id(), allocations);
        return readPort.findByCode(inserted.code())
                .orElseThrow(() -> new IllegalStateException("Created refund could not be reloaded"));
    }

    @Override
    @Transactional
    public SettlementResult complete(
            String refundCode,
            long completedByStaffId,
            String completionNote,
            OffsetDateTime completedAt
    ) {
        String code = Validations.requireText(refundCode, "refundCode");
        String note = Validations.requireText(completionNote, "completionNote");
        if (completedByStaffId <= 0) {
            throw DomainException.validation("completedByStaffId must be positive");
        }
        if (completedAt == null) {
            throw DomainException.validation("completedAt is required");
        }
        ManualRefundRef current = readPort.findByCode(code)
                .orElseThrow(() -> DomainException.notFound("Refund not found: " + code));
        if (current.approvedByStaffId() == completedByStaffId) {
            throw DomainException.forbidden(
                    "The staff member who approved a refund cannot mark the same refund as paid"
            );
        }
        if ("COMPLETED".equals(current.status())) {
            return new SettlementResult(current, false);
        }
        if (!"PENDING".equals(current.status())) {
            throw DomainException.conflict("Refund is not pending: " + code);
        }
        WriteRefundPort.SettlementSummary summary = writePort.complete(
                code,
                completedByStaffId,
                note,
                completedAt
        );
        if (!summary.completed()) {
            ManualRefundRef concurrent = readPort.findByCode(code)
                    .orElseThrow(() -> DomainException.notFound("Refund not found: " + code));
            if ("COMPLETED".equals(concurrent.status())) {
                return new SettlementResult(concurrent, false);
            }
            throw DomainException.conflict("Refund status changed concurrently: " + code);
        }
        return new SettlementResult(
                readPort.findByCode(code).orElseThrow(),
                true
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ManualRefundRef> findByCode(String refundCode) {
        return readPort.findByCode(Validations.requireText(refundCode, "refundCode"));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ManualRefundRef> findBySourceInterruption(String interruptionCode) {
        return readPort.findBySourceInterruption(
                Validations.requireText(interruptionCode, "interruptionCode")
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ManualRefundRef> findPage(
            long branchId,
            String status,
            int page,
            int size
    ) {
        return readPort.findPage(branchId, status, page, size);
    }

    private static void validate(CreateManualRefund request) {
        if (request == null) {
            throw DomainException.validation("manual refund request is required");
        }
        if (request.orderId() <= 0 || request.branchId() <= 0
                || request.approvedByStaffId() <= 0) {
            throw DomainException.validation("Refund references must be positive");
        }
        Validations.requireText(request.sourceInterruptionCode(), "sourceInterruptionCode");
        Validations.requireText(request.currency(), "currency");
        Validations.requireText(request.reason(), "reason");
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw DomainException.validation("refund amount must be positive");
        }
    }

    private static ManualRefundRef requireSameRequest(
            ManualRefundRef existing,
            CreateManualRefund request
    ) {
        boolean same = existing.orderId() == request.orderId()
                && existing.branchId() == request.branchId()
                && existing.approvedByStaffId() == request.approvedByStaffId()
                && existing.amount().compareTo(request.amount()) == 0
                && existing.currency().equals(request.currency());
        if (!same) {
            throw DomainException.conflict(
                    "The interruption is already linked to a different refund request"
            );
        }
        return existing;
    }

    private static List<WriteRefundPort.NewAllocation> allocate(
            List<ReadRefundPort.AvailablePayment> payments,
            BigDecimal requested,
            String currency
    ) {
        BigDecimal remaining = requested;
        List<WriteRefundPort.NewAllocation> allocations = new ArrayList<>();
        for (ReadRefundPort.AvailablePayment payment : payments) {
            if (!currency.equals(payment.currency())) {
                throw DomainException.conflict("Paid order contains mixed currencies");
            }
            BigDecimal available = payment.availableAmount();
            if (available.signum() <= 0) {
                continue;
            }
            BigDecimal allocated = available.min(remaining);
            allocations.add(new WriteRefundPort.NewAllocation(payment.id(), allocated));
            remaining = remaining.subtract(allocated);
            if (remaining.signum() == 0) {
                break;
            }
        }
        if (remaining.signum() > 0) {
            throw DomainException.conflict(
                    "Paid amount remaining on the order is insufficient for the approved refund"
            );
        }
        return List.copyOf(allocations);
    }
}
