package com.ekospay.property;

import java.sql.Types;
import java.util.List;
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

    List<RegisteredProperty> findByOwnerId(UUID ownerId) {
        return jdbcClient.sql("""
                SELECT id, owner_id, name, address, province, city, postal_code, phone_number,
                       property_type, time_zone, currency
                FROM properties WHERE owner_id = :ownerId
                ORDER BY name, id
                """)
                .param("ownerId", ownerId)
                .query(RegisteredProperty.class)
                .list();
    }

    Optional<RegisteredProperty> findById(UUID propertyId) {
        return jdbcClient.sql("""
                SELECT id, owner_id, name, address, province, city, postal_code, phone_number,
                       property_type, time_zone, currency
                FROM properties WHERE id = :propertyId
                """)
                .param("propertyId", propertyId)
                .query(RegisteredProperty.class)
                .optional();
    }

    boolean ownerExists(UUID ownerId) {
        return jdbcClient.sql("SELECT EXISTS (SELECT 1 FROM owners WHERE id = :ownerId)")
                .param("ownerId", ownerId)
                .query(Boolean.class)
                .single();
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
