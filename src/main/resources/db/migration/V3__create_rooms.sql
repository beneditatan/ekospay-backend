CREATE TABLE rooms (
    id UUID PRIMARY KEY,
    property_id UUID NOT NULL REFERENCES properties (id),
    room_number TEXT NOT NULL,
    floor TEXT,
    base_monthly_rate BIGINT NOT NULL,
    description TEXT,
    status TEXT NOT NULL DEFAULT 'VACANT',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT rooms_property_room_number_unique UNIQUE (property_id, room_number),
    CONSTRAINT rooms_room_number_not_blank CHECK (BTRIM(room_number) <> ''),
    CONSTRAINT rooms_base_monthly_rate_positive CHECK (base_monthly_rate > 0),
    CONSTRAINT rooms_status_valid CHECK (status IN ('VACANT', 'OCCUPIED', 'UNAVAILABLE'))
);
