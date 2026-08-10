package com.gym.groupclass.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.application.command.CreateClassTypeCommand;
import com.gym.groupclass.application.port.in.CreateClassTypeUseCase;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.groupclass.application.view.ClassTypeDetail;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class ClassTypeCommandService implements CreateClassTypeUseCase {
    private final ReadGroupClassPort readPort;
    private final WriteGroupClassPort writePort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    ClassTypeCommandService(
            ReadGroupClassPort readPort,
            WriteGroupClassPort writePort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ClassTypeDetail handle(CreateClassTypeCommand command) {
        BranchRef branch = branchDirectory.findRefByCode(command.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + command.branchCode()
                ));
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.CLASS_SCHEDULE_MANAGE
        );
        WriteGroupClassPort.InsertedClassType inserted = writePort.insertType(
                new WriteGroupClassPort.NewClassType(command.name(), command.description())
        );
        OffsetDateTime createdAt = OffsetDateTime.now(clock);
        outboxRecorder.record(
                "class_type",
                inserted.id(),
                "ClassTypeCreated",
                Map.of(
                        "eventVersion", 1,
                        "classTypeCode", inserted.code(),
                        "createdByEmployeeCode", actor.employeeCode(),
                        "createdAt", createdAt.toString()
                )
        );
        return readPort.findTypeByCode(inserted.code())
                .map(ClassTypeCommandService::toDetail)
                .orElseThrow(() -> DomainException.notFound(
                        "Created class type could not be reloaded: " + inserted.code()
                ));
    }

    static ClassTypeDetail toDetail(ReadGroupClassPort.ClassTypeSource source) {
        return new ClassTypeDetail(
                source.code(),
                source.name(),
                source.description(),
                source.createdAt(),
                source.updatedAt()
        );
    }
}
