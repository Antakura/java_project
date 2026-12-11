package com.delivery.model;

public class Client extends AbstractEntity {
    private final long idUser;
    private String phone;
    private String defaultAddress;

    public Client(long idUser, String phone, String defaultAddress) {
        if (idUser <= 0) {
            throw new IllegalArgumentException("Client must reference an existing user");
        }
        this.idUser = idUser;
        this.phone = normalizePhone(phone);
        this.defaultAddress = normalizeAddress(defaultAddress);
    }

    public void updatePhone(String phone) {
        this.phone = normalizePhone(phone);
    }

    public void updateDefaultAddress(String address) {
        this.defaultAddress = normalizeAddress(address);
    }

    private static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Client phone must not be blank");
        }
        return phone.trim();
    }

    private static String normalizeAddress(String address) {
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Client default address must not be blank");
        }
        return address.trim();
    }

    public long getIdUser() {
        return idUser;
    }

    public String getPhone() {
        return phone;
    }

    public String getDefaultAddress() {
        return defaultAddress;
    }

    @Override
    public String toString() {
        return "Client[id=" + id + ", user=" + idUser + ", phone=" + phone + "]";
    }
}
