package com.ilink.bravialink;

import java.util.Objects;

final class TvDevice {
    final String id, name, address, protocol, detail;
    TvDevice(String id, String name, String address, String protocol, String detail) {
        this.id = id == null ? name + address : id;
        this.name = name == null || name.trim().isEmpty() ? "Устройство в сети" : name.trim();
        this.address = address == null ? "" : address;
        this.protocol = protocol == null ? "Сеть" : protocol;
        this.detail = detail == null ? "" : detail;
    }
    @Override public boolean equals(Object other) {
        return other instanceof TvDevice && Objects.equals(id, ((TvDevice) other).id);
    }
    @Override public int hashCode() { return Objects.hash(id); }
}
