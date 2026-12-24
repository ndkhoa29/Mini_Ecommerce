-- ============================================================================
-- 1. EXTENSIONS & HÀM HỖ TRỢ FULL-TEXT SEARCH (TIẾNG VIỆT KHÔNG DẤU)
-- ============================================================================
CREATE EXTENSION IF NOT EXISTS unaccent;
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Wrapper IMMUTABLE cho unaccent để dùng được trong Index GIN Trigram
CREATE OR REPLACE FUNCTION immutable_unaccent(text)
RETURNS text
LANGUAGE sql IMMUTABLE PARALLEL SAFE STRICT AS
$func$
    SELECT public.unaccent('public.unaccent', $1)
$func$;

-- ============================================================================
-- 2. NHÓM NGƯỜI DÙNG & PHÂN QUYỀN
-- ============================================================================
CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(150) NOT NULL,
    phone         VARCHAR(20),
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN'))
);

-- ============================================================================
-- 3. NHÓM DANH MỤC, SẢN PHẨM, BIẾN THỂ (SKU) & HÌNH ẢNH
-- ============================================================================
CREATE TABLE categories (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name      VARCHAR(150) NOT NULL UNIQUE,
    slug      VARCHAR(180) NOT NULL UNIQUE,
    parent_id BIGINT       REFERENCES categories(id) ON DELETE SET NULL
);

