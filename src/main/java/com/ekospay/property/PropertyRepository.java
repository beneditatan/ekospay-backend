package com.ekospay.property;

import java.sql.Types;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class PropertyRepository {
    private final JdbcClient jdbcClient;

    PropertyRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    Optional<RegisteredProperty> insert(UUID id, UUID ownerId, PropertyRegistrationRequest request) {
        return jdbcClient.sql("""
                INSERT INTO properties (id, owner_id, name, address, province, city, postal_code, phone_number)
                SELECT :id, id, :name, :address, :province, :city, :postalCode, :phoneNumber
                FROM owners WHERE id = :ownerId
                RETURNING id, owner_id, name, address, province, city, postal_code, phone_number,
                          property_type, time_zone, currency
                """)
                .param("id", id)
                .param("ownerId", ownerId)
                .param("name", request.name())
                .param("address", request.address())
                .param("province", request.province())
                .param("city", request.city())
                .param("postalCode", request.postalCode())
                .param("phoneNumber", request.phoneNumber(), Types.VARCHAR)
                .query(RegisteredProperty.class)
                .optional();
    }
}
