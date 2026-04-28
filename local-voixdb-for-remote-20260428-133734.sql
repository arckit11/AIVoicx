--
-- PostgreSQL database dump
--

\restrict 6cQoCjpoRRjXwqQO7AKM61mDh7sepH5WtHvgRMTkTylDLXjdAf33Ul96Xo6mmA1

-- Dumped from database version 18.3
-- Dumped by pg_dump version 18.3

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

DROP POLICY IF EXISTS tenant_users ON public.users;
DROP POLICY IF EXISTS tenant_user_memory ON public.user_memory;
DROP POLICY IF EXISTS tenant_summaries ON public.summaries;
DROP POLICY IF EXISTS tenant_sessions ON public.sessions;
DROP POLICY IF EXISTS tenant_routing_logs ON public.model_routing_logs;
DROP POLICY IF EXISTS tenant_memory_snapshots ON public.memory_snapshots;
DROP POLICY IF EXISTS tenant_conversation_turns ON public.conversation_turns;
DROP POLICY IF EXISTS tenant_conversation_sessions ON public.conversation_sessions;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.user_memory DROP CONSTRAINT IF EXISTS user_memory_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.user_memory DROP CONSTRAINT IF EXISTS user_memory_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.summaries DROP CONSTRAINT IF EXISTS summaries_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.summaries DROP CONSTRAINT IF EXISTS summaries_session_id_fkey;
ALTER TABLE IF EXISTS ONLY public.sessions DROP CONSTRAINT IF EXISTS sessions_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.sessions DROP CONSTRAINT IF EXISTS sessions_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.model_routing_logs DROP CONSTRAINT IF EXISTS model_routing_logs_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.memory_snapshots DROP CONSTRAINT IF EXISTS memory_snapshots_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.memory_snapshots DROP CONSTRAINT IF EXISTS memory_snapshots_session_id_fkey;
ALTER TABLE IF EXISTS ONLY public.execution_traces DROP CONSTRAINT IF EXISTS execution_traces_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.execution_traces DROP CONSTRAINT IF EXISTS execution_traces_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.conversation_turns DROP CONSTRAINT IF EXISTS conversation_turns_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.conversation_turns DROP CONSTRAINT IF EXISTS conversation_turns_session_id_fkey;
ALTER TABLE IF EXISTS ONLY public.conversation_sessions DROP CONSTRAINT IF EXISTS conversation_sessions_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY core_schema.session DROP CONSTRAINT IF EXISTS session_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY core_schema.memory_context DROP CONSTRAINT IF EXISTS memory_context_session_id_fkey;
ALTER TABLE IF EXISTS ONLY core_schema.execution_log DROP CONSTRAINT IF EXISTS execution_log_decision_id_fkey;
ALTER TABLE IF EXISTS ONLY core_schema.event_log DROP CONSTRAINT IF EXISTS event_log_session_id_fkey;
ALTER TABLE IF EXISTS ONLY core_schema.decision_log DROP CONSTRAINT IF EXISTS decision_log_session_id_fkey;
ALTER TABLE IF EXISTS ONLY core_schema.conversation_turn DROP CONSTRAINT IF EXISTS conversation_turn_session_id_fkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.order_item DROP CONSTRAINT IF EXISTS order_item_product_id_fkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.order_item DROP CONSTRAINT IF EXISTS order_item_order_id_fkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.inventory DROP CONSTRAINT IF EXISTS inventory_product_id_fkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.cart_item DROP CONSTRAINT IF EXISTS cart_item_product_id_fkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.cart_item DROP CONSTRAINT IF EXISTS cart_item_cart_id_fkey;
DROP TRIGGER IF EXISTS audit_events_no_update ON public.audit_events;
DROP TRIGGER IF EXISTS audit_events_no_delete ON public.audit_events;
DROP INDEX IF EXISTS public.idx_users_tenant;
DROP INDEX IF EXISTS public.idx_user_memory_tenant_user;
DROP INDEX IF EXISTS public.idx_tenants_slug;
DROP INDEX IF EXISTS public.idx_summaries_tenant_session;
DROP INDEX IF EXISTS public.idx_summaries_created;
DROP INDEX IF EXISTS public.idx_snapshots_tenant_session;
DROP INDEX IF EXISTS public.idx_snapshots_created;
DROP INDEX IF EXISTS public.idx_sessions_user;
DROP INDEX IF EXISTS public.idx_sessions_tenant;
DROP INDEX IF EXISTS public.idx_sessions_last_active;
DROP INDEX IF EXISTS public.idx_execution_traces_tenant_user;
DROP INDEX IF EXISTS public.idx_execution_traces_status;
DROP INDEX IF EXISTS public.idx_execution_traces_started_at;
DROP INDEX IF EXISTS public.idx_execution_traces_session_id;
DROP INDEX IF EXISTS public.idx_execution_traces_replayed_at;
DROP INDEX IF EXISTS public.idx_execution_traces_execution_id;
DROP INDEX IF EXISTS public.idx_execution_step_logs_step_number;
DROP INDEX IF EXISTS public.idx_execution_step_logs_session_id;
DROP INDEX IF EXISTS public.idx_execution_step_logs_execution_id;
DROP INDEX IF EXISTS public.idx_execution_step_logs_agent_version;
DROP INDEX IF EXISTS public.idx_conversation_sessions_user;
DROP INDEX IF EXISTS public.idx_conversation_sessions_tenant;
DROP INDEX IF EXISTS public.idx_conversation_sessions_created;
DROP INDEX IF EXISTS public.idx_conv_turns_tenant_session;
DROP INDEX IF EXISTS public.idx_conv_turns_created;
DROP INDEX IF EXISTS public.idx_audit_events_session_id;
DROP INDEX IF EXISTS public.idx_audit_events_execution_id;
DROP INDEX IF EXISTS public.idx_audit_events_category_type;
DROP INDEX IF EXISTS public.idx_audit_events_agent_version;
DROP INDEX IF EXISTS public.idx_audit_events_agent_id;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_tenant_id_external_id_key;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_pkey;
ALTER TABLE IF EXISTS ONLY public.user_memory DROP CONSTRAINT IF EXISTS user_memory_tenant_id_user_id_memory_type_key;
ALTER TABLE IF EXISTS ONLY public.user_memory DROP CONSTRAINT IF EXISTS user_memory_pkey;
ALTER TABLE IF EXISTS ONLY public.tenants DROP CONSTRAINT IF EXISTS tenants_slug_key;
ALTER TABLE IF EXISTS ONLY public.tenants DROP CONSTRAINT IF EXISTS tenants_pkey;
ALTER TABLE IF EXISTS ONLY public.summaries DROP CONSTRAINT IF EXISTS summaries_pkey;
ALTER TABLE IF EXISTS ONLY public.sessions DROP CONSTRAINT IF EXISTS sessions_pkey;
ALTER TABLE IF EXISTS ONLY public.model_routing_logs DROP CONSTRAINT IF EXISTS model_routing_logs_pkey;
ALTER TABLE IF EXISTS ONLY public.memory_snapshots DROP CONSTRAINT IF EXISTS memory_snapshots_pkey;
ALTER TABLE IF EXISTS ONLY public.flyway_schema_history DROP CONSTRAINT IF EXISTS flyway_schema_history_pkey;
ALTER TABLE IF EXISTS ONLY public.execution_traces DROP CONSTRAINT IF EXISTS execution_traces_pkey;
ALTER TABLE IF EXISTS ONLY public.execution_traces DROP CONSTRAINT IF EXISTS execution_traces_execution_id_key;
ALTER TABLE IF EXISTS ONLY public.execution_step_logs DROP CONSTRAINT IF EXISTS execution_step_logs_pkey;
ALTER TABLE IF EXISTS ONLY public.conversation_turns DROP CONSTRAINT IF EXISTS conversation_turns_pkey;
ALTER TABLE IF EXISTS ONLY public.conversation_sessions DROP CONSTRAINT IF EXISTS conversation_sessions_pkey;
ALTER TABLE IF EXISTS ONLY public.audit_events DROP CONSTRAINT IF EXISTS audit_events_pkey;
ALTER TABLE IF EXISTS ONLY identity_schema.users DROP CONSTRAINT IF EXISTS users_pkey;
ALTER TABLE IF EXISTS ONLY identity_schema.users DROP CONSTRAINT IF EXISTS users_email_key;
ALTER TABLE IF EXISTS ONLY core_schema.tenant DROP CONSTRAINT IF EXISTS tenant_pkey;
ALTER TABLE IF EXISTS ONLY core_schema.session DROP CONSTRAINT IF EXISTS session_pkey;
ALTER TABLE IF EXISTS ONLY core_schema.memory_context DROP CONSTRAINT IF EXISTS memory_context_pkey;
ALTER TABLE IF EXISTS ONLY core_schema.execution_log DROP CONSTRAINT IF EXISTS execution_log_pkey;
ALTER TABLE IF EXISTS ONLY core_schema.execution_log DROP CONSTRAINT IF EXISTS execution_log_decision_id_key;
ALTER TABLE IF EXISTS ONLY core_schema.event_log DROP CONSTRAINT IF EXISTS event_log_pkey;
ALTER TABLE IF EXISTS ONLY core_schema.decision_log DROP CONSTRAINT IF EXISTS decision_log_pkey;
ALTER TABLE IF EXISTS ONLY core_schema.conversation_turn DROP CONSTRAINT IF EXISTS conversation_turn_pkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.product DROP CONSTRAINT IF EXISTS product_pkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.orders DROP CONSTRAINT IF EXISTS orders_pkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.order_item DROP CONSTRAINT IF EXISTS order_item_pkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.inventory DROP CONSTRAINT IF EXISTS inventory_pkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.cart DROP CONSTRAINT IF EXISTS cart_pkey;
ALTER TABLE IF EXISTS ONLY commerce_schema.cart_item DROP CONSTRAINT IF EXISTS cart_item_pkey;
ALTER TABLE IF EXISTS public.model_routing_logs ALTER COLUMN id DROP DEFAULT;
DROP TABLE IF EXISTS public.users;
DROP TABLE IF EXISTS public.user_memory;
DROP TABLE IF EXISTS public.tenants;
DROP TABLE IF EXISTS public.summaries;
DROP TABLE IF EXISTS public.sessions;
DROP SEQUENCE IF EXISTS public.model_routing_logs_id_seq;
DROP TABLE IF EXISTS public.model_routing_logs;
DROP TABLE IF EXISTS public.memory_snapshots;
DROP TABLE IF EXISTS public.flyway_schema_history;
DROP TABLE IF EXISTS public.execution_traces;
DROP TABLE IF EXISTS public.execution_step_logs;
DROP TABLE IF EXISTS public.conversation_turns;
DROP TABLE IF EXISTS public.conversation_sessions;
DROP TABLE IF EXISTS public.audit_events;
DROP TABLE IF EXISTS identity_schema.users;
DROP TABLE IF EXISTS core_schema.tenant;
DROP TABLE IF EXISTS core_schema.session;
DROP TABLE IF EXISTS core_schema.memory_context;
DROP TABLE IF EXISTS core_schema.execution_log;
DROP TABLE IF EXISTS core_schema.event_log;
DROP TABLE IF EXISTS core_schema.decision_log;
DROP TABLE IF EXISTS core_schema.conversation_turn;
DROP TABLE IF EXISTS commerce_schema.product;
DROP TABLE IF EXISTS commerce_schema.orders;
DROP TABLE IF EXISTS commerce_schema.order_item;
DROP TABLE IF EXISTS commerce_schema.inventory;
DROP TABLE IF EXISTS commerce_schema.cart_item;
DROP TABLE IF EXISTS commerce_schema.cart;
DROP FUNCTION IF EXISTS public.prevent_audit_event_mutation();
DROP EXTENSION IF EXISTS pgcrypto;
-- *not* dropping schema, since initdb creates it
DROP SCHEMA IF EXISTS identity_schema;
DROP SCHEMA IF EXISTS core_schema;
DROP SCHEMA IF EXISTS commerce_schema;
--
-- Name: commerce_schema; Type: SCHEMA; Schema: -; Owner: -
--

