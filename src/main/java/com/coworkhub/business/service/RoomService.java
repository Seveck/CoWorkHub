package com.coworkhub.business.service;

import java.util.List;

import com.coworkhub.business.dto.RoomRequest;
import com.coworkhub.business.dto.RoomResponse;

public interface RoomService extends CrudService<RoomRequest, RoomResponse> {

    /** Lista las salas; si locationId no es nulo, solo las de esa sede. */
    List<RoomResponse> findAll(Long locationId);
}
