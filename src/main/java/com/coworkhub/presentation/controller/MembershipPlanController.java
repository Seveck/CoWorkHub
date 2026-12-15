package com.coworkhub.presentation.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.coworkhub.business.dto.MembershipPlanRequest;
import com.coworkhub.business.dto.MembershipPlanResponse;
import com.coworkhub.business.service.MembershipPlanService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/planes")
public class MembershipPlanController {

    private final MembershipPlanService planService;

    public MembershipPlanController(MembershipPlanService planService) {
        this.planService = planService;
    }

    @GetMapping
    public List<MembershipPlanResponse> findAll() {
        return planService.findAll();
    }

    @GetMapping("/{id}")
    public MembershipPlanResponse findById(@PathVariable Long id) {
        return planService.findById(id);
    }

    @PostMapping
    public ResponseEntity<MembershipPlanResponse> create(@Valid @RequestBody MembershipPlanRequest request) {
        MembershipPlanResponse created = planService.create(request);
        return ResponseEntity.created(URI.create("/api/planes/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public MembershipPlanResponse update(@PathVariable Long id, @Valid @RequestBody MembershipPlanRequest request) {
        return planService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        planService.delete(id);
        return ResponseEntity.ok().build();
    }
}
