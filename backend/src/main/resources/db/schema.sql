-- =============================================================================
-- TripMind AI Travel Planner - Database Schema (Unified 18 Tables, Prefixed String PK)
-- File: schema.sql
-- Engine: PostgreSQL 14+
-- To run manually:
--   psql -U postgres -d tripmind -f schema.sql
-- =============================================================================

-- Clean up existing tables & sequences (reverse dependency order)
DROP TABLE IF EXISTS blog_upvotes CASCADE;
DROP TABLE IF EXISTS blog_comment_upvotes CASCADE;
DROP TABLE IF EXISTS blog_post_upvotes CASCADE;
DROP TABLE IF EXISTS blog_comments CASCADE;
DROP TABLE IF EXISTS blog_posts CASCADE;
DROP TABLE IF EXISTS transport_lookup_cache CASCADE;
DROP TABLE IF EXISTS destination_knowledge CASCADE;
DROP TABLE IF EXISTS activity_alternatives CASCADE;
DROP TABLE IF EXISTS trip_checklist_items CASCADE;
DROP TABLE IF EXISTS user_places CASCADE;
DROP TABLE IF EXISTS place_ratings CASCADE;
DROP TABLE IF EXISTS saved_places CASCADE;
DROP TABLE IF EXISTS journal_entries CASCADE;
DROP TABLE IF EXISTS photos CASCADE;
DROP TABLE IF EXISTS trip_participants CASCADE;
DROP TABLE IF EXISTS ai_proposals CASCADE;
DROP TABLE IF EXISTS ai_tool_executions CASCADE;
DROP TABLE IF EXISTS messages CASCADE;
DROP TABLE IF EXISTS conversations CASCADE;
DROP TABLE IF EXISTS expenses CASCADE;
DROP TABLE IF EXISTS activities CASCADE;
DROP TABLE IF EXISTS itinerary_days CASCADE;
DROP TABLE IF EXISTS places CASCADE;
DROP TABLE IF EXISTS trips CASCADE;
DROP TABLE IF EXISTS user_preferences CASCADE;
DROP TABLE IF EXISTS destinations CASCADE;
DROP TABLE IF EXISTS users CASCADE;
DROP TABLE IF EXISTS flyway_schema_history CASCADE;

DROP SEQUENCE IF EXISTS seq_users CASCADE;
DROP SEQUENCE IF EXISTS seq_destinations CASCADE;
DROP SEQUENCE IF EXISTS seq_places CASCADE;
DROP SEQUENCE IF EXISTS seq_trips CASCADE;
DROP SEQUENCE IF EXISTS seq_user_places CASCADE;
DROP SEQUENCE IF EXISTS seq_itinerary_days CASCADE;
DROP SEQUENCE IF EXISTS seq_activities CASCADE;
DROP SEQUENCE IF EXISTS seq_activity_alternatives CASCADE;
DROP SEQUENCE IF EXISTS seq_expenses CASCADE;
DROP SEQUENCE IF EXISTS seq_trip_checklist_items CASCADE;
DROP SEQUENCE IF EXISTS seq_conversations CASCADE;
DROP SEQUENCE IF EXISTS seq_messages CASCADE;
DROP SEQUENCE IF EXISTS seq_ai_tool_executions CASCADE;
DROP SEQUENCE IF EXISTS seq_ai_proposals CASCADE;
DROP SEQUENCE IF EXISTS seq_destination_knowledge CASCADE;
DROP SEQUENCE IF EXISTS seq_blog_posts CASCADE;
DROP SEQUENCE IF EXISTS seq_blog_comments CASCADE;
DROP SEQUENCE IF EXISTS seq_blog_upvotes CASCADE;

CREATE SEQUENCE seq_users START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_destinations START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_places START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_trips START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_user_places START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_itinerary_days START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_activities START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_activity_alternatives START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_expenses START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_trip_checklist_items START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_conversations START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_messages START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_ai_tool_executions START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_ai_proposals START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_destination_knowledge START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_blog_posts START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_blog_comments START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE seq_blog_upvotes START WITH 1 INCREMENT BY 1;

