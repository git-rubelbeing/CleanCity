-- CleanCity initial schema proposal (SQLite)
-- Amounts are integer poisha. IDs are UUID strings.
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS organizations (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  name_bn TEXT,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY,
  organization_id TEXT NOT NULL REFERENCES organizations(id),
  username TEXT NOT NULL,
  display_name TEXT NOT NULL,
  role_code TEXT NOT NULL,
  is_active INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  UNIQUE(organization_id, username)
);

CREATE TABLE IF NOT EXISTS user_devices (
  id TEXT PRIMARY KEY,
  organization_id TEXT NOT NULL REFERENCES organizations(id),
  user_id TEXT REFERENCES users(id),
  device_label TEXT NOT NULL,
  last_sync_at TEXT,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS areas (
  id TEXT PRIMARY KEY,
  organization_id TEXT NOT NULL REFERENCES organizations(id),
  name TEXT NOT NULL,
  name_bn TEXT,
  area_type TEXT NOT NULL DEFAULT 'WARD'
);

CREATE TABLE IF NOT EXISTS buildings (
  id TEXT PRIMARY KEY,
  organization_id TEXT NOT NULL REFERENCES organizations(id),
  area_id TEXT REFERENCES areas(id),
  building_code TEXT NOT NULL,
  name TEXT NOT NULL,
  address TEXT,
  billing_mode TEXT NOT NULL CHECK (billing_mode IN ('BUILDING','UNIT')),
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL,
  UNIQUE(organization_id, building_code)
);

CREATE TABLE IF NOT EXISTS units (
  id TEXT PRIMARY KEY,
  building_id TEXT NOT NULL REFERENCES buildings(id),
  unit_code TEXT NOT NULL,
  floor_label TEXT,
  is_active INTEGER NOT NULL DEFAULT 1,
  UNIQUE(building_id, unit_code)
);

CREATE TABLE IF NOT EXISTS customers (
  id TEXT PRIMARY KEY,
  organization_id TEXT NOT NULL REFERENCES organizations(id),
  full_name TEXT NOT NULL,
  full_name_bn TEXT,
  mobile TEXT,
  email TEXT,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS service_accounts (
  id TEXT PRIMARY KEY,
  organization_id TEXT NOT NULL REFERENCES organizations(id),
  customer_id TEXT NOT NULL REFERENCES customers(id),
  building_id TEXT NOT NULL REFERENCES buildings(id),
  unit_id TEXT REFERENCES units(id),
  service_category TEXT NOT NULL CHECK (service_category IN ('HOUSEHOLD','COMMERCIAL','RECYCLING')),
  monthly_fee_poisha INTEGER NOT NULL DEFAULT 0 CHECK (monthly_fee_poisha >= 0),
  is_active INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS invoices (
  id TEXT PRIMARY KEY,
  organization_id TEXT NOT NULL REFERENCES organizations(id),
  service_account_id TEXT NOT NULL REFERENCES service_accounts(id),
  billing_period TEXT NOT NULL, -- YYYY-MM
  amount_poisha INTEGER NOT NULL CHECK (amount_poisha >= 0),
  paid_poisha INTEGER NOT NULL DEFAULT 0 CHECK (paid_poisha >= 0),
  status TEXT NOT NULL DEFAULT 'DUE' CHECK (status IN ('DUE','PARTIAL','PAID','VOID')),
  created_at TEXT NOT NULL,
  UNIQUE(service_account_id, billing_period)
);

CREATE TABLE IF NOT EXISTS payments (
  id TEXT PRIMARY KEY,
  organization_id TEXT NOT NULL REFERENCES organizations(id),
  service_account_id TEXT NOT NULL REFERENCES service_accounts(id),
  client_transaction_id TEXT NOT NULL,
  amount_poisha INTEGER NOT NULL CHECK (amount_poisha > 0),
  method TEXT NOT NULL CHECK (method IN ('CASH','BKASH','NAGAD','BANK','OTHER')),
  received_by_user_id TEXT REFERENCES users(id),
  device_id TEXT REFERENCES user_devices(id),
  received_at TEXT NOT NULL,
  sync_status TEXT NOT NULL DEFAULT 'PENDING',
  UNIQUE(organization_id, client_transaction_id)
);

CREATE TABLE IF NOT EXISTS payment_allocations (
  id TEXT PRIMARY KEY,
  payment_id TEXT NOT NULL REFERENCES payments(id),
  invoice_id TEXT NOT NULL REFERENCES invoices(id),
  allocated_poisha INTEGER NOT NULL CHECK (allocated_poisha > 0),
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS payment_reversals (
  id TEXT PRIMARY KEY,
  payment_id TEXT NOT NULL REFERENCES payments(id),
  reason TEXT NOT NULL,
  reversed_by_user_id TEXT REFERENCES users(id),
  reversed_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS sync_events (
  id TEXT PRIMARY KEY,
  device_id TEXT NOT NULL REFERENCES user_devices(id),
  entity_type TEXT NOT NULL,
  entity_id TEXT NOT NULL,
  operation TEXT NOT NULL,
  payload_json TEXT NOT NULL,
  created_at TEXT NOT NULL,
  acknowledged_at TEXT
);

CREATE TABLE IF NOT EXISTS audit_logs (
  id TEXT PRIMARY KEY,
  organization_id TEXT NOT NULL REFERENCES organizations(id),
  actor_user_id TEXT REFERENCES users(id),
  device_id TEXT REFERENCES user_devices(id),
  action TEXT NOT NULL,
  entity_type TEXT NOT NULL,
  entity_id TEXT NOT NULL,
  details_json TEXT,
  created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_buildings_area ON buildings(area_id);
CREATE INDEX IF NOT EXISTS idx_units_building ON units(building_id);
CREATE INDEX IF NOT EXISTS idx_accounts_customer ON service_accounts(customer_id);
CREATE INDEX IF NOT EXISTS idx_invoices_period ON invoices(billing_period, status);
CREATE INDEX IF NOT EXISTS idx_payments_account ON payments(service_account_id, received_at);
CREATE INDEX IF NOT EXISTS idx_sync_pending ON sync_events(acknowledged_at, created_at);
