-- DEMO ONLY: sample schema matching the three table names.
-- The production db_order schema may use different columns.
CREATE TABLE public.orders (
  id BIGINT PRIMARY KEY,
  customer_name TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'PENDING'
);
CREATE TABLE public.order_items (
  id BIGINT PRIMARY KEY,
  order_id BIGINT NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
  product_name TEXT NOT NULL,
  quantity INTEGER NOT NULL
);
CREATE TABLE public.order_addresses (
  id BIGINT PRIMARY KEY,
  order_id BIGINT NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
  city TEXT NOT NULL
);

CREATE PUBLICATION db_order_publication FOR TABLE
  public.orders,
  public.order_items,
  public.order_addresses;

INSERT INTO public.orders (id, customer_name, status)
VALUES (101, 'Dara', 'PENDING');
INSERT INTO public.order_items (id, order_id, product_name, quantity)
VALUES (1001, 101, 'Keyboard', 1);
INSERT INTO public.order_addresses (id, order_id, city)
VALUES (2001, 101, 'Phnom Penh');
