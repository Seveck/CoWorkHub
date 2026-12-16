package com.coworkhub.business.service.impl;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.coworkhub.business.dto.ConsumptionResponse;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.rules.BookingCostCalculator;
import com.coworkhub.business.service.ConsumptionService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;

@Service
@Transactional(readOnly = true)
public class ConsumptionServiceImpl implements ConsumptionService {

    private final MemberRepository memberRepository;
    private final BookingRepository bookingRepository;
    private final BookingCostCalculator costCalculator;
    private final Clock clock;

    public ConsumptionServiceImpl(MemberRepository memberRepository,
                                  BookingRepository bookingRepository,
                                  BookingCostCalculator costCalculator,
                                  Clock clock) {
        this.memberRepository = memberRepository;
        this.bookingRepository = bookingRepository;
        this.costCalculator = costCalculator;
        this.clock = clock;
    }

    /**
     * Cuentan como usadas las horas de todas las reservas del mes, salvo las canceladas
     * con 24 h o más de anticipación, cuyas horas se devolvieron (RN-08).
     */
    @Override
    public ConsumptionResponse monthlyConsumption(Long memberId, YearMonth month) {
        Member member = memberRepository.findWithDetailsById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("El miembro", memberId));
        YearMonth targetMonth = Optional.ofNullable(month).orElseGet(() -> YearMonth.now(clock));

        List<Booking> bookings = bookingRepository.findByMemberIdAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                member.getId(), targetMonth.atDay(1).atStartOfDay(), targetMonth.plusMonths(1).atDay(1).atStartOfDay());

        BigDecimal included = BigDecimal.valueOf(member.getPlan().getIncludedHoursPerMonth()).setScale(2);
        BigDecimal used = costCalculator.usedHours(bookings).setScale(2);
        BigDecimal remaining = included.subtract(used).max(BigDecimal.ZERO).setScale(2);
        BigDecimal overage = used.subtract(included).max(BigDecimal.ZERO).setScale(2);

        return new ConsumptionResponse(member.getId(), targetMonth.toString(), member.getPlan().getName(),
                included, used, remaining, overage);
    }
}
