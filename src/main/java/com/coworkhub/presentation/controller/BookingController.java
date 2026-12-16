package com.coworkhub.presentation.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.coworkhub.business.dto.BookingFilter;
import com.coworkhub.business.dto.BookingRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.BookingServiceRequest;
import com.coworkhub.business.dto.CancellationResponse;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.persistence.entity.BookingStatus;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/reservas")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingRequest request) {
        BookingResponse created = bookingService.create(request);
        return ResponseEntity.created(URI.create("/api/reservas/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public BookingResponse findById(@PathVariable Long id) {
        return bookingService.findById(id);
    }

    /**
     * Lista con un solo filtro: ?miembroId= · ?salaId=&fecha= · ?estado=
     */
    @GetMapping
    public List<BookingResponse> findAll(
            @RequestParam(required = false) Long miembroId,
            @RequestParam(required = false) Long salaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) BookingStatus estado) {
        return bookingService.findAll(new BookingFilter(miembroId, salaId, fecha, estado));
    }

    @PostMapping("/{id}/confirmar")
    public BookingResponse confirm(@PathVariable Long id) {
        return bookingService.confirm(id);
    }

    @PostMapping("/{id}/completar")
    public BookingResponse complete(@PathVariable Long id) {
        return bookingService.complete(id);
    }

    @PostMapping("/{id}/cancelar")
    public CancellationResponse cancel(@PathVariable Long id) {
        return bookingService.cancel(id);
    }

    @PostMapping("/{id}/servicios")
    public BookingResponse addService(@PathVariable Long id, @Valid @RequestBody BookingServiceRequest request) {
        return bookingService.addService(id, request);
    }

    @DeleteMapping("/{id}/servicios/{servicioId}")
    public BookingResponse removeService(@PathVariable Long id, @PathVariable Long servicioId) {
        return bookingService.removeService(id, servicioId);
    }
}
