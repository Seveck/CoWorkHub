package com.coworkhub.business.service.impl;

import java.util.List;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.coworkhub.business.dto.MemberCreateRequest;
import com.coworkhub.business.dto.MemberResponse;
import com.coworkhub.business.dto.MemberUpdateRequest;
import com.coworkhub.business.exception.DuplicateResourceException;
import com.coworkhub.business.exception.ResourceInUseException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.MemberMapper;
import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.Role;
import com.coworkhub.persistence.entity.UserAccount;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import com.coworkhub.persistence.repository.UserAccountRepository;

@Service
@Transactional(readOnly = true)
public class MemberServiceImpl implements MemberService {

    private final MemberRepository memberRepository;
    private final MembershipPlanRepository planRepository;
    private final UserAccountRepository userAccountRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberServiceImpl(MemberRepository memberRepository,
                             MembershipPlanRepository planRepository,
                             UserAccountRepository userAccountRepository,
                             BookingRepository bookingRepository,
                             PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.planRepository = planRepository;
        this.userAccountRepository = userAccountRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public List<MemberResponse> findAll(String name, MemberStatus status) {
        Optional<String> nameFilter = Optional.ofNullable(name).map(String::trim).filter(n -> !n.isEmpty());
        List<Member> members;
        if (nameFilter.isPresent() && status != null) {
            members = memberRepository.findByFullNameContainingIgnoreCaseAndStatusOrderByFullNameAsc(nameFilter.get(), status);
        } else if (nameFilter.isPresent()) {
            members = memberRepository.findByFullNameContainingIgnoreCaseOrderByFullNameAsc(nameFilter.get());
        } else if (status != null) {
            members = memberRepository.findByStatusOrderByFullNameAsc(status);
        } else {
            members = memberRepository.findAllByOrderByFullNameAsc();
        }
        return members.stream().map(MemberMapper::toResponse).toList();
    }

    @Override
    public MemberResponse findById(Long id) {
        return MemberMapper.toResponse(getMember(id));
    }

    @Override
    @Transactional
    public MemberResponse create(MemberCreateRequest request) {
        String document = request.documento().trim();
        String email = request.email().trim().toLowerCase();
        String username = request.usuario().trim();

        if (memberRepository.existsByDocumentNumber(document)) {
            throw new DuplicateResourceException("Ya existe un miembro con el documento " + document);
        }
        if (memberRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Ya existe un miembro con el email " + email);
        }
        if (userAccountRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("El usuario '" + username + "' ya está en uso");
        }

        Member member = new Member(document, request.nombreCompleto().trim(), email, getPlan(request.planId()));
        member.assignUserAccount(new UserAccount(username, passwordEncoder.encode(request.contrasena()), Role.MEMBER));
        return MemberMapper.toResponse(memberRepository.save(member));
    }

    @Override
    @Transactional
    public MemberResponse update(Long id, MemberUpdateRequest request) {
        Member member = getMember(id);
        String email = request.email().trim().toLowerCase();
        if (memberRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new DuplicateResourceException("Ya existe un miembro con el email " + email);
        }
        member.setFullName(request.nombreCompleto().trim());
        member.setEmail(email);
        member.setPlan(getPlan(request.planId()));
        return MemberMapper.toResponse(member);
    }

    /** Un miembro suspendido sigue existiendo, pero no puede reservar (RN-05). */
    @Override
    @Transactional
    public MemberResponse suspend(Long id) {
        Member member = getMember(id);
        member.setStatus(MemberStatus.SUSPENDED);
        return MemberMapper.toResponse(member);
    }

    @Override
    @Transactional
    public MemberResponse activate(Long id) {
        Member member = getMember(id);
        member.setStatus(MemberStatus.ACTIVE);
        return MemberMapper.toResponse(member);
    }

    /** Elimina el miembro y, en cascada, su cuenta. No se elimina si tiene reservas (RN-12). */
    @Override
    @Transactional
    public void delete(Long id) {
        Member member = getMember(id);
        if (bookingRepository.existsByMemberId(id)) {
            throw new ResourceInUseException("No se puede eliminar a " + member.getFullName() + " porque tiene reservas");
        }
        memberRepository.delete(member);
    }

    private Member getMember(Long id) {
        return memberRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("El miembro", id));
    }

    private MembershipPlan getPlan(Long id) {
        return planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("El plan", id));
    }
}
