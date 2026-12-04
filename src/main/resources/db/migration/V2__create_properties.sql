CREATE TABLE properties (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES owners (id),
    name TEXT NOT NULL,
    property_type TEXT NOT NULL DEFAULT 'BOARDING_HOUSE',
    address TEXT NOT NULL,
    province TEXT NOT NULL,
    city TEXT NOT NULL,
    postal_code TEXT NOT NULL,
    phone_number TEXT,
    time_zone TEXT NOT NULL DEFAULT 'Asia/Jakarta',
    currency TEXT NOT NULL DEFAULT 'IDR',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX properties_owner_id_idx ON properties (owner_id);