-- =============================================================================
-- 1. USERS (bao gồm sở thích mặc định 1-1)
-- =============================================================================

CREATE TABLE users (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('USER' || LPAD(nextval('seq_users')::text, 7, '0')),
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(72) NOT NULL,
    name VARCHAR(120) NOT NULL,
    avatar_url TEXT, -- Đường dẫn MinIO object storage (vd: users/USER0000001/avatar.jpg)
    role VARCHAR(16) NOT NULL DEFAULT 'USER',
    is_active BOOLEAN NOT NULL DEFAULT true,
    token_version INTEGER NOT NULL DEFAULT 0,
    travel_style VARCHAR(16),
    budget_preference VARCHAR(16),
    preferences_json JSONB NOT NULL DEFAULT '[]',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT chk_users_travel_style CHECK (travel_style IS NULL OR travel_style IN ('RELAXED', 'BALANCED', 'FAST_PACED')),
    CONSTRAINT chk_users_budget_pref CHECK (budget_preference IS NULL OR budget_preference IN ('BUDGET', 'MODERATE', 'LUXURY'))
);

-- =============================================================================
-- 2. DESTINATIONS & PLACES
-- =============================================================================

CREATE TABLE destinations (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('DEST' || LPAD(nextval('seq_destinations')::text, 7, '0')),
    provider VARCHAR(24) NOT NULL DEFAULT 'MANUAL',
    external_id VARCHAR(255),
    name VARCHAR(160) NOT NULL,
    country VARCHAR(80) NOT NULL,
    latitude NUMERIC(9,6) NOT NULL,
    longitude NUMERIC(9,6) NOT NULL,
    timezone VARCHAR(64) NOT NULL,
    metadata JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_destinations_provider CHECK (provider IN ('MANUAL', 'GOOGLE', 'MAPBOX')),
    CONSTRAINT chk_destinations_external_id CHECK (provider = 'MANUAL' OR external_id IS NOT NULL)
);

CREATE UNIQUE INDEX uq_destinations_provider_external
    ON destinations (provider, external_id) WHERE external_id IS NOT NULL;

CREATE UNIQUE INDEX uq_destinations_country_name
    ON destinations (country, name) WHERE external_id IS NULL;

CREATE INDEX idx_destinations_name ON destinations (name);
CREATE INDEX idx_destinations_external ON destinations (external_id) WHERE external_id IS NOT NULL;

CREATE TABLE places (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('PLACE' || LPAD(nextval('seq_places')::text, 7, '0')),
    provider VARCHAR(24) NOT NULL,
    external_id VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    category VARCHAR(64),
    latitude NUMERIC(9,6) NOT NULL,
    longitude NUMERIC(9,6) NOT NULL,
    rating NUMERIC(2,1),
    user_ratings_total INTEGER DEFAULT 0,
    price_level SMALLINT,
    address TEXT,
    phone_number VARCHAR(32),
    website_url TEXT,
    opening_hours JSONB,
    reviews JSONB,
    photo_urls JSONB, -- Mảng đường dẫn MinIO object storage (vd: ["places/PLACE0000001/photo-1.jpg"])
    metadata JSONB,
    adopted_via VARCHAR(16) NOT NULL DEFAULT 'SAVED',
    adopted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    fetched_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_places_provider_external UNIQUE (provider, external_id),
    CONSTRAINT chk_places_rating CHECK (rating IS NULL OR (rating >= 0 AND rating <= 5)),
    CONSTRAINT chk_places_price_level CHECK (price_level IS NULL OR (price_level >= 0 AND price_level <= 4)),
    CONSTRAINT chk_places_adopted_via CHECK (adopted_via IN ('SAVED', 'ITINERARY', 'PROPOSAL', 'AI_GENERATE'))
);

CREATE INDEX idx_places_coords ON places (latitude, longitude);
CREATE INDEX idx_places_name ON places (name);

-- =============================================================================
-- 3. TRIPS, USER PLACES, ITINERARY & ACTIVITIES
-- =============================================================================

