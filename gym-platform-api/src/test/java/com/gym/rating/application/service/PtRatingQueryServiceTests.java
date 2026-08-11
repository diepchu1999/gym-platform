package com.gym.rating.application.service;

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
import com.gym.member.domain.MemberStatus;
import com.gym.pt.api.PtRatingDirectory;
import com.gym.pt.api.PtRatingSubjectRef;
import com.gym.rating.application.port.out.ReadRatingPort;
import com.gym.rating.application.query.SearchPtRatingsQuery;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.BranchPermissionGrant;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PtRatingQueryServiceTests {
    private static final String SUBJECT = "00000000-0000-0000-0000-000000000001";
    private static final BranchRef BRANCH = new BranchRef(
            10L, "BR-RATING", "Rating Branch", true
    );
    private static final StaffPrincipalRef STAFF = new StaffPrincipalRef(
            20L, 21L, "STF-RATING", "Rating Staff"
    );
    private static final RoleRef MANAGER_ROLE = new RoleRef(
            30L, "BRANCH_MANAGER", "Branch Manager", "BRANCH"
    );
    private static final RoleRef TRAINER_ROLE = new RoleRef(
            31L, "PERSONAL_TRAINER", "Personal Trainer", "BRANCH"
    );
    private static final RoleRef INSTRUCTOR_ROLE = new RoleRef(
            32L, "CLASS_INSTRUCTOR", "Class Instructor", "BRANCH"
    );
    private static final PtRatingSubjectRef TRAINER = new PtRatingSubjectRef(
            40L, "PTR-RATING", STAFF.id(), BRANCH.id()
    );
    private static final ReadRatingPort.RatingSource RATING =
            new ReadRatingPort.RatingSource(
                    50L,
                    TRAINER.id(),
                    60L,
                    70L,
                    5,
                    "Great session",
                    false,
                    OffsetDateTime.parse("2026-08-10T03:00:00Z")
            );

    private ReadRatingPort readPort;
    private BranchAuthorizationService authorization;
    private PtRatingDirectory ptRatings;
    private BookingDirectory bookings;
    private MemberDirectory members;
    private AuditRecorder auditRecorder;
    private PtRatingQueryService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadRatingPort.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        authorization = mock(BranchAuthorizationService.class);
        RoleDirectory roles = mock(RoleDirectory.class);
        ptRatings = mock(PtRatingDirectory.class);
        bookings = mock(BookingDirectory.class);
        members = mock(MemberDirectory.class);
        auditRecorder = mock(AuditRecorder.class);
        service = new PtRatingQueryService(
                readPort,
                branches,
                authorization,
                roles,
                ptRatings,
                bookings,
                members,
                auditRecorder
        );

        when(branches.findRefByCode(BRANCH.code())).thenReturn(Optional.of(BRANCH));
        when(roles.findRefByCode(TRAINER_ROLE.code())).thenReturn(Optional.of(TRAINER_ROLE));
        when(roles.findRefByCode(INSTRUCTOR_ROLE.code()))
                .thenReturn(Optional.of(INSTRUCTOR_ROLE));
        when(readPort.searchPtRatings(any())).thenReturn(
                PageResponse.ofPageIndex(List.of(RATING), 1, 0, 20)
        );
        when(ptRatings.findTrainersByIds(Set.of(TRAINER.id())))
                .thenReturn(List.of(TRAINER));
        when(bookings.findRefsByIds(Set.of(RATING.bookingId())))
                .thenReturn(List.of(new BookingRef(
                        RATING.bookingId(), "BKG-RATING", "COMPLETED"
                )));
    }

    @Test
    void normalViewNeverLoadsOrExposesAuthorIdentity() {
        grant(SecurityPermission.RATING_VIEW, MANAGER_ROLE.id());

        var result = service.search(query(null));

        assertEquals("BKG-RATING", result.items().getFirst().bookingCode());
        assertEquals("PTR-RATING", result.items().getFirst().trainerCode());
        verify(members, never()).findRefsByIds(any());
        verify(auditRecorder, never()).record(any());
    }

    @Test
    void sensitiveViewRequiresExtraPermissionEnrichesInBatchAndAudits() {
        grant(SecurityPermission.RATING_VIEW, MANAGER_ROLE.id());
        grant(SecurityPermission.RATING_VIEW_AUTHOR, MANAGER_ROLE.id());
        when(members.findRefsByIds(Set.of(RATING.authorMemberId()))).thenReturn(List.of(
                new MemberRef(
                        RATING.authorMemberId(),
                        "MEM-RATING",
                        "Rating Member",
                        "0900000001",
                        BRANCH.id(),
                        MemberStatus.ACTIVE
                )
        ));

        var result = service.searchWithAuthors(query(null));

        assertEquals("MEM-RATING", result.items().getFirst().author().memberCode());
        ArgumentCaptor<AuditRecord> audit = ArgumentCaptor.forClass(AuditRecord.class);
        verify(auditRecorder).record(audit.capture());
        assertEquals("RATING_AUTHORS_VIEWED", audit.getValue().action());
        assertEquals("PT_RATING_SEARCH", audit.getValue().entity().type());
    }

    @Test
    void trainerOnlyGrantIsAutomaticallyScopedToOwnProfile() {
        grant(SecurityPermission.RATING_VIEW, TRAINER_ROLE.id());
        when(ptRatings.findTrainerByStaffId(STAFF.id())).thenReturn(Optional.of(TRAINER));

        service.search(query(null));

        ArgumentCaptor<ReadRatingPort.SearchCriteria> criteria =
                ArgumentCaptor.forClass(ReadRatingPort.SearchCriteria.class);
        verify(readPort).searchPtRatings(criteria.capture());
        assertEquals(TRAINER.id(), criteria.getValue().trainerId());
    }

    @Test
    void classInstructorOnlyGrantCannotReadPtRatings() {
        grant(SecurityPermission.RATING_VIEW, INSTRUCTOR_ROLE.id());

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.search(query(null))
        );

        assertEquals("Class instructors cannot view PT ratings", exception.getMessage());
    }

    private void grant(SecurityPermission permission, long roleId) {
        when(authorization.requireBranchPermissionGrant(
                SUBJECT, BRANCH.code(), permission
        )).thenReturn(new BranchPermissionGrant(STAFF, Set.of(roleId)));
    }

    private static SearchPtRatingsQuery query(String trainerCode) {
        return SearchPtRatingsQuery.from(
                BRANCH.code(),
                trainerCode,
                null,
                null,
                null,
                SUBJECT,
                1,
                20
        );
    }
}
