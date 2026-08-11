package com.gym.rating.application.service;

import com.gym.audit.api.AuditActor;
import com.gym.audit.api.AuditEntity;
import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.pt.api.PtRatingDirectory;
import com.gym.pt.api.PtRatingSubjectRef;
import com.gym.rating.application.port.in.QueryPtRatingsUseCase;
import com.gym.rating.application.port.in.QueryPtRatingsWithAuthorsUseCase;
import com.gym.rating.application.port.out.ReadRatingPort;
import com.gym.rating.application.query.SearchPtRatingsQuery;
import com.gym.rating.application.view.PtRatingListItem;
import com.gym.rating.application.view.PtRatingWithAuthorListItem;
import com.gym.rating.application.view.RatingAuthorView;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.BranchPermissionGrant;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
class PtRatingQueryService implements QueryPtRatingsUseCase,
        QueryPtRatingsWithAuthorsUseCase {
    private static final String PERSONAL_TRAINER_ROLE = "PERSONAL_TRAINER";
    private static final String CLASS_INSTRUCTOR_ROLE = "CLASS_INSTRUCTOR";

    private final ReadRatingPort readPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final RoleDirectory roleDirectory;
    private final PtRatingDirectory ptRatingDirectory;
    private final BookingDirectory bookingDirectory;
    private final MemberDirectory memberDirectory;
    private final AuditRecorder auditRecorder;

    PtRatingQueryService(
            ReadRatingPort readPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            RoleDirectory roleDirectory,
            PtRatingDirectory ptRatingDirectory,
            BookingDirectory bookingDirectory,
            MemberDirectory memberDirectory,
            AuditRecorder auditRecorder
    ) {
        this.readPort = readPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.roleDirectory = roleDirectory;
        this.ptRatingDirectory = ptRatingDirectory;
        this.bookingDirectory = bookingDirectory;
        this.memberDirectory = memberDirectory;
        this.auditRecorder = auditRecorder;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PtRatingListItem> search(SearchPtRatingsQuery query) {
        AuthorizedSearch authorized = authorize(query);
        PageResponse<ReadRatingPort.RatingSource> page = load(
                query,
                authorized.branch().id(),
                authorized.trainerId()
        );
        References references = references(page.items(), false);
        return mapPage(page, source -> toListItem(source, references));
    }

    @Override
    @Transactional
    public PageResponse<PtRatingWithAuthorListItem> searchWithAuthors(
            SearchPtRatingsQuery query
    ) {
        AuthorizedSearch authorized = authorize(query);
        BranchPermissionGrant authorGrant = authorizationService.requireBranchPermissionGrant(
                query.keycloakUserId(),
                authorized.branch().code(),
                SecurityPermission.RATING_VIEW_AUTHOR
        );
        PageResponse<ReadRatingPort.RatingSource> page = load(
                query,
                authorized.branch().id(),
                authorized.trainerId()
        );
        References references = references(page.items(), true);
        PageResponse<PtRatingWithAuthorListItem> result = mapPage(
                page,
                source -> toAuthorListItem(source, references)
        );
        recordAuthorAccess(query, authorized.branch(), authorGrant, result);
        return result;
    }

    private AuthorizedSearch authorize(SearchPtRatingsQuery query) {
        BranchRef branch = branchDirectory.findRefByCode(query.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + query.branchCode()
                ));
        BranchPermissionGrant grant = authorizationService.requireBranchPermissionGrant(
                query.keycloakUserId(),
                branch.code(),
                SecurityPermission.RATING_VIEW
        );
        PtRatingSubjectRef requestedTrainer = query.trainerCode() == null
                ? null
                : requireTrainer(query.trainerCode(), branch.id());

        RoleRef trainerRole = requireRole(PERSONAL_TRAINER_ROLE);
        RoleRef instructorRole = requireRole(CLASS_INSTRUCTOR_ROLE);
        Set<Long> restrictedRoles = Set.of(trainerRole.id(), instructorRole.id());
        boolean grantedOnlyByRestrictedRoles = grant.grantingRoleIds().stream()
                .allMatch(restrictedRoles::contains);
        if (!grantedOnlyByRestrictedRoles) {
            return new AuthorizedSearch(
                    branch,
                    requestedTrainer == null ? null : requestedTrainer.id()
            );
        }
        if (!grant.grantingRoleIds().contains(trainerRole.id())) {
            throw DomainException.forbidden(
                    "Class instructors cannot view PT ratings"
            );
        }
        PtRatingSubjectRef ownTrainer = ptRatingDirectory.findTrainerByStaffId(
                        grant.staff().id()
                )
                .filter(trainer -> trainer.branchId() == branch.id())
                .orElseThrow(() -> DomainException.forbidden(
                        "Personal trainers may view ratings only for their own PT profile"
                ));
        if (requestedTrainer != null && requestedTrainer.id() != ownTrainer.id()) {
            throw DomainException.forbidden(
                    "Personal trainers may view ratings only for their own PT profile"
            );
        }
        return new AuthorizedSearch(branch, ownTrainer.id());
    }

    private PageResponse<ReadRatingPort.RatingSource> load(
            SearchPtRatingsQuery query,
            long branchId,
            Long trainerId
    ) {
        return readPort.searchPtRatings(new ReadRatingPort.SearchCriteria(
                branchId,
                trainerId,
                query.rating(),
                query.from(),
                query.to(),
                query.pageIndex(),
                query.size()
        ));
    }

    private References references(
            List<ReadRatingPort.RatingSource> ratings,
            boolean includeAuthors
    ) {
        Map<Long, PtRatingSubjectRef> trainers = ptRatingDirectory.findTrainersByIds(
                        ids(ratings, ReadRatingPort.RatingSource::trainerId)
                ).stream()
                .collect(Collectors.toMap(PtRatingSubjectRef::id, Function.identity()));
        Map<Long, BookingRef> bookings = bookingDirectory.findRefsByIds(
                        ids(ratings, ReadRatingPort.RatingSource::bookingId)
                ).stream()
                .collect(Collectors.toMap(BookingRef::id, Function.identity()));
        Map<Long, MemberRef> authors = includeAuthors
                ? memberDirectory.findRefsByIds(
                                ids(ratings, ReadRatingPort.RatingSource::authorMemberId)
                        ).stream()
                        .collect(Collectors.toMap(MemberRef::id, Function.identity()))
                : Map.of();
        return new References(trainers, bookings, authors);
    }

    private PtRatingListItem toListItem(
            ReadRatingPort.RatingSource source,
            References references
    ) {
        PtRatingSubjectRef trainer = requireReference(
                references.trainers(), source.trainerId(), "PT trainer"
        );
        BookingRef booking = requireReference(
                references.bookings(), source.bookingId(), "booking"
        );
        return new PtRatingListItem(
                booking.code(),
                trainer.code(),
                source.rating(),
                source.comment(),
                source.createdAt()
        );
    }

    private PtRatingWithAuthorListItem toAuthorListItem(
            ReadRatingPort.RatingSource source,
            References references
    ) {
        PtRatingListItem rating = toListItem(source, references);
        MemberRef author = requireReference(
                references.authors(), source.authorMemberId(), "rating author"
        );
        return new PtRatingWithAuthorListItem(
                rating.bookingCode(),
                rating.trainerCode(),
                rating.rating(),
                rating.comment(),
                new RatingAuthorView(author.code(), author.fullName()),
                rating.createdAt()
        );
    }

    private void recordAuthorAccess(
            SearchPtRatingsQuery query,
            BranchRef branch,
            BranchPermissionGrant grant,
            PageResponse<PtRatingWithAuthorListItem> result
    ) {
        auditRecorder.record(new AuditRecord(
                AuditActor.staff(grant.staff().id(), grant.staff().employeeCode()),
                "RATING_AUTHORS_VIEWED",
                new AuditEntity(
                        "PT_RATING_SEARCH",
                        null,
                        query.trainerCode() == null ? "PT_RATINGS" : query.trainerCode(),
                        branch.id()
                ),
                null,
                new RatingAuthorAccessSnapshot(
                        "PT",
                        branch.code(),
                        query.trainerCode(),
                        result.items().size(),
                        result.items().stream()
                                .map(PtRatingWithAuthorListItem::bookingCode)
                                .toList(),
                        result.items().stream()
                                .map(item -> item.author().memberCode())
                                .distinct()
                                .toList()
                )
        ));
    }

    private PtRatingSubjectRef requireTrainer(String trainerCode, long branchId) {
        PtRatingSubjectRef trainer = ptRatingDirectory.findTrainerByCode(trainerCode)
                .orElseThrow(() -> DomainException.notFound(
                        "PT trainer not found: " + trainerCode
                ));
        if (trainer.branchId() != branchId) {
            throw DomainException.validation(
                    "PT trainer does not belong to the requested branch: " + trainerCode
            );
        }
        return trainer;
    }

    private RoleRef requireRole(String roleCode) {
        return roleDirectory.findRefByCode(roleCode)
                .orElseThrow(() -> DomainException.conflict(
                        "Required role is missing: " + roleCode
                ));
    }

    private static <T> Collection<Long> ids(
            List<ReadRatingPort.RatingSource> ratings,
            Function<ReadRatingPort.RatingSource, Long> extractor
    ) {
        return ratings.stream().map(extractor).collect(Collectors.toSet());
    }

    private static <K, V> V requireReference(Map<K, V> references, K id, String label) {
        V value = references.get(id);
        if (value == null) {
            throw DomainException.conflict(
                    "Stored rating references a missing " + label
            );
        }
        return value;
    }

    private static <S, T> PageResponse<T> mapPage(
            PageResponse<S> page,
            Function<S, T> mapper
    ) {
        return PageResponse.of(
                page.items().stream().map(mapper).toList(),
                page.total(),
                page.page(),
                page.size(),
                page.totalPages(),
                page.hasNext(),
                page.hasPrevious()
        );
    }

    private record AuthorizedSearch(BranchRef branch, Long trainerId) {
    }

    private record References(
            Map<Long, PtRatingSubjectRef> trainers,
            Map<Long, BookingRef> bookings,
            Map<Long, MemberRef> authors
    ) {
    }

    private record RatingAuthorAccessSnapshot(
            String subjectType,
            String branchCode,
            String trainerCode,
            int returnedCount,
            List<String> bookingCodes,
            List<String> authorMemberCodes
    ) {
    }
}