CREATE TABLE trips (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('TRIP' || LPAD(nextval('seq_trips')::text, 7, '0')),
    user_id VARCHAR(20) NOT NULL,
    destination_id VARCHAR(20) NOT NULL,
    name VARCHAR(160) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    travelers SMALLINT NOT NULL DEFAULT 1,
    budget BIGINT,
    currency CHAR(3) NOT NULL DEFAULT 'VND',
    travel_style VARCHAR(16),
    budget_preference VARCHAR(16),
    preferences_json JSONB NOT NULL DEFAULT '[]',
    group_profile JSONB NOT NULL DEFAULT '{}',
    travel_plan JSONB NOT NULL DEFAULT '{}',
    phase_override VARCHAR(8),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_trips_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_trips_destination FOREIGN KEY (destination_id) REFERENCES destinations(id) ON DELETE RESTRICT,
    CONSTRAINT chk_trips_date_range CHECK (end_date >= start_date),
    CONSTRAINT chk_trips_travelers CHECK (travelers >= 1),
    CONSTRAINT chk_trips_budget CHECK (budget IS NULL OR budget >= 0),
    CONSTRAINT chk_trips_travel_style CHECK (travel_style IS NULL OR travel_style IN ('RELAXED', 'BALANCED', 'FAST_PACED')),
    CONSTRAINT chk_trips_budget_pref CHECK (budget_preference IS NULL OR budget_preference IN ('BUDGET', 'MODERATE', 'LUXURY')),
    CONSTRAINT chk_trips_phase_override CHECK (phase_override IS NULL OR phase_override IN ('BEFORE', 'DURING', 'AFTER'))
);

CREATE INDEX idx_trips_user_start ON trips (user_id, start_date DESC);

