package com.coworkhub.business.mapper;

import java.util.Optional;

import com.coworkhub.business.dto.MemberResponse;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.UserAccount;

public final class MemberMapper {

    private MemberMapper() {
    }

    public static MemberResponse toResponse(Member member) {
        String username = Optional.ofNullable(member.getUserAccount())
                .map(UserAccount::getUsername)
                .orElse(null);
        return new MemberResponse(
                member.getId(),
                member.getDocumentNumber(),
                member.getFullName(),
                member.getEmail(),
                member.getStatus(),
                member.getPlan().getId(),
                member.getPlan().getName(),
                username);
    }
}
