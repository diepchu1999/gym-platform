package com.gym.pt.adapter.out.persistence;

import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.domain.TrainerAvailabilityWindow;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class PtWriteAdapter implements WritePtPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    PtWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedTrainerProfile insertTrainer(NewTrainerProfile trainer) {
        InsertedTrainerProfile inserted = jdbc.queryForObject(
                sql.load(PtSqlPaths.INSERT_TRAINER_PROFILE),
                new MapSqlParameterSource()
                        .addValue("staffId", trainer.staffId(), Types.BIGINT)
                        .addValue("branchId", trainer.branchId(), Types.BIGINT)
                        .addValue("trainerTierId", trainer.trainerTierId(), Types.BIGINT)
                        .addValue("specialties", trainer.specialties(), Types.VARCHAR)
                        .addValue(
                                "pricePerSession",
                                trainer.pricePerSession(),
                                Types.NUMERIC
                        )
                        .addValue("currency", trainer.currency(), Types.VARCHAR),
                (rs, rowNum) -> new InsertedTrainerProfile(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Trainer profile insert did not return a row");
        }
        return inserted;
    }

    @Override
    public InsertedTrainerTier insertTier(NewTrainerTier tier) {
        InsertedTrainerTier inserted = jdbc.queryForObject(
                sql.load(PtSqlPaths.INSERT_TRAINER_TIER),
                new MapSqlParameterSource()
                        .addValue("name", tier.name(), Types.VARCHAR)
                        .addValue("description", tier.description(), Types.VARCHAR)
                        .addValue("sortOrder", tier.sortOrder(), Types.INTEGER),
                (rs, rowNum) -> new InsertedTrainerTier(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Trainer tier insert did not return a row");
        }
        return inserted;
    }

    @Override
    public int updateTier(TrainerTierUpdate tier) {
        return jdbc.update(
                sql.load(PtSqlPaths.UPDATE_TRAINER_TIER),
                new MapSqlParameterSource()
                        .addValue("id", tier.id(), Types.BIGINT)
                        .addValue("name", tier.name(), Types.VARCHAR)
                        .addValue("description", tier.description(), Types.VARCHAR)
                        .addValue("status", tier.status().name(), Types.VARCHAR)
                        .addValue("sortOrder", tier.sortOrder(), Types.INTEGER)
        );
    }

    @Override
    public void upsertPackagePlanTier(long packagePlanId, long trainerTierId) {
        jdbc.update(
                sql.load(PtSqlPaths.UPSERT_PACKAGE_PLAN_TIER),
                new MapSqlParameterSource()
                        .addValue("packagePlanId", packagePlanId, Types.BIGINT)
                        .addValue("trainerTierId", trainerTierId, Types.BIGINT)
        );
    }

    @Override
    public int consumeSessionPass(
            long passId,
            long memberId,
            long trainerTierId,
            long trainerId,
            OffsetDateTime consumedAt
    ) {
        return jdbc.update(
                sql.load(PtSqlPaths.CONSUME_SESSION_PASS),
                new MapSqlParameterSource()
                        .addValue("passId", passId, Types.BIGINT)
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("trainerTierId", trainerTierId, Types.BIGINT)
                        .addValue("trainerId", trainerId, Types.BIGINT)
                        .addValue("consumedAt", consumedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public InsertedPtBooking insertPtBooking(NewPtBooking booking) {
        InsertedPtBooking inserted = jdbc.queryForObject(
                sql.load(PtSqlPaths.INSERT_PT_BOOKING),
                new MapSqlParameterSource()
                        .addValue("bookingId", booking.bookingId(), Types.BIGINT)
                        .addValue("trainerId", booking.trainerId(), Types.BIGINT)
                        .addValue("ptSessionPassId", booking.ptSessionPassId(), Types.BIGINT)
                        .addValue("trainerTierId", booking.trainerTierId(), Types.BIGINT)
                        .addValue("durationMinutes", booking.durationMinutes(), Types.INTEGER)
                        .addValue("price", booking.price(), Types.NUMERIC)
                        .addValue("currency", booking.currency(), Types.VARCHAR),
                (rs, rowNum) -> new InsertedPtBooking(Rows.longValue(rs, "id"))
        );
        if (inserted == null) {
            throw new IllegalStateException("PT booking insert did not return a row");
        }
        return inserted;
    }

    @Override
    public Optional<InsertedPtSessionPass> insertPaidSessionPass(
            NewPaidPtSessionPass sessionPass
    ) {
        List<InsertedPtSessionPass> inserted = jdbc.query(
                sql.load(PtSqlPaths.INSERT_PAID_SESSION_PASS),
                new MapSqlParameterSource()
                        .addValue("memberId", sessionPass.memberId(), Types.BIGINT)
                        .addValue("trainerTierId", sessionPass.trainerTierId(), Types.BIGINT)
                        .addValue("totalSessions", sessionPass.totalSessions(), Types.INTEGER)
                        .addValue(
                                "validFrom",
                                sessionPass.validFrom(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        )
                        .addValue(
                                "validTo",
                                sessionPass.validTo(),
                                Types.TIMESTAMP_WITH_TIMEZONE
                        )
                        .addValue("sourceOrderId", sessionPass.sourceOrderId(), Types.BIGINT),
                (rs, rowNum) -> new InsertedPtSessionPass(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        return inserted.stream().findFirst();
    }

    @Override
    public int claimEntitlementRestoration(long bookingId, OffsetDateTime restoredAt) {
        return jdbc.update(
                sql.load(PtSqlPaths.CLAIM_ENTITLEMENT_RESTORATION),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("restoredAt", restoredAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public int restoreSessionPass(long passId, OffsetDateTime restoredAt) {
        return jdbc.update(
                sql.load(PtSqlPaths.RESTORE_SESSION_PASS),
                new MapSqlParameterSource()
                        .addValue("passId", passId, Types.BIGINT)
                        .addValue("restoredAt", restoredAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public int markCompletedByTrainer(long bookingId, OffsetDateTime completedAt) {
        return jdbc.update(
                sql.load(PtSqlPaths.MARK_COMPLETED_BY_TRAINER),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("completedAt", completedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public int reassignPtBookingTrainer(
            long bookingId,
            long expectedTrainerId,
            long replacementTrainerId,
            long replacementTrainerTierId
    ) {
        return jdbc.update(
                sql.load(PtSqlPaths.REASSIGN_PT_BOOKING_TRAINER),
                new MapSqlParameterSource()
                        .addValue("bookingId", bookingId, Types.BIGINT)
                        .addValue("expectedTrainerId", expectedTrainerId, Types.BIGINT)
                        .addValue("replacementTrainerId", replacementTrainerId, Types.BIGINT)
                        .addValue(
                                "replacementTrainerTierId",
                                replacementTrainerTierId,
                                Types.BIGINT
                        )
        );
    }

    @Override
    public int updateTrainer(TrainerProfileUpdate trainer) {
        return jdbc.update(
                sql.load(PtSqlPaths.UPDATE_TRAINER_PROFILE),
                new MapSqlParameterSource()
                        .addValue("id", trainer.id(), Types.BIGINT)
                        .addValue("trainerTierId", trainer.trainerTierId(), Types.BIGINT)
                        .addValue("specialties", trainer.specialties(), Types.VARCHAR)
                        .addValue(
                                "pricePerSession",
                                trainer.pricePerSession(),
                                Types.NUMERIC
                        )
                        .addValue("currency", trainer.currency(), Types.VARCHAR)
                        .addValue("status", trainer.status().name(), Types.VARCHAR)
        );
    }

    @Override
    public boolean lockTrainer(long trainerId) {
        List<Long> locked = jdbc.query(
                sql.load(PtSqlPaths.LOCK_TRAINER_PROFILE),
                new MapSqlParameterSource("id", trainerId),
                (rs, rowNum) -> Rows.longValue(rs, "id")
        );
        return !locked.isEmpty();
    }

    @Override
    public void replaceAvailability(
            long trainerId,
            long branchId,
            List<TrainerAvailabilityWindow> availability
    ) {
        jdbc.update(
                sql.load(PtSqlPaths.DELETE_TRAINER_AVAILABILITY),
                new MapSqlParameterSource("trainerId", trainerId)
        );
        if (availability.isEmpty()) {
            return;
        }
        SqlParameterSource[] batch = availability.stream()
                .map(window -> new MapSqlParameterSource()
                        .addValue("trainerId", trainerId, Types.BIGINT)
                        .addValue("branchId", branchId, Types.BIGINT)
                        .addValue("dayOfWeek", window.dayOfWeek(), Types.SMALLINT)
                        .addValue("startTime", window.startTime(), Types.TIME)
                        .addValue("endTime", window.endTime(), Types.TIME))
                .toArray(SqlParameterSource[]::new);
        int[] inserted = jdbc.batchUpdate(
                sql.load(PtSqlPaths.INSERT_TRAINER_AVAILABILITY),
                batch
        );
        for (int rows : inserted) {
            if (rows != 1) {
                throw new IllegalStateException("Trainer availability insert failed");
            }
        }
    }
}