CREATE TABLE products (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    category_id   BIGINT       NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
    name          VARCHAR(255) NOT NULL,
    slug          VARCHAR(280) NOT NULL UNIQUE,
    description   TEXT,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    search_vector TSVECTOR,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Trigger tự động cập nhật search_vector (Tên trọng số A, Mô tả trọng số B)
CREATE OR REPLACE FUNCTION products_search_vector_trigger()
RETURNS trigger
LANGUAGE plpgsql AS
$$
BEGIN
    NEW.search_vector :=
        setweight(to_tsvector('simple', immutable_unaccent(coalesce(NEW.name, ''))), 'A') ||
        setweight(to_tsvector('simple', immutable_unaccent(coalesce(NEW.description, ''))), 'B');
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_products_search_vector
BEFORE INSERT OR UPDATE OF name, description ON products
FOR EACH ROW
EXECUTE FUNCTION products_search_vector_trigger();

CREATE INDEX idx_products_category_id ON products (category_id);
CREATE INDEX idx_products_search_vector ON products USING GIN (search_vector);
CREATE INDEX idx_products_name_trgm ON products USING GIN (immutable_unaccent(name) gin_trgm_ops);

CREATE TABLE product_variants (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id     BIGINT       NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    sku            VARCHAR(100) NOT NULL UNIQUE,
    attributes     JSONB        NOT NULL DEFAULT '{}'::jsonb,
    price          BIGINT       NOT NULL,
    stock_on_hand  INTEGER      NOT NULL DEFAULT 0,
    stock_reserved INTEGER      NOT NULL DEFAULT 0,
    version        INTEGER      NOT NULL DEFAULT 0,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,

    CONSTRAINT chk_variants_price CHECK (price >= 0),
    CONSTRAINT chk_variants_stock_on_hand CHECK (stock_on_hand >= 0),
    CONSTRAINT chk_variants_stock_reserved CHECK (stock_reserved >= 0),
    CONSTRAINT chk_variants_stock_available CHECK (stock_reserved <= stock_on_hand)
);

CREATE INDEX idx_product_variants_product_id ON product_variants (product_id);

CREATE TABLE product_images (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id    BIGINT       NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    variant_id    BIGINT       REFERENCES product_variants(id) ON DELETE SET NULL,
    storage_key   VARCHAR(255) NOT NULL,
    url           VARCHAR(500) NOT NULL,
    thumbnail_url VARCHAR(500) NOT NULL,
    content_type  VARCHAR(50)  NOT NULL,
    size_bytes    BIGINT       NOT NULL,
    width         INTEGER      NOT NULL,
    height        INTEGER      NOT NULL,
    sort_order    INTEGER      NOT NULL DEFAULT 0,
    is_primary    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_product_images_size CHECK (size_bytes > 0),
    CONSTRAINT uq_product_images_sort_order UNIQUE (product_id, sort_order)
);

-- Mỗi sản phẩm chỉ có tối đa 1 ảnh chính
CREATE UNIQUE INDEX uq_product_images_primary
ON product_images (product_id)
WHERE is_primary = TRUE;

-- ============================================================================
-- 4. NHÓM GIỎ HÀNG
-- ============================================================================
CREATE TABLE carts (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE cart_items (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cart_id    BIGINT  NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
    variant_id BIGINT  NOT NULL REFERENCES product_variants(id) ON DELETE CASCADE,
    quantity   INTEGER NOT NULL,

    CONSTRAINT chk_cart_items_quantity CHECK (quantity > 0),
    CONSTRAINT uq_cart_items_cart_variant UNIQUE (cart_id, variant_id)
);

-- ============================================================================
-- 5. NHÓM VOUCHER (KHUYẾN MÃI)
-- ============================================================================
CREATE TABLE vouchers (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code             VARCHAR(50) NOT NULL UNIQUE,
    type             VARCHAR(20) NOT NULL,
    value            BIGINT      NOT NULL,
    max_discount     BIGINT,
    min_order_amount BIGINT      NOT NULL DEFAULT 0,
    usage_limit      INTEGER     NOT NULL,
    used_count       INTEGER     NOT NULL DEFAULT 0,
    per_user_limit   INTEGER     NOT NULL DEFAULT 1,
    category_id      BIGINT      REFERENCES categories(id) ON DELETE SET NULL,
    starts_at        TIMESTAMPTZ NOT NULL,
    expires_at       TIMESTAMPTZ NOT NULL,
    active           BOOLEAN     NOT NULL DEFAULT TRUE,
    version          INTEGER     NOT NULL DEFAULT 0,

    CONSTRAINT chk_vouchers_type CHECK (type IN ('PERCENT', 'FIXED')),
    CONSTRAINT chk_vouchers_value CHECK (value > 0),
    CONSTRAINT chk_vouchers_max_discount CHECK (max_discount IS NULL OR max_discount >= 0),
    CONSTRAINT chk_vouchers_min_order CHECK (min_order_amount >= 0),
    CONSTRAINT chk_vouchers_usage_limit CHECK (usage_limit > 0),
    CONSTRAINT chk_vouchers_used_count CHECK (used_count >= 0 AND used_count <= usage_limit),
    CONSTRAINT chk_vouchers_per_user_limit CHECK (per_user_limit > 0),
    CONSTRAINT chk_vouchers_dates CHECK (expires_at > starts_at)
);

-- ============================================================================
-- 6. NHÓM ĐƠN HÀNG, LỊCH SỬ KHO & LƯỢT DÙNG VOUCHER
-- ============================================================================
CREATE TABLE orders (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_code       VARCHAR(30)  NOT NULL UNIQUE,
    user_id          BIGINT       NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    status           VARCHAR(30)  NOT NULL DEFAULT 'PENDING_PAYMENT',
    subtotal         BIGINT       NOT NULL,
    discount_amount  BIGINT       NOT NULL DEFAULT 0,
    total_amount     BIGINT       NOT NULL,
    voucher_id       BIGINT       REFERENCES vouchers(id) ON DELETE SET NULL,
    shipping_name    VARCHAR(150) NOT NULL,
    shipping_phone   VARCHAR(20)  NOT NULL,
    shipping_address TEXT         NOT NULL,
    reserved_until   TIMESTAMPTZ,
    version          INTEGER      NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_orders_status CHECK (
        status IN ('PENDING_PAYMENT', 'PAID', 'SHIPPED', 'COMPLETED', 'CANCELLED', 'EXPIRED')
    ),
    CONSTRAINT chk_orders_amounts CHECK (
        subtotal >= 0 AND discount_amount >= 0 AND total_amount >= 0
    )
);

CREATE INDEX idx_orders_user_created ON orders (user_id, created_at DESC);
CREATE INDEX idx_orders_status_reserved_until ON orders (status, reserved_until);

CREATE TABLE order_items (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id     BIGINT       NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    variant_id   BIGINT       NOT NULL REFERENCES product_variants(id) ON DELETE RESTRICT,
    product_name VARCHAR(255) NOT NULL,
    sku          VARCHAR(100) NOT NULL,
    unit_price   BIGINT       NOT NULL,
    quantity     INTEGER      NOT NULL,

    CONSTRAINT chk_order_items_unit_price CHECK (unit_price >= 0),
    CONSTRAINT chk_order_items_quantity CHECK (quantity > 0)
);

CREATE INDEX idx_order_items_order_id ON order_items (order_id);

CREATE TABLE stock_movements (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    variant_id     BIGINT      NOT NULL REFERENCES product_variants(id) ON DELETE RESTRICT,
    order_id       BIGINT      REFERENCES orders(id) ON DELETE SET NULL,
    type           VARCHAR(20) NOT NULL,
    qty_delta      INTEGER     NOT NULL,
    on_hand_after  INTEGER     NOT NULL,
    reserved_after INTEGER     NOT NULL,
    note           TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_stock_movements_type CHECK (
        type IN ('RECEIPT', 'RESERVE', 'RELEASE', 'COMMIT', 'ADJUST')
    ),
    CONSTRAINT chk_stock_movements_after CHECK (
        on_hand_after >= 0 AND reserved_after >= 0
    )
);

CREATE INDEX idx_stock_movements_variant_created ON stock_movements (variant_id, created_at);

CREATE TABLE voucher_redemptions (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    voucher_id BIGINT      NOT NULL REFERENCES vouchers(id) ON DELETE RESTRICT,
    user_id    BIGINT      NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    order_id   BIGINT      NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    status     VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_voucher_redemptions_status CHECK (status IN ('ACTIVE', 'RELEASED')),
    CONSTRAINT uq_voucher_redemptions_voucher_order UNIQUE (voucher_id, order_id)
);

CREATE INDEX idx_voucher_redemptions_voucher_user ON voucher_redemptions (voucher_id, user_id);

-- ============================================================================
-- 7. NHÓM THANH TOÁN & LOG CALLBACK (IPN)
-- ============================================================================
CREATE TABLE payments (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id        BIGINT       NOT NULL REFERENCES orders(id) ON DELETE RESTRICT,
    provider        VARCHAR(30)  NOT NULL,
    txn_ref         VARCHAR(100) NOT NULL UNIQUE,
    amount          BIGINT       NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'INITIATED',
    provider_txn_no VARCHAR(100),
    raw_payload     JSONB,
    note            TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_payments_amount CHECK (amount >= 0),
    CONSTRAINT chk_payments_status CHECK (
        status IN ('INITIATED', 'SUCCESS', 'FAILED', 'NEEDS_REFUND')
    )
);

-- Mỗi đơn hàng chỉ có tối đa 1 giao dịch thanh toán đang chờ (INITIATED)
CREATE UNIQUE INDEX uq_payments_order_initiated
ON payments (order_id)
WHERE status = 'INITIATED';

CREATE TABLE payment_callback_logs (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    txn_ref         VARCHAR(100) NOT NULL,
    payload         TEXT         NOT NULL,
    signature_valid BOOLEAN      NOT NULL,
    received_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payment_callback_logs_txn_ref ON payment_callback_logs (txn_ref);

-- ============================================================================
-- 8. NHÓM EMAIL LOG & KHÓA SCHEDULER (SHEDLOCK)
-- ============================================================================
CREATE TABLE email_logs (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id   BIGINT      REFERENCES orders(id) ON DELETE SET NULL,
    type       VARCHAR(50) NOT NULL,
    status     VARCHAR(20) NOT NULL,
    error      TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL PRIMARY KEY,
    lock_until TIMESTAMPTZ  NOT NULL,
    locked_at  TIMESTAMPTZ  NOT NULL,
    locked_by  VARCHAR(255) NOT NULL
);
