package com.maintenance.tenant.repository;

import java.util.UUID;

public interface ScaraApartmentCount {
    UUID getScaraId();

    long getApartmentCount();
}
