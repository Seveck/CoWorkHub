package com.coworkhub.business.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.coworkhub.business.dto.BookingFilter;
import com.coworkhub.business.dto.BookingRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.BookingServiceRequest;
import com.coworkhub.business.dto.CancellationResponse;
import com.coworkhub.business.exception.BusinessRule;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.InvalidRequestException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.BookingMapper;
import com.coworkhub.business.rules.BookingCostCalculator;
import com.coworkhub.business.rules.BookingRulesValidator;
import com.coworkhub.business.rules.BookingRulesValidator.CancellationPolicy;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingItem;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.RoomRepository;

@Service
@Transactional(readOnly = true)
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final MemberRepository memberRepository;
    private final AdditionalServiceRepository serviceRepository;
    private final BookingRulesValidator rules;
    private final BookingCostCalculator costCalculator;

    public BookingServiceImpl(BookingRepository bookingRepository,
                              RoomRepository roomRepository,
                              MemberRepository memberRepository,
                              AdditionalServiceRepository serviceRepository,
                              BookingRulesValidator rules,
                              BookingCostCalculator costCalculator) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.memberRepository = memberRepository;
        this.serviceRepository = serviceRepository;
        this.rules = rules;
        this.costCalculator = costCalculator;
    }

    /**
     * Crea la reserva. Para que dos solicitudes simultáneas no reserven el mismo horario (RN-01):
     * <ol>
     *   <li>Se bloquea la fila de la sala con SELECT ... FOR UPDATE antes de buscar cruces:
     *       la segunda solicitud espera a que la primera termine.</li>
     *   <li>La transacción usa READ COMMITTED: cuando la segunda continúa, la búsqueda de cruces
     *       ve la reserva que la primera acaba de confirmar (con REPEATABLE READ, el valor por defecto
     *       de MySQL, podría seguir viendo una foto vieja de la tabla).</li>
     * </ol>
     */
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponse create(BookingRequest request) {
        if (request.miembroId() == null) {
            throw new InvalidRequestException("El miembro es obligatorio");
        }
        LocalDateTime start = request.inicio();
        LocalDateTime end = request.fin();
        rules.validateDuration(start, end);

        // Siempre en el mismo orden (sala y después miembro) para evitar bloqueos cruzados.
        Room room = roomRepository.findByIdForUpdate(request.salaId())
                .orElseThrow(() -> new ResourceNotFoundException("La sala", request.salaId()));
        Member member = memberRepository.findByIdForUpdate(request.miembroId())
                .orElseThrow(() -> new ResourceNotFoundException("El miembro", request.miembroId()));

        rules.validateMemberActive(member);
        rules.validateSchedule(start, end, room.getLocation());
        rules.validateRoom(room, request.asistentes());

        LocalDateTime now = rules.now();
        long activeFuture = bookingRepository.countByMemberIdAndStatusInAndStartTimeAfter(
                member.getId(), BookingStatus.ACTIVE, now);
        rules.validateActiveBookingsLimit(member, activeFuture);

        if (bookingRepository.existsOverlap(room.getId(), start, end, BookingStatus.ACTIVE)) {
            throw new BusinessRuleException(BusinessRule.RN_01, "La sala ya está reservada en ese horario");
        }

        Booking booking = new Booking(room, member, start, end, request.asistentes(), now);
        groupByService(request).forEach((serviceId, quantity) ->
                booking.addItem(new BookingItem(getService(serviceId), quantity)));
        costCalculator.applyCosts(booking, usedHoursInMonth(member, start));

        return BookingMapper.toResponse(bookingRepository.save(booking));
    }

    @Override
    public BookingResponse findById(Long id) {
        return BookingMapper.toResponse(getBooking(id));
    }

    @Override
    public List<BookingResponse> findAll(BookingFilter filter) {
        List<Booking> bookings;
        if (filter.byMember()) {
            bookings = bookingRepository.findByMemberIdOrderByStartTimeDesc(filter.miembroId());
        } else if (filter.byRoomAndDate()) {
            LocalDateTime from = filter.fecha().atStartOfDay();
            bookings = bookingRepository.findByRoomIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
                    filter.salaId(), from, from.plusDays(1));
        } else if (filter.byStatus()) {
            bookings = bookingRepository.findByStatusOrderByStartTimeAsc(filter.estado());
        } else {
            throw new InvalidRequestException("Use un solo filtro: miembroId, salaId y fecha, o estado");
        }
        return bookings.stream().map(BookingMapper::toResponse).toList();
    }

    /**
     * Si el servicio ya está en la reserva se suma la cantidad y se conserva el precio
     * con el que se agregó la primera vez.
     */
    @Override
    @Transactional
    public BookingResponse addService(Long bookingId, BookingServiceRequest request) {
        Booking booking = getBooking(bookingId);
        requirePending(booking);
        AdditionalService service = getService(request.servicioId());
        booking.findItemByServiceId(service.getId()).ifPresentOrElse(
                item -> item.setQuantity(item.getQuantity() + request.cantidad()),
                () -> booking.addItem(new BookingItem(service, request.cantidad())));
        costCalculator.recalculateServices(booking);
        return BookingMapper.toResponse(bookingRepository.saveAndFlush(booking));
    }

    @Override
    @Transactional
    public BookingResponse removeService(Long bookingId, Long serviceId) {
        Booking booking = getBooking(bookingId);
        requirePending(booking);
        BookingItem item = booking.findItemByServiceId(serviceId)
                .orElseThrow(() -> new ResourceNotFoundException("El servicio adicional de la reserva", serviceId));
        booking.removeItem(item);
        costCalculator.recalculateServices(booking);
        return BookingMapper.toResponse(booking);
    }

    @Override
    public boolean isOwnedBy(Long bookingId, Long memberId) {
        return memberId != null && bookingRepository.existsByIdAndMemberId(bookingId, memberId);
    }

    @Override
    @Transactional
    public BookingResponse confirm(Long id) {
        Booking booking = lockBooking(id);
        rules.validateTransition(booking, BookingStatus.CONFIRMED);
        booking.setStatus(BookingStatus.CONFIRMED);
        return BookingMapper.toResponse(booking);
    }

    @Override
    @Transactional
    public BookingResponse complete(Long id) {
        Booking booking = lockBooking(id);
        rules.validateTransition(booking, BookingStatus.COMPLETED);
        booking.setStatus(BookingStatus.COMPLETED);
        return BookingMapper.toResponse(booking);
    }

    @Override
    @Transactional
    public CancellationResponse cancel(Long id) {
        Booking booking = lockBooking(id);
        rules.validateTransition(booking, BookingStatus.CANCELLED);
        CancellationPolicy policy = rules.cancellationPolicy(booking);

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationFee(policy.fee());
        booking.setHoursReturned(policy.returnHours());

        String detail = policy.returnHours()
                ? "Cancelada con 24 h o más de anticipación: sin cargo y las horas vuelven al plan"
                : "Cancelada con menos de 24 h de anticipación: se cobra el 50 % del costo de la sala";
        return new CancellationResponse(booking.getId(), booking.getStatus(), policy.fee(), policy.returnHours(), detail);
    }

    private Booking lockBooking(Long id) {
        return bookingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("La reserva", id));
    }

    /** RN-10: los servicios de una reserva solo se cambian mientras está PENDING. */
    private static void requirePending(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException(BusinessRule.RN_10,
                    "Los servicios solo se pueden cambiar mientras la reserva está PENDING (estado actual: "
                            + booking.getStatus() + ")");
        }
    }

    private Booking getBooking(Long id) {
        return bookingRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("La reserva", id));
    }

    /** Si el mismo servicio viene repetido en la solicitud, se suman sus cantidades. */
    private static Map<Long, Integer> groupByService(BookingRequest request) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (BookingServiceRequest item : request.serviciosOrEmpty()) {
            quantities.merge(item.servicioId(), item.cantidad(), Integer::sum);
        }
        return quantities;
    }

    /** Horas del plan que el miembro ya usó en el mes en que cae la reserva. */
    private BigDecimal usedHoursInMonth(Member member, LocalDateTime start) {
        YearMonth month = YearMonth.from(start);
        List<Booking> bookingsInMonth = bookingRepository.findByMemberIdAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                member.getId(), month.atDay(1).atStartOfDay(), month.plusMonths(1).atDay(1).atStartOfDay());
        return costCalculator.usedHours(bookingsInMonth);
    }

    private AdditionalService getService(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("El servicio adicional", id));
    }
}
