package com.coworkhub.business.service;

import java.util.List;

import com.coworkhub.business.dto.AvailabilityRequest;
import com.coworkhub.business.dto.RoomResponse;

/**
 * Búsqueda de salas libres (RF-03).
 */
public interface AvailabilityService {

    List<RoomResponse> findAvailableRooms(AvailabilityRequest request);
}
