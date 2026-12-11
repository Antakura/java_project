package com.delivery.model;

public class Courier extends AbstractEntity {
    private final long idUser;
    private Long currentDistrictId;
    private boolean onShift;

    public Courier(long idUser) {
        if (idUser <= 0) {
            throw new IllegalArgumentException("Courier must reference an existing user");
        }
        this.idUser = idUser;
        this.currentDistrictId = null;
        this.onShift = false;
    }

    public static Courier rehydrate(long id, long idUser, Long currentDistrictId, boolean onShift) {
        Courier courier = new Courier(idUser);
        courier.id = id;
        courier.currentDistrictId = currentDistrictId;
        courier.onShift = onShift;
        return courier;
    }

    public void changeDistrict(long districtId) {
        if (districtId <= 0) {
            throw new IllegalArgumentException("Invalid district id: " + districtId);
        }
        if (onShift) {
            throw new IllegalStateException(
                    "Cannot change the work district while on shift. End the shift first.");
        }
        this.currentDistrictId = districtId;
    }

    public void startShift() {
        if (onShift) {
            throw new IllegalStateException("Courier is already on shift");
        }
        if (currentDistrictId == null) {
            throw new IllegalStateException(
                    "Cannot start a shift without a chosen work district");
        }
        this.onShift = true;
    }

    public void endShift() {
        if (!onShift) {
            throw new IllegalStateException("Courier is not on shift");
        }
        this.onShift = false;
    }

    public long getIdUser() {
        return idUser;
    }

    public Long getCurrentDistrictId() {
        return currentDistrictId;
    }

    public boolean isOnShift() {
        return onShift;
    }

    @Override
    public String toString() {
        return "Courier[id=" + id + ", user=" + idUser
                + ", district=" + currentDistrictId + ", onShift=" + onShift + "]";
    }
}