-- Gộp lưu địa điểm yêu thích (saved_places) và đánh giá địa điểm (place_ratings)
CREATE TABLE user_places (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('UPLC' || LPAD(nextval('seq_user_places')::text, 7, '0')),
    user_id VARCHAR(20) NOT NULL,
    place_id VARCHAR(20) NOT NULL,
    trip_id VARCHAR(20),
    is_saved BOOLEAN NOT NULL DEFAULT false,
    verdict VARCHAR(8),
    note VARCHAR(200),
    saved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_user_places_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_places_place FOREIGN KEY (place_id) REFERENCES places(id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_places_trip FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE SET NULL,
    CONSTRAINT chk_user_places_verdict CHECK (verdict IS NULL OR verdict IN ('LIKE', 'DISLIKE')),
    CONSTRAINT uq_user_places_user_place UNIQUE (user_id, place_id)
);

CREATE INDEX idx_user_places_saved ON user_places (user_id, saved_at DESC) WHERE is_saved = true;
CREATE INDEX idx_user_places_verdict ON user_places (user_id, verdict, updated_at DESC) WHERE verdict IS NOT NULL;

CREATE TABLE itinerary_days (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('DAY' || LPAD(nextval('seq_itinerary_days')::text, 7, '0')),
    trip_id VARCHAR(20) NOT NULL,
    day_number SMALLINT NOT NULL,
    date DATE NOT NULL,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_itinerary_days_trip FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE,
    CONSTRAINT uq_itinerary_days_trip_day UNIQUE (trip_id, day_number),
    CONSTRAINT uq_itinerary_days_trip_date UNIQUE (trip_id, date) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT chk_itinerary_days_number CHECK (day_number >= 1)
);

CREATE TABLE activities (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('ACT' || LPAD(nextval('seq_activities')::text, 7, '0')),
    itinerary_day_id VARCHAR(20) NOT NULL,
    title VARCHAR(200) NOT NULL,
    place_id VARCHAR(20),
    activity_type VARCHAR(16) NOT NULL,
    created_by VARCHAR(8) NOT NULL DEFAULT 'USER',
    start_time TIME,
    end_time TIME,
    estimated_cost BIGINT,
    estimated_cost_source VARCHAR(12),
    transportation_mode VARCHAR(16),
    notes TEXT,
    order_index SMALLINT NOT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'PLANNED',
    actual_start TIME,
    actual_end TIME,
    skip_reason VARCHAR(12),
    from_proposal_id VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_activities_itinerary_day FOREIGN KEY (itinerary_day_id) REFERENCES itinerary_days(id) ON DELETE CASCADE,
    CONSTRAINT fk_activities_place FOREIGN KEY (place_id) REFERENCES places(id) ON DELETE RESTRICT,
    CONSTRAINT chk_activities_status CHECK (status IN ('PLANNED', 'DOING', 'DONE', 'SKIPPED')),
    CONSTRAINT chk_activities_skip_reason CHECK (skip_reason IS NULL OR skip_reason IN ('RAIN', 'TIRED', 'CLOSED', 'NO_TIME', 'OTHER')),
    CONSTRAINT chk_activities_type CHECK (activity_type IN ('SIGHTSEEING', 'FOOD', 'TRANSPORT', 'ACCOMMODATION', 'REST', 'OTHER')),
    CONSTRAINT chk_activities_created_by CHECK (created_by IN ('USER', 'AI')),
    CONSTRAINT chk_activities_cost_source CHECK (estimated_cost_source IS NULL OR estimated_cost_source IN ('USER', 'PRICE_LEVEL', 'AI')),
    CONSTRAINT chk_activities_cost CHECK (estimated_cost IS NULL OR estimated_cost >= 0),
    CONSTRAINT chk_activities_order CHECK (order_index >= 0),
    CONSTRAINT uq_activity_day_order UNIQUE (itinerary_day_id, order_index) DEFERRABLE INITIALLY DEFERRED
);

CREATE INDEX idx_activities_day_order ON activities (itinerary_day_id, order_index);
CREATE INDEX idx_activities_place ON activities (place_id);

CREATE TABLE activity_alternatives (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('ALT' || LPAD(nextval('seq_activity_alternatives')::text, 7, '0')),
    activity_id VARCHAR(20) NOT NULL,
    place_id VARCHAR(20),
    place_name VARCHAR(200),
    title VARCHAR(200) NOT NULL,
    tier VARCHAR(20) NOT NULL,
    tier_label VARCHAR(60),
    estimated_cost BIGINT,
    rating NUMERIC(2, 1),
    user_ratings_total INTEGER,
    address TEXT,
    photo_url TEXT, -- Đường dẫn MinIO object storage (vd: alternatives/ALT0000001/photo.jpg)
    is_selected BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_activity_alternatives_activity FOREIGN KEY (activity_id) REFERENCES activities(id) ON DELETE CASCADE,
    CONSTRAINT fk_activity_alternatives_place FOREIGN KEY (place_id) REFERENCES places(id) ON DELETE SET NULL,
    CONSTRAINT chk_activity_alternatives_tier CHECK (tier IN ('BUDGET', 'BALANCED', 'PREMIUM'))
);

CREATE INDEX idx_activity_alternatives_activity ON activity_alternatives(activity_id, is_selected);
CREATE INDEX idx_activity_alternatives_place ON activity_alternatives(place_id) WHERE place_id IS NOT NULL;

-- =============================================================================
-- 4. BUDGET, EXPENSES & CHECKLIST
-- =============================================================================

CREATE TABLE expenses (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('EXP' || LPAD(nextval('seq_expenses')::text, 7, '0')),
    trip_id VARCHAR(20) NOT NULL,
    activity_id VARCHAR(20),
    category VARCHAR(16) NOT NULL,
    amount BIGINT NOT NULL,
    currency CHAR(3) NOT NULL,
    description VARCHAR(255),
    expense_date DATE NOT NULL,
    source VARCHAR(8) NOT NULL DEFAULT 'FORM',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_expenses_source CHECK (source IN ('FORM', 'CHAT')),
    CONSTRAINT fk_expenses_trip FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE,
    CONSTRAINT fk_expenses_activity FOREIGN KEY (activity_id) REFERENCES activities(id) ON DELETE SET NULL,
    CONSTRAINT chk_expenses_category CHECK (category IN ('ACCOMMODATION', 'FOOD', 'TRANSPORTATION', 'ACTIVITIES', 'SHOPPING', 'OTHER')),
    CONSTRAINT chk_expenses_amount CHECK (amount >= 0)
);

CREATE INDEX idx_expenses_trip_date ON expenses (trip_id, expense_date);
CREATE INDEX idx_expenses_activity ON expenses (activity_id);

CREATE TABLE trip_checklist_items (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('CHK' || LPAD(nextval('seq_trip_checklist_items')::text, 7, '0')),
    trip_id VARCHAR(20) NOT NULL,
    kind VARCHAR(8) NOT NULL,
    title VARCHAR(120) NOT NULL,
    category VARCHAR(16),
    due_date DATE,
    is_done BOOLEAN NOT NULL DEFAULT false,
    source VARCHAR(10) NOT NULL DEFAULT 'USER',
    reason VARCHAR(200),
    order_index SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_checklist_trip FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE,
    CONSTRAINT chk_checklist_kind CHECK (kind IN ('PACK', 'TODO')),
    CONSTRAINT chk_checklist_source CHECK (source IN ('USER', 'SUGGESTED', 'AI')),
    CONSTRAINT chk_checklist_category CHECK (category IS NULL OR category IN
        ('CLOTHING', 'TOILETRIES', 'HEALTH', 'DOCUMENTS', 'ELECTRONICS', 'MONEY', 'BOOKING', 'KIDS', 'OTHER'))
);

CREATE UNIQUE INDEX uq_checklist_trip_kind_title ON trip_checklist_items (trip_id, kind, lower(title));
CREATE INDEX idx_checklist_trip_order ON trip_checklist_items (trip_id, kind, order_index);

-- =============================================================================
-- 5. AI ASSISTANT, CONVERSATIONS, MESSAGES, TOOL EXECUTIONS & PROPOSALS
-- =============================================================================

CREATE TABLE conversations (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('CONV' || LPAD(nextval('seq_conversations')::text, 7, '0')),
    user_id VARCHAR(20) NOT NULL,
    trip_id VARCHAR(20) NOT NULL,
    title VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_conversations_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_conversations_trip FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
);

CREATE INDEX idx_conversations_trip_updated ON conversations (trip_id, updated_at DESC);
CREATE INDEX idx_conversations_user ON conversations (user_id);

CREATE TABLE messages (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('MSG' || LPAD(nextval('seq_messages')::text, 7, '0')),
    conversation_id VARCHAR(20) NOT NULL,
    role VARCHAR(12) NOT NULL,
    content TEXT,
    tool_calls_json JSONB,
    tool_call_id VARCHAR(64),
    token_usage JSONB,
    attachments_json JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_messages_conversation FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE,
    CONSTRAINT chk_messages_role CHECK (role IN ('SYSTEM', 'USER', 'ASSISTANT', 'TOOL'))
);

CREATE INDEX idx_messages_conversation_created ON messages (conversation_id, created_at);

CREATE TABLE ai_tool_executions (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('TOOL' || LPAD(nextval('seq_ai_tool_executions')::text, 7, '0')),
    conversation_id VARCHAR(20),
    message_id VARCHAR(20),
    trip_id VARCHAR(20),
    user_id VARCHAR(20),
    tool_name VARCHAR(64) NOT NULL,
    arguments JSONB,
    result JSONB,
    status VARCHAR(12) NOT NULL,
    error_message TEXT,
    execution_time_ms INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_ai_tool_executions_conversation FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE,
    CONSTRAINT fk_ai_tool_executions_message FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE SET NULL,
    CONSTRAINT fk_ai_tool_executions_trip FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE SET NULL,
    CONSTRAINT fk_ai_tool_executions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_ai_tool_executions_status CHECK (status IN ('OK', 'ERROR', 'TIMEOUT'))
);

CREATE INDEX idx_ai_tool_executions_user ON ai_tool_executions (user_id, created_at DESC);
CREATE INDEX idx_ai_tool_executions_tool ON ai_tool_executions (tool_name, created_at DESC);
CREATE INDEX idx_ai_tool_executions_conversation ON ai_tool_executions (conversation_id, created_at);
CREATE INDEX idx_ai_tool_executions_trip ON ai_tool_executions (trip_id, created_at DESC);

CREATE TABLE ai_proposals (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('PROP' || LPAD(nextval('seq_ai_proposals')::text, 7, '0')),
    trip_id VARCHAR(20) NOT NULL,
    conversation_id VARCHAR(20) NOT NULL,
    message_id VARCHAR(20),
    summary TEXT NOT NULL,
    changes_json JSONB NOT NULL,
    estimated_cost_delta BIGINT,
    travel_time_delta INTEGER,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    kind VARCHAR(12) NOT NULL DEFAULT 'ITINERARY',
    evidence_json JSONB,
    applied_seq BIGINT,
    undo_json JSONB,
    reverted_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ NOT NULL,
    applied_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_ai_proposals_trip FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE,
    CONSTRAINT fk_ai_proposals_conversation FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE,
    CONSTRAINT fk_ai_proposals_message FOREIGN KEY (message_id) REFERENCES messages(id) ON DELETE SET NULL,
    CONSTRAINT chk_ai_proposals_status CHECK (status IN ('PENDING', 'APPLIED', 'REJECTED', 'EXPIRED', 'REVERTED')),
    CONSTRAINT chk_ai_proposals_kind CHECK (kind IN ('ITINERARY', 'EXPENSE'))
);

CREATE INDEX idx_ai_proposals_trip_status ON ai_proposals (trip_id, status, created_at DESC);
CREATE INDEX idx_ai_proposals_conversation ON ai_proposals (conversation_id);

ALTER TABLE activities ADD CONSTRAINT fk_activities_from_proposal
    FOREIGN KEY (from_proposal_id) REFERENCES ai_proposals(id) ON DELETE SET NULL;
CREATE INDEX idx_activities_from_proposal ON activities (from_proposal_id) WHERE from_proposal_id IS NOT NULL;

-- =============================================================================
-- 6. KNOWLEDGE & COMMUNITY BLOG
-- =============================================================================

-- Bỏ dấu tiếng Việt để tìm kiếm không dấu ("san may" khớp "săn mây"); không cần extension unaccent.
CREATE OR REPLACE FUNCTION vn_fold(t TEXT) RETURNS TEXT LANGUAGE sql IMMUTABLE AS $$ SELECT translate(lower(t), 'àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđð', 'aaaaaaaaaaaaaaaaaeeeeeeeeeeeiiiiiooooooooooooooooouuuuuuuuuuuyyyyydd') $$;

CREATE TABLE destination_knowledge (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('KNOW' || LPAD(nextval('seq_destination_knowledge')::text, 7, '0')),
    destination_id VARCHAR(20),
    destination_name VARCHAR(160) NOT NULL,
    category VARCHAR(32) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    place_name VARCHAR(200),
    source_name VARCHAR(100),
    source_url TEXT,
    tags JSONB NOT NULL DEFAULT '[]',
    priority INTEGER NOT NULL DEFAULT 1,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_knowledge_destination FOREIGN KEY (destination_id) REFERENCES destinations(id) ON DELETE SET NULL,
    CONSTRAINT chk_knowledge_category CHECK (category IN ('FOOD', 'ACCOMMODATION', 'TRANSPORT', 'SIGHTSEEING', 'TIP', 'WARNING')),
    CONSTRAINT chk_knowledge_priority CHECK (priority BETWEEN 1 AND 3)
);

CREATE INDEX idx_destination_knowledge_dest ON destination_knowledge(destination_name, is_active);
CREATE INDEX idx_destination_knowledge_cat ON destination_knowledge(category);
CREATE INDEX idx_destination_knowledge_prio ON destination_knowledge(priority DESC, created_at DESC);
CREATE INDEX idx_destination_knowledge_dest_id ON destination_knowledge(destination_id, is_active);
CREATE INDEX idx_destination_knowledge_lower_name ON destination_knowledge(LOWER(destination_name)) WHERE destination_id IS NULL;

CREATE TABLE blog_posts (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('POST' || LPAD(nextval('seq_blog_posts')::text, 7, '0')),
    user_id VARCHAR(20) NOT NULL,
    trip_id VARCHAR(20),
    destination_name VARCHAR(160) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    photo_urls JSONB NOT NULL DEFAULT '[]', -- Mảng đường dẫn MinIO object storage (vd: ["posts/POST0000001/cover.jpg"])
    upvote_count INTEGER NOT NULL DEFAULT 0,
    comment_count INTEGER NOT NULL DEFAULT 0,
    converted_to_knowledge_id VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_blog_post_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_blog_post_trip FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE SET NULL,
    CONSTRAINT fk_blog_post_knowledge FOREIGN KEY (converted_to_knowledge_id) REFERENCES destination_knowledge(id) ON DELETE SET NULL
);

CREATE INDEX idx_blog_posts_dest ON blog_posts(destination_name, created_at DESC);
CREATE INDEX idx_blog_posts_user ON blog_posts(user_id, created_at DESC);
CREATE INDEX idx_blog_posts_upvotes ON blog_posts(upvote_count DESC, created_at DESC);

CREATE TABLE blog_comments (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('CMT' || LPAD(nextval('seq_blog_comments')::text, 7, '0')),
    post_id VARCHAR(20) NOT NULL,
    -- Trả lời một cấp: NULL là bình luận gốc, có giá trị là trả lời cho bình luận gốc đó
    parent_id VARCHAR(20),
    user_id VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    upvote_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_blog_comment_post FOREIGN KEY (post_id) REFERENCES blog_posts(id) ON DELETE CASCADE,
    CONSTRAINT fk_blog_comment_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_blog_comment_parent FOREIGN KEY (parent_id) REFERENCES blog_comments(id) ON DELETE CASCADE
);

CREATE INDEX idx_blog_comments_post ON blog_comments(post_id, created_at ASC);
CREATE INDEX idx_blog_comments_parent ON blog_comments(parent_id);

-- Gộp lượt thích bài viết (blog_post_upvotes) và bình luận (blog_comment_upvotes)
CREATE TABLE blog_upvotes (
    id VARCHAR(20) PRIMARY KEY DEFAULT ('UPV' || LPAD(nextval('seq_blog_upvotes')::text, 7, '0')),
    user_id VARCHAR(20) NOT NULL,
    post_id VARCHAR(20),
    comment_id VARCHAR(20),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_blog_upvote_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_blog_upvote_post FOREIGN KEY (post_id) REFERENCES blog_posts(id) ON DELETE CASCADE,
    CONSTRAINT fk_blog_upvote_comment FOREIGN KEY (comment_id) REFERENCES blog_comments(id) ON DELETE CASCADE,
    CONSTRAINT chk_blog_upvotes_target CHECK ((post_id IS NOT NULL AND comment_id IS NULL) OR (post_id IS NULL AND comment_id IS NOT NULL)),
    CONSTRAINT uq_blog_upvotes_user_post UNIQUE (user_id, post_id),
    CONSTRAINT uq_blog_upvotes_user_comment UNIQUE (user_id, comment_id)
);

CREATE INDEX idx_blog_upvotes_post ON blog_upvotes(post_id) WHERE post_id IS NOT NULL;
CREATE INDEX idx_blog_upvotes_comment ON blog_upvotes(comment_id) WHERE comment_id IS NOT NULL;

-- =============================================================================
-- 6b. TRANSPORT LOOKUP CACHE
-- Kết quả tra Google Routes API / Places (chặng liên tỉnh, sân bay gần nhất) và geocode nơi xuất phát.
-- Chỉ là cache tự điền khi chạy, không seed; xoá bảng thì hệ thống tự tra lại.
-- =============================================================================

CREATE TABLE transport_lookup_cache (
    kind VARCHAR(16) NOT NULL,
    cache_key VARCHAR(160) NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (kind, cache_key),
    CONSTRAINT chk_transport_cache_kind CHECK (kind IN ('LEG', 'AIRPORT', 'GEOCODE'))
);

-- =============================================================================
-- 7. SEED DATA (POPULAR DESTINATIONS)
-- =============================================================================

INSERT INTO destinations (provider, name, country, latitude, longitude, timezone, metadata)
VALUES
    ('MANUAL', 'Đà Nẵng', 'Việt Nam', 16.054407, 108.202167, 'Asia/Ho_Chi_Minh', '{"region": "Central", "description": "Coastal city famous for My Khe Beach, Ba Na Hills, Dragon Bridge, and rich culinary culture."}'),
    ('MANUAL', 'Hội An', 'Việt Nam', 15.880058, 108.338047, 'Asia/Ho_Chi_Minh', '{"region": "Central", "description": "UNESCO World Heritage ancient town with lantern-lit streets and historic architecture."}'),
    ('MANUAL', 'Huế', 'Việt Nam', 16.463713, 107.590866, 'Asia/Ho_Chi_Minh', '{"region": "Central", "description": "Historic imperial capital with royal palaces, tombs, and traditional royal cuisine."}'),
    ('MANUAL', 'Hà Nội', 'Việt Nam', 21.028511, 105.854167, 'Asia/Ho_Chi_Minh', '{"region": "North", "description": "Thousand-year-old capital with French quarter, Old Quarter, and famous street food culture."}'),
    ('MANUAL', 'Hạ Long', 'Việt Nam', 20.950454, 107.073364, 'Asia/Ho_Chi_Minh', '{"region": "North", "description": "World wonder bay featuring thousands of limestone karsts and emerald waters."}'),
    ('MANUAL', 'Sa Pa', 'Việt Nam', 22.336361, 103.843773, 'Asia/Ho_Chi_Minh', '{"region": "North", "description": "Mountain town famed for terraced rice paddies, Fansipan peak, and ethnic minority culture."}'),
    ('MANUAL', 'Ninh Bình', 'Việt Nam', 20.250614, 105.974457, 'Asia/Ho_Chi_Minh', '{"region": "North", "description": "Ha Long Bay on land featuring Trang An landscape complex, caves, and boat tours."}'),
    ('MANUAL', 'TP. Hồ Chí Minh', 'Việt Nam', 10.823099, 106.629664, 'Asia/Ho_Chi_Minh', '{"region": "South", "description": "Dynamic economic powerhouse with buzzing nightlife, skyscrapers, and vibrant cafe culture."}'),
    ('MANUAL', 'Đà Lạt', 'Việt Nam', 11.940419, 108.458313, 'Asia/Ho_Chi_Minh', '{"region": "Central Highlands", "description": "City of Eternal Spring with pine hills, cool weather, flower valleys, and romance."}'),
    ('MANUAL', 'Nha Trang', 'Việt Nam', 12.238791, 109.196749, 'Asia/Ho_Chi_Minh', '{"region": "Central", "description": "Famous beach resort with diving sites, islands, amusement parks, and seafood."}'),
    ('MANUAL', 'Phú Quốc', 'Việt Nam', 10.289879, 103.984020, 'Asia/Ho_Chi_Minh', '{"region": "South", "description": "Tropical paradise island known for white sand beaches, sunset views, and luxury resorts."}'),
    ('MANUAL', 'Quy Nhơn', 'Việt Nam', 13.782967, 109.219666, 'Asia/Ho_Chi_Minh', '{"region": "Central", "description": "Pristine coastal destination with Ky Co beach, Eo Gio, and Cham heritage."}'),
    ('MANUAL', 'Cần Thơ', 'Việt Nam', 10.045162, 105.746857, 'Asia/Ho_Chi_Minh', '{"region": "South", "description": "Heart of the Mekong Delta famous for Cai Rang floating market and fruit orchards."}'),
    ('MANUAL', 'Vũng Tàu', 'Việt Nam', 10.345991, 107.084267, 'Asia/Ho_Chi_Minh', '{"region": "South", "description": "Popular weekend coastal getaway near Ho Chi Minh City."}'),
    ('MANUAL', 'Phan Thiết', 'Việt Nam', 10.980461, 108.261475, 'Asia/Ho_Chi_Minh', '{"region": "South", "description": "Coastal town famed for Mui Ne red and white sand dunes, resorts, and water sports."}')
ON CONFLICT (country, name) WHERE external_id IS NULL DO NOTHING;
