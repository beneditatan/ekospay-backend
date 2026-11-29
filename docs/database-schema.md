# eKosPay Database Schema

![eKosPay database schema](database-schema.svg)

## Owner onboarding

```mermaid
erDiagram
    OWNERS ||--o{ PROPERTIES : owns
    PROPERTIES ||--o{ ROOMS : contains

    OWNERS {
        uuid id PK
        text first_name
        text last_name "optional"
        text email "case-insensitive unique"
        text phone_number
        timestamptz created_at
    }

    PROPERTIES {
        uuid id PK
        uuid owner_id FK
        text name
        text property_type "default BOARDING_HOUSE"
        text street_address
        text province
        text city_or_regency
        text district
        text village_or_subdistrict
        text postal_code
        text phone_number "optional"
        text time_zone "default Asia/Jakarta"
        text currency "default IDR"
        timestamptz created_at
    }

    ROOMS {
        uuid id PK
        uuid property_id FK
        text label
        text floor "optional"
        bigint base_monthly_rate "positive whole rupiah"
        text description "optional"
        text status "default VACANT"
        timestamptz created_at
    }
```

Both foreign keys are required. Room labels are unique per property. Whether label matching ignores case is still open. Store owner phone numbers in international format.

Derive onboarding status from saved records. An owner with no property has status `PROPERTY_REQUIRED`. An owner with properties but no rooms has status `ROOM_REQUIRED`. An owner with at least one room has status `COMPLETE`.

## Planned account and tenant model

```mermaid
erDiagram
    USERS ||--o{ USER_IDENTITIES : authenticates_via
    USERS |o--o| OWNERS : links_to
    USERS |o--o| TENANTS : links_to
    TENANTS ||--o{ LEASES : holds
    ROOMS ||--o{ LEASES : has

    USERS {
        uuid id PK
    }

    USER_IDENTITIES {
        text issuer PK
        text subject PK
        uuid user_id FK
        timestamptz created_at
    }

    OWNERS {
        uuid id PK
        uuid user_id FK,UK "optional"
    }

    TENANTS {
        uuid id PK
        uuid user_id FK,UK "optional"
    }

    LEASES {
        uuid id PK
        uuid room_id FK
        uuid primary_tenant_id FK
    }
```

A user can link to both an owner profile and a tenant profile. Profiles can exist before an account is linked. The composite key `(issuer, subject)` maps each verified external identity to one internal user. The lease relationship shown is for the primary tenant. Tenant and lease fields will be designed when that work starts.

Start implementation with `owners` for [FR-001](initial-requirements.md). Add the remaining tables as their features are implemented.
