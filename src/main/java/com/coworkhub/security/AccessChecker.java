package com.coworkhub.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.coworkhub.business.service.BookingService;

/**
 * Reglas de "dueño del recurso" que usan las expresiones de {@code @PreAuthorize}
 * (por ejemplo {@code @access.isSelf(authentication, #id)}). Solo se evalúan para el rol MEMBER:
 * ADMIN y RECEPTIONIST pasan por la comprobación de rol.
 */
@Component("access")
public class AccessChecker {

    private final BookingService bookingService;

    public AccessChecker(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /** El miembro autenticado es el miembro pedido. */
    public boolean isSelf(Authentication authentication, Long memberId) {
        Long own = memberIdOf(authentication);
        return own != null && own.equals(memberId);
    }

    /** El miembro reserva a su nombre: sin miembroId (se toma el suyo) o con el suyo. */
    public boolean canBookFor(Authentication authentication, Long memberId) {
        return memberIdOf(authentication) != null && (memberId == null || isSelf(authentication, memberId));
    }

    /** La reserva es del miembro autenticado. */
    public boolean ownsBooking(Authentication authentication, Long bookingId) {
        return bookingService.isOwnedBy(bookingId, memberIdOf(authentication));
    }

    private static Long memberIdOf(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user.memberId();
        }
        return null;
    }
}
