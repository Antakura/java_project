package com.delivery.web;

import com.delivery.model.Courier;
import com.delivery.model.District;
import com.delivery.repository.DistrictRepository;
import com.delivery.service.CourierService;
import com.delivery.web.dto.CourierProfileDto;
import com.delivery.web.dto.SetDistrictRequest;
import io.javalin.http.Context;

import static com.delivery.web.Contexts.currentUserId;

/**
 * Courier endpoints: district choice and shift open/close for the courier page.
 * The acting courier is always the authenticated session user, so paths use a
 * fixed "/me" segment — no {userId} to tamper with.
 */
public class CourierController {

    private final CourierService courierService;
    private final DistrictRepository districtRepository;

    public CourierController(CourierService courierService, DistrictRepository districtRepository) {
        this.courierService = courierService;
        this.districtRepository = districtRepository;
    }

    /** GET /api/couriers/me — the session user's courier profile. */
    public void getProfile(Context ctx) {
        ctx.json(toDto(courierService.getProfile(currentUserId(ctx))));
    }

    /** PUT /api/couriers/me/district — choose the work district (off-shift only). */
    public void setDistrict(Context ctx) {
        SetDistrictRequest request = ctx.bodyAsClass(SetDistrictRequest.class);
        ctx.json(toDto(courierService.changeDistrict(currentUserId(ctx), request.districtId())));
    }

    /** POST /api/couriers/me/shift/start — open a shift. */
    public void startShift(Context ctx) {
        ctx.json(toDto(courierService.startShift(currentUserId(ctx))));
    }

    /** POST /api/couriers/me/shift/end — close the shift. */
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