CREATE SCHEMA commerce_schema;


--
-- Name: core_schema; Type: SCHEMA; Schema: -; Owner: -
--

CREATE SCHEMA core_schema;


--
-- Name: identity_schema; Type: SCHEMA; Schema: -; Owner: -
--

CREATE SCHEMA identity_schema;


--
-- Name: public; Type: SCHEMA; Schema: -; Owner: -
--

-- *not* creating schema, since initdb creates it


--
-- Name: pgcrypto; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS pgcrypto WITH SCHEMA public;


--
-- Name: EXTENSION pgcrypto; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION pgcrypto IS 'cryptographic functions';


--
-- Name: prevent_audit_event_mutation(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.prevent_audit_event_mutation() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    RAISE EXCEPTION 'audit_events is append-only and immutable';
END;
$$;


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: cart; Type: TABLE; Schema: commerce_schema; Owner: -
--

CREATE TABLE commerce_schema.cart (
    cart_id uuid NOT NULL,
    user_id uuid,
    created_at timestamp without time zone,
    updated_at timestamp without time zone
);


--
-- Name: cart_item; Type: TABLE; Schema: commerce_schema; Owner: -
--

CREATE TABLE commerce_schema.cart_item (
    cart_item_id uuid NOT NULL,
    cart_id uuid,
    product_id uuid,
    quantity integer,
    price_snapshot numeric
);


--
-- Name: inventory; Type: TABLE; Schema: commerce_schema; Owner: -
--

CREATE TABLE commerce_schema.inventory (
    product_id uuid NOT NULL,
    stock integer,
    updated_at timestamp without time zone
);


--
-- Name: order_item; Type: TABLE; Schema: commerce_schema; Owner: -
--

CREATE TABLE commerce_schema.order_item (
    order_item_id uuid NOT NULL,
    order_id uuid,
    product_id uuid,
    quantity integer,
    price numeric
);


--
-- Name: orders; Type: TABLE; Schema: commerce_schema; Owner: -
--

CREATE TABLE commerce_schema.orders (
    order_id uuid NOT NULL,
    user_id uuid,
    total_amount numeric,
    status character varying,
    created_at timestamp without time zone
);


--
-- Name: product; Type: TABLE; Schema: commerce_schema; Owner: -
--

CREATE TABLE commerce_schema.product (
    product_id uuid NOT NULL,
    name character varying,
    description text,
    price numeric,
    category character varying,
    attributes jsonb,
    created_at timestamp without time zone
);


--
-- Name: conversation_turn; Type: TABLE; Schema: core_schema; Owner: -
--

CREATE TABLE core_schema.conversation_turn (
    turn_id uuid NOT NULL,
    session_id uuid,
    user_input text,
    ai_response text,
    created_at timestamp without time zone
);


--
-- Name: decision_log; Type: TABLE; Schema: core_schema; Owner: -
--

CREATE TABLE core_schema.decision_log (
    decision_id uuid NOT NULL,
    session_id uuid,
    action_enum character varying,
    payload jsonb,
    status character varying,
    reason text,
    created_at timestamp without time zone
);


--
-- Name: event_log; Type: TABLE; Schema: core_schema; Owner: -
--

CREATE TABLE core_schema.event_log (
    event_id uuid NOT NULL,
    session_id uuid,
    event_type character varying,
    payload jsonb,
    created_at timestamp without time zone
);


--
-- Name: execution_log; Type: TABLE; Schema: core_schema; Owner: -
--

CREATE TABLE core_schema.execution_log (
    execution_id uuid NOT NULL,
    decision_id uuid,
    execution_status character varying,
    response_payload jsonb,
    created_at timestamp without time zone
);


--
-- Name: memory_context; Type: TABLE; Schema: core_schema; Owner: -
--

CREATE TABLE core_schema.memory_context (
    memory_id uuid NOT NULL,
    session_id uuid,
    key character varying,
    value text,
    created_at timestamp without time zone,
    updated_at timestamp without time zone
);


--
-- Name: session; Type: TABLE; Schema: core_schema; Owner: -
--

CREATE TABLE core_schema.session (
    session_id uuid NOT NULL,
    tenant_id uuid,
    user_id uuid,
    status character varying,
    created_at timestamp without time zone,
    updated_at timestamp without time zone
);


--
-- Name: tenant; Type: TABLE; Schema: core_schema; Owner: -
--

CREATE TABLE core_schema.tenant (
    tenant_id uuid NOT NULL,
    metadata jsonb,
    created_at timestamp without time zone
);


--
-- Name: users; Type: TABLE; Schema: identity_schema; Owner: -
--

CREATE TABLE identity_schema.users (
    user_id uuid NOT NULL,
    tenant_id uuid,
    email character varying NOT NULL,
    phone character varying,
    password_hash text NOT NULL,
    status character varying,
    created_at timestamp without time zone,
    updated_at timestamp without time zone,
    roles character varying(255) DEFAULT 'USER'::character varying NOT NULL
);


--
-- Name: audit_events; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.audit_events (
    id character varying(64) NOT NULL,
    execution_id character varying(255),
    session_id character varying(255) NOT NULL,
    tenant_id character varying(255),
    agent_id character varying(255) NOT NULL,
    event_category character varying(64) NOT NULL,
    event_type character varying(255) NOT NULL,
    step_name character varying(255) NOT NULL,
    "timestamp" timestamp with time zone DEFAULT now() NOT NULL,
    status character varying(64) NOT NULL,
    input_payload text,
    output_payload text,
    metadata text,
    agent_version character varying(64)
);


--
-- Name: conversation_sessions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.conversation_sessions (
    session_id uuid DEFAULT gen_random_uuid() NOT NULL,
    tenant_id uuid NOT NULL,
    user_id character varying(255) NOT NULL,
    channel character varying(32) NOT NULL,
    status character varying(32) NOT NULL,
    correlation_id uuid NOT NULL,
    metadata jsonb DEFAULT '{}'::jsonb NOT NULL,
    closed_at timestamp with time zone,
    close_reason character varying(255),
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: conversation_turns; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.conversation_turns (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    tenant_id uuid NOT NULL,
    session_id uuid NOT NULL,
    role character varying(32) NOT NULL,
    turn_type character varying(32) DEFAULT 'message'::character varying NOT NULL,
    content text NOT NULL,
    metadata jsonb,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: execution_step_logs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.execution_step_logs (
    id character varying(64) NOT NULL,
    execution_id character varying(255) NOT NULL,
    step_number integer NOT NULL,
    step_name character varying(255) NOT NULL,
    "timestamp" timestamp with time zone DEFAULT now() NOT NULL,
    status character varying(32) NOT NULL,
    input_payload text,
    output_payload text,
    error_message text,
    session_id character varying(255),
    agent_id character varying(255),
    agent_version character varying(64)
);


--
-- Name: execution_traces; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.execution_traces (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    execution_id character varying(255) NOT NULL,
    session_id character varying(255) NOT NULL,
    tenant_id uuid NOT NULL,
    user_id uuid NOT NULL,
    total_steps integer DEFAULT 0,
    completed_steps integer DEFAULT 0,
    failed_steps integer DEFAULT 0,
    status character varying(32) DEFAULT 'RECORDING'::character varying NOT NULL,
    started_at timestamp with time zone DEFAULT now() NOT NULL,
    completed_at timestamp with time zone,
    replayed_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.flyway_schema_history (
    installed_rank integer NOT NULL,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone DEFAULT now() NOT NULL,
    execution_time integer NOT NULL,
    success boolean NOT NULL
);


--
-- Name: memory_snapshots; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.memory_snapshots (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    tenant_id uuid NOT NULL,
    session_id uuid NOT NULL,
    context jsonb DEFAULT '{}'::jsonb NOT NULL,
    token_count integer,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: model_routing_logs; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.model_routing_logs (
    id integer NOT NULL,
    tenant_id uuid,
    "timestamp" timestamp with time zone DEFAULT now() NOT NULL,
    request_id character varying(255) NOT NULL,
    model_name character varying(100) NOT NULL,
    routing_reason character varying(255),
    input_type character varying(50),
    user_id uuid
);


--
-- Name: model_routing_logs_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.model_routing_logs_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: model_routing_logs_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.model_routing_logs_id_seq OWNED BY public.model_routing_logs.id;


--
-- Name: sessions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.sessions (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    tenant_id uuid NOT NULL,
    user_id uuid NOT NULL,
    started_at timestamp with time zone DEFAULT now() NOT NULL,
    last_active_at timestamp with time zone DEFAULT now() NOT NULL,
    ended_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: summaries; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.summaries (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    tenant_id uuid NOT NULL,
    session_id uuid NOT NULL,
    summary text NOT NULL,
    token_count integer,
    source_type character varying(32) DEFAULT 'pruning'::character varying NOT NULL,
    metadata jsonb,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: tenants; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.tenants (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    name character varying(255) NOT NULL,
    slug character varying(100) NOT NULL,
    plan character varying(50) DEFAULT 'free'::character varying NOT NULL,
    active boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: user_memory; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.user_memory (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    tenant_id uuid NOT NULL,
    user_id uuid NOT NULL,
    memory_type character varying(64) DEFAULT 'preferences'::character varying NOT NULL,
    memory_data jsonb DEFAULT '{}'::jsonb NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    tenant_id uuid NOT NULL,
    external_id character varying(255) NOT NULL,
    display_name character varying(255),
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: model_routing_logs id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.model_routing_logs ALTER COLUMN id SET DEFAULT nextval('public.model_routing_logs_id_seq'::regclass);


--
-- Data for Name: cart; Type: TABLE DATA; Schema: commerce_schema; Owner: -
--

COPY commerce_schema.cart (cart_id, user_id, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: cart_item; Type: TABLE DATA; Schema: commerce_schema; Owner: -
--

COPY commerce_schema.cart_item (cart_item_id, cart_id, product_id, quantity, price_snapshot) FROM stdin;
\.


--
-- Data for Name: inventory; Type: TABLE DATA; Schema: commerce_schema; Owner: -
--

COPY commerce_schema.inventory (product_id, stock, updated_at) FROM stdin;
\.


--
-- Data for Name: order_item; Type: TABLE DATA; Schema: commerce_schema; Owner: -
--

COPY commerce_schema.order_item (order_item_id, order_id, product_id, quantity, price) FROM stdin;
\.


--
-- Data for Name: orders; Type: TABLE DATA; Schema: commerce_schema; Owner: -
--

COPY commerce_schema.orders (order_id, user_id, total_amount, status, created_at) FROM stdin;
\.


--
-- Data for Name: product; Type: TABLE DATA; Schema: commerce_schema; Owner: -
--

COPY commerce_schema.product (product_id, name, description, price, category, attributes, created_at) FROM stdin;
\.


--
-- Data for Name: conversation_turn; Type: TABLE DATA; Schema: core_schema; Owner: -
--

COPY core_schema.conversation_turn (turn_id, session_id, user_input, ai_response, created_at) FROM stdin;
\.


--
-- Data for Name: decision_log; Type: TABLE DATA; Schema: core_schema; Owner: -
--

COPY core_schema.decision_log (decision_id, session_id, action_enum, payload, status, reason, created_at) FROM stdin;
\.


--
-- Data for Name: event_log; Type: TABLE DATA; Schema: core_schema; Owner: -
--

COPY core_schema.event_log (event_id, session_id, event_type, payload, created_at) FROM stdin;
\.


--
-- Data for Name: execution_log; Type: TABLE DATA; Schema: core_schema; Owner: -
--

COPY core_schema.execution_log (execution_id, decision_id, execution_status, response_payload, created_at) FROM stdin;
\.


--
-- Data for Name: memory_context; Type: TABLE DATA; Schema: core_schema; Owner: -
--

COPY core_schema.memory_context (memory_id, session_id, key, value, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: session; Type: TABLE DATA; Schema: core_schema; Owner: -
--

COPY core_schema.session (session_id, tenant_id, user_id, status, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: tenant; Type: TABLE DATA; Schema: core_schema; Owner: -
--

COPY core_schema.tenant (tenant_id, metadata, created_at) FROM stdin;
\.


--
-- Data for Name: users; Type: TABLE DATA; Schema: identity_schema; Owner: -
--

COPY identity_schema.users (user_id, tenant_id, email, phone, password_hash, status, created_at, updated_at, roles) FROM stdin;
\.


--
-- Data for Name: audit_events; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.audit_events (id, execution_id, session_id, tenant_id, agent_id, event_category, event_type, step_name, "timestamp", status, input_payload, output_payload, metadata, agent_version) FROM stdin;
\.


--
-- Data for Name: conversation_sessions; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.conversation_sessions (session_id, tenant_id, user_id, channel, status, correlation_id, metadata, closed_at, close_reason, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: conversation_turns; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.conversation_turns (id, tenant_id, session_id, role, turn_type, content, metadata, created_at) FROM stdin;
\.


--
-- Data for Name: execution_step_logs; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.execution_step_logs (id, execution_id, step_number, step_name, "timestamp", status, input_payload, output_payload, error_message, session_id, agent_id, agent_version) FROM stdin;
\.


--
-- Data for Name: execution_traces; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.execution_traces (id, execution_id, session_id, tenant_id, user_id, total_steps, completed_steps, failed_steps, status, started_at, completed_at, replayed_at, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: flyway_schema_history; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) FROM stdin;
1	1	create core tables	SQL	V1__create_core_tables.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
2	2	create commerce tables	SQL	V2__create_commerce_tables.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
3	3	enable rls	SQL	V3__enable_rls.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
4	5	create execution traces if missing	SQL	V5__create_execution_traces_if_missing.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
5	6	create execution step logs if missing	SQL	V6__create_execution_step_logs_if_missing.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
6	7	create audit events if missing	SQL	V7__create_audit_events_if_missing.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
7	8	add roles to identity users if missing	SQL	V8__add_roles_to_identity_users_if_missing.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
8	9	add agent version to execution logs	SQL	V9__add_agent_version_to_execution_logs.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
9	10	create conversation sessions	SQL	V10__create_conversation_sessions.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
10	11	seed default tenant	SQL	V11__seed_default_tenant.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
11	12	add roles to identity users	SQL	V12__add_roles_to_identity_users.sql	\N	voixuser	2026-04-28 13:35:13.832008	0	t
\.


--
-- Data for Name: memory_snapshots; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.memory_snapshots (id, tenant_id, session_id, context, token_count, created_at) FROM stdin;
\.


--
-- Data for Name: model_routing_logs; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.model_routing_logs (id, tenant_id, "timestamp", request_id, model_name, routing_reason, input_type, user_id) FROM stdin;
\.


--
-- Data for Name: sessions; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.sessions (id, tenant_id, user_id, started_at, last_active_at, ended_at, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: summaries; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.summaries (id, tenant_id, session_id, summary, token_count, source_type, metadata, created_at) FROM stdin;
\.


--
-- Data for Name: tenants; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.tenants (id, name, slug, plan, active, created_at, updated_at) FROM stdin;
00000000-0000-0000-0000-000000000000	Default Tenant	default	free	t	2026-04-28 13:35:13.571721+05:30	2026-04-28 13:35:13.571721+05:30
\.


--
-- Data for Name: user_memory; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.user_memory (id, tenant_id, user_id, memory_type, memory_data, created_at, updated_at) FROM stdin;
\.


--
-- Data for Name: users; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.users (id, tenant_id, external_id, display_name, created_at, updated_at) FROM stdin;
\.


--
-- Name: model_routing_logs_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.model_routing_logs_id_seq', 1, false);


--
-- Name: cart_item cart_item_pkey; Type: CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.cart_item
    ADD CONSTRAINT cart_item_pkey PRIMARY KEY (cart_item_id);


--
-- Name: cart cart_pkey; Type: CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.cart
    ADD CONSTRAINT cart_pkey PRIMARY KEY (cart_id);


--
-- Name: inventory inventory_pkey; Type: CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.inventory
    ADD CONSTRAINT inventory_pkey PRIMARY KEY (product_id);


--
-- Name: order_item order_item_pkey; Type: CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.order_item
    ADD CONSTRAINT order_item_pkey PRIMARY KEY (order_item_id);


--
-- Name: orders orders_pkey; Type: CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.orders
    ADD CONSTRAINT orders_pkey PRIMARY KEY (order_id);


--
-- Name: product product_pkey; Type: CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.product
    ADD CONSTRAINT product_pkey PRIMARY KEY (product_id);


--
-- Name: conversation_turn conversation_turn_pkey; Type: CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.conversation_turn
    ADD CONSTRAINT conversation_turn_pkey PRIMARY KEY (turn_id);


--
-- Name: decision_log decision_log_pkey; Type: CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.decision_log
    ADD CONSTRAINT decision_log_pkey PRIMARY KEY (decision_id);


--
-- Name: event_log event_log_pkey; Type: CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.event_log
    ADD CONSTRAINT event_log_pkey PRIMARY KEY (event_id);


--
-- Name: execution_log execution_log_decision_id_key; Type: CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.execution_log
    ADD CONSTRAINT execution_log_decision_id_key UNIQUE (decision_id);


--
-- Name: execution_log execution_log_pkey; Type: CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.execution_log
    ADD CONSTRAINT execution_log_pkey PRIMARY KEY (execution_id);


--
-- Name: memory_context memory_context_pkey; Type: CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.memory_context
    ADD CONSTRAINT memory_context_pkey PRIMARY KEY (memory_id);


--
-- Name: session session_pkey; Type: CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.session
    ADD CONSTRAINT session_pkey PRIMARY KEY (session_id);


--
-- Name: tenant tenant_pkey; Type: CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.tenant
    ADD CONSTRAINT tenant_pkey PRIMARY KEY (tenant_id);


--
-- Name: users users_email_key; Type: CONSTRAINT; Schema: identity_schema; Owner: -
--

ALTER TABLE ONLY identity_schema.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: identity_schema; Owner: -
--

ALTER TABLE ONLY identity_schema.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (user_id);


--
-- Name: audit_events audit_events_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_events
    ADD CONSTRAINT audit_events_pkey PRIMARY KEY (id);


--
-- Name: conversation_sessions conversation_sessions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conversation_sessions
    ADD CONSTRAINT conversation_sessions_pkey PRIMARY KEY (session_id);


--
-- Name: conversation_turns conversation_turns_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conversation_turns
    ADD CONSTRAINT conversation_turns_pkey PRIMARY KEY (id);


--
-- Name: execution_step_logs execution_step_logs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.execution_step_logs
    ADD CONSTRAINT execution_step_logs_pkey PRIMARY KEY (id);


--
-- Name: execution_traces execution_traces_execution_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.execution_traces
    ADD CONSTRAINT execution_traces_execution_id_key UNIQUE (execution_id);


--
-- Name: execution_traces execution_traces_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.execution_traces
    ADD CONSTRAINT execution_traces_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history flyway_schema_history_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pkey PRIMARY KEY (installed_rank);


--
-- Name: memory_snapshots memory_snapshots_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.memory_snapshots
    ADD CONSTRAINT memory_snapshots_pkey PRIMARY KEY (id);


--
-- Name: model_routing_logs model_routing_logs_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.model_routing_logs
    ADD CONSTRAINT model_routing_logs_pkey PRIMARY KEY (id);


--
-- Name: sessions sessions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sessions
    ADD CONSTRAINT sessions_pkey PRIMARY KEY (id);


--
-- Name: summaries summaries_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.summaries
    ADD CONSTRAINT summaries_pkey PRIMARY KEY (id);


--
-- Name: tenants tenants_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tenants
    ADD CONSTRAINT tenants_pkey PRIMARY KEY (id);


--
-- Name: tenants tenants_slug_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tenants
    ADD CONSTRAINT tenants_slug_key UNIQUE (slug);


--
-- Name: user_memory user_memory_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_memory
    ADD CONSTRAINT user_memory_pkey PRIMARY KEY (id);


--
-- Name: user_memory user_memory_tenant_id_user_id_memory_type_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_memory
    ADD CONSTRAINT user_memory_tenant_id_user_id_memory_type_key UNIQUE (tenant_id, user_id, memory_type);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: users users_tenant_id_external_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_tenant_id_external_id_key UNIQUE (tenant_id, external_id);


--
-- Name: idx_audit_events_agent_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_audit_events_agent_id ON public.audit_events USING btree (agent_id, "timestamp");


--
-- Name: idx_audit_events_agent_version; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_audit_events_agent_version ON public.audit_events USING btree (agent_id, agent_version, "timestamp");


--
-- Name: idx_audit_events_category_type; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_audit_events_category_type ON public.audit_events USING btree (event_category, event_type, "timestamp");


--
-- Name: idx_audit_events_execution_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_audit_events_execution_id ON public.audit_events USING btree (execution_id, "timestamp");


--
-- Name: idx_audit_events_session_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_audit_events_session_id ON public.audit_events USING btree (session_id, "timestamp");


--
-- Name: idx_conv_turns_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_conv_turns_created ON public.conversation_turns USING btree (created_at);


--
-- Name: idx_conv_turns_tenant_session; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_conv_turns_tenant_session ON public.conversation_turns USING btree (tenant_id, session_id);


--
-- Name: idx_conversation_sessions_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_conversation_sessions_created ON public.conversation_sessions USING btree (created_at);


--
-- Name: idx_conversation_sessions_tenant; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_conversation_sessions_tenant ON public.conversation_sessions USING btree (tenant_id);


--
-- Name: idx_conversation_sessions_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_conversation_sessions_user ON public.conversation_sessions USING btree (user_id);


--
-- Name: idx_execution_step_logs_agent_version; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_execution_step_logs_agent_version ON public.execution_step_logs USING btree (agent_id, agent_version, "timestamp");


--
-- Name: idx_execution_step_logs_execution_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_execution_step_logs_execution_id ON public.execution_step_logs USING btree (execution_id);


--
-- Name: idx_execution_step_logs_session_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_execution_step_logs_session_id ON public.execution_step_logs USING btree (session_id);


--
-- Name: idx_execution_step_logs_step_number; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_execution_step_logs_step_number ON public.execution_step_logs USING btree (execution_id, step_number);


--
-- Name: idx_execution_traces_execution_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_execution_traces_execution_id ON public.execution_traces USING btree (execution_id);


--
-- Name: idx_execution_traces_replayed_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_execution_traces_replayed_at ON public.execution_traces USING btree (replayed_at);


--
-- Name: idx_execution_traces_session_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_execution_traces_session_id ON public.execution_traces USING btree (session_id);


--
-- Name: idx_execution_traces_started_at; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_execution_traces_started_at ON public.execution_traces USING btree (started_at);


--
-- Name: idx_execution_traces_status; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_execution_traces_status ON public.execution_traces USING btree (status);


--
-- Name: idx_execution_traces_tenant_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_execution_traces_tenant_user ON public.execution_traces USING btree (tenant_id, user_id);


--
-- Name: idx_sessions_last_active; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_sessions_last_active ON public.sessions USING btree (last_active_at);


--
-- Name: idx_sessions_tenant; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_sessions_tenant ON public.sessions USING btree (tenant_id);


--
-- Name: idx_sessions_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_sessions_user ON public.sessions USING btree (user_id);


--
-- Name: idx_snapshots_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_snapshots_created ON public.memory_snapshots USING btree (created_at);


--
-- Name: idx_snapshots_tenant_session; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_snapshots_tenant_session ON public.memory_snapshots USING btree (tenant_id, session_id);


--
-- Name: idx_summaries_created; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_summaries_created ON public.summaries USING btree (created_at);


--
-- Name: idx_summaries_tenant_session; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_summaries_tenant_session ON public.summaries USING btree (tenant_id, session_id);


--
-- Name: idx_tenants_slug; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_tenants_slug ON public.tenants USING btree (slug);


--
-- Name: idx_user_memory_tenant_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_user_memory_tenant_user ON public.user_memory USING btree (tenant_id, user_id);


--
-- Name: idx_users_tenant; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_users_tenant ON public.users USING btree (tenant_id);


--
-- Name: audit_events audit_events_no_delete; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER audit_events_no_delete BEFORE DELETE ON public.audit_events FOR EACH ROW EXECUTE FUNCTION public.prevent_audit_event_mutation();


--
-- Name: audit_events audit_events_no_update; Type: TRIGGER; Schema: public; Owner: -
--

CREATE TRIGGER audit_events_no_update BEFORE UPDATE ON public.audit_events FOR EACH ROW EXECUTE FUNCTION public.prevent_audit_event_mutation();


--
-- Name: cart_item cart_item_cart_id_fkey; Type: FK CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.cart_item
    ADD CONSTRAINT cart_item_cart_id_fkey FOREIGN KEY (cart_id) REFERENCES commerce_schema.cart(cart_id) DEFERRABLE;


--
-- Name: cart_item cart_item_product_id_fkey; Type: FK CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.cart_item
    ADD CONSTRAINT cart_item_product_id_fkey FOREIGN KEY (product_id) REFERENCES commerce_schema.product(product_id) DEFERRABLE;


--
-- Name: inventory inventory_product_id_fkey; Type: FK CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.inventory
    ADD CONSTRAINT inventory_product_id_fkey FOREIGN KEY (product_id) REFERENCES commerce_schema.product(product_id) DEFERRABLE;


--
-- Name: order_item order_item_order_id_fkey; Type: FK CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.order_item
    ADD CONSTRAINT order_item_order_id_fkey FOREIGN KEY (order_id) REFERENCES commerce_schema.orders(order_id) DEFERRABLE;


--
-- Name: order_item order_item_product_id_fkey; Type: FK CONSTRAINT; Schema: commerce_schema; Owner: -
--

ALTER TABLE ONLY commerce_schema.order_item
    ADD CONSTRAINT order_item_product_id_fkey FOREIGN KEY (product_id) REFERENCES commerce_schema.product(product_id) DEFERRABLE;


--
-- Name: conversation_turn conversation_turn_session_id_fkey; Type: FK CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.conversation_turn
    ADD CONSTRAINT conversation_turn_session_id_fkey FOREIGN KEY (session_id) REFERENCES core_schema.session(session_id) DEFERRABLE;


--
-- Name: decision_log decision_log_session_id_fkey; Type: FK CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.decision_log
    ADD CONSTRAINT decision_log_session_id_fkey FOREIGN KEY (session_id) REFERENCES core_schema.session(session_id) DEFERRABLE;


--
-- Name: event_log event_log_session_id_fkey; Type: FK CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.event_log
    ADD CONSTRAINT event_log_session_id_fkey FOREIGN KEY (session_id) REFERENCES core_schema.session(session_id) DEFERRABLE;


--
-- Name: execution_log execution_log_decision_id_fkey; Type: FK CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.execution_log
    ADD CONSTRAINT execution_log_decision_id_fkey FOREIGN KEY (decision_id) REFERENCES core_schema.decision_log(decision_id) DEFERRABLE;


--
-- Name: memory_context memory_context_session_id_fkey; Type: FK CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.memory_context
    ADD CONSTRAINT memory_context_session_id_fkey FOREIGN KEY (session_id) REFERENCES core_schema.session(session_id) DEFERRABLE;


--
-- Name: session session_tenant_id_fkey; Type: FK CONSTRAINT; Schema: core_schema; Owner: -
--

ALTER TABLE ONLY core_schema.session
    ADD CONSTRAINT session_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES core_schema.tenant(tenant_id) DEFERRABLE;


--
-- Name: conversation_sessions conversation_sessions_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conversation_sessions
    ADD CONSTRAINT conversation_sessions_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id) ON DELETE CASCADE;


--
-- Name: conversation_turns conversation_turns_session_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conversation_turns
    ADD CONSTRAINT conversation_turns_session_id_fkey FOREIGN KEY (session_id) REFERENCES public.sessions(id) ON DELETE CASCADE;


--
-- Name: conversation_turns conversation_turns_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.conversation_turns
    ADD CONSTRAINT conversation_turns_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id) ON DELETE CASCADE;


--
-- Name: execution_traces execution_traces_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.execution_traces
    ADD CONSTRAINT execution_traces_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id) ON DELETE CASCADE;


--
-- Name: execution_traces execution_traces_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.execution_traces
    ADD CONSTRAINT execution_traces_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: memory_snapshots memory_snapshots_session_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.memory_snapshots
    ADD CONSTRAINT memory_snapshots_session_id_fkey FOREIGN KEY (session_id) REFERENCES public.sessions(id) ON DELETE CASCADE;


--
-- Name: memory_snapshots memory_snapshots_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.memory_snapshots
    ADD CONSTRAINT memory_snapshots_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id) ON DELETE CASCADE;


--
-- Name: model_routing_logs model_routing_logs_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.model_routing_logs
    ADD CONSTRAINT model_routing_logs_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: sessions sessions_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sessions
    ADD CONSTRAINT sessions_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id) ON DELETE CASCADE;


--
-- Name: sessions sessions_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sessions
    ADD CONSTRAINT sessions_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: summaries summaries_session_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.summaries
    ADD CONSTRAINT summaries_session_id_fkey FOREIGN KEY (session_id) REFERENCES public.sessions(id) ON DELETE CASCADE;


--
-- Name: summaries summaries_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.summaries
    ADD CONSTRAINT summaries_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id) ON DELETE CASCADE;


--
-- Name: user_memory user_memory_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_memory
    ADD CONSTRAINT user_memory_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id) ON DELETE CASCADE;


--
-- Name: user_memory user_memory_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.user_memory
    ADD CONSTRAINT user_memory_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- Name: users users_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id) ON DELETE CASCADE;


--
-- Name: conversation_sessions; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.conversation_sessions ENABLE ROW LEVEL SECURITY;

--
-- Name: conversation_turns; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.conversation_turns ENABLE ROW LEVEL SECURITY;

--
-- Name: memory_snapshots; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.memory_snapshots ENABLE ROW LEVEL SECURITY;

--
-- Name: model_routing_logs; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.model_routing_logs ENABLE ROW LEVEL SECURITY;

--
-- Name: sessions; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.sessions ENABLE ROW LEVEL SECURITY;

--
-- Name: summaries; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.summaries ENABLE ROW LEVEL SECURITY;

--
-- Name: conversation_sessions tenant_conversation_sessions; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY tenant_conversation_sessions ON public.conversation_sessions USING ((tenant_id = (current_setting('app.tenant_id'::text))::uuid));


--
-- Name: conversation_turns tenant_conversation_turns; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY tenant_conversation_turns ON public.conversation_turns USING ((tenant_id = (current_setting('app.tenant_id'::text))::uuid));


--
-- Name: memory_snapshots tenant_memory_snapshots; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY tenant_memory_snapshots ON public.memory_snapshots USING ((tenant_id = (current_setting('app.tenant_id'::text))::uuid));


--
-- Name: model_routing_logs tenant_routing_logs; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY tenant_routing_logs ON public.model_routing_logs USING ((tenant_id = (current_setting('app.tenant_id'::text))::uuid));


--
-- Name: sessions tenant_sessions; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY tenant_sessions ON public.sessions USING ((tenant_id = (current_setting('app.tenant_id'::text))::uuid));


--
-- Name: summaries tenant_summaries; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY tenant_summaries ON public.summaries USING ((tenant_id = (current_setting('app.tenant_id'::text))::uuid));


--
-- Name: user_memory tenant_user_memory; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY tenant_user_memory ON public.user_memory USING ((tenant_id = (current_setting('app.tenant_id'::text))::uuid));


--
-- Name: users tenant_users; Type: POLICY; Schema: public; Owner: -
--

CREATE POLICY tenant_users ON public.users USING ((tenant_id = (current_setting('app.tenant_id'::text))::uuid));


--
-- Name: user_memory; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.user_memory ENABLE ROW LEVEL SECURITY;

--
-- Name: users; Type: ROW SECURITY; Schema: public; Owner: -
--

ALTER TABLE public.users ENABLE ROW LEVEL SECURITY;

--
-- PostgreSQL database dump complete
--

\unrestrict 6cQoCjpoRRjXwqQO7AKM61mDh7sepH5WtHvgRMTkTylDLXjdAf33Ul96Xo6mmA1

