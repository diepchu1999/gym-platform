package com.gym.inventory.application.service;

import com.gym.inventory.application.command.CreateProductCommand;
import com.gym.inventory.application.port.in.ManageProductUseCase;
import com.gym.inventory.application.port.out.ReadProductPartnerPort;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.WriteProductPort;
import com.gym.inventory.application.view.ProductDetail;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class ProductCommandService implements ManageProductUseCase {
    private final ReadProductPort readProductPort;
    private final ReadProductPartnerPort readPartnerPort;
    private final WriteProductPort writePort;
    private final InventoryAccess access;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    ProductCommandService(
            ReadProductPort readProductPort,
            ReadProductPartnerPort readPartnerPort,
            WriteProductPort writePort,
            InventoryAccess access,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readProductPort = readProductPort;
        this.readPartnerPort = readPartnerPort;
        this.writePort = writePort;
        this.access = access;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ProductDetail create(CreateProductCommand command) {
        InventoryAccess.ManagedBranch managed = access.requireManage(
                command.keycloakUserId(),
                command.branchCode()
        );
        Long partnerId = command.partnerCode() == null
                ? null
                : requireActivePartner(command.partnerCode()).id();
        WriteProductPort.InsertedProduct inserted = writePort.createProduct(
                new WriteProductPort.NewProduct(
                        command.name(),
                        command.category(),
                        command.productType(),
                        partnerId,
                        command.price(),
                        command.currency(),
                        command.trackBatch()
                )
        );
        outboxRecorder.record(
                "product",
                inserted.id(),
                "ProductCreated",
                Map.of(
                        "eventVersion", 1,
                        "productSku", inserted.sku(),
                        "branchCode", managed.branch().code(),
                        "actorEmployeeCode", managed.actor().employeeCode(),
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
        return InventoryAssemblers.product(requireProduct(inserted.sku()));
    }

    private ReadProductPartnerPort.ProductPartnerSource requireActivePartner(String code) {
        ReadProductPartnerPort.ProductPartnerSource partner = readPartnerPort
                .findPartnerByCode(code)
                .orElseThrow(() -> DomainException.validation(
                        "partnerCode not found: " + code
                ));
        if (!partner.active()) {
            throw DomainException.validation("Product partner is inactive: " + code);
        }
        return partner;
    }

    private ReadProductPort.ProductSource requireProduct(String sku) {
        return readProductPort.findBySku(sku)
                .orElseThrow(() -> DomainException.notFound(
                        "Product could not be reloaded: " + sku
                ));
    }
}
