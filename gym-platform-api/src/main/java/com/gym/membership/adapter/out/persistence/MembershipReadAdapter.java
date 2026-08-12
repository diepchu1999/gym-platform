package com.gym.membership.adapter.out.persistence;

import com.gym.membership.api.MembershipRef;
import com.gym.membership.api.MemberMembershipRef;
import com.gym.membership.api.PrivateRoomEntitlementRef;
import com.gym.membership.api.MassageEntitlementRef;
import com.gym.membership.application.port.out.ReadMembershipPort;
import com.gym.membership.domain.Membership;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class MembershipReadAdapter implements ReadMembershipPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    MembershipReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<Membership> getByCode(String code) {
        try {
            Membership membership = jdbc.queryForObject(
                    sql.load(MembershipSqlPaths.GET_MEMBERSHIP_BY_CODE),
                    new MapSqlParameterSource("code", code),
                    MembershipRowMappers.MEMBERSHIP
            );
            return Optional.ofNullable(membership);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<Membership> findByContractId(long contractId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(MembershipSqlPaths.FIND_MEMBERSHIP_BY_CONTRACT_ID),
                    new MapSqlParameterSource("contractId", contractId),
                    MembershipRowMappers.MEMBERSHIP
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public List<Membership> listByMemberId(long memberId) {
        return jdbc.query(
                sql.load(MembershipSqlPaths.LIST_MEMBERSHIPS_BY_MEMBER_ID),
                new MapSqlParameterSource("memberId", memberId),
                MembershipRowMappers.MEMBERSHIP
        );
    }

    @Override
    public boolean hasActiveMembership(long memberId) {
        Boolean exists = jdbc.queryForObject(
                sql.load(MembershipSqlPaths.HAS_ACTIVE_MEMBERSHIP),
                new MapSqlParameterSource("memberId", memberId),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public Optional<MembershipRef> findActiveByMember(long memberId) {
        try {
            MembershipRef membership = jdbc.queryForObject(
                    sql.load(MembershipSqlPaths.FIND_ACTIVE_MEMBERSHIP_BY_MEMBER_ID),
                    new MapSqlParameterSource("memberId", memberId),
                    MembershipRowMappers.MEMBERSHIP_REF
            );
            return Optional.ofNullable(membership);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<MemberMembershipRef> findActiveMemberView(long memberId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(MembershipSqlPaths.FIND_ACTIVE_MEMBER_VIEW),
                    new MapSqlParameterSource("memberId", memberId),
                    (rs, rowNum) -> new MemberMembershipRef(
                            rs.getString("code"),
                            rs.getString("package_plan_code"),
                            rs.getString("package_plan_name"),
                            rs.getString("package_type"),
                            rs.getString("status"),
                            rs.getObject("effective_from", OffsetDateTime.class),
                            rs.getObject("effective_to", OffsetDateTime.class)
                    )
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public PrivateRoomEntitlementRef findPrivateRoomEntitlement(
            long memberId,
            OffsetDateTime at
    ) {
        PrivateRoomEntitlementRef entitlement = jdbc.queryForObject(
                sql.load(MembershipSqlPaths.FIND_PRIVATE_ROOM_ENTITLEMENT),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("at", at, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new PrivateRoomEntitlementRef(
                        rs.getBoolean("is_vip"),
                        rs.getInt("minutes_per_month")
                )
        );
        return entitlement == null
                ? new PrivateRoomEntitlementRef(false, 0)
                : entitlement;
    }

    @Override
    public MassageEntitlementRef findMassageEntitlement(
            long memberId,
            OffsetDateTime at
    ) {
        MassageEntitlementRef entitlement = jdbc.queryForObject(
                sql.load(MembershipSqlPaths.FIND_MASSAGE_ENTITLEMENT),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("at", at, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new MassageEntitlementRef(
                        rs.getBoolean("is_vip"),
                        rs.getInt("free_sessions_per_week"),
                        com.gym.shared.persistence.Rows.longOrNull(rs, "membership_id"),
                        com.gym.shared.persistence.Rows.dateTime(rs, "effective_to")
                )
        );
        return entitlement == null
                ? new MassageEntitlementRef(false, 0)
                : entitlement;
    }
}
