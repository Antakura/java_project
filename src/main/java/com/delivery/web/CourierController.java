package com.delivery.web;

import com.delivery.model.Courier;
import com.delivery.model.District;
import com.delivery.repository.DistrictRepository;
import com.delivery.service.CourierService;
import com.delivery.web.dto.CourierProfileDto;
import com.delivery.web.dto.SetDistrictRequest;
import io.javalin.http.Context;

import static com.delivery.web.Contexts.currentUserId;

public class CourierController {

    private final CourierService courierService;
    private final DistrictRepository districtRepository;

    public CourierController(CourierService courierService, DistrictRepository districtRepository) {
        this.courierService = courierService;
        this.districtRepository = districtRepository;
    }

    public void getProfile(Context ctx) {
        ctx.json(toDto(courierService.getProfile(currentUserId(ctx))));
    }

    public void setDistrict(Context ctx) {
        SetDistrictRequest request = ctx.bodyAsClass(SetDistrictRequest.class);
        ctx.json(toDto(courierService.changeDistrict(currentUserId(ctx), request.districtId())));
    }

    public void startShift(Context ctx) {
        ctx.json(toDto(courierService.startShift(currentUserId(ctx))));
    }

    public void endShift(Context ctx) {
        ctx.json(toDto(courierService.endShift(currentUserId(ctx))));
    }

    private CourierProfileDto toDto(Courier courier) {
        String districtName = null;
        if (courier.getCurrentDistrictId() != null) {
            districtName = districtRepository.findById(courier.getCurrentDistrictId())
                    .map(District::getName)
                    .orElse("?");
        }
        return new CourierProfileDto(courier.getIdUser(), courier.getId(),
                courier.getCurrentDistrictId(), districtName, courier.isOnShift());
    }
}
