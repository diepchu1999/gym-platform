package com.gym.inventory.application.service;

import com.gym.inventory.application.command.CreateProductPartnerCommand;
import com.gym.inventory.application.port.in.ManageProductPartnerUseCase;
import com.gym.inventory.application.port.out.ReadProductPartnerPort;
import com.gym.inventory.application.port.out.WriteProductPartnerPort;
import com.gym.inventory.application.view.ProductPartnerDetail;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class ProductPartnerCommandService implements ManageProductPartnerUseCase {
    private final ReadProductPartnerPort readPort;
    private final WriteProductPartnerPort writePort;
    private final InventoryAccess access;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    ProductPartnerCommandService(
            ReadProductPartnerPort readPort,
            WriteProductPartnerPort writePort,
            InventoryAccess access,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.access = access;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ProductPartnerDetail create(CreateProductPartnerCommand command) {
        InventoryAccess.ManagedBranch managed = access.requireManage(
                command.keycloakUserId(),
                command.branchCode()
        );
        WriteProductPartnerPort.InsertedPartner inserted = writePort.createPartner(
                new WriteProductPartnerPort.NewPartner(
                        command.name(),
                        command.type(),
                        command.contact()
                )
        );
        outboxRecorder.record(
                "product_partner",
                inserted.id(),
                "ProductPartnerCreated",
                Map.of(
                        "eventVersion", 1,
                        "partnerCode", inserted.code(),
                        "branchCode", managed.branch().code(),
                        "actorEmployeeCode", managed.actor().employeeCode(),
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
        return InventoryAssemblers.partner(requirePartner(inserted.code()));
    }

    private ReadProductPartnerPort.ProductPartnerSource requirePartner(String code) {
        return readPort.findPartnerByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Product partner could not be reloaded: " + code
                ));
    }
}
