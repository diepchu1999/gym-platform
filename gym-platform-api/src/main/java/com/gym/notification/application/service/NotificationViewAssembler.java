package com.gym.notification.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.notification.application.port.out.ReadNotificationPort;
import com.gym.notification.application.view.NotificationDetail;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class NotificationViewAssembler {
    private final BranchDirectory branchDirectory;
    private final MemberDirectory memberDirectory;
    private final ObjectMapper objectMapper;

    NotificationViewAssembler(
            BranchDirectory branchDirectory,
            MemberDirectory memberDirectory,
            ObjectMapper objectMapper
    ) {
        this.branchDirectory = branchDirectory;
        this.memberDirectory = memberDirectory;
        this.objectMapper = objectMapper;
    }

    List<NotificationDetail> assemble(
            Collection<ReadNotificationPort.NotificationSource> sources
    ) {
        Map<Long, BranchRef> branches = branchDirectory.findRefsByIds(sources.stream()
                        .map(ReadNotificationPort.NotificationSource::branchId)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(BranchRef::id, Function.identity()));
        Map<Long, MemberRef> members = memberDirectory.findRefsByIds(sources.stream()
                        .map(ReadNotificationPort.NotificationSource::memberId)
                        .filter(java.util.Objects::nonNull)
                        .collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(MemberRef::id, Function.identity()));
        return sources.stream().map(source -> {
            BranchRef branch = require(branches, source.branchId(), "branch");
            MemberRef member = source.memberId() == null
                    ? null
                    : require(members, source.memberId(), "member");
            return new NotificationDetail(
                    source.code(),
                    branch.code(),
                    branch.name(),
                    member == null ? null : member.code(),
                    member == null ? null : member.fullName(),
                    source.channel(),
                    source.templateCode(),
                    parse(source.payload()),
                    source.status(),
                    source.scheduledAt(),
                    source.sentAt(),
                    source.failedAt(),
                    source.retryCount(),
                    source.lastError(),
                    source.createdAt(),
                    source.updatedAt()
            );
        }).toList();
    }

    private JsonNode parse(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "Stored notification payload is not valid JSON",
                    exception
            );
        }
    }

    private static <T> T require(Map<Long, T> values, long id, String type) {
        T value = values.get(id);
        if (value == null) {
            throw DomainException.conflict(
                    "Notification " + type + " reference no longer exists: " + id
            );
        }
        return value;
    }
}
