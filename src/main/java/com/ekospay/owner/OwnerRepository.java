package com.ekospay.owner;

import java.sql.Types;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class OwnerRepository {
    private final JdbcClient jdbcClient;

    OwnerRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    boolean insert(OwnerProfile owner) {
        return jdbcClient.sql("""
                INSERT INTO owners (id, first_name, last_name, email, phone_number)
                VALUES (:id, :firstName, :lastName, :email, :phoneNumber)
                ON CONFLICT (LOWER(email)) DO NOTHING
                """)
                .param("id", owner.id())
                .param("firstName", owner.firstName())
                .param("lastName", owner.lastName(), Types.VARCHAR)
                .param("email", owner.email())
                .param("phoneNumber", owner.phoneNumber())
                .update() == 1;
    }
}
