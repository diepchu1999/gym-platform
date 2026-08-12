package com.gym.member.adapter.out.persistence;

import com.gym.member.application.command.CreateMemberCommand;
import com.gym.member.application.port.out.WriteMemberPort;
import com.gym.member.domain.MemberStatus;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;

@Repository
class MemberWriteAdapter implements WriteMemberPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    MemberWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public long insert(CreateMemberCommand command, long homeBranchId) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("code", command.code(), Types.VARCHAR)
                .addValue("fullName", command.fullName(), Types.VARCHAR)
                .addValue("phone", command.phone(), Types.VARCHAR)
                .addValue("email", command.email(), Types.VARCHAR)
                .addValue("gender", command.gender() == null ? null : command.gender().name(), Types.VARCHAR)
                .addValue("dateOfBirth", command.dateOfBirth(), Types.DATE)
                .addValue("homeBranchId", homeBranchId, Types.BIGINT)
                .addValue("student", command.student(), Types.BOOLEAN)
                .addValue("status", command.status().name(), Types.VARCHAR);

        Long id = jdbc.queryForObject(sql.load(MemberSqlPaths.INSERT_MEMBER), params, Long.class);
        if (id == null) {
            throw new IllegalStateException("Member insert did not return id");
        }
        return id;
    }

    @Override
    public int updateProfile(String code, MemberProfileUpdate update) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("code", code, Types.VARCHAR)
                .addValue("fullName", update.fullName(), Types.VARCHAR)
                .addValue("phone", update.phone(), Types.VARCHAR)
                .addValue("email", update.email(), Types.VARCHAR)
                .addValue("emailProvided", update.emailProvided(), Types.BOOLEAN)
                .addValue("gender", update.gender() == null ? null : update.gender().name(), Types.VARCHAR)
                .addValue("genderProvided", update.genderProvided(), Types.BOOLEAN)
                .addValue("dateOfBirth", update.dateOfBirth(), Types.DATE)
                .addValue("dateOfBirthProvided", update.dateOfBirthProvided(), Types.BOOLEAN)
                .addValue("homeBranchId", update.homeBranchId(), Types.BIGINT);
        return jdbc.update(sql.load(MemberSqlPaths.UPDATE_MEMBER_PROFILE), params);
    }

    @Override
    public int updateStatusByCode(String code, MemberStatus expectedStatus, MemberStatus targetStatus) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("code", code, Types.VARCHAR)
                .addValue("expectedStatus", expectedStatus.name(), Types.VARCHAR)
                .addValue("status", targetStatus.name(), Types.VARCHAR);
        return jdbc.update(sql.load(MemberSqlPaths.UPDATE_MEMBER_STATUS_BY_CODE), params);
    }

    @Override
    public int updateStatusById(long id, MemberStatus expectedStatus, MemberStatus targetStatus) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id, Types.BIGINT)
                .addValue("expectedStatus", expectedStatus.name(), Types.VARCHAR)
                .addValue("status", targetStatus.name(), Types.VARCHAR);
        return jdbc.update(sql.load(MemberSqlPaths.UPDATE_MEMBER_STATUS_BY_ID), params);
    }

    @Override
    public int restoreStatusByCode(String code) {
        return jdbc.update(
                sql.load(MemberSqlPaths.RESTORE_MEMBER_STATUS_BY_CODE),
                new MapSqlParameterSource("code", code)
        );
    }

    @Override
    public int markStudentVerified(long id) {
        return jdbc.update(
                sql.load(MemberSqlPaths.MARK_MEMBER_STUDENT_VERIFIED),
                new MapSqlParameterSource("id", id)
        );
    }

    @Override
    public int linkUserAccount(long memberId, long userAccountId) {
        return jdbc.update(
                sql.load(MemberSqlPaths.LINK_MEMBER_USER_ACCOUNT),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId, Types.BIGINT)
                        .addValue("userAccountId", userAccountId, Types.BIGINT)
        );
    }
}
