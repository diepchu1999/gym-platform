package com.gym.promotion.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.promotion.application.command.ChangeCouponStatusCommand;
import com.gym.promotion.application.command.CreateCouponCommand;
import com.gym.promotion.application.command.UpdateCouponCommand;
import com.gym.promotion.application.port.in.ManageCouponUseCase;
import com.gym.promotion.application.port.in.QueryCouponUseCase;
import com.gym.promotion.application.port.out.ReadCouponPort;
import com.gym.promotion.application.port.out.WriteCouponPort;
import com.gym.promotion.application.query.SearchCouponsQuery;
import com.gym.promotion.application.view.CouponDetail;
import com.gym.promotion.domain.CouponStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import com.gym.shared.validation.Validations;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
class CouponCatalogService implements ManageCouponUseCase, QueryCouponUseCase {
    private final ReadCouponPort readPort;
    private final WriteCouponPort writePort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final AuditRecorder auditRecorder;

    CouponCatalogService(
            ReadCouponPort readPort,
            WriteCouponPort writePort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            AuditRecorder auditRecorder
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.auditRecorder = auditRecorder;
    }

    @Override
    @Transactional
    public CouponDetail create(CreateCouponCommand command) {
        BranchRef branch = requireBranch(command.authorizationBranchCode());
        StaffPrincipalRef principal = authorizationService.requireBranchPermission(
                command.keycloakUserId(), branch.code(), SecurityPermission.PROMOTION_MANAGE
        );
        WriteCouponPort.InsertedCoupon inserted;
        try {
            inserted = writePort.insert(new WriteCouponPort.NewCoupon(
                    command.code(), command.name(), command.discountType(),
                    command.discountValue(), command.appliesTo(), command.studentDiscount(),
                    command.validFrom(), command.validTo(), command.usageLimit(),
                    command.perMemberLimit()
            ));
        } catch (DataIntegrityViolationException exception) {
            if (SqlErrors.mentionsConstraint(exception, "coupon_code_key")) {
                throw DomainException.conflict("Coupon code already exists: " + command.code());
            }
            throw exception;
        }
        CouponDetail created = toDetail(requireCoupon(inserted.code()));
        recordAudit(principal, branch, inserted.id(), inserted.code(),
                "COUPON_CREATED", null, created);
        return created;
    }

    @Override
    @Transactional
    public CouponDetail update(UpdateCouponCommand command) {
        BranchRef branch = requireBranch(command.authorizationBranchCode());
        StaffPrincipalRef principal = authorizationService.requireBranchPermission(
                command.keycloakUserId(), branch.code(), SecurityPermission.PROMOTION_MANAGE
        );
        ReadCouponPort.CouponSource existing = requireCoupon(command.code());
        CouponDetail before = toDetail(existing);
        if (writePort.update(new WriteCouponPort.CouponUpdate(
                existing.id(), command.name(), command.discountType(),
                command.discountValue(), command.appliesTo(), command.studentDiscount(),
                command.validFrom(), command.validTo(), command.usageLimit(),
                command.perMemberLimit()
        )) == 0) {
            throw DomainException.conflict(
                    "Expired coupon cannot be updated: " + existing.code()
            );
        }
        CouponDetail updated = toDetail(requireCoupon(existing.code()));
        recordAudit(principal, branch, existing.id(), existing.code(),
                "COUPON_UPDATED", before, updated);
        return updated;
    }

    @Override
    @Transactional
    public CouponDetail changeStatus(ChangeCouponStatusCommand command) {
        BranchRef branch = requireBranch(command.authorizationBranchCode());
        StaffPrincipalRef principal = authorizationService.requireBranchPermission(
                command.keycloakUserId(), branch.code(), SecurityPermission.PROMOTION_MANAGE
        );
        ReadCouponPort.CouponSource existing = requireCoupon(command.code());
        if (existing.status() == CouponStatus.EXPIRED) {
            throw DomainException.conflict("Expired coupon is terminal: " + existing.code());
        }
        if (existing.status() == command.targetStatus()) {
            return toDetail(existing);
        }
        if (writePort.updateStatus(
                existing.id(), existing.status(), command.targetStatus()
        ) == 0) {
            throw DomainException.conflict(
                    "Coupon status changed concurrently: " + existing.code()
            );
        }
        CouponDetail updated = toDetail(requireCoupon(existing.code()));
        recordAudit(principal, branch, existing.id(), existing.code(),
                command.targetStatus() == CouponStatus.PAUSED
                        ? "COUPON_PAUSED" : "COUPON_ACTIVATED",
                toDetail(existing), updated);
        return updated;
    }

    @Override
    @Transactional(readOnly = true)
    public CouponDetail get(String code, String authorizationBranchCode, String keycloakUserId) {
        BranchRef branch = requireBranch(authorizationBranchCode);
        authorizationService.requireBranchPermission(
                keycloakUserId, branch.code(), SecurityPermission.PROMOTION_VIEW
        );
        return toDetail(requireCoupon(
                Validations.requireText(code, "code").toUpperCase(Locale.ROOT)
        ));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CouponDetail> search(SearchCouponsQuery query) {
        BranchRef branch = requireBranch(query.authorizationBranchCode());
        authorizationService.requireBranchPermission(
                query.keycloakUserId(), branch.code(), SecurityPermission.PROMOTION_VIEW
        );
        return readPort.search(
                query.status(), query.appliesTo(), query.keyword(),
                query.pageIndex(), query.size()
        ).map(CouponCatalogService::toDetail);
    }

    private BranchRef requireBranch(String code) {
        String normalized = Validations.requireText(code, "authorizationBranchCode");
        return branchDirectory.findRefByCode(normalized)
                .orElseThrow(() -> DomainException.validation(
                        "authorizationBranchCode not found: " + normalized
                ));
    }

    private ReadCouponPort.CouponSource requireCoupon(String code) {
        return readPort.findByCode(code)
                .orElseThrow(() -> DomainException.notFound("Coupon not found: " + code));
    }

    private void recordAudit(
            StaffPrincipalRef principal,
            BranchRef branch,
            long couponId,
            String couponCode,
            String action,
            Object before,
            Object after
    ) {
        auditRecorder.record(AuditRecord.staffAction(
                principal, action, "COUPON", couponId, couponCode, branch.id(), before, after
        ));
    }

    private static CouponDetail toDetail(ReadCouponPort.CouponSource coupon) {
        return new CouponDetail(
                coupon.code(), coupon.name(), coupon.discountType().name(),
                coupon.discountValue(), coupon.appliesTo().name(),
                coupon.studentDiscount(), coupon.validFrom(), coupon.validTo(),
                coupon.usageLimit(), coupon.usedCount(), coupon.perMemberLimit(),
                coupon.status().name(), coupon.createdAt(), coupon.updatedAt()
        );
    }
}
