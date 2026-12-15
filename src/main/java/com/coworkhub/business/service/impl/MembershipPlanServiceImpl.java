package com.coworkhub.business.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.coworkhub.business.dto.MembershipPlanRequest;
import com.coworkhub.business.dto.MembershipPlanResponse;
import com.coworkhub.business.exception.DuplicateResourceException;
import com.coworkhub.business.exception.ResourceInUseException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.CatalogMapper;
import com.coworkhub.business.service.MembershipPlanService;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;

@Service
@Transactional(readOnly = true)
public class MembershipPlanServiceImpl implements MembershipPlanService {

    private final MembershipPlanRepository planRepository;
    private final MemberRepository memberRepository;

    public MembershipPlanServiceImpl(MembershipPlanRepository planRepository, MemberRepository memberRepository) {
        this.planRepository = planRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    public List<MembershipPlanResponse> findAll() {
        return planRepository.findAllByOrderByNameAsc().stream()
                .map(CatalogMapper::toResponse)
                .toList();
    }

    @Override
    public MembershipPlanResponse findById(Long id) {
        return CatalogMapper.toResponse(getPlan(id));
    }

    @Override
    @Transactional
    public MembershipPlanResponse create(MembershipPlanRequest request) {
        String name = request.nombre().trim();
        if (planRepository.existsByNameIgnoreCase(name)) {
            throw duplicated(name);
        }
        MembershipPlan plan = new MembershipPlan(name, request.horasIncluidasMes(),
                request.descuentoExcedente(), request.maxReservasActivas());
        return CatalogMapper.toResponse(planRepository.save(plan));
    }

    @Override
    @Transactional
    public MembershipPlanResponse update(Long id, MembershipPlanRequest request) {
        MembershipPlan plan = getPlan(id);
        String name = request.nombre().trim();
        if (planRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw duplicated(name);
        }
        plan.setName(name);
        plan.setIncludedHoursPerMonth(request.horasIncluidasMes());
        plan.setOverageDiscount(request.descuentoExcedente());
        plan.setMaxActiveBookings(request.maxReservasActivas());
        return CatalogMapper.toResponse(plan);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        MembershipPlan plan = getPlan(id);
        if (memberRepository.existsByPlanId(id)) {
            throw new ResourceInUseException("No se puede eliminar el plan '" + plan.getName() + "' porque tiene miembros");
        }
        planRepository.delete(plan);
    }

    private MembershipPlan getPlan(Long id) {
        return planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("El plan", id));
    }

    private static DuplicateResourceException duplicated(String name) {
        return new DuplicateResourceException("Ya existe un plan llamado '" + name + "'");
    }
}
