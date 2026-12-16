-- ============================================================================
-- Pizza Club — Base de Datos Online Cross-Platform (PostgreSQL / Supabase)
-- Cero Firebase · Compatible con Android, iPhone (PWA) y Web Desktop
-- ============================================================================
-- INSTRUCCIONES (1 sola vez, toma ~1 minuto):
-- 1. Creá un proyecto gratuito en https://supabase.com
-- 2. Abrí "SQL Editor" -> "New query"
-- 3. Pegá todo este archivo y tocá "RUN"
-- 4. Copiá tu Project URL (https://...supabase.co) y tu Publishable / Anon Key (Project Settings -> API)
--    en web-pwa/db-config.js (o directamente en el Panel Admin Web / Android)
-- ============================================================================

create table if not exists public.products (
  id text primary key,
  name text not null,
  description text not null default '',
  price_pyg bigint not null default 40000,
  active boolean not null default true,
  image_key text not null default 'pepperoni',
  sort_order bigint not null default 0,
  created_at_ms bigint not null,
  updated_at_ms bigint not null
);

create table if not exists public.inventory (
  id text primary key,
  product_name text not null,
  stock bigint not null default 20 check (stock >= 0),
  low_stock_threshold bigint not null default 5,
  updated_by text not null default 'system',
  updated_at_ms bigint not null
);

create table if not exists public.orders (
  id text primary key,
  order_number text not null,
  customer_name text not null,
  customer_phone text not null,
  desired_date text not null,
  additional_instructions text,
  preparation_mode text not null,
  fulfillment_type text not null,
  neighborhood text,
  street_and_number text,
  delivery_reference text,
  google_maps_link text,
  pickup_date text,
  pickup_time text,
  items jsonb not null default '[]'::jsonb,
  subtotal_pyg bigint not null default 0,
  delivery_fee_pyg bigint not null default 0,
  total_amount_pyg bigint not null default 0,
  status text not null default 'PENDING_PAYMENT',
  whatsapp_unlocked boolean not null default false,
  payment_method text not null default 'BANK_TRANSFER',
  payment_bank text not null default 'Itaú Paraguay',
  payment_alias text not null default 'alejandromoises89@gmail.com',
  transfer_receipt_image text,
  payment_confirmed_at_ms bigint,
  confirmed_by_admin_id text,
  confirmed_by_admin_email text,
  cancellation_reason text,
  created_at_ms bigint not null,
  updated_at_ms bigint not null
);

create table if not exists public.order_status (
  id text primary key,
  order_number text not null,
  status text not null default 'PENDING_PAYMENT',
  whatsapp_unlocked boolean not null default false,
  total_amount_pyg bigint not null default 0,
  fulfillment_type text not null default 'DELIVERY',
  driver_name text,
  driver_lat double precision,
  driver_lng double precision,
  customer_lat double precision,
  customer_lng double precision,
  eta_minutes integer not null default 45,
  delivery_progress integer not null default 0,
  tracking_note text,
  driver_updated_at_ms bigint,
  created_at_ms bigint not null,
  updated_at_ms bigint not null
);

create table if not exists public.payments (
  id text primary key,
  order_id text not null references public.orders(id) on delete cascade,
  order_number text not null,
  customer_name text not null,
  customer_phone text not null,
  payment_method text not null default 'BANK_TRANSFER',
  payment_bank text not null default 'Itaú Paraguay',
  payment_alias text not null default 'alejandromoises89@gmail.com',
  payer_name text,
  payer_document text,
  payment_reference text,
  currency text not null default 'PYG',
  subtotal_pyg bigint not null default 0,
  total_amount_pyg bigint not null default 0,
  status text not null default 'PENDING_PAYMENT',
  verified_by_admin_id text,
  verified_by_admin_email text,
  verified_at_ms bigint,
  notes text,
  receipt_image_data text,
  metadata jsonb not null default '{}'::jsonb,
  created_at_ms bigint not null,
  updated_at_ms bigint not null
);

alter table public.orders add column if not exists transfer_receipt_image text;
alter table public.orders add column if not exists delivery_fee_pyg bigint not null default 0;
alter table public.payments add column if not exists receipt_image_data text;
alter table public.order_status add column if not exists driver_name text;
alter table public.order_status add column if not exists driver_lat double precision;
alter table public.order_status add column if not exists driver_lng double precision;
alter table public.order_status add column if not exists customer_lat double precision;
alter table public.order_status add column if not exists customer_lng double precision;
alter table public.order_status add column if not exists eta_minutes integer not null default 45;
alter table public.order_status add column if not exists delivery_progress integer not null default 0;
alter table public.order_status add column if not exists tracking_note text;
alter table public.order_status add column if not exists driver_updated_at_ms bigint;

create table if not exists public.payment_audit_logs (
  id text primary key,
  order_id text not null,
  order_number text not null,
  admin_id text not null,
  admin_email text not null,
  action text not null,
  previous_status text not null,
  new_status text not null,
  amount_pyg bigint not null default 0,
  note text,
  created_at_ms bigint not null
);

create table if not exists public.business_settings (
  id text primary key,
  brand_name text not null default 'OnePizza Club',
  instagram_handle text not null default '@Pizza.Club1',
  whatsapp_number text not null default '59593551936',
  bank_name text not null default 'Itaú Paraguay',
  payment_alias text not null default 'alejandromoises89@gmail.com',
  delivery_city text not null default 'Ciudad del Este',
  delivery_fee_pyg bigint not null default 10000,
  currency text not null default 'PYG',
  accepting_orders boolean not null default true,
  treasure_code text not null default 'PIZZACLUB-ORO',
  treasure_reward text not null default 'Dip Artesanal + 10% OFF en tu próxima pizza',
  google_review_url text not null default 'https://www.google.com/maps/search/?api=1&query=Pizza+Club+Ciudad+del+Este+Paraguay',
  pwa_install_url text not null default 'https://github.com',
  updated_at_ms bigint not null
);

alter table public.business_settings add column if not exists delivery_fee_pyg bigint not null default 10000;

create table if not exists public.delivery_messages (
  id text primary key,
  order_id text not null references public.orders(id) on delete cascade,
  order_number text not null,
  sender_role text not null default 'CUSTOMER',
  sender_name text not null default '',
  message text not null,
  created_at_ms bigint not null
);

create index if not exists idx_orders_created_at_ms on public.orders (created_at_ms desc);
create index if not exists idx_payments_order_id on public.payments (order_id);
create index if not exists idx_payments_created_at_ms on public.payments (created_at_ms desc);
create index if not exists idx_audit_created_at_ms on public.payment_audit_logs (created_at_ms desc);
create index if not exists idx_delivery_messages_order_id on public.delivery_messages (order_id, created_at_ms asc);

-- ============================================================================
-- Row Level Security (Acceso inmediato sin login de clientes ni Firebase Auth)
-- Nota de producción: si más adelante querés restringir lectura de PII en
-- `orders` solo al admin, mové las escrituras admin a una Supabase Edge Function
-- con verificación de PIN/JWT en servidor.
-- ============================================================================
alter table public.products enable row level security;
alter table public.inventory enable row level security;
alter table public.orders enable row level security;
alter table public.order_status enable row level security;
alter table public.payments enable row level security;
alter table public.payment_audit_logs enable row level security;
alter table public.business_settings enable row level security;
alter table public.delivery_messages enable row level security;

do $$
begin
  -- products
  if not exists (select 1 from pg_policies where tablename = 'products' and policyname = 'pizza_club_products_all') then
    create policy pizza_club_products_all on public.products for all to anon, authenticated using (true) with check (true);
  end if;
  -- inventory
  if not exists (select 1 from pg_policies where tablename = 'inventory' and policyname = 'pizza_club_inventory_all') then
    create policy pizza_club_inventory_all on public.inventory for all to anon, authenticated using (true) with check (true);
  end if;
  -- orders
  if not exists (select 1 from pg_policies where tablename = 'orders' and policyname = 'pizza_club_orders_all') then
    create policy pizza_club_orders_all on public.orders for all to anon, authenticated using (true) with check (true);
  end if;
  -- order_status
  if not exists (select 1 from pg_policies where tablename = 'order_status' and policyname = 'pizza_club_order_status_all') then
    create policy pizza_club_order_status_all on public.order_status for all to anon, authenticated using (true) with check (true);
  end if;
  -- payments
  if not exists (select 1 from pg_policies where tablename = 'payments' and policyname = 'pizza_club_payments_all') then
    create policy pizza_club_payments_all on public.payments for all to anon, authenticated using (true) with check (true);
  end if;
  -- payment_audit_logs
  if not exists (select 1 from pg_policies where tablename = 'payment_audit_logs' and policyname = 'pizza_club_audit_all') then
    create policy pizza_club_audit_all on public.payment_audit_logs for all to anon, authenticated using (true) with check (true);
  end if;
  -- business_settings
  if not exists (select 1 from pg_policies where tablename = 'business_settings' and policyname = 'pizza_club_settings_all') then
    create policy pizza_club_settings_all on public.business_settings for all to anon, authenticated using (true) with check (true);
  end if;
  -- delivery_messages
  if not exists (select 1 from pg_policies where tablename = 'delivery_messages' and policyname = 'pizza_club_delivery_messages_all') then
    create policy pizza_club_delivery_messages_all on public.delivery_messages for all to anon, authenticated using (true) with check (true);
  end if;
end $$;

-- ============================================================================
-- Catálogo inicial y configuración del comercio (idempotente)
-- ============================================================================
insert into public.products (id, name, description, price_pyg, active, image_key, sort_order, created_at_ms, updated_at_ms)
values
  ('pepperoni', 'Pepperoni', 'Salsa de tomate San Marzano, mozzarella fior di latte y pepperoni artesanal crocante.', 40000, true, 'pepperoni', 1, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('mozzarella', 'Mozzarella', 'Clásica italiana con doble mozzarella cremosa, tomate natural, albahaca fresca y oliva.', 40000, true, 'mozzarella', 2, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('four_cheeses', 'Cuatro quesos', 'Mozzarella, gorgonzola, parmesano estacionado y provolone con pimienta negra.', 40000, true, 'four_cheeses', 3, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('chicken_catupiry', 'Pollo Catupiri', 'Pollo desmenuzado sazonado, queso cremoso Catupiry original, mozzarella y orégano.', 40000, true, 'chicken_catupiry', 4, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('ham_cheese', 'Jamón y queso', 'Jamón cocido artesanal en láminas, abundante mozzarella fundida y aceitunas verdes.', 40000, true, 'ham_cheese', 5, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('calabresa', 'Calabresa', 'Longaniza calabresa ahumada en rodajas, cebolla morada suave y mozzarella gratinada.', 40000, true, 'calabresa', 6, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('napolitana', 'Napolitana', 'Rodajas de tomate fresco, ajo asado, parmesano rallado, albahaca y mozzarella.', 40000, true, 'napolitana', 7, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('fugazzeta', 'Fugazzeta', 'Cebolla blanca caramelizada al horno de piedra, abundante mozzarella y orégano.', 40000, true, 'fugazzeta', 8, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('vegetariana', 'Vegetariana Especial', 'Morrón asado, champiñones, tomates cherry, aceitunas negras y rúcula fresca.', 40000, true, 'vegetariana', 9, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('prosciutto_arugula', 'Prosciutto & Rúcula', 'Edición de temporada: jamón crudo curado, rúcula salvaje, lascas de parmesano y mozzarella fior di latte.', 40000, true, 'prosciutto_arugula', 10, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('truffle_mushroom', 'Hongos & Trufa Negra', 'Edición de temporada: portobellos y champiñones asados al horno de leña, tomillo y aceite de trufa negra.', 40000, true, 'truffle_mushroom', 11, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000),
  ('pesto_burrata', 'Pesto & Tomates Confitados', 'Edición de temporada: pesto genovés artesanal de albahaca, tomates cherry confitados y nueces tostadas.', 40000, true, 'pesto_burrata', 12, extract(epoch from now())::bigint * 1000, extract(epoch from now())::bigint * 1000)
on conflict (id) do nothing;

update public.products
set price_pyg = 40000,
    updated_at_ms = extract(epoch from now())::bigint * 1000
where price_pyg = 50000;

insert into public.inventory (id, product_name, stock, low_stock_threshold, updated_by, updated_at_ms)
values
  ('pepperoni', 'Pepperoni', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('mozzarella', 'Mozzarella', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('four_cheeses', 'Cuatro quesos', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('chicken_catupiry', 'Pollo Catupiri', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('ham_cheese', 'Jamón y queso', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('calabresa', 'Calabresa', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('napolitana', 'Napolitana', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('fugazzeta', 'Fugazzeta', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('vegetariana', 'Vegetariana Especial', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('prosciutto_arugula', 'Prosciutto & Rúcula', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('truffle_mushroom', 'Hongos & Trufa Negra', 20, 5, 'system', extract(epoch from now())::bigint * 1000),
  ('pesto_burrata', 'Pesto & Tomates Confitados', 20, 5, 'system', extract(epoch from now())::bigint * 1000)
on conflict (id) do nothing;

insert into public.business_settings (
  id, brand_name, instagram_handle, whatsapp_number, bank_name, payment_alias,
  delivery_city, currency, accepting_orders, treasure_code, treasure_reward,
  google_review_url, pwa_install_url, updated_at_ms
)
values (
  'default',
  'OnePizza Club',
  '@Pizza.Club1',
  '59593551936',
  'Itaú Paraguay',
  'alejandromoises89@gmail.com',
  'Ciudad del Este',
  'PYG',
  true,
  'PIZZACLUB-ORO',
  'Dip Artesanal + 10% OFF en tu próxima pizza',
  'https://www.google.com/maps/search/?api=1&query=Pizza+Club+Ciudad+del+Este+Paraguay',
  'https://github.com',
  extract(epoch from now())::bigint * 1000
)
on conflict (id) do nothing;

-- ============================================================================
-- Suscripciones Web Push (Service Worker sw.js con la app cerrada)
-- ============================================================================
create table if not exists public.push_subscriptions (
  id text primary key,
  endpoint text not null unique,
  p256dh text not null default '',
  auth text not null default '',
  subscription jsonb not null default '{}'::jsonb,
  order_ids jsonb not null default '[]'::jsonb,
  user_agent text,
  updated_at_ms bigint not null
);

alter table public.push_subscriptions enable row level security;

do $$
begin
  if not exists (select 1 from pg_policies where tablename = 'push_subscriptions' and policyname = 'pizza_club_push_subscriptions_all') then
    create policy pizza_club_push_subscriptions_all on public.push_subscriptions for all to anon, authenticated using (true) with check (true);
  end if;
end $$;

-- Habilita Realtime en order_status, inventory, products y business_settings para actualizaciones instantáneas
do $$
begin
  alter publication supabase_realtime add table public.order_status;
exception when others then
  null;
end $$;

do $$
begin
  alter publication supabase_realtime add table public.inventory;
exception when others then
  null;
end $$;

do $$
begin
  alter publication supabase_realtime add table public.products;
exception when others then
  null;
end $$;

do $$
begin
  alter publication supabase_realtime add table public.business_settings;
exception when others then
  null;
end $$;

do $$
begin
  alter publication supabase_realtime add table public.delivery_messages;
exception when others then
  null;
end $$;

-- ============================================================================
-- Finanzas y Balance (Ingresos Extras / Gastos / Reparto 50% Ale & Isa)
-- ============================================================================
create table if not exists public.finance_entries (
  id text primary key,
  type text not null check (type in ('INCOME', 'EXPENSE')),
  category text not null default '',
  description text not null default '',
  amount_pyg bigint not null check (amount_pyg >= 0),
  entry_date_ms bigint not null,
  created_by text not null default 'admin',
  created_at_ms bigint not null,
  updated_at_ms bigint not null
);

create index if not exists idx_finance_entry_date_ms on public.finance_entries (entry_date_ms desc);

alter table public.finance_entries enable row level security;

do $$
begin
  if not exists (select 1 from pg_policies where tablename = 'finance_entries' and policyname = 'pizza_club_finance_all') then
    create policy pizza_club_finance_all on public.finance_entries for all to anon, authenticated using (true) with check (true);
  end if;
end $$;

do $$
begin
  alter publication supabase_realtime add table public.finance_entries;
exception when others then
  null;
end $$;

-- Fuerza a PostgREST a recargar el cache del esquema inmediatamente (evita PGRST205)
notify pgrst, 'reload schema';
