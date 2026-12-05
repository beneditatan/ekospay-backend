package com.ekospay.room;

import java.sql.Types;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class RoomRepository {
    private final JdbcClient jdbcClient;

    RoomRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    Optional<RegisteredRoom> insert(UUID id, UUID propertyId, RoomRegistrationRequest request) {
        return jdbcClient.sql("""
                INSERT INTO rooms (id, property_id, room_number, floor, base_monthly_rate, description)
                SELECT :id, id, :roomNumber, :floor, :rate, :description
                FROM properties WHERE id = :propertyId
                ON CONFLICT ON CONSTRAINT rooms_property_room_number_unique DO NOTHING
                RETURNING id, property_id, room_number, floor, base_monthly_rate, description, status
                """)
                .param("id", id)
                .param("propertyId", propertyId)
                .param("roomNumber", request.roomNumber().strip())
                .param("floor", request.floor(), Types.VARCHAR)
                .param("rate", request.baseMonthlyRate().longValueExact())
                .param("description", request.description(), Types.VARCHAR)
                .query(RegisteredRoom.class)
                .optional();
    }

    boolean propertyExists(UUID propertyId) {
        return jdbcClient.sql("SELECT EXISTS (SELECT 1 FROM properties WHERE id = :propertyId)")
                .param("propertyId", propertyId)
                .query(Boolean.class)
                .single();
    }
}
