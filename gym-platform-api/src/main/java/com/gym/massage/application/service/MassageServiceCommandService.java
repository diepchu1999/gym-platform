package com.gym.massage.application.service;

import com.gym.massage.application.command.CreateMassageServiceCommand;
import com.gym.massage.application.command.UpdateMassageServiceCommand;
import com.gym.massage.application.port.in.ManageMassageServiceUseCase;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.application.view.MassageServiceDetail;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class MassageServiceCommandService implements ManageMassageServiceUseCase {
    private final ReadMassagePort readPort;
    private final WriteMassagePort writePort;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    MassageServiceCommandService(
            ReadMassagePort readPort,
            WriteMassagePort writePort,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public MassageServiceDetail create(CreateMassageServiceCommand command) {
        authorizationService.requireGlobalPermission(
                command.keycloakUserId(),
                SecurityPermission.MASSAGE_SERVICE_MANAGE
        );
        WriteMassagePort.InsertedMassageService inserted = writePort.insertService(
                new WriteMassagePort.NewMassageService(
                        command.name(),
                        command.durationMinutes(),
                        command.price(),
                        command.currency()
                )
        );
        recordEvent(inserted.id(), inserted.code(), "MassageServiceCreated");
        return MassageAssemblers.service(requireService(inserted.code()));
    }

    @Override
    @Transactional
    public MassageServiceDetail update(UpdateMassageServiceCommand command) {
        authorizationService.requireGlobalPermission(
                command.keycloakUserId(),
                SecurityPermission.MASSAGE_SERVICE_MANAGE
        );
        ReadMassagePort.MassageServiceSource service = requireService(command.serviceCode());
        if (writePort.updateService(new WriteMassagePort.MassageServiceUpdate(
                service.id(),
                command.name(),
                command.durationMinutes(),
                command.price(),
                command.currency(),
                command.active()
        )) == 0) {
            throw DomainException.conflict(
                    "Massage service was concurrently removed: " + service.code()
            );
        }
        recordEvent(service.id(), service.code(), "MassageServiceUpdated");
        return MassageAssemblers.service(requireService(service.code()));
    }

    private ReadMassagePort.MassageServiceSource requireService(String code) {
        return readPort.findServiceByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Massage service not found: " + code
                ));
    }

    private void recordEvent(long id, String code, String eventType) {
        outboxRecorder.record(
                "massage_service",
                id,
                eventType,
                Map.of(
                        "eventVersion", 1,
                        "massageServiceCode", code,
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }
}
