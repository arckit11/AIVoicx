--
-- PostgreSQL database dump
--

\restrict uEVC9Mozl6jzIDJv18ZpxHhkibru7rmxz9xQ7dvWSHnUc5LNA7nApjbHbVRHC2d

-- Dumped from database version 16.11 (Debian 16.11-1.pgdg13+1)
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
    role character varying(255) NOT NULL,
    turn_type character varying(32) DEFAULT 'message'::character varying NOT NULL,
    content text NOT NULL,
    metadata jsonb,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    turn_id character varying(255) NOT NULL,
    turn_number integer NOT NULL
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
-- Name: llm_audit; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.llm_audit (
    audit_id uuid NOT NULL,
    blocked boolean NOT NULL,
    correlation_id character varying(100),
    endpoint character varying(150) NOT NULL,
    error_message character varying(500),
    error_type character varying(100),
    event_timestamp timestamp(6) with time zone NOT NULL,
    model character varying(100) NOT NULL,
    prompt_hash character varying(64),
    provider character varying(50) NOT NULL,
    request_id character varying(100) NOT NULL,
    sanitization_action character varying(20) NOT NULL,
    sanitization_rules character varying(500) NOT NULL,
    sanitized_prompt text,
    schema_version character varying(10) NOT NULL,
    session_id character varying(100) NOT NULL,
    status character varying(50) NOT NULL,
    tenant_id character varying(100) NOT NULL,
    token_usage_reference character varying(100),
    use_case character varying(100) NOT NULL,
    CONSTRAINT llm_audit_status_check CHECK (((status)::text = ANY ((ARRAY['REQUEST_RECEIVED'::character varying, 'PROMPT_SANITIZED'::character varying, 'REQUEST_BLOCKED'::character varying, 'PROVIDER_CALL_STARTED'::character varying, 'PROVIDER_RESPONSE_RECEIVED'::character varying, 'PROVIDER_FAILURE'::character varying])::text[])))
);


--
-- Name: llm_usage; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.llm_usage (
    id uuid NOT NULL,
    cached_content_tokens integer NOT NULL,
    captured_at timestamp(6) with time zone NOT NULL,
    completion_tokens integer NOT NULL,
    endpoint character varying(100) NOT NULL,
    estimated_cost numeric(19,8) NOT NULL,
    model character varying(100) NOT NULL,
    prompt_tokens integer NOT NULL,
    provider character varying(50) NOT NULL,
    request_id character varying(100) NOT NULL,
    session_id character varying(100) NOT NULL,
    tenant_id character varying(100) NOT NULL,
    thoughts_tokens integer NOT NULL,
    tool_use_prompt_tokens integer NOT NULL,
    total_tokens integer NOT NULL,
    use_case character varying(100) NOT NULL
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
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    snapshot_id character varying(255) NOT NULL,
    context_json text
);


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
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    session_id character varying(255) NOT NULL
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
22222222-2222-2222-2222-222222222222	11111111-1111-1111-1111-111111111111	postman@example.com	9999999999	$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy	ACTIVE	2026-04-08 07:04:45.540187	2026-04-08 07:04:45.540187	USER
215d5bfe-26ea-49c5-a5b4-0bca9596017a	00000000-0000-0000-0000-000000000000	manualcheck@example.com	9999999999	test-hash	ACTIVE	2026-04-08 09:30:20.690572	2026-04-08 09:30:20.690572	USER
f0d0fc69-d891-42f8-b354-81c0d459ffc6	00000000-0000-0000-0000-000000000000	agenttest-final@example.com	9999999999	$2a$10$BntdFsGZ9r5Mg5McNwA.gelktVAbPFNyBe1/WXrXLBFo0atj9/MJe	ACTIVE	2026-04-08 10:23:18.767779	2026-04-08 10:23:18.767779	USER
7f174cb1-3cf5-49b2-a780-01c74e62590e	00000000-0000-0000-0000-000000000000	agent-version-check@example.com	9999999999	$2a$10$BsTsHk89q8JPr8HPUYd2tui5SJahLo3Xh/dI/lafmqjKRAQsTqNyy	ACTIVE	2026-04-08 11:58:50.02126	2026-04-08 11:58:50.02126	USER
c8dea996-dc43-42f3-a1e9-d9bb9e493a0e	00000000-0000-0000-0000-000000000000	agent-version-debug@example.com	9999999999	$2a$10$7w3Fxn4FQDdGDQRgtrJbL.7Cq8nMFF9jXWX6rsleYoIjNnRS/Bhqq	ACTIVE	2026-04-08 12:05:51.744158	2026-04-08 12:05:51.744158	USER
01b96db1-af31-405b-9c0d-19de7f2ca917	00000000-0000-0000-0000-000000000000	agent-version-debug2@example.com	9999999999	$2a$10$rZJ2E4DIxekqL5FkhSo2/.mLn2LvbZoQGPQCzSRc57bhuSColTZ9u	ACTIVE	2026-04-08 12:06:16.256969	2026-04-08 12:06:16.256969	USER
8fec813e-e172-4680-ae8e-cef759439fe4	00000000-0000-0000-0000-000000000000	agent-version-debug3@example.com	9999999999	$2a$10$DotFMCBJTgalZ8VNo3urJe5jMfPdVFtuyWOMp/F.OA.imCHyKYsVG	ACTIVE	2026-04-08 12:06:38.363738	2026-04-08 12:06:38.363738	USER
003634dd-a285-4269-a71e-3a8a8236fa7a	00000000-0000-0000-0000-000000000000	agent-version-debug4@example.com	9999999999	$2a$10$tZCGaNdwLVKukvmi17g5J.lnEeayWyqdPwBN03tZU8wUe8Kpm6jqC	ACTIVE	2026-04-08 12:09:34.756956	2026-04-08 12:09:34.756956	USER
e286459f-d762-4140-b482-f005f8a16f44	00000000-0000-0000-0000-000000000000	agent-version-e2e@example.com	9999999999	$2a$10$Umoc5i0u5atX.Tv953ZGXOBWMWrNyFWKw8/HBV0hKqcurifAeGBjq	ACTIVE	2026-04-08 12:09:53.529501	2026-04-08 12:09:53.529501	USER
edca30ad-2c16-4cb3-8a7e-64944206c6a6	00000000-0000-0000-0000-000000000000	agent-version-e2e2@example.com	9999999999	$2a$10$0DwRCZ5Wnoy1KQ5Ctlq0KO1PqmBHNOPlTGByW.V/slsNp16wCkI06	ACTIVE	2026-04-08 12:12:12.757983	2026-04-08 12:12:12.757983	USER
a4f4f12a-70db-4df0-b707-551b3958b7ac	00000000-0000-0000-0000-000000000000	agent-version-e2e3@example.com	9999999999	$2a$10$FaYQbj3sHGxPOnOzAF9SLuEEunKvh/UQq/4j38bB3zsDpHDoX87X6	ACTIVE	2026-04-08 12:14:35.325654	2026-04-08 12:14:35.325654	USER
cddfdd14-2523-45aa-b9c2-23ed9685031d	00000000-0000-0000-0000-000000000000	agent-version-e2e4@example.com	9999999999	$2a$10$28toVngkwkL9OtVpWbgPeuO0UhVTull0w0WoCu4MgHlhB6eFM20fu	ACTIVE	2026-04-08 12:17:17.221967	2026-04-08 12:17:17.221967	USER
957845ac-b9f8-40e9-8154-7c4f0c7ed4fd	00000000-0000-0000-0000-000000000000	agent-version-check5@example.com	9999999999	$2a$10$gvBoUTtxTz0Zjwrssv0k9OYfycrK74Ejr1i3V9/MpZ4mUlZJbUc8e	ACTIVE	2026-04-08 12:17:37.231628	2026-04-08 12:17:37.231628	USER
12661bf6-a893-4a17-8322-819c94b40a9b	00000000-0000-0000-0000-000000000000	probe3@example.com	9999999999	$2a$10$taAesw6f2dVRYJTEQbeCU.tcK3VzffIx/OpYIUYujVbCSlV/vtxlW	ACTIVE	2026-04-09 07:31:01.209246	2026-04-09 07:31:01.209246	USER
0e0c5f6f-e170-4c5c-8f53-88e362f85a12	00000000-0000-0000-0000-000000000000	org02@gmail.com	1234567890	$2a$10$qVf/rthf3vJTHYj9jkLvoubOT6EYYGD83sQ22IZ0a5uN2QViglKWi	ACTIVE	2026-04-09 07:46:03.583055	2026-04-09 07:46:03.583055	USER
7a87f37f-6638-4adf-8d26-b17a0f329f35	00000000-0000-0000-0000-000000000000	testnew123@example.com	9999999999	$2a$10$FrL2WSgdaxx2ziip/WAoQOoByRNyxQs8n/IwFl91JFLKfdDHE.YPS	ACTIVE	2026-04-09 08:10:44.228724	2026-04-09 08:10:44.229741	USER
4fa52475-7857-4445-83e4-433923849dd7	00000000-0000-0000-0000-000000000000	usr01@gmail.com	1234567890	$2a$10$FrL2WSgdaxx2ziip/WAoQOoByRNyxQs8n/IwFl91JFLKfdDHE.YPS	ACTIVE	2026-04-08 18:44:08.207395	2026-04-09 08:13:46.426093	USER
75a4976d-cbad-4bda-af33-48a27651a385	11111111-1111-1111-1111-111111111111	tooltest@example.com	9999999999	$2a$10$6J93upjrbloC4l.Qm1AcR.XqBEjHsvMisa/yghlx9R1WyjL03zePG	ACTIVE	2026-04-09 11:03:15.498433	2026-04-09 11:03:15.498433	USER
cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	00000000-0000-0000-0000-000000000000	test@gmail.com	1234567890	$2a$10$hs6sU4eTV1DkJl9cyiJp9O70A5n6ZJXtluXbncXgmOmD.BPC89Qau	ACTIVE	2026-04-10 06:37:26.033533	2026-04-10 06:37:26.033533	USER
11111111-1111-1111-1111-111111111111	00000000-0000-0000-0000-000000000000	test@example.com	5551234567	$2a$10$qNZwMGmqd8H5WdJwvHp3TOwdvvYvvz//O6jPqk27aZtVPqkJJQxKm	ACTIVE	\N	\N	USER
\.


--
-- Data for Name: audit_events; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.audit_events (id, execution_id, session_id, tenant_id, agent_id, event_category, event_type, step_name, "timestamp", status, input_payload, output_payload, metadata, agent_version) FROM stdin;
704b7745-58ad-4b96-9451-34f7294b931d	f1743967-a96e-4461-ba11-ca87c71a1800_1775129453743	f1743967-a96e-4461-ba11-ca87c71a1800	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-02 11:30:54.143953+00	SUCCESS	{"prompt":"trace probe","systemMessage":null,"sessionId":"f1743967-a96e-4461-ba11-ca87c71a1800","tenantId":"88df4340-15df-441f-9475-78508bee0fec","maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-1979826855,"deterministic":true}	{"content":"LLM adapter not configured (NoOpGeminiAdapter).","model":"noop","providerName":"GEMINI","tokenUsage":{"promptTokens":0,"completionTokens":0,"totalTokens":0},"latencyMs":0,"metadata":{"provider":"GEMINI","adapter":"NoOpGeminiAdapter"}}	stepStatus=SUCCESS	\N
4ddfed89-b162-4e60-8dbd-f40664bd8c1f	\N	e355197c-b412-4eae-b044-804684f13def	e10163e4-3c2a-4264-b497-26a982824147	core-decision-engine	DECISION	PROBE_DECISION_RECORDED	PROBE_DECISION_RECORDED	2026-04-02 11:34:04.679088+00	RECORDED	prompt=trace probe	probeDecision=LLM_REQUEST_ACCEPTED	probe=true	\N
bcefcd3c-c4df-4599-9567-e5453aceaca0	e355197c-b412-4eae-b044-804684f13def_1775129644720	e355197c-b412-4eae-b044-804684f13def	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-02 11:34:05.236608+00	SUCCESS	{"prompt":"trace probe","systemMessage":null,"sessionId":"e355197c-b412-4eae-b044-804684f13def","tenantId":"e10163e4-3c2a-4264-b497-26a982824147","maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1952789372,"deterministic":true}	{"content":"LLM adapter not configured (NoOpGeminiAdapter).","model":"noop","providerName":"GEMINI","tokenUsage":{"promptTokens":0,"completionTokens":0,"totalTokens":0},"latencyMs":0,"metadata":{"provider":"GEMINI","adapter":"NoOpGeminiAdapter"}}	stepStatus=SUCCESS	\N
c7b47987-1bda-4fe7-9209-57bf7ead5a8a	\N	26e1edc7-faed-4fcf-861e-1cf192e175eb	3aa4557b-e230-4eba-80e9-7a021d90bca4	probe-decision-agent	DECISION	PROBE_DECISION_RECORDED	PROBE_DECISION_RECORDED	2026-04-02 11:41:17.081658+00	RECORDED	prompt=trace probe	probeDecision=LLM_REQUEST_ACCEPTED	probe=true	\N
5d2df811-aad8-415b-88aa-8a320755b8b8	26e1edc7-faed-4fcf-861e-1cf192e175eb_1775130077124	26e1edc7-faed-4fcf-861e-1cf192e175eb	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-02 11:41:17.709475+00	SUCCESS	{"prompt":"trace probe","systemMessage":null,"sessionId":"26e1edc7-faed-4fcf-861e-1cf192e175eb","tenantId":"3aa4557b-e230-4eba-80e9-7a021d90bca4","maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1483174556,"deterministic":true}	{"content":"LLM adapter not configured (NoOpGeminiAdapter).","model":"noop","providerName":"GEMINI","tokenUsage":{"promptTokens":0,"completionTokens":0,"totalTokens":0},"latencyMs":0,"metadata":{"provider":"GEMINI","adapter":"NoOpGeminiAdapter"}}	stepStatus=SUCCESS	\N
bb123532-7a0c-4905-9323-5f5ac9778538	\N	90468c94-ea33-4349-9b72-397fbbefbc99	055877d2-8ffd-4e84-8473-942ec9a51466	probe-decision-agent	DECISION	PROBE_DECISION_RECORDED	PROBE_DECISION_RECORDED	2026-04-02 12:02:40.398716+00	RECORDED	prompt=trace probe	probeDecision=LLM_REQUEST_ACCEPTED	probe=true	\N
d6cff523-9a81-47fe-8894-b54ebbd7336c	90468c94-ea33-4349-9b72-397fbbefbc99_1775131360540	90468c94-ea33-4349-9b72-397fbbefbc99	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-02 12:02:49.512079+00	SUCCESS	{"prompt":"trace probe","systemMessage":null,"sessionId":"90468c94-ea33-4349-9b72-397fbbefbc99","tenantId":"055877d2-8ffd-4e84-8473-942ec9a51466","maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	{"content":"The term \\"trace probe\\" combines two concepts that are often used together, especially in the fields of computing, electronics, and debugging. It generally refers to a **mechanism or technique used to monitor and record","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":3,"completionTokens":41,"totalTokens":1023},"latencyMs":8423,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"4VrOab6UIKjVqfkP_Ia58A8","finishReasons":["MAX_TOKENS"]}}	stepStatus=SUCCESS	\N
8404a366-9b61-47e9-817f-9e3efe40ecbe	it-exec-eb47bc78-9da3-453f-a9c0-07de1b26e4ba	it-session-3f34d578-b47e-4584-bb30-dc7f50c91ded	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 06:50:45.387435+00	SUCCESS	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-3f34d578-b47e-4584-bb30-dc7f50c91ded","executionId":"it-exec-eb47bc78-9da3-453f-a9c0-07de1b26e4ba","agentId":"it-agent-ed091e94-b569-48aa-b706-7380dc614da9"}	{"status":"SUCCESS","action":"ORDER_STATUS","data":{"order_id":"ORD-1001","current_status":"PAYMENT_PENDING","estimated_delivery":"2024-01-20T06:49:00Z","created_at":"2024-01-17T06:49:00Z","last_updated":"2024-01-17T16:49:00Z","timeline":[{"status":"CREATED","timestamp":"2024-01-17T06:49:00Z"},{"status":"PAYMENT_PENDING","timestamp":"2024-01-17T16:49:00Z"}]},"errorCode":null,"errorMessage":null,"timestamp":"2026-04-06T06:50:44.260133200Z"}	stepStatus=SUCCESS	\N
1df42f3e-7e8b-4dca-9b6e-4e8e031caf79	it-exec-48c4c866-a2bc-4641-8b23-d90653edd81c	it-session-f2d4f3d1-2e6e-4e8a-9b07-56c3634b661e	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 06:52:35.772683+00	SUCCESS	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-f2d4f3d1-2e6e-4e8a-9b07-56c3634b661e","executionId":"it-exec-48c4c866-a2bc-4641-8b23-d90653edd81c","agentId":"it-agent-9e63879f-4bda-43f0-8d3d-4076118b267c"}	{"status":"SUCCESS","action":"ORDER_STATUS","data":{"order_id":"ORD-1001","current_status":"PAYMENT_PENDING","estimated_delivery":"2024-01-20T06:49:00Z","created_at":"2024-01-17T06:49:00Z","last_updated":"2024-01-17T16:49:00Z","timeline":[{"status":"CREATED","timestamp":"2024-01-17T06:49:00Z"},{"status":"PAYMENT_PENDING","timestamp":"2024-01-17T16:49:00Z"}]},"errorCode":null,"errorMessage":null,"timestamp":"2026-04-06T06:52:34.832196200Z"}	stepStatus=SUCCESS	\N
ed1073dc-5787-49f9-9272-ab9546ab88a9	action-exec-d64d5c82-aeca-4105-a740-e532179adbfb	action-session-4b0c4d7e-20a7-4a72-bff8-b8f757c7e905	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-06 07:25:09.045949+00	FAILURE	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"status":"FAILURE","action":null,"data":{},"errorCode":"INVALID_REQUEST","errorMessage":"action is required","timestamp":"2026-04-06T07:25:08.369060200Z"}	stepStatus=FAILURE, error=action is required	\N
272c9c86-242f-45ce-ac6a-ee25aac1e830	action-exec-af95a2cc-dc8a-4e70-89fc-faa106b03b03	action-session-4f4112e5-e489-496e-a1b3-b07a11fe81e3	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-06 07:29:26.358016+00	FAILURE	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"status":"FAILURE","action":null,"data":{},"errorCode":"INVALID_REQUEST","errorMessage":"action is required","timestamp":"2026-04-06T07:29:25.760792300Z"}	stepStatus=FAILURE, error=action is required	\N
80f8bcbb-5aa6-411e-ad82-dee4bc20b7d7	it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38	it-session-2a795b9a-d61c-466d-b62d-81553d3af3de	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:09:33.197884+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-2a795b9a-d61c-466d-b62d-81553d3af3de","executionId":"it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38","agentId":"it-agent-942db8f7-3583-42f9-8b4a-63c52be17d68"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
53010d9c-84ca-48ac-a8f8-a33176d1c87b	exec_1776519082468	session_1776519082468	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:31:22.586055+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
87efad68-c142-4410-bbe8-ff128be06ecc	it-exec-af76568f-f882-4c3b-b2be-fdfa27073127	it-session-c7f66586-fd98-4cc1-9aac-e6dd8faff529	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 07:29:30.755396+00	SUCCESS	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-c7f66586-fd98-4cc1-9aac-e6dd8faff529","executionId":"it-exec-af76568f-f882-4c3b-b2be-fdfa27073127","agentId":"it-agent-0f97d24c-22e7-4f3e-b353-77350e933310"}	{"status":"SUCCESS","action":"ORDER_STATUS","data":{"order_id":"ORD-1001","current_status":"PAYMENT_PENDING","estimated_delivery":"2024-01-20T06:49:00Z","created_at":"2024-01-17T06:49:00Z","last_updated":"2024-01-17T16:49:00Z","timeline":[{"status":"CREATED","timestamp":"2024-01-17T06:49:00Z"},{"status":"PAYMENT_PENDING","timestamp":"2024-01-17T16:49:00Z"}]},"errorCode":null,"errorMessage":null,"timestamp":"2026-04-06T07:29:30.509453800Z"}	stepStatus=SUCCESS	\N
51682ceb-eaed-4157-8270-a90c4ce155ef	action-exec-5e2262e8-2792-4015-b100-81ddcbdb1700	action-session-1e3e6913-4b09-4bf8-86eb-c2d0b9c35fa8	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-06 07:34:14.67443+00	FAILURE	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"status":"FAILURE","action":null,"data":{},"errorCode":"INVALID_REQUEST","errorMessage":"action is required","timestamp":"2026-04-06T07:34:14.067790100Z"}	stepStatus=FAILURE, error=action is required	\N
95819f7c-a45f-4839-8d61-152d1b5e4cbd	action-exec-fab507e0-170a-41b8-8540-bf29daeb3e2f	action-session-93030d51-10ab-4669-99b3-847086498e6f	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-06 07:51:55.472081+00	FAILURE	{"action":null,"payload":null,"sessionId":null,"executionId":null,"agentId":null}	{"status":"FAILURE","action":null,"data":{},"errorCode":"INVALID_REQUEST","errorMessage":"action is required","timestamp":"2026-04-06T07:51:54.972385700Z"}	stepStatus=FAILURE, error=action is required	\N
00201589-aa2b-4607-a891-205aa52c74cf	action-exec-d35ac341-e927-4485-8ec8-abd5755b48cf	action-session-ce9e44f0-50f5-4f82-93c6-6f983c386733	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-06 07:53:19.680414+00	FAILURE	{"action":"ORDER_STATUS","payload":null,"sessionId":null,"executionId":null,"agentId":null}	{"status":"FAILURE","action":null,"data":{},"errorCode":"INVALID_REQUEST","errorMessage":"payload is required","timestamp":"2026-04-06T07:53:19.648909500Z"}	stepStatus=FAILURE, error=payload is required	\N
4f7bf7a5-4e44-4797-9357-0ca4d0d3d608	action-exec-7df7f73d-b15a-464f-8362-1c674e9f436f	action-session-a1cedc5b-6232-4526-bed0-205ca56a7b46	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 07:54:26.234806+00	SUCCESS	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"status":"SUCCESS","action":"ORDER_STATUS","data":{"order_id":"ORD-1001","current_status":"PAYMENT_PENDING","estimated_delivery":"2024-01-20T06:49:00Z","created_at":"2024-01-17T06:49:00Z","last_updated":"2024-01-17T16:49:00Z","timeline":[{"status":"CREATED","timestamp":"2024-01-17T06:49:00Z"},{"status":"PAYMENT_PENDING","timestamp":"2024-01-17T16:49:00Z"}]},"errorCode":null,"errorMessage":null,"timestamp":"2026-04-06T07:54:26.200211200Z"}	stepStatus=SUCCESS	\N
4aba94fd-e132-405c-90d8-a274b19db2ab	it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80	it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254	\N	it-agent-6d3d5634-6228-475a-8f88-c7fece642325	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:07:24.634632+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254","executionId":"it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80","agentId":"it-agent-6d3d5634-6228-475a-8f88-c7fece642325"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
bc69e9ca-9afb-48bd-8bf6-8f258e476d7b	it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80	it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:07:24.704379+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254","executionId":"it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80","agentId":"it-agent-6d3d5634-6228-475a-8f88-c7fece642325"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
b6d497db-c5da-4095-9d87-e085d351cc53	it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80	it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:07:24.772039+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254","executionId":"it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80","agentId":"it-agent-6d3d5634-6228-475a-8f88-c7fece642325"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
daef7cbb-c332-4df7-befd-0ea2db891a09	it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e	it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5	\N	it-agent-f5e9fe46-4cdb-4299-8740-0f53fff0baba	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:08:31.288772+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5","executionId":"it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e","agentId":"it-agent-f5e9fe46-4cdb-4299-8740-0f53fff0baba"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
f0b2e435-ed95-49c5-ba5b-757e130afccd	it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e	it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:08:31.347431+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5","executionId":"it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e","agentId":"it-agent-f5e9fe46-4cdb-4299-8740-0f53fff0baba"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
2a5d644c-ab6e-4f6c-b9cb-6d578c4d8e0b	it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e	it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:08:31.42343+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5","executionId":"it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e","agentId":"it-agent-f5e9fe46-4cdb-4299-8740-0f53fff0baba"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
d22bb18e-cfbf-445a-90e1-ce5ba438170f	it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38	it-session-2a795b9a-d61c-466d-b62d-81553d3af3de	\N	it-agent-942db8f7-3583-42f9-8b4a-63c52be17d68	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:09:33.12636+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-2a795b9a-d61c-466d-b62d-81553d3af3de","executionId":"it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38","agentId":"it-agent-942db8f7-3583-42f9-8b4a-63c52be17d68"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
0a37cb4e-a045-4219-8238-90f7d10e5152	action-exec-2e213866-d62c-4dab-8cb2-db2f151d82e1	action-session-7eba6575-0b18-4b98-bd98-ce044fbe6672	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-06 09:26:09.665215+00	INIT	{}	{"action":"INVALID_REQUEST","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
5b135783-7af4-447d-aaab-54c8ad78b89f	it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38	it-session-2a795b9a-d61c-466d-b62d-81553d3af3de	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:09:33.283495+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-2a795b9a-d61c-466d-b62d-81553d3af3de","executionId":"it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38","agentId":"it-agent-942db8f7-3583-42f9-8b4a-63c52be17d68"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
a6abec97-989e-45c8-9b9c-b8eda46d46ec	it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3	it-session-877d52bb-969c-4135-8782-c9199f73e94f	\N	it-agent-05ece28e-e13e-4fab-a645-9fe184c9bcde	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:24:17.791685+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-877d52bb-969c-4135-8782-c9199f73e94f","executionId":"it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3","agentId":"it-agent-05ece28e-e13e-4fab-a645-9fe184c9bcde"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
519b0123-311b-45cc-a54f-38e3967afbc2	it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3	it-session-877d52bb-969c-4135-8782-c9199f73e94f	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:24:17.85853+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-877d52bb-969c-4135-8782-c9199f73e94f","executionId":"it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3","agentId":"it-agent-05ece28e-e13e-4fab-a645-9fe184c9bcde"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
aa4d4612-8744-4243-98e9-a31e4b3d324e	it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3	it-session-877d52bb-969c-4135-8782-c9199f73e94f	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:24:17.92627+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-877d52bb-969c-4135-8782-c9199f73e94f","executionId":"it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3","agentId":"it-agent-05ece28e-e13e-4fab-a645-9fe184c9bcde"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
dec6f04a-7c23-4267-adf5-b288cfa739c6	it-exec-ed8ce950-cdab-465c-964a-e187365cc69a	it-session-d6623b2e-5334-46b4-9056-2ca646acce8d	\N	it-agent-4c38a467-aed9-48d5-a06d-75c131d4a452	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:30:37.296581+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-d6623b2e-5334-46b4-9056-2ca646acce8d","executionId":"it-exec-ed8ce950-cdab-465c-964a-e187365cc69a","agentId":"it-agent-4c38a467-aed9-48d5-a06d-75c131d4a452"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
b1c46ed0-8756-4a59-9f83-57dd3565d774	it-exec-ed8ce950-cdab-465c-964a-e187365cc69a	it-session-d6623b2e-5334-46b4-9056-2ca646acce8d	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:30:37.368456+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-d6623b2e-5334-46b4-9056-2ca646acce8d","executionId":"it-exec-ed8ce950-cdab-465c-964a-e187365cc69a","agentId":"it-agent-4c38a467-aed9-48d5-a06d-75c131d4a452"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
f1e661b0-7765-4000-81e1-67ea4b5168bb	it-exec-ed8ce950-cdab-465c-964a-e187365cc69a	it-session-d6623b2e-5334-46b4-9056-2ca646acce8d	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:30:37.432264+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-d6623b2e-5334-46b4-9056-2ca646acce8d","executionId":"it-exec-ed8ce950-cdab-465c-964a-e187365cc69a","agentId":"it-agent-4c38a467-aed9-48d5-a06d-75c131d4a452"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
e7cfa5d9-dc32-47c9-9ccc-68544ce7be2d	it-exec-8e492aaf-c211-413f-b809-34a525115dc9	it-session-ec903130-e688-445d-a279-fb4f4669400a	\N	it-agent-bf39d3f4-2a82-476a-9512-62d4e9265535	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:34:41.166144+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-ec903130-e688-445d-a279-fb4f4669400a","executionId":"it-exec-8e492aaf-c211-413f-b809-34a525115dc9","agentId":"it-agent-bf39d3f4-2a82-476a-9512-62d4e9265535"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
23356c8c-44d4-497a-a813-21438e3c2934	it-exec-8e492aaf-c211-413f-b809-34a525115dc9	it-session-ec903130-e688-445d-a279-fb4f4669400a	\N	it-agent-bf39d3f4-2a82-476a-9512-62d4e9265535	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:34:41.264878+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-ec903130-e688-445d-a279-fb4f4669400a","executionId":"it-exec-8e492aaf-c211-413f-b809-34a525115dc9","agentId":"it-agent-bf39d3f4-2a82-476a-9512-62d4e9265535"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
f93a7ffb-47e4-45a0-ae21-4c0d15201b95	it-exec-5d137c6d-08d9-4b63-bbb9-9b8dd61da522	it-session-07986e72-0029-4660-8db0-208a5374b62b	\N	it-agent-fb3e694c-24a4-4a77-8169-a0b92e22d5d6	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:35:52.008412+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-07986e72-0029-4660-8db0-208a5374b62b","executionId":"it-exec-5d137c6d-08d9-4b63-bbb9-9b8dd61da522","agentId":"it-agent-fb3e694c-24a4-4a77-8169-a0b92e22d5d6"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
341b16a0-92b9-4dfe-af2d-5dca817e27ef	it-exec-5d137c6d-08d9-4b63-bbb9-9b8dd61da522	it-session-07986e72-0029-4660-8db0-208a5374b62b	\N	it-agent-fb3e694c-24a4-4a77-8169-a0b92e22d5d6	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 08:35:52.106475+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-07986e72-0029-4660-8db0-208a5374b62b","executionId":"it-exec-5d137c6d-08d9-4b63-bbb9-9b8dd61da522","agentId":"it-agent-fb3e694c-24a4-4a77-8169-a0b92e22d5d6"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
d3f28cef-c0ea-4702-82a7-dbcdccea6370	action-exec-dd94217b-ad46-4b8e-8b02-1ee021eb9b7d	action-session-1aed29bf-65f1-4165-a609-b9bc622ce23e	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 09:25:57.161512+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
f1725bb9-397c-4d0b-8d3b-7874107a9fb6	action-exec-dd94217b-ad46-4b8e-8b02-1ee021eb9b7d	action-session-1aed29bf-65f1-4165-a609-b9bc622ce23e	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 09:25:57.23096+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
64d3f1f0-2921-4920-b3e8-fdfbfcf05e21	action-exec-dd94217b-ad46-4b8e-8b02-1ee021eb9b7d	action-session-1aed29bf-65f1-4165-a609-b9bc622ce23e	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 09:25:57.315902+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
fb769c74-ff7e-47d9-9440-05d75dbca63b	action-exec-2e213866-d62c-4dab-8cb2-db2f151d82e1	action-session-7eba6575-0b18-4b98-bd98-ce044fbe6672	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-06 09:26:09.721737+00	FAILED	{}	{"action":"INVALID_REQUEST","state":"FAILED","errorMessage":"request is required"}	stepStatus=FAILED, error=request is required	\N
ed30c2d2-44bf-4393-a2f7-dbf5b91faac9	pm-timeout-exec-1	pm-timeout-session-1	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 09:26:26.933988+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"pm-timeout-session-1","executionId":"pm-timeout-exec-1","agentId":null}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
b0a7e1d5-6ee4-47cf-a03c-f0f36018bc3a	pm-timeout-exec-1	pm-timeout-session-1	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 09:26:26.988325+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"pm-timeout-session-1","executionId":"pm-timeout-exec-1","agentId":null}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
8386b30d-9a53-4f29-955f-067851ed0e5f	pm-timeout-exec-1	pm-timeout-session-1	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-06 09:26:27.041473+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"pm-timeout-session-1","executionId":"pm-timeout-exec-1","agentId":null}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
1e92cd7c-5fe4-4cb3-93c4-d8f50210e1a0	demo-exec-invalid-101	demo-session-101	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:46:21.011464+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-101","executionId":"demo-exec-invalid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
b6700eb4-ec2c-47df-9e19-c221fee11b06	demo-exec-invalid-101	demo-session-101	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:46:21.067653+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-101","executionId":"demo-exec-invalid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
aa770f52-e1b4-44dd-bf67-05ebe2d35c6a	demo-exec-invalid-101	demo-session-101	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:47:24.654297+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-101","executionId":"demo-exec-invalid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
84578ed5-3fda-4c19-b0c6-aee6d25742fb	demo-exec-invalid-101	demo-session-101	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:47:24.702587+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-101","executionId":"demo-exec-invalid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
9dd4d769-a400-434e-82c9-ad732198d7f4	demo-exec-valid-101	demo-session-101	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:47:37.536944+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-101","executionId":"demo-exec-valid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
db2ef9a0-b672-4606-a164-1de85520ba7b	demo-exec-valid-101	demo-session-101	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:47:37.584441+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-101","executionId":"demo-exec-valid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
e766f675-194c-4305-a74a-255038f40ae7	demo-exec-valid-101	demo-session-101	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:47:37.634726+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-101","executionId":"demo-exec-valid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
d7a7554b-528e-47e0-b11e-d185d2aa2887	demo-exec-structured-201	demo-session-201	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:49:55.21458+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-201","executionId":"demo-exec-structured-201","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
fa21c32a-335b-4e13-8d8f-f551edb8385f	demo-exec-structured-201	demo-session-201	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:49:55.258203+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-201","executionId":"demo-exec-structured-201","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
73f34e84-3932-4e21-9c2c-cb1e64a6a942	demo-exec-structured-201	demo-session-201	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:49:55.298489+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-201","executionId":"demo-exec-structured-201","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
5f83e1c7-2609-4c12-a33a-770174030e38	demo-exec-structured-202	demo-session-202	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:50:16.082325+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-202","executionId":"demo-exec-structured-202","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
b31ca074-3b9b-4a95-ad80-289aeec95f36	demo-exec-structured-202	demo-session-202	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:50:16.135286+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-202","executionId":"demo-exec-structured-202","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
6714bf15-e8eb-4c36-982b-93ed15cb8abf	demo-exec-structured-202	demo-session-202	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:50:45.89754+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-202","executionId":"demo-exec-structured-202","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
95b23129-2e00-469d-9642-c55469ac37e5	141e0e0c-5e61-4886-9c01-b7e7345185a4	33333333-3333-3333-3333-333333333333	\N	commerce.order-status-action	ACTION	EXECUTION_STEP_RECORDED	Execute Reasoning	2026-04-08 07:34:57.959292+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	stepStatus=SUCCESS	\N
c191d2dc-2693-4d5e-8384-d9536ba3ab1a	demo-exec-structured-202	demo-session-202	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:50:45.947103+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-202","executionId":"demo-exec-structured-202","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
33898e3b-c57d-4c15-a37d-1fd1ce42e55b	demo-exec-init-301	demo-session-init-301	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:51:22.675416+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-init-301","executionId":"demo-exec-init-301","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
abd652fe-34cc-4de0-a444-5d92e4be46ed	demo-exec-init-301	demo-session-init-301	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:51:22.721444+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-init-301","executionId":"demo-exec-init-301","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
45b833a7-bc74-4e98-b962-f181dd8bb189	demo-exec-init-301	demo-session-init-301	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:51:22.770237+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-init-301","executionId":"demo-exec-init-301","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
2197a8be-a8a9-41da-8d1d-25b88666da1b	demo-exec-init-302	demo-session-init-302	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:52:32.139512+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-init-302","executionId":"demo-exec-init-302","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
195156f0-f0e6-4161-a119-c00df9a49462	demo-exec-init-302	demo-session-init-302	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 11:52:32.182958+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-init-302","executionId":"demo-exec-init-302","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
dd6d97ee-aaf5-486f-a204-1a9297792f3f	action-exec-6a44f24a-50cf-44a3-9cec-dee699feddae	action-session-097be614-3c4d-460d-a06e-17541de9b861	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-07 12:52:55.425015+00	INIT	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"INVALID_REQUEST","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
327c06d5-ec17-4e52-9b51-41423bb1d80d	action-exec-6a44f24a-50cf-44a3-9cec-dee699feddae	action-session-097be614-3c4d-460d-a06e-17541de9b861	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-07 12:52:55.506012+00	FAILED	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"INVALID_REQUEST","state":"FAILED","errorMessage":"action is required"}	stepStatus=FAILED, error=action is required	\N
df6d1a00-e075-41fb-bcf5-af3f31c3e918	it-exec-f9ddf26c-036e-494a-a2a6-b382ccfd44ff	it-session-695f6e15-58b5-48f8-832a-909b2299fb14	\N	it-agent-78254aaa-e27d-43fb-b77f-3589529993d2	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:53:00.721533+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-695f6e15-58b5-48f8-832a-909b2299fb14","executionId":"it-exec-f9ddf26c-036e-494a-a2a6-b382ccfd44ff","agentId":"it-agent-78254aaa-e27d-43fb-b77f-3589529993d2"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
1e5c7883-5854-44cf-9be2-4684415a92de	it-exec-f9ddf26c-036e-494a-a2a6-b382ccfd44ff	it-session-695f6e15-58b5-48f8-832a-909b2299fb14	\N	it-agent-78254aaa-e27d-43fb-b77f-3589529993d2	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:53:00.778534+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-695f6e15-58b5-48f8-832a-909b2299fb14","executionId":"it-exec-f9ddf26c-036e-494a-a2a6-b382ccfd44ff","agentId":"it-agent-78254aaa-e27d-43fb-b77f-3589529993d2"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
a6fc0e56-2ffd-4d22-84d8-87a3b4f7108d	it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218	it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7	\N	it-agent-b2ca1c25-3e90-4c6f-975d-dfc89de8c01a	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:53:00.983897+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7","executionId":"it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218","agentId":"it-agent-b2ca1c25-3e90-4c6f-975d-dfc89de8c01a"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
738fee35-2c66-48f6-9f5d-de616637ed21	it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218	it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:53:01.035896+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7","executionId":"it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218","agentId":"it-agent-b2ca1c25-3e90-4c6f-975d-dfc89de8c01a"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
83c19dc0-551f-4bdb-b58a-c0e4f494b448	it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218	it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:53:01.104901+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7","executionId":"it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218","agentId":"it-agent-b2ca1c25-3e90-4c6f-975d-dfc89de8c01a"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
8fc0417a-ceb0-40d6-9400-24d25598b8bf	action-exec-b2744bf7-dd46-4cbc-b5c8-43d99220816a	action-session-1e5d80c6-d7ed-41c8-960a-d51ebf45fd48	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-07 12:54:12.615996+00	INIT	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"INVALID_REQUEST","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
ea7dd60d-0aaa-48c1-ad7b-0a9a6fa0abb6	action-exec-b2744bf7-dd46-4cbc-b5c8-43d99220816a	action-session-1e5d80c6-d7ed-41c8-960a-d51ebf45fd48	\N	platform-executor	ACTION	EXECUTION_STEP_RECORDED	INVALID_REQUEST	2026-04-07 12:54:12.698564+00	FAILED	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"INVALID_REQUEST","state":"FAILED","errorMessage":"action is required"}	stepStatus=FAILED, error=action is required	\N
8fdf92d0-763f-49dd-a842-236a50a6801d	5bbdf129-1e3f-458d-b40e-f2ed5b0e1d7b	33333333-3333-3333-3333-333333333333	\N	commerce.order-status-action	ACTION	EXECUTION_STEP_RECORDED	Initialize Context	2026-04-08 07:53:31.888185+00	SUCCESS	{}	{"status":"initialized"}	stepStatus=SUCCESS	\N
8c1aebb4-2f79-49d6-b9b5-5f1daf72ce1d	it-exec-122d56ac-ab64-4ec4-a598-d2dddb49bf32	it-session-5eb88d4e-1acc-48b8-a2eb-6da35556bc9c	\N	it-agent-85e526d2-3e62-4a0d-b59f-9ffe5d899856	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:54:17.799318+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-5eb88d4e-1acc-48b8-a2eb-6da35556bc9c","executionId":"it-exec-122d56ac-ab64-4ec4-a598-d2dddb49bf32","agentId":"it-agent-85e526d2-3e62-4a0d-b59f-9ffe5d899856"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
559e570a-0377-4a42-8846-d89cd310ffb6	it-exec-122d56ac-ab64-4ec4-a598-d2dddb49bf32	it-session-5eb88d4e-1acc-48b8-a2eb-6da35556bc9c	\N	it-agent-85e526d2-3e62-4a0d-b59f-9ffe5d899856	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:54:17.862077+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-5eb88d4e-1acc-48b8-a2eb-6da35556bc9c","executionId":"it-exec-122d56ac-ab64-4ec4-a598-d2dddb49bf32","agentId":"it-agent-85e526d2-3e62-4a0d-b59f-9ffe5d899856"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
6ad5109d-619b-442a-a7fa-25610979bd34	it-exec-619a704c-1550-4fd4-825a-f7d11cda550c	it-session-ce09e456-995d-411d-a486-51239701509c	\N	it-agent-5775cccb-240d-4438-85f2-1c2138e1a3e1	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:54:18.055358+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-ce09e456-995d-411d-a486-51239701509c","executionId":"it-exec-619a704c-1550-4fd4-825a-f7d11cda550c","agentId":"it-agent-5775cccb-240d-4438-85f2-1c2138e1a3e1"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
8480fca7-7a37-4155-b576-e973e85e4401	it-exec-619a704c-1550-4fd4-825a-f7d11cda550c	it-session-ce09e456-995d-411d-a486-51239701509c	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:54:18.133506+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-ce09e456-995d-411d-a486-51239701509c","executionId":"it-exec-619a704c-1550-4fd4-825a-f7d11cda550c","agentId":"it-agent-5775cccb-240d-4438-85f2-1c2138e1a3e1"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
9b22d454-c0d3-4e83-a929-3b7d5dd4f956	it-exec-619a704c-1550-4fd4-825a-f7d11cda550c	it-session-ce09e456-995d-411d-a486-51239701509c	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:54:18.212787+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-ce09e456-995d-411d-a486-51239701509c","executionId":"it-exec-619a704c-1550-4fd4-825a-f7d11cda550c","agentId":"it-agent-5775cccb-240d-4438-85f2-1c2138e1a3e1"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
428df997-4dda-4c18-ab66-86b75dbac41c	demo-exec-live-invalid-002	demo-session-live-002	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:59:04.545568+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-live-002","executionId":"demo-exec-live-invalid-002","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
7700c648-efcb-41cc-9de3-09fd0004b259	demo-exec-live-invalid-002	demo-session-live-002	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:59:04.605037+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-live-002","executionId":"demo-exec-live-invalid-002","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
20ecb909-6261-4b1f-abd9-80366c42e023	demo-exec-live-valid-002	demo-session-live-002	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:59:17.274706+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-002","executionId":"demo-exec-live-valid-002","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
f4931270-645b-44b9-a7ac-5d7bd6ddb74d	demo-exec-live-valid-002	demo-session-live-002	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:59:17.322927+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-002","executionId":"demo-exec-live-valid-002","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
5e37d805-1822-42a9-9f1c-fa842eac8616	demo-exec-live-valid-002	demo-session-live-002	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 12:59:17.376482+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-002","executionId":"demo-exec-live-valid-002","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
d28fe9a9-fdac-4a46-ae8b-586c4758ea93	demo-exec-live-invalid-001	demo-session-live-001	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 13:01:02.335045+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-live-001","executionId":"demo-exec-live-invalid-001","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
97bb550b-398d-425f-87a4-bd47322f7461	demo-exec-live-invalid-001	demo-session-live-001	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 13:01:02.383624+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-live-001","executionId":"demo-exec-live-invalid-001","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	stepStatus=FAILED, error=Parameter 'order_id' expected type 'String' but got 'Integer'	\N
7595623b-f875-4f5a-9577-c58ec81bb143	demo-exec-live-valid-001	demo-session-live-001	\N	demo-agent	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 13:01:10.241392+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-001","executionId":"demo-exec-live-valid-001","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	stepStatus=INIT	\N
0164eb99-036f-4eef-99e9-49b19cff9aeb	demo-exec-live-valid-001	demo-session-live-001	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 13:01:10.286335+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-001","executionId":"demo-exec-live-valid-001","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	stepStatus=RUNNING	\N
7a5d2c84-d5cf-4776-98ef-ef423527287c	demo-exec-live-valid-001	demo-session-live-001	\N	OrderStatusActionHandler	ACTION	EXECUTION_STEP_RECORDED	ORDER_STATUS	2026-04-07 13:01:10.329648+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-001","executionId":"demo-exec-live-valid-001","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	stepStatus=COMPLETED	\N
a1f78a6a-b340-42ac-b1a4-6f076428fe95	141e0e0c-5e61-4886-9c01-b7e7345185a4	33333333-3333-3333-3333-333333333333	\N	commerce.order-status-action	ACTION	EXECUTION_STEP_RECORDED	Initialize Context	2026-04-08 07:34:56.902514+00	SUCCESS	{}	{"status":"initialized"}	stepStatus=SUCCESS	\N
14d5ef30-2f61-43f4-bf78-85b649c0ae6c	5bbdf129-1e3f-458d-b40e-f2ed5b0e1d7b	33333333-3333-3333-3333-333333333333	\N	commerce.order-status-action	ACTION	EXECUTION_STEP_RECORDED	Execute Reasoning	2026-04-08 07:53:32.954284+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	stepStatus=SUCCESS	\N
21638d79-08ad-46fa-be99-86de7a02e0a3	edec48f0-fefe-402a-b3de-10f47e7f3b19	33333333-3333-3333-3333-333333333333	\N	commerce.order-status-action	ACTION	EXECUTION_STEP_RECORDED	Initialize Context	2026-04-08 08:08:39.876847+00	SUCCESS	{}	{"status":"initialized"}	stepStatus=SUCCESS	\N
45ad78a1-665f-4b91-9980-041b4f1f99ee	edec48f0-fefe-402a-b3de-10f47e7f3b19	33333333-3333-3333-3333-333333333333	\N	commerce.order-status-action	ACTION	EXECUTION_STEP_RECORDED	Execute Reasoning	2026-04-08 08:08:40.935939+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	stepStatus=SUCCESS	\N
6cd0773f-8491-489c-a5f0-df8f7b9c9283	4427a5c5-8267-4776-aa61-47f17946e9b5	33333333-3333-3333-3333-333333333333	\N	commerce.order-status-action	ACTION	EXECUTION_STEP_RECORDED	Initialize Context	2026-04-08 08:09:10.719047+00	SUCCESS	{}	{"status":"initialized"}	stepStatus=SUCCESS	\N
00bef0bb-7aa1-4908-9902-1037f7c9f738	4427a5c5-8267-4776-aa61-47f17946e9b5	33333333-3333-3333-3333-333333333333	\N	commerce.order-status-action	ACTION	EXECUTION_STEP_RECORDED	Execute Reasoning	2026-04-08 08:09:11.776785+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	stepStatus=SUCCESS	\N
17418879-fbf3-4a64-a490-5c97aecc6d43	920c3c17-26ae-41f2-85d2-5a6a6ab159e6	11111111-1111-1111-1111-111111111111	\N	commerce.order-status-action	ACTION	EXECUTION_STEP_RECORDED	Initialize Context	2026-04-08 09:35:47.897796+00	SUCCESS	{}	{"status":"initialized"}	stepStatus=SUCCESS	\N
0df7c6ec-0f8a-470c-9994-80e204f93f3f	920c3c17-26ae-41f2-85d2-5a6a6ab159e6	11111111-1111-1111-1111-111111111111	\N	commerce.order-status-action	ACTION	EXECUTION_STEP_RECORDED	Execute Reasoning	2026-04-08 09:35:48.956368+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	stepStatus=SUCCESS	\N
3b10ba12-75ea-4666-a389-cef4aec36ce8	dfdb9fe0-0ed6-471c-8ce6-6bedaaef0e02	11111111-1111-1111-1111-111111111111	\N	commerce.catalog-search-plugin	ACTION	EXECUTION_STEP_RECORDED	Initialize Context	2026-04-08 12:17:19.32938+00	SUCCESS	{}	{"status":"initialized"}	stepStatus=SUCCESS	1.0.0
2d3a6801-e898-4c46-9814-eeecf38a805b	dfdb9fe0-0ed6-471c-8ce6-6bedaaef0e02	11111111-1111-1111-1111-111111111111	\N	commerce.catalog-search-plugin	ACTION	EXECUTION_STEP_RECORDED	Execute Reasoning	2026-04-08 12:17:20.38857+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	stepStatus=SUCCESS	1.0.0
6a4e6e1b-6666-4ba4-806b-3eaf3dcb79c2	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8_1776414253192	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 08:24:15.549087+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 1\\n\\nCURRENT REQUEST:\\ncan you show me some electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"03c48ff7-5eb6-45f2-91b6-c40fdd6932f8","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-466450685,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly, here are our electronics!\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":178,"completionTokens":47,"totalTokens":301},"latencyMs":2288,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"LO7hacLmGvKiqfkPzvbmmQE","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
05be61c2-ac81-4cb2-9e34-e0159bcae751	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8_1776414266452	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 08:24:28.091439+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 2\\n\\nCURRENT REQUEST:\\ncan you show me some electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"03c48ff7-5eb6-45f2-91b6-c40fdd6932f8","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":912924012,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest electronics.\\",\\n  \\"context_used\\": true\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":178,"completionTokens":48,"totalTokens":291},"latencyMs":1592,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"OO7haZWoM4P_juMPooWusAE","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
5342bee9-d15a-43fa-8d89-873e0c1c279f	460c6344-dfce-4771-b3f4-33abcc4aecd7_1776417197991	460c6344-dfce-4771-b3f4-33abcc4aecd7	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 09:13:20.063753+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 1\\n\\nCURRENT REQUEST:\\nshow me some electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"460c6344-dfce-4771-b3f4-33abcc4aecd7","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-1768284100,"deterministic":true}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503	\N
8248f5d4-2656-4b28-8d9a-29b87aacc8af	exec_1776518894817	session_1776518894817	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	PROMPT_GENERATION	2026-04-18 13:28:14.924095+00	SUCCESS	{"prompt": "What products do you have?"}	{"content": "We have shoes and shirts."}	stepStatus=SUCCESS	\N
2bbe8df8-12f9-40f5-8992-92b8122d0510	exec_1776518894984	session_1776518894984	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:28:15.097083+00	SUCCESS	{"step_number": 1}	{"result": 1}	stepStatus=SUCCESS	\N
af3252e6-1040-4623-ae0f-91d17f7b1ef3	exec_1776518894984	session_1776518894984	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:28:15.147643+00	SUCCESS	{"step_number": 2}	{"result": 2}	stepStatus=SUCCESS	\N
c17e7236-226d-4890-9815-c8aed4583be8	460c6344-dfce-4771-b3f4-33abcc4aecd7_1776417288069	460c6344-dfce-4771-b3f4-33abcc4aecd7	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 09:14:49.804558+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 2\\n\\nCURRENT REQUEST:\\nshow me some electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"460c6344-dfce-4771-b3f4-33abcc4aecd7","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1368308445,"deterministic":true}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503	\N
10512827-97b3-4278-ae72-f9bc8cce34e4	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776436679547	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:38:01.340247+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 1\\n\\nCURRENT REQUEST:\\nelectronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1082043665,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Heading to the electronics section!\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":173,"completionTokens":46,"totalTokens":250},"latencyMs":1728,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"yEXiacDaCdibg8UP3ODsyA0","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
221c8aa3-e84e-4a81-9715-cab54ed17140	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776436714071	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:38:35.734166+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 2\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":493233357,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest electronic products.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":49,"totalTokens":285},"latencyMs":1618,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"6kXiabGRJL7GjuMPmLSXyAQ","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
5cb76c3f-061a-4a11-9b14-fb01343079c3	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776436773557	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:39:35.223271+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 3\\n\\nCURRENT REQUEST:\\nshow me accessories","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-532594233,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"accessories\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest accessories.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":48,"totalTokens":276},"latencyMs":1629,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"JkbiaZeqBOz2juMP3a-9oQQ","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
a728378b-1ef0-4612-9bc9-03b4636bc3ca	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776436781953	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:39:43.524525+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 4\\n\\nCURRENT REQUEST:\\nshow me accessories under 85","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-1437669313,"deterministic":true}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503	\N
d5684b68-f984-49c6-a6e0-d63b13370bd4	exec_1776518894984	session_1776518894984	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:28:15.201056+00	SUCCESS	{"step_number": 3}	{"result": 3}	stepStatus=SUCCESS	\N
9ea72785-1201-4030-a557-3b36b96f4f43	exec_1776518894984	session_1776518894984	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_4	2026-04-18 13:28:15.252691+00	SUCCESS	{"step_number": 4}	{"result": 4}	stepStatus=SUCCESS	\N
535b94da-d013-4546-9e26-ada7d142bd13	exec_1776518894984	session_1776518894984	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_5	2026-04-18 13:28:15.311687+00	SUCCESS	{"step_number": 5}	{"result": 5}	stepStatus=SUCCESS	\N
6bb776df-052d-4658-9090-08981c5b37d0	exec_1776519082468	session_1776519082468	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:31:22.641023+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
4fdc821a-f98b-42e3-b847-b7e3e23bfe9b	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437894683	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:58:16.771639+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 5\\n\\nCURRENT REQUEST:\\nshow me accessories","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1984114761,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"accessories\\",\\n  \\"feedback\\": \\"Certainly, here are our accessories!\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":47,"totalTokens":294},"latencyMs":2032,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"h0riacuIDZGNg8UPxJaTiAU","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
eb3c5810-0786-4777-bf06-a483d4d2b2db	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437902231	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:58:23.101896+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 6\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":828506577,"deterministic":true}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503	\N
04ce1001-152d-4f1d-beb2-4b387237d7c9	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437920023	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:58:41.818137+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 7\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":241367184,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest electronics.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":48,"totalTokens":275},"latencyMs":1747,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"oEriaYvaGdqPmNMP87bH-Aw","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
fef6e1e7-3491-4688-8fde-e72a1df8e682	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437951544	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:59:13.678884+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 8\\n\\nCURRENT REQUEST:\\nshow me accessories","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-581036662,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"accessories\\",\\n  \\"feedback\\": \\"Certainly, taking you to our accessories collection!\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":49,"totalTokens":254},"latencyMs":2091,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"v0riaePPONDzg8UPhdS5qAY","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
937b59a1-096d-4301-ad5d-50d776cb3f8d	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437960595	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:59:21.989355+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 9\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-1669535982,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Taking you to our electronics section now.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":50,"totalTokens":279},"latencyMs":1348,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"yEriabivO7LkjuMPraLC2Qs","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
4a1b7b2a-ddb6-4b83-b303-5d22a248c5fe	exec_1776519081141	session_1776519081141	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:31:21.806775+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
bc38ea90-6cea-4a3f-86c3-15091a2af736	exec_1776519081141	session_1776519081141	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:31:21.872078+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
ddb9f889-1b80-4ed6-a610-0df2ca43f082	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437968877	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:59:30.231988+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 10\\n\\nCURRENT REQUEST:\\nshow me electronics under 500","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-193388729,"deterministic":true}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503	\N
a8100903-966c-4cd7-9cac-d0a700637bee	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437977260	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 14:59:39.737182+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 11\\n\\nCURRENT REQUEST:\\nshow me electronics under 250","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-185422306,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! I'll show you our electronics selection priced under $250.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":181,"completionTokens":57,"totalTokens":388},"latencyMs":2436,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"2Uriac-FJvP-juMPp9CMsAo","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
9ed22c28-8fca-466e-9ee5-0a7590079da9	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776438092489	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 15:01:34.584375+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 12\\n\\nCURRENT REQUEST:\\nshow me shoes","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-791988819,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"apparel\\",\\n  \\"feedback\\": \\"Certainly! Let's take a look at our apparel collection.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":176,"completionTokens":54,"totalTokens":274},"latencyMs":2044,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"TEviaZDeObHbg8UPhMDwsAQ","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
d9335d05-ccca-46e0-bb33-a69163f23bfb	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776438110518	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 15:01:53.828749+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 13\\n\\nCURRENT REQUEST:\\nshow me something","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-592577346,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"UNKNOWN\\",\\n  \\"target\\": null,\\n  \\"feedback\\": \\"I'm not quite sure what you'd like to see! Could you tell me if you're looking for a specific product, category, or perhaps a page like electronics or apparel?\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":176,"completionTokens":76,"totalTokens":388},"latencyMs":3273,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"XkviaY7SNZfqg8UPyKLp6AQ","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
c1d244fc-d4fb-4204-9f29-04b69cb24a05	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776438193671	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 15:03:16.170728+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 14\\n\\nCURRENT REQUEST:\\nshoes","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-885135374,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"apparel\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest shoe collections.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":174,"completionTokens":50,"totalTokens":338},"latencyMs":2459,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"skviacP5BsLR4-EPncm5wQQ","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
16d0cda0-7b31-48de-8cb8-c6aefd978c0c	exec_1776519082092	session_1776519082092	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:31:22.199473+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
9381f2a6-c12e-470c-a069-e7ec59e579a7	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776438369731	eee9347c-54ae-4d94-963e-bfc11f6dd688	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-17 15:06:11.089061+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 15\\n\\nCURRENT REQUEST:\\ngo to electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1466807639,"deterministic":true}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503	\N
3960961e-fa81-4f9f-b96a-b122106e6464	exec_1776518794567	session_1776518794567	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:26:35.218174+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
71cd9754-7053-4775-a624-92bded025829	exec_1776518794567	session_1776518794567	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:26:35.287103+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
3cb8f806-4b28-4cbb-8c08-0d2a6a7e7c9e	exec_1776518795514	session_1776518795514	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:26:35.620092+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
e10c3135-292d-4fe8-accf-609ea3e161a9	exec_1776518795871	session_1776518795871	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:26:35.981175+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
b524ae70-3f52-4825-940b-78108dd477c7	exec_1776518795871	session_1776518795871	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:26:36.035781+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
16960902-22b4-4e38-a4bd-44cca5905dbc	exec_1776518795871	session_1776518795871	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:26:36.090863+00	FAILED	{}	\N	stepStatus=FAILED, error=Timeout error	\N
f9412e21-71ce-400e-b910-d9ab280d375d	exec_1776518796176	session_1776518796176	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:26:36.27863+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
b8b99880-9872-4854-a8ff-3f10157f09d5	exec_1776518796176	session_1776518796176	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:26:36.332877+00	FAILED	{}	\N	stepStatus=FAILED, error=Error details	\N
6a6fdc4e-24b2-41ee-8a5b-65c3bffda28c	exec_1776518796467	session_1776518796467	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	ANALYSIS	2026-04-18 13:26:36.579436+00	SUCCESS	{"step":"analyze","data":"test_data"}	{"result":"success","value":42}	stepStatus=SUCCESS	\N
2dae09d7-3ed3-4ab7-bdf3-f7ea8e309aaf	exec_1776518796641	session_1776518796641	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:26:36.745823+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
fb06d76a-bc33-4ccb-bdab-74c4042a3679	exec_1776518796641	session_1776518796641	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:26:36.804295+00	FAILED	{}	\N	stepStatus=FAILED, error=Database connection timeout	\N
9ee1ce25-8b2e-4a25-b02f-9c9571ef0501	exec_1776518796641	session_1776518796641	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:26:36.853558+00	FAILED	{}	\N	stepStatus=FAILED, error=Retry limit exceeded	\N
10936347-8ef8-4139-8aa0-c2a4989e592e	exec_1776518796906	session_1776518796906	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	PROMPT_GENERATION	2026-04-18 13:26:37.001081+00	SUCCESS	{"prompt": "What products do you have?"}	{"content": "We have shoes and shirts."}	stepStatus=SUCCESS	\N
85a7ae33-aba9-4c23-8cf3-c8868b2a51d4	exec_1776518797056	session_1776518797056	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:26:37.154658+00	SUCCESS	{"step_number": 1}	{"result": 1}	stepStatus=SUCCESS	\N
02f7c086-c2ef-4ca6-8e7b-ea5345f008a1	exec_1776518797056	session_1776518797056	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:26:37.201838+00	SUCCESS	{"step_number": 2}	{"result": 2}	stepStatus=SUCCESS	\N
3d72ffce-24bd-4c73-b5c2-5f4d695e841f	exec_1776518797056	session_1776518797056	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:26:37.248588+00	SUCCESS	{"step_number": 3}	{"result": 3}	stepStatus=SUCCESS	\N
6dbd6928-77c0-4cbe-b2d2-c9c4a766d5ca	exec_1776518797056	session_1776518797056	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_4	2026-04-18 13:26:37.306875+00	SUCCESS	{"step_number": 4}	{"result": 4}	stepStatus=SUCCESS	\N
f743c1c5-5142-4c3c-a300-540d167e22f2	exec_1776518797056	session_1776518797056	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_5	2026-04-18 13:26:37.359478+00	SUCCESS	{"step_number": 5}	{"result": 5}	stepStatus=SUCCESS	\N
8cc7d812-46c7-41d8-a2fb-030bacaaee89	exec_1776518892339	session_1776518892339	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:28:13.037984+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
f2db31ac-f27c-4603-9d49-147c4f014fa7	exec_1776518892339	session_1776518892339	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:28:13.114984+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
80799aa6-dc41-4fab-a98d-c67922fb5258	exec_1776518893343	session_1776518893343	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:28:13.45175+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
bfa435a8-7217-4910-9651-f1cec4f8e333	exec_1776518893721	session_1776518893721	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:28:13.833896+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
65f82fe1-a183-48c2-9c03-856520cac47b	exec_1776518893721	session_1776518893721	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:28:13.895359+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
c53d18f8-0fc7-43d6-be7b-556a998f87f2	exec_1776518893721	session_1776518893721	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:28:13.950606+00	FAILED	{}	\N	stepStatus=FAILED, error=Timeout error	\N
0957189c-5ce7-42a2-aee6-0acec811e58b	exec_1776518894048	session_1776518894048	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:28:14.156333+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
cf0c82fc-df9f-4624-8020-721e325868e7	exec_1776518894048	session_1776518894048	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:28:14.21218+00	FAILED	{}	\N	stepStatus=FAILED, error=Error details	\N
3db8bede-53f6-4480-8db4-1e3023e4ca84	exec_1776518894357	session_1776518894357	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	ANALYSIS	2026-04-18 13:28:14.478111+00	SUCCESS	{"step":"analyze","data":"test_data"}	{"result":"success","value":42}	stepStatus=SUCCESS	\N
c97ba479-48fb-470e-86ac-f43287262fee	exec_1776518894536	session_1776518894536	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:28:14.640954+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
cb14ba21-76be-4484-ac93-7ce23ede8184	exec_1776518894536	session_1776518894536	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:28:14.694245+00	FAILED	{}	\N	stepStatus=FAILED, error=Database connection timeout	\N
cbca26df-8d75-49eb-9ce4-0811de5a4732	exec_1776518894536	session_1776518894536	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:28:14.753386+00	FAILED	{}	\N	stepStatus=FAILED, error=Retry limit exceeded	\N
ce55ea25-dbd7-498c-b4d3-752cbcd3ac42	exec_1776519082468	session_1776519082468	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:31:22.695845+00	FAILED	{}	\N	stepStatus=FAILED, error=Timeout error	\N
50d37fd1-1006-423c-ae40-18d832392197	exec_1776519082790	session_1776519082790	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:31:22.90699+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
21ad8a80-3063-44bc-9c39-4bb92db14986	exec_1776519082790	session_1776519082790	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:31:22.965925+00	FAILED	{}	\N	stepStatus=FAILED, error=Error details	\N
f5bfdca9-bf6e-4316-b519-17229104dbae	exec_1776519083092	session_1776519083092	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	ANALYSIS	2026-04-18 13:31:23.201789+00	SUCCESS	{"step":"analyze","data":"test_data"}	{"result":"success","value":42}	stepStatus=SUCCESS	\N
be9ecdff-e345-494e-81c9-5591e8286eb3	exec_1776519083265	session_1776519083265	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:31:23.368095+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
5b9df0be-b1d7-4a60-a24e-43c3f3ab32a2	exec_1776519083265	session_1776519083265	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:31:23.413991+00	FAILED	{}	\N	stepStatus=FAILED, error=Database connection timeout	\N
892310ec-e549-421f-a086-7305327740e8	exec_1776519083265	session_1776519083265	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:31:23.465392+00	FAILED	{}	\N	stepStatus=FAILED, error=Retry limit exceeded	\N
bc968cbd-3511-4ea7-b425-eac944a1538b	exec_1776519083526	session_1776519083526	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	PROMPT_GENERATION	2026-04-18 13:31:23.625915+00	SUCCESS	{"prompt": "What products do you have?"}	{"content": "We have shoes and shirts."}	stepStatus=SUCCESS	\N
daef12bc-fa35-491c-a574-c85fd6b519a2	exec_1776519083682	session_1776519083682	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:31:23.783544+00	SUCCESS	{"step_number": 1}	{"result": 1}	stepStatus=SUCCESS	\N
e229d318-f54d-4a30-8dd5-c17e391fdff0	exec_1776519083682	session_1776519083682	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:31:23.83322+00	SUCCESS	{"step_number": 2}	{"result": 2}	stepStatus=SUCCESS	\N
af4cdbba-009c-42dc-af31-1dab51b5ecd2	exec_1776519083682	session_1776519083682	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:31:23.884496+00	SUCCESS	{"step_number": 3}	{"result": 3}	stepStatus=SUCCESS	\N
a112c1d8-f6ff-4f2f-a287-e7259b65eb21	exec_1776519083682	session_1776519083682	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_4	2026-04-18 13:31:23.934261+00	SUCCESS	{"step_number": 4}	{"result": 4}	stepStatus=SUCCESS	\N
7d3cd829-3980-41e0-8ae3-44e376797009	exec_1776519083682	session_1776519083682	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_5	2026-04-18 13:31:23.980675+00	SUCCESS	{"step_number": 5}	{"result": 5}	stepStatus=SUCCESS	\N
b9aa96cb-da1f-4af3-954d-01e03e53468f	exec_1776520618053	session_1776520618053	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:56:58.791432+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
08455aba-ddcd-4c2f-b1de-7c25aa61e56a	exec_1776520618053	session_1776520618053	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:56:58.854861+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
e4037ec8-9188-41b5-84d7-6a753cbfc96c	exec_1776520619067	session_1776520619067	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:56:59.184974+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
c722c71a-0004-47d4-9b91-14424f49218a	exec_1776520619476	session_1776520619476	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:56:59.590266+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
e2891b0d-904d-4f73-bb63-3ba488a08c8c	exec_1776520619476	session_1776520619476	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:56:59.640848+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
d598f67b-5272-418e-81e6-6dea362cbe9e	exec_1776520619476	session_1776520619476	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:56:59.695481+00	FAILED	{}	\N	stepStatus=FAILED, error=Timeout error	\N
227a6cc8-9131-493f-9dd0-930d372383cf	exec_1776520619784	session_1776520619784	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:56:59.88892+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
84090680-0a80-47d7-8f64-f241eb9716e7	exec_1776520619784	session_1776520619784	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:56:59.936428+00	FAILED	{}	\N	stepStatus=FAILED, error=Error details	\N
1bab3b24-cdcd-419d-9e0a-5d3d93c773cd	exec_1776520620062	session_1776520620062	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	ANALYSIS	2026-04-18 13:57:00.164222+00	SUCCESS	{"step":"analyze","data":"test_data"}	{"result":"success","value":42}	stepStatus=SUCCESS	\N
a317c609-645a-4c6f-938d-b360bd89252c	exec_1776520620223	session_1776520620223	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:57:00.321358+00	SUCCESS	{}	{}	stepStatus=SUCCESS	\N
6519e0d4-98b8-46c6-9191-649775c1ad65	exec_1776520620223	session_1776520620223	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:57:00.370875+00	FAILED	{}	\N	stepStatus=FAILED, error=Database connection timeout	\N
d12eb15e-4230-45f8-ba9a-f203a259c404	exec_1776520620223	session_1776520620223	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:57:00.420475+00	FAILED	{}	\N	stepStatus=FAILED, error=Retry limit exceeded	\N
73ee0284-fe41-4a8a-abdc-5117e9bfab87	exec_1776520620473	session_1776520620473	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	PROMPT_GENERATION	2026-04-18 13:57:00.571655+00	SUCCESS	{"prompt": "What products do you have?"}	{"content": "We have shoes and shirts."}	stepStatus=SUCCESS	\N
45ecf2b9-5f92-4cb1-a0de-6c5987b6957b	exec_1776520620626	session_1776520620626	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_1	2026-04-18 13:57:00.723955+00	SUCCESS	{"step_number": 1}	{"result": 1}	stepStatus=SUCCESS	\N
18fda1d8-9eb1-4124-81d4-a37aada71edd	exec_1776520620626	session_1776520620626	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_2	2026-04-18 13:57:00.77394+00	SUCCESS	{"step_number": 2}	{"result": 2}	stepStatus=SUCCESS	\N
cf5cb5e8-84ec-4aed-aef7-57eeec07cb9e	exec_1776520620626	session_1776520620626	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_3	2026-04-18 13:57:00.823556+00	SUCCESS	{"step_number": 3}	{"result": 3}	stepStatus=SUCCESS	\N
ee9261b1-9599-4de3-b6f0-eea4adaf8b92	exec_1776520620626	session_1776520620626	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_4	2026-04-18 13:57:00.872631+00	SUCCESS	{"step_number": 4}	{"result": 4}	stepStatus=SUCCESS	\N
d540518e-70d4-44fa-82b2-a67d278c9397	exec_1776520620626	session_1776520620626	\N	AGENT_1	ACTION	EXECUTION_STEP_RECORDED	STEP_5	2026-04-18 13:57:00.919147+00	SUCCESS	{"step_number": 5}	{"result": 5}	stepStatus=SUCCESS	\N
be84bfab-a551-460b-9c63-82214873bad0	5323049e-3879-463e-8277-6a0174f2152f_1776926520526	5323049e-3879-463e-8277-6a0174f2152f	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 06:42:01.377791+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 1\\n\\nCURRENT REQUEST:\\ntake me to electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"5323049e-3879-463e-8277-6a0174f2152f","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 400	\N
06150a80-2e26-45d3-b7de-bb8906cba1d9	5323049e-3879-463e-8277-6a0174f2152f_1776926528639	5323049e-3879-463e-8277-6a0174f2152f	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 06:42:08.828214+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 2\\n\\nCURRENT REQUEST:\\ntake me to electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"5323049e-3879-463e-8277-6a0174f2152f","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 400	\N
7560e95f-c440-4ab8-8d95-f44fc171fa94	5323049e-3879-463e-8277-6a0174f2152f_1776926808256	5323049e-3879-463e-8277-6a0174f2152f	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 06:46:48.852395+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 3\\n\\nCURRENT REQUEST:\\ntake me to electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"5323049e-3879-463e-8277-6a0174f2152f","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 400	\N
b6bc45e7-cca2-40de-b63e-4355c6533a1f	5323049e-3879-463e-8277-6a0174f2152f_1776926899289	5323049e-3879-463e-8277-6a0174f2152f	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 06:48:19.548356+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 4\\n\\nCURRENT REQUEST:\\ntake me to electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"5323049e-3879-463e-8277-6a0174f2152f","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 400	\N
b2a7ca6e-4bad-48fb-9a7a-b76384eb9074	62586ecd-de37-4c84-a20b-5df373ee65ac_1776935271659	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:07:52.67949+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 1\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 400. Response: { "error": { "code": 400, "message": "API key expired. Please renew the API key.", "status": "INVALID_ARGUMENT", "details": [ { "@type": "type.googleapis.com/google.rpc.ErrorInfo", "reason": "API_KEY_INVALID", "domain": "googleapis.com", "metadata": { "service": "generativelanguage.googleapis.com" } }, { "@type": "type.googleapis.com/google.rpc.LocalizedMessage", "locale": "en-US", "message": "API key expired. Please renew the API key." } ] } }	\N
2888a9df-7117-45bb-95fb-a0b3308bbef0	62586ecd-de37-4c84-a20b-5df373ee65ac_1776936956891	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:35:59.065276+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 2\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	\N
7ea8a212-9e7a-4794-9671-a20eb4656cf5	62586ecd-de37-4c84-a20b-5df373ee65ac_1776936973686	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:36:15.653509+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 3\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	\N
7d9ee4e0-8c29-4cc1-8c8e-f348a855db17	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937130797	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:38:52.766412+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 4\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest electronics.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":48,"totalTokens":280},"latencyMs":1936,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"qujpacy4F5C94-EPj4q_yQw","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
ea6ff25f-0f67-4ae1-9e7c-5506115f783e	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937149396	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:39:11.805041+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 5\\n\\nCURRENT REQUEST:\\nelectronics under 30k","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	\N
a7b57a16-406e-480a-aaf7-db89fa6760ff	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937170958	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:39:33.83527+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 6\\n\\nCURRENT REQUEST:\\nshow me headphones","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest headphones.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":48,"totalTokens":280},"latencyMs":2844,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"0ujpae2iG5Gq4-EPhPrb8Aw","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
6dddbd94-c804-407e-aac2-6ed048d7aa58	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937211199	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:40:13.295063+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 7\\n\\nCURRENT REQUEST:\\nshow me a parrot","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	\N
bd77c869-8782-4cd3-ab2b-e7faedbf2c90	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937217917	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:40:19.235941+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 8\\n\\nCURRENT REQUEST:\\nshow me accessories","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	\N
5f517b7b-8b8e-48d5-a2cc-fbdca27b4e06	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937402564	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:43:24.147207+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 9\\n\\nCURRENT REQUEST:\\nfashion products","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	\N
d2383baf-188f-4595-819b-95d2540f0279	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937453664	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:44:15.495263+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 10\\n\\nCURRENT REQUEST:\\nshow me fashion products","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	\N
f42f7bbb-dee8-46fc-9b48-635f8a8fcb05	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937482952	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:44:44.877176+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 11\\n\\nCURRENT REQUEST:\\nshow me fashion products","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"apparel\\",\\n  \\"feedback\\": \\"Certainly, here are our latest fashion products!\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":177,"completionTokens":50,"totalTokens":304},"latencyMs":1898,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"CurpaayyGMajqfkPzqOb6AU","finishReasons":["STOP"]}}	stepStatus=SUCCESS	\N
35301498-6912-44ee-9f23-29998bf3e8e5	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937494519	62586ecd-de37-4c84-a20b-5df373ee65ac	\N	LLM_ADAPTER	ACTION	EXECUTION_STEP_RECORDED	LLM_GENERATION	2026-04-23 09:44:56.329293+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 12\\n\\nCURRENT REQUEST:\\nreturn to home","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	\N	stepStatus=FAILED, error=Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	\N
\.


--
-- Data for Name: conversation_sessions; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.conversation_sessions (session_id, tenant_id, user_id, channel, status, correlation_id, metadata, closed_at, close_reason, created_at, updated_at) FROM stdin;
e1b11ceb-d619-459e-96c8-8c7b61fc8b85	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	a8b1cf86-d023-46a3-b4bc-35c3aa8184d1	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-11 05:40:17.926709+00	2026-04-11 05:40:17.926709+00
5ca3fcec-4af2-47ad-9bf0-5df1cd8ae6cd	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	c292205f-72b1-43b7-be85-f8bc8749144e	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-11 05:44:25.401734+00	2026-04-11 05:44:25.401734+00
b4f1fcae-5652-4274-9c47-c274b4bf6964	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	f02d59c8-a3e7-4266-a1d3-11d16e27c87f	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-11 06:01:38.790258+00	2026-04-11 06:01:38.790258+00
07436f3f-2d9e-4389-b5e0-d7ed1da1fd23	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	6725f730-266d-4225-9e82-4ea0eea7de93	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-11 06:48:17.288601+00	2026-04-11 06:48:17.288601+00
686a2446-f785-4eca-aa70-096d30ac5e87	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	4af543fd-2b34-487e-ad34-628ce8edc1df	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-11 07:15:26.059486+00	2026-04-11 07:15:26.059486+00
e382312c-1487-4779-863e-b31857fa87a9	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	69dead58-e85c-4c24-ae73-705b19bda8dd	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-11 07:28:35.995822+00	2026-04-11 07:28:35.995822+00
dd2276d9-127a-4954-8d38-f30d2d09afd3	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	a18410ec-b4b9-4ab1-919e-0461955a48b1	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-11 07:50:36.879464+00	2026-04-11 07:50:36.879464+00
39a6539a-c49f-4244-9cb6-bad9d5bbeced	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	a0a03d1d-9000-4c00-90e8-4eff30f698bc	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-16 09:09:48.832256+00	2026-04-16 09:09:48.832256+00
af4b1621-cfbd-41e0-aaa7-0b03cf19a601	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	89fe18e4-7f19-4e06-8728-7b2c4d8f7848	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-16 10:57:41.93011+00	2026-04-16 10:57:41.93011+00
32bd3472-1ffb-4737-8b1f-1febf51148ab	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	1e822650-1a30-4b93-8955-ff48051e5316	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-16 11:13:45.82056+00	2026-04-16 11:13:45.82056+00
df287a51-43f3-42f3-b8bb-541337cf4b19	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	4f157971-eb68-4341-a938-2a2c6eab3188	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-16 11:21:19.019321+00	2026-04-16 11:21:19.019321+00
f76ff896-85f0-4306-99e1-ccc26e1a1679	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	66ccec37-6b29-41e1-8772-c9ebd0c0a984	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-16 11:33:58.871293+00	2026-04-16 11:33:58.871293+00
552e007a-a2b5-4498-bb65-caef9aac1152	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	59282944-5ba2-40bc-809b-68f91a423ba7	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-16 11:53:06.080352+00	2026-04-16 11:53:06.080352+00
80db9b2c-a24d-461c-b179-e1880680f960	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	a1037638-cc87-454d-9768-e4183310a492	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-16 12:12:20.676235+00	2026-04-16 12:12:20.676235+00
c9ec3acb-72eb-475d-808c-3f9d9eb5171e	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	cf75595c-f742-4e75-8bb0-881049991913	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-16 12:25:52.11971+00	2026-04-16 12:25:52.11971+00
2322f693-6bb5-46be-a07b-ae4680c59b3f	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	b2809d3e-aed6-403d-8c92-a4eafe94308f	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-16 12:42:50.443129+00	2026-04-16 12:42:50.443129+00
03c48ff7-5eb6-45f2-91b6-c40fdd6932f8	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	f0cc8e72-dfdf-4f52-aebf-63716bb83ce1	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-17 07:25:06.38754+00	2026-04-17 07:25:06.38754+00
460c6344-dfce-4771-b3f4-33abcc4aecd7	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	74b48677-9ec0-4bdd-a85d-b243ba9ed0e6	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-17 09:13:08.215837+00	2026-04-17 09:13:08.215837+00
9244c4b2-6172-4168-96f6-d9cca0f0cbe8	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	e2d4d70e-e20c-4b69-b33a-20983abd0c5c	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-17 10:54:18.231764+00	2026-04-17 10:54:18.231764+00
eee9347c-54ae-4d94-963e-bfc11f6dd688	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	7212f735-5687-4dce-8a2b-2c59a545abf8	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-17 14:37:49.633407+00	2026-04-17 14:37:49.633407+00
b19add19-1bdb-4cc8-8aa0-c6bcc9f7e4cd	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	216cdf14-8739-4dc5-aeeb-9730b6b5ebf5	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-17 14:59:06.664147+00	2026-04-17 14:59:06.664147+00
91d04b9f-0d61-4947-847f-9fbe4d538a7b	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	70dc4404-289f-4d03-aa2c-22b7b3f3a2fa	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-17 15:02:19.642082+00	2026-04-17 15:02:19.642082+00
64a87b63-4dc1-40f7-99af-fed41d0bd29c	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	2ecac166-16fe-4e36-9ad6-696778df08a8	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-18 10:02:26.995806+00	2026-04-18 10:02:26.995806+00
09194889-4a78-407b-b27a-fb6647528ff3	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	30ec6ee7-09f5-452f-8885-f07458196254	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-18 11:35:52.802953+00	2026-04-18 11:35:52.802953+00
5a81d348-cb2b-43c3-b52b-6f7cfba5c2f1	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	b0d5b155-8f05-4288-ba94-0e14e3267c15	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-19 10:12:17.436935+00	2026-04-19 10:12:17.436935+00
5323049e-3879-463e-8277-6a0174f2152f	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	9bd9a5fa-7c21-494c-9529-14ccd25b2613	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-23 06:40:53.292478+00	2026-04-23 06:40:53.292478+00
62586ecd-de37-4c84-a20b-5df373ee65ac	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	voice	ACTIVE	7e9a29c4-8543-42b3-97c0-0c852f2e763d	{"client": "vnova-premium-web", "version": "1.0.0"}	\N	\N	2026-04-23 09:07:44.135633+00	2026-04-23 09:07:44.135633+00
\.


--
-- Data for Name: conversation_turns; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.conversation_turns (id, tenant_id, session_id, role, turn_type, content, metadata, created_at, turn_id, turn_number) FROM stdin;
56cb4db3-7b8e-45d6-859a-ef700d7a89e5	00000000-0000-0000-0000-000000000000	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8	user	TEXT	can you show me some electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 08:24:12.942511+00	56cb4db3-7b8e-45d6-859a-ef700d7a89e5	1
7a39961c-eb48-470a-ae85-5e5aa84ab29e	00000000-0000-0000-0000-000000000000	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8	user	TEXT	can you show me some electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 08:24:26.303267+00	7a39961c-eb48-470a-ae85-5e5aa84ab29e	2
39c91691-001e-4973-9e74-a476d437589b	00000000-0000-0000-0000-000000000000	460c6344-dfce-4771-b3f4-33abcc4aecd7	user	TEXT	show me some electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 09:13:17.73597+00	39c91691-001e-4973-9e74-a476d437589b	1
c8786ded-2f7e-4056-bc09-25c0827f141b	00000000-0000-0000-0000-000000000000	460c6344-dfce-4771-b3f4-33abcc4aecd7	user	TEXT	show me some electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 09:14:47.905441+00	c8786ded-2f7e-4056-bc09-25c0827f141b	2
bac148bd-e62a-4b61-b18a-27887f31e3a3	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:37:59.390807+00	bac148bd-e62a-4b61-b18a-27887f31e3a3	1
ff13ca07-30f5-4be9-b7e3-16bb2bcd7b0c	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:38:33.942834+00	ff13ca07-30f5-4be9-b7e3-16bb2bcd7b0c	2
990fb8f9-7531-4b99-8752-135264cc3270	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me accessories	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:39:33.424722+00	990fb8f9-7531-4b99-8752-135264cc3270	3
dbf4843f-12c3-42af-932e-e97cd5cbb8bb	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me accessories under 85	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:39:41.828948+00	dbf4843f-12c3-42af-932e-e97cd5cbb8bb	4
21b08e88-55d0-4d12-a82e-ce9fd609c9c2	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me accessories	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:58:14.453343+00	21b08e88-55d0-4d12-a82e-ce9fd609c9c2	5
2d6e7513-614c-49a9-8b5b-c4afc3b930cd	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:58:22.100442+00	2d6e7513-614c-49a9-8b5b-c4afc3b930cd	6
fd063f99-bb39-448f-90ec-e79598075af4	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:58:39.890825+00	fd063f99-bb39-448f-90ec-e79598075af4	7
288282ac-5b23-4abf-9bae-0d9defbf8ab3	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me accessories	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:59:11.413017+00	288282ac-5b23-4abf-9bae-0d9defbf8ab3	8
2eecf474-3348-4ad2-bfbc-e4dc17f2cc3c	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:59:20.45502+00	2eecf474-3348-4ad2-bfbc-e4dc17f2cc3c	9
08e87b5b-361e-46fc-8c97-cac0d4e9d586	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me electronics under 500	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:59:28.729874+00	08e87b5b-361e-46fc-8c97-cac0d4e9d586	10
f19e7bab-ce8f-43d8-8a4c-8540985b416e	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me electronics under 250	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 14:59:36.877163+00	f19e7bab-ce8f-43d8-8a4c-8540985b416e	11
fc1dcdc5-6ec6-49da-ad53-6779814a3029	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me shoes	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 15:01:32.361497+00	fc1dcdc5-6ec6-49da-ad53-6779814a3029	12
8ee4bc42-9fb1-4cb4-8040-5464eec8132d	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	show me something	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 15:01:50.39894+00	8ee4bc42-9fb1-4cb4-8040-5464eec8132d	13
9b30b33a-b493-4802-946e-e6f616e515eb	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	shoes	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 15:03:13.550655+00	9b30b33a-b493-4802-946e-e6f616e515eb	14
7b256d9d-ede5-4e8d-84b9-f6877283e65f	00000000-0000-0000-0000-000000000000	eee9347c-54ae-4d94-963e-bfc11f6dd688	user	TEXT	go to electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-17 15:06:09.611602+00	7b256d9d-ede5-4e8d-84b9-f6877283e65f	15
7126f864-4292-4732-a9cf-49bc5d966215	00000000-0000-0000-0000-000000000000	5323049e-3879-463e-8277-6a0174f2152f	user	TEXT	take me to electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 06:42:00.368613+00	7126f864-4292-4732-a9cf-49bc5d966215	1
c84c4f23-7431-47a5-b73e-b5ee55d4a791	00000000-0000-0000-0000-000000000000	5323049e-3879-463e-8277-6a0174f2152f	user	TEXT	take me to electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 06:42:08.531237+00	c84c4f23-7431-47a5-b73e-b5ee55d4a791	2
d425fe0c-5ff0-4694-b253-a5b56875dd43	00000000-0000-0000-0000-000000000000	5323049e-3879-463e-8277-6a0174f2152f	user	TEXT	take me to electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 06:46:48.0697+00	d425fe0c-5ff0-4694-b253-a5b56875dd43	3
c4c86a76-d3ee-47cd-a166-8a481fc09a22	00000000-0000-0000-0000-000000000000	5323049e-3879-463e-8277-6a0174f2152f	user	TEXT	take me to electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 06:48:19.186382+00	c4c86a76-d3ee-47cd-a166-8a481fc09a22	4
b5f072e9-132c-4268-ad17-5468e1efc031	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	show me electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:07:51.449638+00	b5f072e9-132c-4268-ad17-5468e1efc031	1
d7b1ad5f-b605-4a49-adb5-feb038db3899	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	show me electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:35:56.702024+00	d7b1ad5f-b605-4a49-adb5-feb038db3899	2
4bd4ecf6-c989-49cb-9fe8-77da38882e90	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	show me electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:36:13.578834+00	4bd4ecf6-c989-49cb-9fe8-77da38882e90	3
129796ca-be11-4d1e-8a58-e70527cbfe01	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	show me electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:38:50.637031+00	129796ca-be11-4d1e-8a58-e70527cbfe01	4
7fc26d31-6a4e-49c3-8d0d-83776bfcd451	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	electronics under 30k	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:39:08.770239+00	7fc26d31-6a4e-49c3-8d0d-83776bfcd451	5
3974e205-a127-40a5-b02d-a599e0999c41	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	show me headphones	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:39:30.867469+00	3974e205-a127-40a5-b02d-a599e0999c41	6
7e9fe93c-0e9e-40fa-83b2-bd2c235d033c	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	show me a parrot	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:40:11.101044+00	7e9fe93c-0e9e-40fa-83b2-bd2c235d033c	7
e3b3f558-093c-4481-94de-36b702cc0211	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	show me accessories	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:40:17.831558+00	e3b3f558-093c-4481-94de-36b702cc0211	8
f27b088e-28e2-46db-b6d8-c36258fac736	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	fashion products	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:43:22.459399+00	f27b088e-28e2-46db-b6d8-c36258fac736	9
52ed486d-b464-4fde-8b4e-77578c40f63b	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	show me fashion products	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:44:13.578827+00	52ed486d-b464-4fde-8b4e-77578c40f63b	10
9a757a0b-e7e5-4c03-9c5e-fdeb1f60342d	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	show me fashion products	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:44:42.865537+00	9a757a0b-e7e5-4c03-9c5e-fdeb1f60342d	11
dc46f74c-bade-4bef-9756-8bfd012dfbee	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	return to home	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-23 09:44:54.434563+00	dc46f74c-bade-4bef-9756-8bfd012dfbee	12
f4e87a8f-5b53-4e9a-9e90-3acf297a958a	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	show me electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-27 11:07:06.330831+00	f4e87a8f-5b53-4e9a-9e90-3acf297a958a	13
9252acaf-c105-46d1-bb7a-fc390a3d560c	00000000-0000-0000-0000-000000000000	62586ecd-de37-4c84-a20b-5df373ee65ac	user	TEXT	electronics	{"device": "web_browser", "locale": null, "channel": "voice_assistant_gui"}	2026-04-27 11:08:19.375272+00	9252acaf-c105-46d1-bb7a-fc390a3d560c	14
\.


--
-- Data for Name: execution_step_logs; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.execution_step_logs (id, execution_id, step_number, step_name, "timestamp", status, input_payload, output_payload, error_message, session_id, agent_id, agent_version) FROM stdin;
a4078579-a946-45cb-8abf-a78eb47604cc	b6dc5e5b-9568-4ba2-aa21-b89dc153f9b1_1775127907358	1	LLM_GENERATION	2026-04-02 11:05:07.707426+00	SUCCESS	{"prompt":"trace probe","systemMessage":null,"sessionId":"b6dc5e5b-9568-4ba2-aa21-b89dc153f9b1","tenantId":"1e155056-7d0a-4e7f-ad3e-95fbe2cc62ed","maxTokens":1024,"temperature":0.7,"parameters":{},"seed":834489300,"deterministic":true}	{"content":"LLM adapter not configured (NoOpGeminiAdapter).","model":"noop","providerName":"GEMINI","tokenUsage":{"promptTokens":0,"completionTokens":0,"totalTokens":0},"latencyMs":0,"metadata":{"provider":"GEMINI","adapter":"NoOpGeminiAdapter"}}	\N	b6dc5e5b-9568-4ba2-aa21-b89dc153f9b1	LLM_ADAPTER	\N
017bda32-83dd-4e26-8be2-2e2058ec95ab	007fa688-f363-46bd-bf05-3bfdf046a0e9_1775128821735	1	LLM_GENERATION	2026-04-02 11:20:22.118476+00	SUCCESS	{"prompt":"trace probe","systemMessage":null,"sessionId":"007fa688-f363-46bd-bf05-3bfdf046a0e9","tenantId":"19f448cf-74ad-4b61-be38-629ab335b592","maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-908904572,"deterministic":true}	{"content":"LLM adapter not configured (NoOpGeminiAdapter).","model":"noop","providerName":"GEMINI","tokenUsage":{"promptTokens":0,"completionTokens":0,"totalTokens":0},"latencyMs":0,"metadata":{"provider":"GEMINI","adapter":"NoOpGeminiAdapter"}}	\N	007fa688-f363-46bd-bf05-3bfdf046a0e9	LLM_ADAPTER	\N
8c21d45a-3d5c-4565-99b5-6baef7b59566	f1743967-a96e-4461-ba11-ca87c71a1800_1775129453743	1	LLM_GENERATION	2026-04-02 11:30:54.087007+00	SUCCESS	{"prompt":"trace probe","systemMessage":null,"sessionId":"f1743967-a96e-4461-ba11-ca87c71a1800","tenantId":"88df4340-15df-441f-9475-78508bee0fec","maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-1979826855,"deterministic":true}	{"content":"LLM adapter not configured (NoOpGeminiAdapter).","model":"noop","providerName":"GEMINI","tokenUsage":{"promptTokens":0,"completionTokens":0,"totalTokens":0},"latencyMs":0,"metadata":{"provider":"GEMINI","adapter":"NoOpGeminiAdapter"}}	\N	f1743967-a96e-4461-ba11-ca87c71a1800	LLM_ADAPTER	\N
fa4629cb-bb31-4af2-bbb8-de2603832cfa	e355197c-b412-4eae-b044-804684f13def_1775129644720	1	LLM_GENERATION	2026-04-02 11:34:05.185749+00	SUCCESS	{"prompt":"trace probe","systemMessage":null,"sessionId":"e355197c-b412-4eae-b044-804684f13def","tenantId":"e10163e4-3c2a-4264-b497-26a982824147","maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1952789372,"deterministic":true}	{"content":"LLM adapter not configured (NoOpGeminiAdapter).","model":"noop","providerName":"GEMINI","tokenUsage":{"promptTokens":0,"completionTokens":0,"totalTokens":0},"latencyMs":0,"metadata":{"provider":"GEMINI","adapter":"NoOpGeminiAdapter"}}	\N	e355197c-b412-4eae-b044-804684f13def	LLM_ADAPTER	\N
9d270f97-12fe-41f0-b4d5-1b3ffb9c3ed8	26e1edc7-faed-4fcf-861e-1cf192e175eb_1775130077124	1	LLM_GENERATION	2026-04-02 11:41:17.65552+00	SUCCESS	{"prompt":"trace probe","systemMessage":null,"sessionId":"26e1edc7-faed-4fcf-861e-1cf192e175eb","tenantId":"3aa4557b-e230-4eba-80e9-7a021d90bca4","maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1483174556,"deterministic":true}	{"content":"LLM adapter not configured (NoOpGeminiAdapter).","model":"noop","providerName":"GEMINI","tokenUsage":{"promptTokens":0,"completionTokens":0,"totalTokens":0},"latencyMs":0,"metadata":{"provider":"GEMINI","adapter":"NoOpGeminiAdapter"}}	\N	26e1edc7-faed-4fcf-861e-1cf192e175eb	LLM_ADAPTER	\N
a39978b9-fa77-44a3-b9b8-dcbe72bfe53f	90468c94-ea33-4349-9b72-397fbbefbc99_1775131360540	1	LLM_GENERATION	2026-04-02 12:02:49.446004+00	SUCCESS	{"prompt":"trace probe","systemMessage":null,"sessionId":"90468c94-ea33-4349-9b72-397fbbefbc99","tenantId":"055877d2-8ffd-4e84-8473-942ec9a51466","maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	{"content":"The term \\"trace probe\\" combines two concepts that are often used together, especially in the fields of computing, electronics, and debugging. It generally refers to a **mechanism or technique used to monitor and record","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":3,"completionTokens":41,"totalTokens":1023},"latencyMs":8423,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"4VrOab6UIKjVqfkP_Ia58A8","finishReasons":["MAX_TOKENS"]}}	\N	90468c94-ea33-4349-9b72-397fbbefbc99	LLM_ADAPTER	\N
4f9648c9-71e9-48b0-b8b0-b80a6e13e4ca	it-exec-eb47bc78-9da3-453f-a9c0-07de1b26e4ba	1	ORDER_STATUS	2026-04-06 06:50:44.275222+00	SUCCESS	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-3f34d578-b47e-4584-bb30-dc7f50c91ded","executionId":"it-exec-eb47bc78-9da3-453f-a9c0-07de1b26e4ba","agentId":"it-agent-ed091e94-b569-48aa-b706-7380dc614da9"}	{"status":"SUCCESS","action":"ORDER_STATUS","data":{"order_id":"ORD-1001","current_status":"PAYMENT_PENDING","estimated_delivery":"2024-01-20T06:49:00Z","created_at":"2024-01-17T06:49:00Z","last_updated":"2024-01-17T16:49:00Z","timeline":[{"status":"CREATED","timestamp":"2024-01-17T06:49:00Z"},{"status":"PAYMENT_PENDING","timestamp":"2024-01-17T16:49:00Z"}]},"errorCode":null,"errorMessage":null,"timestamp":"2026-04-06T06:50:44.260133200Z"}	\N	it-session-3f34d578-b47e-4584-bb30-dc7f50c91ded	OrderStatusActionHandler	\N
89d565ad-4377-43e8-9f74-cc321e2c55f5	it-exec-48c4c866-a2bc-4641-8b23-d90653edd81c	1	ORDER_STATUS	2026-04-06 06:52:34.84943+00	SUCCESS	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-f2d4f3d1-2e6e-4e8a-9b07-56c3634b661e","executionId":"it-exec-48c4c866-a2bc-4641-8b23-d90653edd81c","agentId":"it-agent-9e63879f-4bda-43f0-8d3d-4076118b267c"}	{"status":"SUCCESS","action":"ORDER_STATUS","data":{"order_id":"ORD-1001","current_status":"PAYMENT_PENDING","estimated_delivery":"2024-01-20T06:49:00Z","created_at":"2024-01-17T06:49:00Z","last_updated":"2024-01-17T16:49:00Z","timeline":[{"status":"CREATED","timestamp":"2024-01-17T06:49:00Z"},{"status":"PAYMENT_PENDING","timestamp":"2024-01-17T16:49:00Z"}]},"errorCode":null,"errorMessage":null,"timestamp":"2026-04-06T06:52:34.832196200Z"}	\N	it-session-f2d4f3d1-2e6e-4e8a-9b07-56c3634b661e	OrderStatusActionHandler	\N
9c9a854f-aeaf-47d4-b25c-da91fb0c1042	action-exec-d64d5c82-aeca-4105-a740-e532179adbfb	1	INVALID_REQUEST	2026-04-06 07:25:08.377751+00	FAILURE	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"status":"FAILURE","action":null,"data":{},"errorCode":"INVALID_REQUEST","errorMessage":"action is required","timestamp":"2026-04-06T07:25:08.369060200Z"}	action is required	action-session-4b0c4d7e-20a7-4a72-bff8-b8f757c7e905	platform-executor	\N
67dde4c9-81f8-4405-bfc3-4d2bb67b7d7b	action-exec-af95a2cc-dc8a-4e70-89fc-faa106b03b03	1	INVALID_REQUEST	2026-04-06 07:29:25.7638+00	FAILURE	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"status":"FAILURE","action":null,"data":{},"errorCode":"INVALID_REQUEST","errorMessage":"action is required","timestamp":"2026-04-06T07:29:25.760792300Z"}	action is required	action-session-4f4112e5-e489-496e-a1b3-b07a11fe81e3	platform-executor	\N
85434bd7-94e6-49d5-8a02-c76d111c04a9	it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3	1	ORDER_STATUS	2026-04-06 08:24:16.942361+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-877d52bb-969c-4135-8782-c9199f73e94f","executionId":"it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3","agentId":"it-agent-05ece28e-e13e-4fab-a645-9fe184c9bcde"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-877d52bb-969c-4135-8782-c9199f73e94f	it-agent-05ece28e-e13e-4fab-a645-9fe184c9bcde	\N
8655d072-d02e-447e-9004-10b210b2e6b7	exec_1776518894984	3	STEP_3	2026-04-18 13:28:15.173748+00	SUCCESS	{"step_number": 3}	{"result": 3}	\N	session_1776518894984	AGENT_1	\N
7d5e39f8-efa9-4660-b7a5-a079aac8ae47	it-exec-af76568f-f882-4c3b-b2be-fdfa27073127	1	ORDER_STATUS	2026-04-06 07:29:30.513015+00	SUCCESS	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-c7f66586-fd98-4cc1-9aac-e6dd8faff529","executionId":"it-exec-af76568f-f882-4c3b-b2be-fdfa27073127","agentId":"it-agent-0f97d24c-22e7-4f3e-b353-77350e933310"}	{"status":"SUCCESS","action":"ORDER_STATUS","data":{"order_id":"ORD-1001","current_status":"PAYMENT_PENDING","estimated_delivery":"2024-01-20T06:49:00Z","created_at":"2024-01-17T06:49:00Z","last_updated":"2024-01-17T16:49:00Z","timeline":[{"status":"CREATED","timestamp":"2024-01-17T06:49:00Z"},{"status":"PAYMENT_PENDING","timestamp":"2024-01-17T16:49:00Z"}]},"errorCode":null,"errorMessage":null,"timestamp":"2026-04-06T07:29:30.509453800Z"}	\N	it-session-c7f66586-fd98-4cc1-9aac-e6dd8faff529	OrderStatusActionHandler	\N
3a5713b8-9b7e-4bc9-8e19-0c84ce51e1cb	action-exec-5e2262e8-2792-4015-b100-81ddcbdb1700	1	INVALID_REQUEST	2026-04-06 07:34:14.06779+00	FAILURE	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"status":"FAILURE","action":null,"data":{},"errorCode":"INVALID_REQUEST","errorMessage":"action is required","timestamp":"2026-04-06T07:34:14.067790100Z"}	action is required	action-session-1e3e6913-4b09-4bf8-86eb-c2d0b9c35fa8	platform-executor	\N
c6aedd77-987b-4528-bc23-af505f51a0de	action-exec-fab507e0-170a-41b8-8540-bf29daeb3e2f	1	INVALID_REQUEST	2026-04-06 07:51:54.979905+00	FAILURE	{"action":null,"payload":null,"sessionId":null,"executionId":null,"agentId":null}	{"status":"FAILURE","action":null,"data":{},"errorCode":"INVALID_REQUEST","errorMessage":"action is required","timestamp":"2026-04-06T07:51:54.972385700Z"}	action is required	action-session-93030d51-10ab-4669-99b3-847086498e6f	platform-executor	\N
0ea46ba7-4d85-41cf-b423-3816c137ed93	action-exec-d35ac341-e927-4485-8ec8-abd5755b48cf	1	INVALID_REQUEST	2026-04-06 07:53:19.64891+00	FAILURE	{"action":"ORDER_STATUS","payload":null,"sessionId":null,"executionId":null,"agentId":null}	{"status":"FAILURE","action":null,"data":{},"errorCode":"INVALID_REQUEST","errorMessage":"payload is required","timestamp":"2026-04-06T07:53:19.648909500Z"}	payload is required	action-session-ce9e44f0-50f5-4f82-93c6-6f983c386733	platform-executor	\N
a8b5979f-52a0-41f8-ba77-2502e11e5c7e	action-exec-7df7f73d-b15a-464f-8362-1c674e9f436f	1	ORDER_STATUS	2026-04-06 07:54:26.203188+00	SUCCESS	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"status":"SUCCESS","action":"ORDER_STATUS","data":{"order_id":"ORD-1001","current_status":"PAYMENT_PENDING","estimated_delivery":"2024-01-20T06:49:00Z","created_at":"2024-01-17T06:49:00Z","last_updated":"2024-01-17T16:49:00Z","timeline":[{"status":"CREATED","timestamp":"2024-01-17T06:49:00Z"},{"status":"PAYMENT_PENDING","timestamp":"2024-01-17T16:49:00Z"}]},"errorCode":null,"errorMessage":null,"timestamp":"2026-04-06T07:54:26.200211200Z"}	\N	action-session-a1cedc5b-6232-4526-bed0-205ca56a7b46	OrderStatusActionHandler	\N
5bc72861-09fe-4858-948b-b2bb2534085c	it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80	1	ORDER_STATUS	2026-04-06 08:07:23.836863+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254","executionId":"it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80","agentId":"it-agent-6d3d5634-6228-475a-8f88-c7fece642325"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254	it-agent-6d3d5634-6228-475a-8f88-c7fece642325	\N
81aa851e-f723-4f13-898f-2a6c83a2d76e	it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80	2	ORDER_STATUS	2026-04-06 08:07:24.675981+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254","executionId":"it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80","agentId":"it-agent-6d3d5634-6228-475a-8f88-c7fece642325"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254	OrderStatusActionHandler	\N
796d1cd5-1c8c-4579-b3b2-87727df3ff9c	it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80	3	ORDER_STATUS	2026-04-06 08:07:24.748257+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254","executionId":"it-exec-bee23250-2bb0-485f-9fcc-5c9fcc5cda80","agentId":"it-agent-6d3d5634-6228-475a-8f88-c7fece642325"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	it-session-1b5fadb1-62e8-4f6c-917e-f36a47b3f254	OrderStatusActionHandler	\N
ef48b184-2d78-4865-bc3b-7abc861de3c2	it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e	1	ORDER_STATUS	2026-04-06 08:08:30.435387+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5","executionId":"it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e","agentId":"it-agent-f5e9fe46-4cdb-4299-8740-0f53fff0baba"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5	it-agent-f5e9fe46-4cdb-4299-8740-0f53fff0baba	\N
d3d245b3-e1b3-4e66-a91e-c4f68f5cb423	it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e	2	ORDER_STATUS	2026-04-06 08:08:31.327524+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5","executionId":"it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e","agentId":"it-agent-f5e9fe46-4cdb-4299-8740-0f53fff0baba"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5	OrderStatusActionHandler	\N
3f3eabb2-738c-487c-b06b-51e82f4c5fd1	it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e	3	ORDER_STATUS	2026-04-06 08:08:31.396661+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5","executionId":"it-exec-c873fa9b-bcbb-4715-8d8c-0e0feacdae8e","agentId":"it-agent-f5e9fe46-4cdb-4299-8740-0f53fff0baba"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	it-session-8098422f-c0f4-45f0-a38b-ea3bc8b794b5	OrderStatusActionHandler	\N
4a3101df-89cc-4b3b-ab41-0317f3080b82	it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38	1	ORDER_STATUS	2026-04-06 08:09:32.209786+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-2a795b9a-d61c-466d-b62d-81553d3af3de","executionId":"it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38","agentId":"it-agent-942db8f7-3583-42f9-8b4a-63c52be17d68"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-2a795b9a-d61c-466d-b62d-81553d3af3de	it-agent-942db8f7-3583-42f9-8b4a-63c52be17d68	\N
04e0b027-d099-4677-a20b-430903468c19	it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38	2	ORDER_STATUS	2026-04-06 08:09:33.170856+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-2a795b9a-d61c-466d-b62d-81553d3af3de","executionId":"it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38","agentId":"it-agent-942db8f7-3583-42f9-8b4a-63c52be17d68"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	it-session-2a795b9a-d61c-466d-b62d-81553d3af3de	OrderStatusActionHandler	\N
8c0001c9-ee5e-49e4-abdd-08cfbec3f0c6	it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38	3	ORDER_STATUS	2026-04-06 08:09:33.258742+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-2a795b9a-d61c-466d-b62d-81553d3af3de","executionId":"it-exec-70ff0bb6-4168-48a8-9bef-557fbe8e7a38","agentId":"it-agent-942db8f7-3583-42f9-8b4a-63c52be17d68"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	it-session-2a795b9a-d61c-466d-b62d-81553d3af3de	OrderStatusActionHandler	\N
b23b7877-e9b9-4c1a-bfe8-e114491114b3	it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3	2	ORDER_STATUS	2026-04-06 08:24:17.832483+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-877d52bb-969c-4135-8782-c9199f73e94f","executionId":"it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3","agentId":"it-agent-05ece28e-e13e-4fab-a645-9fe184c9bcde"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	it-session-877d52bb-969c-4135-8782-c9199f73e94f	OrderStatusActionHandler	\N
8998c0c7-0a4a-49d0-a078-6f3826d414d3	it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3	3	ORDER_STATUS	2026-04-06 08:24:17.902444+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-877d52bb-969c-4135-8782-c9199f73e94f","executionId":"it-exec-4c2dfb57-6288-40a3-8549-d0c5e72b8bc3","agentId":"it-agent-05ece28e-e13e-4fab-a645-9fe184c9bcde"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	it-session-877d52bb-969c-4135-8782-c9199f73e94f	OrderStatusActionHandler	\N
09bac030-e2b8-48ff-9828-2dcf7e90efad	it-exec-ed8ce950-cdab-465c-964a-e187365cc69a	1	ORDER_STATUS	2026-04-06 08:30:36.53884+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-d6623b2e-5334-46b4-9056-2ca646acce8d","executionId":"it-exec-ed8ce950-cdab-465c-964a-e187365cc69a","agentId":"it-agent-4c38a467-aed9-48d5-a06d-75c131d4a452"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-d6623b2e-5334-46b4-9056-2ca646acce8d	it-agent-4c38a467-aed9-48d5-a06d-75c131d4a452	\N
584d8818-ad81-4275-9719-61173c167ebe	it-exec-ed8ce950-cdab-465c-964a-e187365cc69a	2	ORDER_STATUS	2026-04-06 08:30:37.338883+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-d6623b2e-5334-46b4-9056-2ca646acce8d","executionId":"it-exec-ed8ce950-cdab-465c-964a-e187365cc69a","agentId":"it-agent-4c38a467-aed9-48d5-a06d-75c131d4a452"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	it-session-d6623b2e-5334-46b4-9056-2ca646acce8d	OrderStatusActionHandler	\N
c6ca8497-8381-4186-8e8f-850dc4c44fdf	it-exec-ed8ce950-cdab-465c-964a-e187365cc69a	3	ORDER_STATUS	2026-04-06 08:30:37.411162+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-d6623b2e-5334-46b4-9056-2ca646acce8d","executionId":"it-exec-ed8ce950-cdab-465c-964a-e187365cc69a","agentId":"it-agent-4c38a467-aed9-48d5-a06d-75c131d4a452"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	it-session-d6623b2e-5334-46b4-9056-2ca646acce8d	OrderStatusActionHandler	\N
c8a94f0d-555b-4e2f-b101-f3851afdcc0e	it-exec-8e492aaf-c211-413f-b809-34a525115dc9	1	ORDER_STATUS	2026-04-06 08:34:40.243846+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-ec903130-e688-445d-a279-fb4f4669400a","executionId":"it-exec-8e492aaf-c211-413f-b809-34a525115dc9","agentId":"it-agent-bf39d3f4-2a82-476a-9512-62d4e9265535"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-ec903130-e688-445d-a279-fb4f4669400a	it-agent-bf39d3f4-2a82-476a-9512-62d4e9265535	\N
c2bb156a-aa96-41c5-8274-c7d590dc2205	it-exec-8e492aaf-c211-413f-b809-34a525115dc9	3	ORDER_STATUS	2026-04-06 08:34:41.225402+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-ec903130-e688-445d-a279-fb4f4669400a","executionId":"it-exec-8e492aaf-c211-413f-b809-34a525115dc9","agentId":"it-agent-bf39d3f4-2a82-476a-9512-62d4e9265535"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	it-session-ec903130-e688-445d-a279-fb4f4669400a	it-agent-bf39d3f4-2a82-476a-9512-62d4e9265535	\N
71d398ff-0518-4742-8b2e-559e66ac6b28	it-exec-5d137c6d-08d9-4b63-bbb9-9b8dd61da522	1	ORDER_STATUS	2026-04-06 08:35:51.119134+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-07986e72-0029-4660-8db0-208a5374b62b","executionId":"it-exec-5d137c6d-08d9-4b63-bbb9-9b8dd61da522","agentId":"it-agent-fb3e694c-24a4-4a77-8169-a0b92e22d5d6"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-07986e72-0029-4660-8db0-208a5374b62b	it-agent-fb3e694c-24a4-4a77-8169-a0b92e22d5d6	\N
723b0b7c-6e6a-46c0-8620-af96c93e6ba6	it-exec-5d137c6d-08d9-4b63-bbb9-9b8dd61da522	3	ORDER_STATUS	2026-04-06 08:35:52.073858+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-07986e72-0029-4660-8db0-208a5374b62b","executionId":"it-exec-5d137c6d-08d9-4b63-bbb9-9b8dd61da522","agentId":"it-agent-fb3e694c-24a4-4a77-8169-a0b92e22d5d6"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	it-session-07986e72-0029-4660-8db0-208a5374b62b	it-agent-fb3e694c-24a4-4a77-8169-a0b92e22d5d6	\N
b94d5628-a7ef-47fd-9d14-eb9a62b27e72	action-exec-dd94217b-ad46-4b8e-8b02-1ee021eb9b7d	1	ORDER_STATUS	2026-04-06 09:25:56.218835+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	action-session-1aed29bf-65f1-4165-a609-b9bc622ce23e	platform-executor	\N
20c33931-34fb-47ad-a3dd-646e46bd8968	action-exec-dd94217b-ad46-4b8e-8b02-1ee021eb9b7d	2	ORDER_STATUS	2026-04-06 09:25:57.205619+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	action-session-1aed29bf-65f1-4165-a609-b9bc622ce23e	OrderStatusActionHandler	\N
c38ea237-ba39-406d-b055-b4be437ab6c2	action-exec-dd94217b-ad46-4b8e-8b02-1ee021eb9b7d	3	ORDER_STATUS	2026-04-06 09:25:57.290455+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	action-session-1aed29bf-65f1-4165-a609-b9bc622ce23e	OrderStatusActionHandler	\N
2042c647-b520-4cbe-92e5-8ff407b6e7d9	action-exec-2e213866-d62c-4dab-8cb2-db2f151d82e1	1	INVALID_REQUEST	2026-04-06 09:26:09.639634+00	INIT	{}	{"action":"INVALID_REQUEST","state":"INIT","errorMessage":null}	\N	action-session-7eba6575-0b18-4b98-bd98-ce044fbe6672	platform-executor	\N
23eccc06-994e-46b7-9a20-6ba0d49f3e16	action-exec-2e213866-d62c-4dab-8cb2-db2f151d82e1	3	INVALID_REQUEST	2026-04-06 09:26:09.696002+00	FAILED	{}	{"action":"INVALID_REQUEST","state":"FAILED","errorMessage":"request is required"}	request is required	action-session-7eba6575-0b18-4b98-bd98-ce044fbe6672	platform-executor	\N
e3111bdd-64be-499e-9d56-78f22e7fb63d	pm-timeout-exec-1	1	ORDER_STATUS	2026-04-06 09:26:26.909757+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"pm-timeout-session-1","executionId":"pm-timeout-exec-1","agentId":null}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	pm-timeout-session-1	platform-executor	\N
6b865410-590e-4f62-ab18-bad23ee53628	pm-timeout-exec-1	2	ORDER_STATUS	2026-04-06 09:26:26.965328+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"pm-timeout-session-1","executionId":"pm-timeout-exec-1","agentId":null}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	pm-timeout-session-1	OrderStatusActionHandler	\N
566bd4cf-ec44-4940-85bc-233bfea50d0c	exec_1776518796906	1	PROMPT_GENERATION	2026-04-18 13:26:36.977774+00	SUCCESS	{"prompt": "What products do you have?"}	{"content": "We have shoes and shirts."}	\N	session_1776518796906	AGENT_1	\N
d93f4a75-c99f-461b-a541-1ae6b6eebdcb	pm-timeout-exec-1	3	ORDER_STATUS	2026-04-06 09:26:27.014217+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"pm-timeout-session-1","executionId":"pm-timeout-exec-1","agentId":null}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	pm-timeout-session-1	OrderStatusActionHandler	\N
7a9af8d5-6e0b-4d66-916f-9b4c4b45d2b0	demo-exec-invalid-101	1	ORDER_STATUS	2026-04-07 11:46:20.880565+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-101","executionId":"demo-exec-invalid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-101	demo-agent	\N
ea658763-889b-4192-b95c-94ac7db8e911	demo-exec-invalid-101	3	ORDER_STATUS	2026-04-07 11:46:21.05191+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-101","executionId":"demo-exec-invalid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	demo-session-101	demo-agent	\N
f733d6e8-b90d-423a-b662-88b099817ceb	demo-exec-invalid-101	1	ORDER_STATUS	2026-04-07 11:47:24.625876+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-101","executionId":"demo-exec-invalid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-101	demo-agent	\N
3e9c8bd1-fb3c-424b-b306-c004283d21ac	demo-exec-invalid-101	3	ORDER_STATUS	2026-04-07 11:47:24.681+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-101","executionId":"demo-exec-invalid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	demo-session-101	demo-agent	\N
b0f3b785-ff97-4582-ad1f-aa0f9ec3a5b1	demo-exec-valid-101	1	ORDER_STATUS	2026-04-07 11:47:37.512993+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-101","executionId":"demo-exec-valid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-101	demo-agent	\N
0f2f97b2-f72a-4fcf-b822-543226ee40d5	demo-exec-valid-101	2	ORDER_STATUS	2026-04-07 11:47:37.56641+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-101","executionId":"demo-exec-valid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	demo-session-101	OrderStatusActionHandler	\N
51c30d9d-8da4-4f40-9171-552b27d30746	demo-exec-valid-101	3	ORDER_STATUS	2026-04-07 11:47:37.617993+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-101","executionId":"demo-exec-valid-101","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	demo-session-101	OrderStatusActionHandler	\N
8f2ab5c1-59de-488d-9609-5e2318a7bd14	demo-exec-structured-201	1	ORDER_STATUS	2026-04-07 11:49:55.187769+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-201","executionId":"demo-exec-structured-201","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-201	demo-agent	\N
ff7c0298-4aaf-49bf-a607-466d848fc6c1	demo-exec-structured-201	2	ORDER_STATUS	2026-04-07 11:49:55.237286+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-201","executionId":"demo-exec-structured-201","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	demo-session-201	OrderStatusActionHandler	\N
fce82ffa-4079-46ab-955d-68de7071282c	demo-exec-structured-201	3	ORDER_STATUS	2026-04-07 11:49:55.282386+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-201","executionId":"demo-exec-structured-201","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	demo-session-201	OrderStatusActionHandler	\N
abf4ebec-5b8b-4af4-88bc-bdafe282f002	demo-exec-structured-202	1	ORDER_STATUS	2026-04-07 11:50:16.065742+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-202","executionId":"demo-exec-structured-202","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-202	demo-agent	\N
76be75ce-4f17-4960-b224-811813542f2c	demo-exec-structured-202	3	ORDER_STATUS	2026-04-07 11:50:16.114327+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-202","executionId":"demo-exec-structured-202","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	demo-session-202	demo-agent	\N
04bd80d7-73cf-4c8d-9cba-f24f4b40a551	demo-exec-structured-202	1	ORDER_STATUS	2026-04-07 11:50:45.880995+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-202","executionId":"demo-exec-structured-202","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-202	demo-agent	\N
031675f8-25af-47dc-aee8-3e5c5d2cc389	demo-exec-structured-202	3	ORDER_STATUS	2026-04-07 11:50:45.933867+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-202","executionId":"demo-exec-structured-202","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	demo-session-202	demo-agent	\N
6018f910-f3a1-4214-b1f9-6e269a93bb1a	demo-exec-init-301	1	ORDER_STATUS	2026-04-07 11:51:22.652237+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-init-301","executionId":"demo-exec-init-301","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-init-301	demo-agent	\N
27367613-bc04-4970-8a07-78afc3b65ca6	demo-exec-init-301	2	ORDER_STATUS	2026-04-07 11:51:22.698027+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-init-301","executionId":"demo-exec-init-301","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	demo-session-init-301	OrderStatusActionHandler	\N
baaefa33-a537-4ad7-83ea-59e522821c62	demo-exec-init-301	3	ORDER_STATUS	2026-04-07 11:51:22.754749+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-init-301","executionId":"demo-exec-init-301","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	demo-session-init-301	OrderStatusActionHandler	\N
e7577bdc-addb-4d4f-89b6-ceaa8b912de2	demo-exec-init-302	1	ORDER_STATUS	2026-04-07 11:52:32.110579+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-init-302","executionId":"demo-exec-init-302","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-init-302	demo-agent	\N
2f71a0ef-8d06-4b9e-9c0e-885e5a2bb335	exec_1776518797056	1	STEP_1	2026-04-18 13:26:37.129637+00	SUCCESS	{"step_number": 1}	{"result": 1}	\N	session_1776518797056	AGENT_1	\N
747db599-0901-416f-9cf5-52f51495ced8	demo-exec-init-302	3	ORDER_STATUS	2026-04-07 11:52:32.161472+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-init-302","executionId":"demo-exec-init-302","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	demo-session-init-302	demo-agent	\N
fcd23ea8-c8d2-43bb-b729-fec485c39af4	action-exec-6a44f24a-50cf-44a3-9cec-dee699feddae	1	INVALID_REQUEST	2026-04-07 12:52:54.852021+00	INIT	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"INVALID_REQUEST","state":"INIT","errorMessage":null}	\N	action-session-097be614-3c4d-460d-a06e-17541de9b861	platform-executor	\N
679336f0-0ffe-408f-9c2c-cdedb357ef54	action-exec-6a44f24a-50cf-44a3-9cec-dee699feddae	3	INVALID_REQUEST	2026-04-07 12:52:55.48101+00	FAILED	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"INVALID_REQUEST","state":"FAILED","errorMessage":"action is required"}	action is required	action-session-097be614-3c4d-460d-a06e-17541de9b861	platform-executor	\N
adfbf69c-0630-42f8-807c-522bf8bde86b	it-exec-f9ddf26c-036e-494a-a2a6-b382ccfd44ff	1	ORDER_STATUS	2026-04-07 12:53:00.539537+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-695f6e15-58b5-48f8-832a-909b2299fb14","executionId":"it-exec-f9ddf26c-036e-494a-a2a6-b382ccfd44ff","agentId":"it-agent-78254aaa-e27d-43fb-b77f-3589529993d2"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-695f6e15-58b5-48f8-832a-909b2299fb14	it-agent-78254aaa-e27d-43fb-b77f-3589529993d2	\N
ac6e6ffa-2e59-4d9b-929f-a78bc2b31e01	it-exec-f9ddf26c-036e-494a-a2a6-b382ccfd44ff	3	ORDER_STATUS	2026-04-07 12:53:00.755539+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-695f6e15-58b5-48f8-832a-909b2299fb14","executionId":"it-exec-f9ddf26c-036e-494a-a2a6-b382ccfd44ff","agentId":"it-agent-78254aaa-e27d-43fb-b77f-3589529993d2"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	it-session-695f6e15-58b5-48f8-832a-909b2299fb14	it-agent-78254aaa-e27d-43fb-b77f-3589529993d2	\N
cb77e5e1-5855-425d-ada4-c942aa1a3fe3	it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218	1	ORDER_STATUS	2026-04-07 12:53:00.956895+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7","executionId":"it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218","agentId":"it-agent-b2ca1c25-3e90-4c6f-975d-dfc89de8c01a"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7	it-agent-b2ca1c25-3e90-4c6f-975d-dfc89de8c01a	\N
eba2375f-8306-4095-90a4-3ad108a13829	it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218	2	ORDER_STATUS	2026-04-07 12:53:01.011895+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7","executionId":"it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218","agentId":"it-agent-b2ca1c25-3e90-4c6f-975d-dfc89de8c01a"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7	OrderStatusActionHandler	\N
8b2b3882-132f-4ae3-a1fe-49dc06843135	it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218	3	ORDER_STATUS	2026-04-07 12:53:01.080899+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7","executionId":"it-exec-16eeccea-1ad1-429f-94be-fdcba38c7218","agentId":"it-agent-b2ca1c25-3e90-4c6f-975d-dfc89de8c01a"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	it-session-9795e228-3fcb-4fd9-a2c1-875e3f316ec7	OrderStatusActionHandler	\N
fb0d8ff9-3b4d-48a6-ab98-5ef4170914d0	action-exec-b2744bf7-dd46-4cbc-b5c8-43d99220816a	1	INVALID_REQUEST	2026-04-07 12:54:12.027193+00	INIT	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"INVALID_REQUEST","state":"INIT","errorMessage":null}	\N	action-session-1e5d80c6-d7ed-41c8-960a-d51ebf45fd48	platform-executor	\N
9c4753ff-225f-49a3-a698-dca89c33fc7c	action-exec-b2744bf7-dd46-4cbc-b5c8-43d99220816a	3	INVALID_REQUEST	2026-04-07 12:54:12.662564+00	FAILED	{"action":" ","payload":{"order_id":"ORD-1001"},"sessionId":null,"executionId":null,"agentId":null}	{"action":"INVALID_REQUEST","state":"FAILED","errorMessage":"action is required"}	action is required	action-session-1e5d80c6-d7ed-41c8-960a-d51ebf45fd48	platform-executor	\N
5b42d770-a005-481b-aa6e-32fe8c9a7b69	it-exec-122d56ac-ab64-4ec4-a598-d2dddb49bf32	1	ORDER_STATUS	2026-04-07 12:54:17.613769+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-5eb88d4e-1acc-48b8-a2eb-6da35556bc9c","executionId":"it-exec-122d56ac-ab64-4ec4-a598-d2dddb49bf32","agentId":"it-agent-85e526d2-3e62-4a0d-b59f-9ffe5d899856"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-5eb88d4e-1acc-48b8-a2eb-6da35556bc9c	it-agent-85e526d2-3e62-4a0d-b59f-9ffe5d899856	\N
ecbd18b5-d00b-4f95-9eee-a0a0d2fd8824	it-exec-122d56ac-ab64-4ec4-a598-d2dddb49bf32	3	ORDER_STATUS	2026-04-07 12:54:17.830341+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"it-session-5eb88d4e-1acc-48b8-a2eb-6da35556bc9c","executionId":"it-exec-122d56ac-ab64-4ec4-a598-d2dddb49bf32","agentId":"it-agent-85e526d2-3e62-4a0d-b59f-9ffe5d899856"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	it-session-5eb88d4e-1acc-48b8-a2eb-6da35556bc9c	it-agent-85e526d2-3e62-4a0d-b59f-9ffe5d899856	\N
2dac1ba6-4dca-4651-964b-63fde9cd6d00	it-exec-619a704c-1550-4fd4-825a-f7d11cda550c	1	ORDER_STATUS	2026-04-07 12:54:18.022303+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-ce09e456-995d-411d-a486-51239701509c","executionId":"it-exec-619a704c-1550-4fd4-825a-f7d11cda550c","agentId":"it-agent-5775cccb-240d-4438-85f2-1c2138e1a3e1"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	it-session-ce09e456-995d-411d-a486-51239701509c	it-agent-5775cccb-240d-4438-85f2-1c2138e1a3e1	\N
eea2b17e-61fb-4b36-84b2-e5b7d0791555	it-exec-619a704c-1550-4fd4-825a-f7d11cda550c	2	ORDER_STATUS	2026-04-07 12:54:18.108571+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-ce09e456-995d-411d-a486-51239701509c","executionId":"it-exec-619a704c-1550-4fd4-825a-f7d11cda550c","agentId":"it-agent-5775cccb-240d-4438-85f2-1c2138e1a3e1"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	it-session-ce09e456-995d-411d-a486-51239701509c	OrderStatusActionHandler	\N
c999535b-01a8-4f67-a5f3-7779417251cc	it-exec-619a704c-1550-4fd4-825a-f7d11cda550c	3	ORDER_STATUS	2026-04-07 12:54:18.195043+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"it-session-ce09e456-995d-411d-a486-51239701509c","executionId":"it-exec-619a704c-1550-4fd4-825a-f7d11cda550c","agentId":"it-agent-5775cccb-240d-4438-85f2-1c2138e1a3e1"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	it-session-ce09e456-995d-411d-a486-51239701509c	OrderStatusActionHandler	\N
19d3846a-06bc-4dcc-a73c-4d03f0b26d26	exec_1776518797056	2	STEP_2	2026-04-18 13:26:37.177655+00	SUCCESS	{"step_number": 2}	{"result": 2}	\N	session_1776518797056	AGENT_1	\N
421f599d-5989-436e-af7d-cc62cc8afe98	demo-exec-live-invalid-002	1	ORDER_STATUS	2026-04-07 12:59:04.31525+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-live-002","executionId":"demo-exec-live-invalid-002","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-live-002	demo-agent	\N
2ce3fde0-f5d3-46d7-ae8b-980f427babc5	demo-exec-live-invalid-002	3	ORDER_STATUS	2026-04-07 12:59:04.583032+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-live-002","executionId":"demo-exec-live-invalid-002","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	demo-session-live-002	demo-agent	\N
0793ed7a-3b23-4dd2-b3c5-2d6e5184d775	demo-exec-live-valid-002	1	ORDER_STATUS	2026-04-07 12:59:17.251537+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-002","executionId":"demo-exec-live-valid-002","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-live-002	demo-agent	\N
affa1762-3c92-4ef5-9448-05d98c80a5ee	demo-exec-live-valid-002	2	ORDER_STATUS	2026-04-07 12:59:17.300707+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-002","executionId":"demo-exec-live-valid-002","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	demo-session-live-002	OrderStatusActionHandler	\N
fb0535e2-6036-45aa-be98-644143778ea0	demo-exec-live-valid-002	3	ORDER_STATUS	2026-04-07 12:59:17.352201+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-002","executionId":"demo-exec-live-valid-002","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	demo-session-live-002	OrderStatusActionHandler	\N
9f0a753f-7750-4810-bb3e-1960f58bf9ff	demo-exec-live-invalid-001	1	ORDER_STATUS	2026-04-07 13:01:02.310768+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-live-001","executionId":"demo-exec-live-invalid-001","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-live-001	demo-agent	\N
33c6f685-9edf-4344-b878-19315715b6c1	demo-exec-live-invalid-001	3	ORDER_STATUS	2026-04-07 13:01:02.360352+00	FAILED	{"action":"ORDER_STATUS","payload":{"order_id":42},"sessionId":"demo-session-live-001","executionId":"demo-exec-live-invalid-001","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"FAILED","errorMessage":"Parameter 'order_id' expected type 'String' but got 'Integer'"}	Parameter 'order_id' expected type 'String' but got 'Integer'	demo-session-live-001	demo-agent	\N
c9828c3c-b2f3-4bfc-9d0c-8987a6821855	demo-exec-live-valid-001	1	ORDER_STATUS	2026-04-07 13:01:10.220098+00	INIT	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-001","executionId":"demo-exec-live-valid-001","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"INIT","errorMessage":null}	\N	demo-session-live-001	demo-agent	\N
4bed266b-5d23-4b0b-90fc-251cdcc07f45	demo-exec-live-valid-001	2	ORDER_STATUS	2026-04-07 13:01:10.264646+00	RUNNING	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-001","executionId":"demo-exec-live-valid-001","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"RUNNING","errorMessage":null}	\N	demo-session-live-001	OrderStatusActionHandler	\N
1f7d7c93-a3b5-44e4-ae1b-c00a14816bae	demo-exec-live-valid-001	3	ORDER_STATUS	2026-04-07 13:01:10.309369+00	COMPLETED	{"action":"ORDER_STATUS","payload":{"order_id":"ORD-1001"},"sessionId":"demo-session-live-001","executionId":"demo-exec-live-valid-001","agentId":"demo-agent"}	{"action":"ORDER_STATUS","state":"COMPLETED","errorMessage":null}	\N	demo-session-live-001	OrderStatusActionHandler	\N
2ec99ee0-59cb-480e-b245-bd32174a0215	141e0e0c-5e61-4886-9c01-b7e7345185a4	1	Initialize Context	2026-04-08 07:34:56.86849+00	SUCCESS	{}	{"status":"initialized"}	\N	33333333-3333-3333-3333-333333333333	commerce.order-status-action	\N
5ee38593-57a0-483a-a64a-e6f2865cf863	141e0e0c-5e61-4886-9c01-b7e7345185a4	2	Execute Reasoning	2026-04-08 07:34:57.935362+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	\N	33333333-3333-3333-3333-333333333333	commerce.order-status-action	\N
aba962a3-bf42-4898-a8ec-7912f2d3e5ed	5bbdf129-1e3f-458d-b40e-f2ed5b0e1d7b	1	Initialize Context	2026-04-08 07:53:31.857025+00	SUCCESS	{}	{"status":"initialized"}	\N	33333333-3333-3333-3333-333333333333	commerce.order-status-action	\N
3e7d04db-dddd-42d0-a8a0-c9f870708e94	5bbdf129-1e3f-458d-b40e-f2ed5b0e1d7b	2	Execute Reasoning	2026-04-08 07:53:32.928281+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	\N	33333333-3333-3333-3333-333333333333	commerce.order-status-action	\N
fbc0dc38-282d-4ebe-852e-bd9225615f42	edec48f0-fefe-402a-b3de-10f47e7f3b19	1	Initialize Context	2026-04-08 08:08:39.853578+00	SUCCESS	{}	{"status":"initialized"}	\N	33333333-3333-3333-3333-333333333333	commerce.order-status-action	\N
28a33efe-19a1-46f4-b9f1-fdffbd7bd3a1	edec48f0-fefe-402a-b3de-10f47e7f3b19	2	Execute Reasoning	2026-04-08 08:08:40.904577+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	\N	33333333-3333-3333-3333-333333333333	commerce.order-status-action	\N
32f232ee-3dc8-4246-84df-422a6d44d975	4427a5c5-8267-4776-aa61-47f17946e9b5	1	Initialize Context	2026-04-08 08:09:10.694496+00	SUCCESS	{}	{"status":"initialized"}	\N	33333333-3333-3333-3333-333333333333	commerce.order-status-action	\N
e7f82e50-82af-4342-9dc5-c822292d08ed	4427a5c5-8267-4776-aa61-47f17946e9b5	2	Execute Reasoning	2026-04-08 08:09:11.752773+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	\N	33333333-3333-3333-3333-333333333333	commerce.order-status-action	\N
25d18d7e-46bc-43d3-9ee0-ca26c872be6b	920c3c17-26ae-41f2-85d2-5a6a6ab159e6	1	Initialize Context	2026-04-08 09:35:47.866663+00	SUCCESS	{}	{"status":"initialized"}	\N	11111111-1111-1111-1111-111111111111	commerce.order-status-action	\N
7bbc408c-98c3-45f8-89a3-f2ee8dda07ab	920c3c17-26ae-41f2-85d2-5a6a6ab159e6	2	Execute Reasoning	2026-04-08 09:35:48.933852+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	\N	11111111-1111-1111-1111-111111111111	commerce.order-status-action	\N
52cfa6cc-7275-4df9-b5ff-2cfa5fc8e884	dfdb9fe0-0ed6-471c-8ce6-6bedaaef0e02	1	Initialize Context	2026-04-08 12:17:19.295236+00	SUCCESS	{}	{"status":"initialized"}	\N	11111111-1111-1111-1111-111111111111	commerce.catalog-search-plugin	1.0.0
c16f26b0-00cb-4c47-a4f5-673c90efb06d	dfdb9fe0-0ed6-471c-8ce6-6bedaaef0e02	2	Execute Reasoning	2026-04-08 12:17:20.361249+00	SUCCESS	{"query":"intent"}	{"decision":"route_to_commerce"}	\N	11111111-1111-1111-1111-111111111111	commerce.catalog-search-plugin	1.0.0
7290196f-1740-4c1b-8f38-5651ba2ce435	exec_1776518797056	3	STEP_3	2026-04-18 13:26:37.226608+00	SUCCESS	{"step_number": 3}	{"result": 3}	\N	session_1776518797056	AGENT_1	\N
e1fc174f-2379-480f-9cd5-021e2887cced	exec_1776518797056	4	STEP_4	2026-04-18 13:26:37.277876+00	SUCCESS	{"step_number": 4}	{"result": 4}	\N	session_1776518797056	AGENT_1	\N
eb5f4a7c-c3cb-46b7-b740-f3cf1bcfedbb	exec_1776518797056	5	STEP_5	2026-04-18 13:26:37.334883+00	SUCCESS	{"step_number": 5}	{"result": 5}	\N	session_1776518797056	AGENT_1	\N
97e1aa22-c01c-42c5-932c-12dedcd23dc1	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8_1776414253192	1	LLM_GENERATION	2026-04-17 08:24:15.503551+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 1\\n\\nCURRENT REQUEST:\\ncan you show me some electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"03c48ff7-5eb6-45f2-91b6-c40fdd6932f8","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-466450685,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly, here are our electronics!\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":178,"completionTokens":47,"totalTokens":301},"latencyMs":2288,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"LO7hacLmGvKiqfkPzvbmmQE","finishReasons":["STOP"]}}	\N	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8	LLM_ADAPTER	\N
32b4b9f4-9769-43c7-9a19-31570be8b870	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8_1776414266452	1	LLM_GENERATION	2026-04-17 08:24:28.04912+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 2\\n\\nCURRENT REQUEST:\\ncan you show me some electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"03c48ff7-5eb6-45f2-91b6-c40fdd6932f8","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":912924012,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest electronics.\\",\\n  \\"context_used\\": true\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":178,"completionTokens":48,"totalTokens":291},"latencyMs":1592,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"OO7haZWoM4P_juMPooWusAE","finishReasons":["STOP"]}}	\N	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8	LLM_ADAPTER	\N
64ab3598-5d88-4afe-9bd0-87c2b49a570a	460c6344-dfce-4771-b3f4-33abcc4aecd7_1776417197991	1	LLM_GENERATION	2026-04-17 09:13:20.001957+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 1\\n\\nCURRENT REQUEST:\\nshow me some electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"460c6344-dfce-4771-b3f4-33abcc4aecd7","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-1768284100,"deterministic":true}		Gemini provider returned HTTP 503	460c6344-dfce-4771-b3f4-33abcc4aecd7	LLM_ADAPTER	\N
6b862baa-718b-4441-a818-0ae7f542a0ac	460c6344-dfce-4771-b3f4-33abcc4aecd7_1776417288069	1	LLM_GENERATION	2026-04-17 09:14:49.763968+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 2\\n\\nCURRENT REQUEST:\\nshow me some electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"460c6344-dfce-4771-b3f4-33abcc4aecd7","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1368308445,"deterministic":true}		Gemini provider returned HTTP 503	460c6344-dfce-4771-b3f4-33abcc4aecd7	LLM_ADAPTER	\N
a4ccb683-c604-4990-9c2e-659eb3aeb13c	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776436679547	1	LLM_GENERATION	2026-04-17 14:38:01.288253+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 1\\n\\nCURRENT REQUEST:\\nelectronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1082043665,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Heading to the electronics section!\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":173,"completionTokens":46,"totalTokens":250},"latencyMs":1728,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"yEXiacDaCdibg8UP3ODsyA0","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
7ef3c4b1-4e28-4242-b392-29497b1770ed	exec_1776518892339	1	STEP_1	2026-04-18 13:28:12.99518+00	SUCCESS	{}	{}	\N	session_1776518892339	AGENT_1	\N
6ffb91df-76d0-4da1-947b-7a1d050daeb9	exec_1776518892339	2	STEP_2	2026-04-18 13:28:13.084984+00	SUCCESS	{}	{}	\N	session_1776518892339	AGENT_1	\N
c3b47c48-6bd8-4477-aa6e-ff22f435684c	exec_1776518893343	1	STEP_1	2026-04-18 13:28:13.425168+00	SUCCESS	{}	{}	\N	session_1776518893343	AGENT_1	\N
aa78a168-8f50-4bbc-b598-4b31d8df7416	exec_1776518893721	1	STEP_1	2026-04-18 13:28:13.804983+00	SUCCESS	{}	{}	\N	session_1776518893721	AGENT_1	\N
59f64f47-2a1a-478f-99fb-3068b9f32ff5	exec_1776518893721	2	STEP_2	2026-04-18 13:28:13.868268+00	SUCCESS	{}	{}	\N	session_1776518893721	AGENT_1	\N
1f7ae5b4-c7ca-43c4-a485-bf68f05400d5	exec_1776518893721	3	STEP_3	2026-04-18 13:28:13.923614+00	FAILED	{}		Timeout error	session_1776518893721	AGENT_1	\N
cb63bbb1-af2d-408f-83d9-7241fa5395d1	exec_1776518894048	1	STEP_1	2026-04-18 13:28:14.129469+00	SUCCESS	{}	{}	\N	session_1776518894048	AGENT_1	\N
cd9c8667-9e5e-4cb9-b4f8-215d43d1a6e0	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776436714071	1	LLM_GENERATION	2026-04-17 14:38:35.695793+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 2\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":493233357,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest electronic products.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":49,"totalTokens":285},"latencyMs":1618,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"6kXiabGRJL7GjuMPmLSXyAQ","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
c556718b-9f13-4e46-badf-25fbb62975c2	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776436773557	1	LLM_GENERATION	2026-04-17 14:39:35.191467+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 3\\n\\nCURRENT REQUEST:\\nshow me accessories","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-532594233,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"accessories\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest accessories.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":48,"totalTokens":276},"latencyMs":1629,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"JkbiaZeqBOz2juMP3a-9oQQ","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
b2b21519-4827-43e0-a096-be29a918b1d6	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776436781953	1	LLM_GENERATION	2026-04-17 14:39:43.490642+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 4\\n\\nCURRENT REQUEST:\\nshow me accessories under 85","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-1437669313,"deterministic":true}		Gemini provider returned HTTP 503	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
a6dae056-7475-425a-9779-725417561eda	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437894683	1	LLM_GENERATION	2026-04-17 14:58:16.728706+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 5\\n\\nCURRENT REQUEST:\\nshow me accessories","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1984114761,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"accessories\\",\\n  \\"feedback\\": \\"Certainly, here are our accessories!\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":47,"totalTokens":294},"latencyMs":2032,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"h0riacuIDZGNg8UPxJaTiAU","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
fe435874-f003-4e60-9e20-c4eb153dcbd1	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437902231	1	LLM_GENERATION	2026-04-17 14:58:23.067481+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 6\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":828506577,"deterministic":true}		Gemini provider returned HTTP 503	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
a4f2f79c-b2b1-4d00-bf9e-b708e3c9afce	exec_1776518894048	2	STEP_2	2026-04-18 13:28:14.183344+00	FAILED	{}		Error details	session_1776518894048	AGENT_1	\N
dd6e998d-9511-4c00-99c6-81e266c9ccea	exec_1776518894357	1	ANALYSIS	2026-04-18 13:28:14.448155+00	SUCCESS	{"step":"analyze","data":"test_data"}	{"result":"success","value":42}	\N	session_1776518894357	AGENT_1	\N
10914e24-38bc-44b1-b6ce-e27f941815d0	exec_1776518894536	1	STEP_1	2026-04-18 13:28:14.614408+00	SUCCESS	{}	{}	\N	session_1776518894536	AGENT_1	\N
78c1e74e-f873-4339-b801-2a81f586d51e	exec_1776518894536	2	STEP_2	2026-04-18 13:28:14.667363+00	FAILED	{}		Database connection timeout	session_1776518894536	AGENT_1	\N
3093f6ab-bdcb-4018-b645-3779b9af8511	exec_1776518894536	3	STEP_3	2026-04-18 13:28:14.722118+00	FAILED	{}		Retry limit exceeded	session_1776518894536	AGENT_1	\N
340b4a65-0698-474c-b565-f1ad17d178a7	exec_1776518894984	4	STEP_4	2026-04-18 13:28:15.225713+00	SUCCESS	{"step_number": 4}	{"result": 4}	\N	session_1776518894984	AGENT_1	\N
59048d94-60da-4c19-83e2-7e73a83b0b57	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437920023	1	LLM_GENERATION	2026-04-17 14:58:41.77776+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 7\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":241367184,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest electronics.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":48,"totalTokens":275},"latencyMs":1747,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"oEriaYvaGdqPmNMP87bH-Aw","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
f607f30c-dc05-460b-88fd-3fe81d01a338	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437951544	1	LLM_GENERATION	2026-04-17 14:59:13.64258+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 8\\n\\nCURRENT REQUEST:\\nshow me accessories","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-581036662,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"accessories\\",\\n  \\"feedback\\": \\"Certainly, taking you to our accessories collection!\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":49,"totalTokens":254},"latencyMs":2091,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"v0riaePPONDzg8UPhdS5qAY","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
51bea7fa-518f-4e1c-818a-c1426933c33f	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437960595	1	LLM_GENERATION	2026-04-17 14:59:21.948713+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 9\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-1669535982,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Taking you to our electronics section now.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":50,"totalTokens":279},"latencyMs":1348,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"yEriabivO7LkjuMPraLC2Qs","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
0f06a166-29f0-43d2-abfe-bf679fc77e6d	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437968877	1	LLM_GENERATION	2026-04-17 14:59:30.197866+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 10\\n\\nCURRENT REQUEST:\\nshow me electronics under 500","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-193388729,"deterministic":true}		Gemini provider returned HTTP 503	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
e264d079-d92a-47db-8ca0-910b51476481	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776437977260	1	LLM_GENERATION	2026-04-17 14:59:39.701873+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 11\\n\\nCURRENT REQUEST:\\nshow me electronics under 250","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-185422306,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! I'll show you our electronics selection priced under $250.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":181,"completionTokens":57,"totalTokens":388},"latencyMs":2436,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"2Uriac-FJvP-juMPp9CMsAo","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
70898c6c-4117-47bb-823b-05a5f2eadfae	exec_1776518894817	1	PROMPT_GENERATION	2026-04-18 13:28:14.897644+00	SUCCESS	{"prompt": "What products do you have?"}	{"content": "We have shoes and shirts."}	\N	session_1776518894817	AGENT_1	\N
be62c481-c5f7-4393-b388-d970dd319b88	exec_1776518894984	1	STEP_1	2026-04-18 13:28:15.064323+00	SUCCESS	{"step_number": 1}	{"result": 1}	\N	session_1776518894984	AGENT_1	\N
387fe082-85c2-4758-9907-020fbdfead29	exec_1776518894984	2	STEP_2	2026-04-18 13:28:15.124161+00	SUCCESS	{"step_number": 2}	{"result": 2}	\N	session_1776518894984	AGENT_1	\N
277a01bb-dce6-46a8-9931-af7cb42fe6fa	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776438092489	1	LLM_GENERATION	2026-04-17 15:01:34.543253+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 12\\n\\nCURRENT REQUEST:\\nshow me shoes","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-791988819,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"apparel\\",\\n  \\"feedback\\": \\"Certainly! Let's take a look at our apparel collection.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":176,"completionTokens":54,"totalTokens":274},"latencyMs":2044,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"TEviaZDeObHbg8UPhMDwsAQ","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
3747179f-b532-41a2-a835-27f3e21c3cc2	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776438110518	1	LLM_GENERATION	2026-04-17 15:01:53.791916+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 13\\n\\nCURRENT REQUEST:\\nshow me something","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-592577346,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"UNKNOWN\\",\\n  \\"target\\": null,\\n  \\"feedback\\": \\"I'm not quite sure what you'd like to see! Could you tell me if you're looking for a specific product, category, or perhaps a page like electronics or apparel?\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":176,"completionTokens":76,"totalTokens":388},"latencyMs":3273,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"XkviaY7SNZfqg8UPyKLp6AQ","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
39e84f5d-24cd-4c78-91a5-f651d47fd0b5	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776438193671	1	LLM_GENERATION	2026-04-17 15:03:16.132942+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 14\\n\\nCURRENT REQUEST:\\nshoes","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":-885135374,"deterministic":true}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"apparel\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest shoe collections.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":174,"completionTokens":50,"totalTokens":338},"latencyMs":2459,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"skviacP5BsLR4-EPncm5wQQ","finishReasons":["STOP"]}}	\N	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
6843e760-69f1-4902-ad20-00530d5cb8a5	eee9347c-54ae-4d94-963e-bfc11f6dd688_1776438369731	1	LLM_GENERATION	2026-04-17 15:06:11.052408+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 15\\n\\nCURRENT REQUEST:\\ngo to electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"eee9347c-54ae-4d94-963e-bfc11f6dd688","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":1466807639,"deterministic":true}		Gemini provider returned HTTP 503	eee9347c-54ae-4d94-963e-bfc11f6dd688	LLM_ADAPTER	\N
8f4bb829-3754-434e-ade4-7f37d8a35fc3	exec_1776518794567	1	STEP_1	2026-04-18 13:26:35.174791+00	SUCCESS	{}	{}	\N	session_1776518794567	AGENT_1	\N
f78152ac-5f66-4aef-95ad-c2b107f489d5	exec_1776518794567	2	STEP_2	2026-04-18 13:26:35.258383+00	SUCCESS	{}	{}	\N	session_1776518794567	AGENT_1	\N
dc2ba29e-354d-4287-834e-fc6aba4b90ea	exec_1776518795514	1	STEP_1	2026-04-18 13:26:35.592981+00	SUCCESS	{}	{}	\N	session_1776518795514	AGENT_1	\N
bfb97f20-1bc8-441e-a00f-66cc0ab5e108	exec_1776518795871	1	STEP_1	2026-04-18 13:26:35.953977+00	SUCCESS	{}	{}	\N	session_1776518795871	AGENT_1	\N
f9c07d7c-0e05-408b-ad48-eae19e320515	exec_1776518795871	2	STEP_2	2026-04-18 13:26:36.008153+00	SUCCESS	{}	{}	\N	session_1776518795871	AGENT_1	\N
14d47283-8308-448e-b0d6-2d9fd5bd0f59	exec_1776518795871	3	STEP_3	2026-04-18 13:26:36.063879+00	FAILED	{}		Timeout error	session_1776518795871	AGENT_1	\N
c6e16feb-8b44-4640-b6b3-d482610b21d7	exec_1776518796176	1	STEP_1	2026-04-18 13:26:36.251425+00	SUCCESS	{}	{}	\N	session_1776518796176	AGENT_1	\N
c89590f9-35a3-4214-ba05-8fd88e7199a2	exec_1776518796176	2	STEP_2	2026-04-18 13:26:36.306116+00	FAILED	{}		Error details	session_1776518796176	AGENT_1	\N
94d2c631-c4cf-4b94-ba26-472a59910fea	exec_1776518796467	1	ANALYSIS	2026-04-18 13:26:36.552156+00	SUCCESS	{"step":"analyze","data":"test_data"}	{"result":"success","value":42}	\N	session_1776518796467	AGENT_1	\N
a3194540-e8c9-4411-9478-408687833f2d	exec_1776518796641	1	STEP_1	2026-04-18 13:26:36.718824+00	SUCCESS	{}	{}	\N	session_1776518796641	AGENT_1	\N
4a553aa1-87f4-4617-b822-e00e17909cf4	exec_1776518796641	2	STEP_2	2026-04-18 13:26:36.777771+00	FAILED	{}		Database connection timeout	session_1776518796641	AGENT_1	\N
e14cfe2a-6a07-4ebd-b422-d747a2e033fa	exec_1776518796641	3	STEP_3	2026-04-18 13:26:36.83072+00	FAILED	{}		Retry limit exceeded	session_1776518796641	AGENT_1	\N
22b9ca42-90ed-4272-9e2a-b1ca0588fd74	exec_1776518894984	5	STEP_5	2026-04-18 13:28:15.27952+00	SUCCESS	{"step_number": 5}	{"result": 5}	\N	session_1776518894984	AGENT_1	\N
7c8046d6-3ee5-4292-b210-d33e7d32db4e	exec_1776519081141	1	STEP_1	2026-04-18 13:31:21.776635+00	SUCCESS	{}	{}	\N	session_1776519081141	AGENT_1	\N
77782cb1-a708-4e84-9d86-d95d316f438f	exec_1776519081141	2	STEP_2	2026-04-18 13:31:21.845943+00	SUCCESS	{}	{}	\N	session_1776519081141	AGENT_1	\N
58b3a778-c6b5-426f-9954-cbcf5b0140dc	exec_1776519082092	1	STEP_1	2026-04-18 13:31:22.172492+00	SUCCESS	{}	{}	\N	session_1776519082092	AGENT_1	\N
65e0dd7e-cc46-48e4-8cc5-e1aeb58322a7	exec_1776519082468	1	STEP_1	2026-04-18 13:31:22.555059+00	SUCCESS	{}	{}	\N	session_1776519082468	AGENT_1	\N
2a995c92-a642-42fe-9f17-3bbab87cc26c	exec_1776519082468	2	STEP_2	2026-04-18 13:31:22.614136+00	SUCCESS	{}	{}	\N	session_1776519082468	AGENT_1	\N
d567fb71-1eb6-49c6-aca7-3b1f0acc7b86	exec_1776519082468	3	STEP_3	2026-04-18 13:31:22.671632+00	FAILED	{}		Timeout error	session_1776519082468	AGENT_1	\N
d35032f3-0cfd-46ac-a3aa-7f49c3b1090d	exec_1776519082790	1	STEP_1	2026-04-18 13:31:22.873649+00	SUCCESS	{}	{}	\N	session_1776519082790	AGENT_1	\N
1ae619f3-2ff1-403d-a534-1a318e06b249	exec_1776519082790	2	STEP_2	2026-04-18 13:31:22.938019+00	FAILED	{}		Error details	session_1776519082790	AGENT_1	\N
ce7a5425-7dd8-4e53-97a6-97bf184e3d37	exec_1776519083092	1	ANALYSIS	2026-04-18 13:31:23.175929+00	SUCCESS	{"step":"analyze","data":"test_data"}	{"result":"success","value":42}	\N	session_1776519083092	AGENT_1	\N
57902a62-d694-43db-a6cf-e2cb3bec233e	exec_1776519083265	1	STEP_1	2026-04-18 13:31:23.342371+00	SUCCESS	{}	{}	\N	session_1776519083265	AGENT_1	\N
9682a6c9-8033-4353-bce4-30fda8376f47	exec_1776519083265	2	STEP_2	2026-04-18 13:31:23.391168+00	FAILED	{}		Database connection timeout	session_1776519083265	AGENT_1	\N
0b8674e3-7bda-4523-a493-70fcc1c1f693	exec_1776519083265	3	STEP_3	2026-04-18 13:31:23.437603+00	FAILED	{}		Retry limit exceeded	session_1776519083265	AGENT_1	\N
64439ddb-50eb-4775-a97d-eebe8b53472f	exec_1776519083526	1	PROMPT_GENERATION	2026-04-18 13:31:23.597068+00	SUCCESS	{"prompt": "What products do you have?"}	{"content": "We have shoes and shirts."}	\N	session_1776519083526	AGENT_1	\N
8384599a-256f-42b9-b445-304ce109cb41	exec_1776519083682	1	STEP_1	2026-04-18 13:31:23.754133+00	SUCCESS	{"step_number": 1}	{"result": 1}	\N	session_1776519083682	AGENT_1	\N
90fa595b-cb6b-4737-9a35-68884039fb34	exec_1776519083682	2	STEP_2	2026-04-18 13:31:23.808239+00	SUCCESS	{"step_number": 2}	{"result": 2}	\N	session_1776519083682	AGENT_1	\N
8ecaffbf-e6bd-4f92-b7de-c6b699190b91	exec_1776519083682	3	STEP_3	2026-04-18 13:31:23.858796+00	SUCCESS	{"step_number": 3}	{"result": 3}	\N	session_1776519083682	AGENT_1	\N
83f6ead6-604b-4e98-b342-eb2edb276503	exec_1776519083682	4	STEP_4	2026-04-18 13:31:23.907704+00	SUCCESS	{"step_number": 4}	{"result": 4}	\N	session_1776519083682	AGENT_1	\N
521ee92a-4191-465c-b417-c52677e85de8	exec_1776519083682	5	STEP_5	2026-04-18 13:31:23.957612+00	SUCCESS	{"step_number": 5}	{"result": 5}	\N	session_1776519083682	AGENT_1	\N
60186b7c-a324-4352-9da2-a6f12a574eba	exec_1776520618053	1	STEP_1	2026-04-18 13:56:58.744148+00	SUCCESS	{}	{}	\N	session_1776520618053	AGENT_1	\N
d115c405-312d-4432-be7b-9cbef2643d62	exec_1776520618053	2	STEP_2	2026-04-18 13:56:58.829717+00	SUCCESS	{}	{}	\N	session_1776520618053	AGENT_1	\N
ceff91cc-94bf-4eb0-8e27-ebe5e7ca9a8e	exec_1776520619067	1	STEP_1	2026-04-18 13:56:59.154706+00	SUCCESS	{}	{}	\N	session_1776520619067	AGENT_1	\N
92addeae-1cda-4716-afef-ab8d2777138d	exec_1776520619476	1	STEP_1	2026-04-18 13:56:59.566574+00	SUCCESS	{}	{}	\N	session_1776520619476	AGENT_1	\N
752767f1-0f4d-4c9e-8d41-515004bc61f0	exec_1776520619476	2	STEP_2	2026-04-18 13:56:59.616769+00	SUCCESS	{}	{}	\N	session_1776520619476	AGENT_1	\N
8bc8ceac-bd0a-420d-8d20-406400add2c3	exec_1776520619476	3	STEP_3	2026-04-18 13:56:59.667961+00	FAILED	{}		Timeout error	session_1776520619476	AGENT_1	\N
76d0992d-4aa0-4166-a960-bfc6a0987838	exec_1776520619784	1	STEP_1	2026-04-18 13:56:59.861913+00	SUCCESS	{}	{}	\N	session_1776520619784	AGENT_1	\N
15b2f242-edc6-4865-8f70-93b77f7001fa	exec_1776520619784	2	STEP_2	2026-04-18 13:56:59.913429+00	FAILED	{}		Error details	session_1776520619784	AGENT_1	\N
f42f7c18-f5e2-4034-b503-17e44caf6342	exec_1776520620062	1	ANALYSIS	2026-04-18 13:57:00.140217+00	SUCCESS	{"step":"analyze","data":"test_data"}	{"result":"success","value":42}	\N	session_1776520620062	AGENT_1	\N
d507f86b-ced9-4263-bcbc-6c3fd7a2d660	exec_1776520620223	1	STEP_1	2026-04-18 13:57:00.29321+00	SUCCESS	{}	{}	\N	session_1776520620223	AGENT_1	\N
ea3858ed-32a8-4a95-8c0e-0ad97ce7f63c	exec_1776520620223	2	STEP_2	2026-04-18 13:57:00.344358+00	FAILED	{}		Database connection timeout	session_1776520620223	AGENT_1	\N
dde6b697-f50b-420d-af78-f4186a75c802	exec_1776520620223	3	STEP_3	2026-04-18 13:57:00.394465+00	FAILED	{}		Retry limit exceeded	session_1776520620223	AGENT_1	\N
57b5c4b0-f446-4761-a5c8-c6b8354c9e09	exec_1776520620473	1	PROMPT_GENERATION	2026-04-18 13:57:00.546219+00	SUCCESS	{"prompt": "What products do you have?"}	{"content": "We have shoes and shirts."}	\N	session_1776520620473	AGENT_1	\N
fd8a749b-5c81-4e99-b0a0-b4dedaa2c7b1	exec_1776520620626	1	STEP_1	2026-04-18 13:57:00.700179+00	SUCCESS	{"step_number": 1}	{"result": 1}	\N	session_1776520620626	AGENT_1	\N
4849c550-74c0-4b71-a319-edcad7ef5cd4	exec_1776520620626	2	STEP_2	2026-04-18 13:57:00.750416+00	SUCCESS	{"step_number": 2}	{"result": 2}	\N	session_1776520620626	AGENT_1	\N
ba498583-fa10-4df9-80b6-33b48fecf029	exec_1776520620626	3	STEP_3	2026-04-18 13:57:00.798554+00	SUCCESS	{"step_number": 3}	{"result": 3}	\N	session_1776520620626	AGENT_1	\N
5aa1e0a5-1800-419f-ad54-671fecbcfd1f	exec_1776520620626	4	STEP_4	2026-04-18 13:57:00.850561+00	SUCCESS	{"step_number": 4}	{"result": 4}	\N	session_1776520620626	AGENT_1	\N
f0ca65f1-ac9e-4e6f-b658-f0c37548b1a2	exec_1776520620626	5	STEP_5	2026-04-18 13:57:00.89715+00	SUCCESS	{"step_number": 5}	{"result": 5}	\N	session_1776520620626	AGENT_1	\N
eb401677-1e55-4322-81da-e7b96b8ba9be	5323049e-3879-463e-8277-6a0174f2152f_1776926520526	1	LLM_GENERATION	2026-04-23 06:42:01.334267+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 1\\n\\nCURRENT REQUEST:\\ntake me to electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"5323049e-3879-463e-8277-6a0174f2152f","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 400	5323049e-3879-463e-8277-6a0174f2152f	LLM_ADAPTER	\N
68a037b6-5cec-4e7a-b101-65e2a04ae6dc	5323049e-3879-463e-8277-6a0174f2152f_1776926528639	1	LLM_GENERATION	2026-04-23 06:42:08.789608+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 2\\n\\nCURRENT REQUEST:\\ntake me to electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"5323049e-3879-463e-8277-6a0174f2152f","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 400	5323049e-3879-463e-8277-6a0174f2152f	LLM_ADAPTER	\N
525b9620-893c-483c-af24-0933b2c0e650	5323049e-3879-463e-8277-6a0174f2152f_1776926808256	1	LLM_GENERATION	2026-04-23 06:46:48.806456+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 3\\n\\nCURRENT REQUEST:\\ntake me to electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"5323049e-3879-463e-8277-6a0174f2152f","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 400	5323049e-3879-463e-8277-6a0174f2152f	LLM_ADAPTER	\N
8fcc8467-176b-448a-8f9e-c62f75550978	5323049e-3879-463e-8277-6a0174f2152f_1776926899289	1	LLM_GENERATION	2026-04-23 06:48:19.516036+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 4\\n\\nCURRENT REQUEST:\\ntake me to electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"5323049e-3879-463e-8277-6a0174f2152f","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 400	5323049e-3879-463e-8277-6a0174f2152f	LLM_ADAPTER	\N
bd529284-2e8b-42ac-9e0d-b1f8ca9e61ed	62586ecd-de37-4c84-a20b-5df373ee65ac_1776935271659	1	LLM_GENERATION	2026-04-23 09:07:52.605881+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 1\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 400. Response: { "error": { "code": 400, "message": "API key expired. Please renew the API key.", "status": "INVALID_ARGUMENT", "details": [ { "@type": "type.googleapis.com/google.rpc.ErrorInfo", "reason": "API_KEY_INVALID", "domain": "googleapis.com", "metadata": { "service": "generativelanguage.googleapis.com" } }, { "@type": "type.googleapis.com/google.rpc.LocalizedMessage", "locale": "en-US", "message": "API key expired. Please renew the API key." } ] } }	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
f7f4c0b6-d124-4287-8428-41af94b696e6	62586ecd-de37-4c84-a20b-5df373ee65ac_1776936956891	1	LLM_GENERATION	2026-04-23 09:35:59.025802+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 2\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
4f7c5ad1-32f8-43db-b2f4-9a40f53d2f53	62586ecd-de37-4c84-a20b-5df373ee65ac_1776936973686	1	LLM_GENERATION	2026-04-23 09:36:15.627925+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 3\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
4b5f9a16-eb96-4890-a14e-950ce7f13c49	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937130797	1	LLM_GENERATION	2026-04-23 09:38:52.739958+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 4\\n\\nCURRENT REQUEST:\\nshow me electronics","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest electronics.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":48,"totalTokens":280},"latencyMs":1936,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"qujpacy4F5C94-EPj4q_yQw","finishReasons":["STOP"]}}	\N	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
40b947da-d99b-495b-87fc-49c0ba29ab39	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937149396	1	LLM_GENERATION	2026-04-23 09:39:11.770174+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 5\\n\\nCURRENT REQUEST:\\nelectronics under 30k","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
49825ed4-f1bc-4ae8-b4a3-d273ed2ca608	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937170958	1	LLM_GENERATION	2026-04-23 09:39:33.80446+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 6\\n\\nCURRENT REQUEST:\\nshow me headphones","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"electronics\\",\\n  \\"feedback\\": \\"Certainly! Here are our latest headphones.\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":175,"completionTokens":48,"totalTokens":280},"latencyMs":2844,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"0ujpae2iG5Gq4-EPhPrb8Aw","finishReasons":["STOP"]}}	\N	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
1cb6d591-1b03-4231-ac41-78f923f08ca0	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937211199	1	LLM_GENERATION	2026-04-23 09:40:13.271243+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 7\\n\\nCURRENT REQUEST:\\nshow me a parrot","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
67cb8391-9ca8-4f33-bf11-8fcced662872	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937217917	1	LLM_GENERATION	2026-04-23 09:40:19.212792+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 8\\n\\nCURRENT REQUEST:\\nshow me accessories","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
b8a106cc-dd66-4dfd-99a9-dd3e9035e500	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937402564	1	LLM_GENERATION	2026-04-23 09:43:24.118863+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 9\\n\\nCURRENT REQUEST:\\nfashion products","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
13cb1668-684d-4d37-9952-96246b13267e	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937453664	1	LLM_GENERATION	2026-04-23 09:44:15.470847+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 10\\n\\nCURRENT REQUEST:\\nshow me fashion products","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
2613e6d0-9025-4bfd-a479-578ad288205f	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937482952	1	LLM_GENERATION	2026-04-23 09:44:44.853762+00	SUCCESS	{"prompt":"CONTEXT:\\n- Turn Number: 11\\n\\nCURRENT REQUEST:\\nshow me fashion products","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}	{"content":"```json\\n{\\n  \\"intent\\": \\"NAVIGATE\\",\\n  \\"target\\": \\"apparel\\",\\n  \\"feedback\\": \\"Certainly, here are our latest fashion products!\\",\\n  \\"context_used\\": false\\n}\\n```","model":"gemini-2.5-flash","providerName":"GEMINI","tokenUsage":{"promptTokens":177,"completionTokens":50,"totalTokens":304},"latencyMs":1898,"metadata":{"baseUrl":"https://generativelanguage.googleapis.com","adapter":"GeminiAdapter","responseId":"CurpaayyGMajqfkPzqOb6AU","finishReasons":["STOP"]}}	\N	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
907bbc52-2506-487d-a2d0-11bb7d658d88	62586ecd-de37-4c84-a20b-5df373ee65ac_1776937494519	1	LLM_GENERATION	2026-04-23 09:44:56.3048+00	FAILED	{"prompt":"CONTEXT:\\n- Turn Number: 12\\n\\nCURRENT REQUEST:\\nreturn to home","systemMessage":"You are an AI assistant for \\"Voix Nova\\", a premium e-commerce site.\\nUse conversation history to provide context-aware responses.\\nAvoid repeating information already mentioned.\\nCategorize the user's intent and return ONLY a JSON object with this schema:\\n{\\n  \\"intent\\": \\"NAVIGATE\\" | \\"ADD_TO_CART\\" | \\"REMOVE_FROM_CART\\" | \\"PROCEED\\" | \\"UNKNOWN\\",\\n  \\"target\\": \\"page_name\\" | \\"product_name\\" | \\"item_reference\\",\\n  \\"feedback\\": \\"A short, friendly confirmation message\\",\\n  \\"context_used\\": true|false\\n}\\nAvailable Pages: home, electronics, apparel, accessories, cart, checkout, tracking\\n","sessionId":"62586ecd-de37-4c84-a20b-5df373ee65ac","tenantId":null,"maxTokens":1024,"temperature":0.7,"parameters":{},"seed":null,"deterministic":false}		Gemini provider returned HTTP 503. Response: { "error": { "code": 503, "message": "This model is currently experiencing high demand. Spikes in demand are usually temporary. Please try again later.", "status": "UNAVAILABLE" } }	62586ecd-de37-4c84-a20b-5df373ee65ac	LLM_ADAPTER	\N
\.


--
-- Data for Name: execution_traces; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.execution_traces (id, execution_id, session_id, tenant_id, user_id, total_steps, completed_steps, failed_steps, status, started_at, completed_at, replayed_at, created_at, updated_at) FROM stdin;
59126311-76e5-4424-9f4a-2ffc740d1bc8	1452890f-46b9-44e3-aef4-de50a7ecd5c5_1775127788886	1452890f-46b9-44e3-aef4-de50a7ecd5c5	6c7bc338-3af3-4cd8-a9f0-4268cb068f54	47811f40-235f-473b-bbc5-77b298f53f77	1	1	0	COMPLETED	2026-04-02 11:03:09.079715+00	2026-04-02 11:03:09.353271+00	\N	2026-04-02 11:03:09.079715+00	2026-04-02 11:03:09.353271+00
e85238de-1af8-4207-a7dc-bc9a34fd4e64	b6dc5e5b-9568-4ba2-aa21-b89dc153f9b1_1775127907358	b6dc5e5b-9568-4ba2-aa21-b89dc153f9b1	1e155056-7d0a-4e7f-ad3e-95fbe2cc62ed	28d69b1c-7759-4b86-86ea-cf75acea68fa	1	1	0	COMPLETED	2026-04-02 11:05:07.525637+00	2026-04-02 11:05:07.919713+00	\N	2026-04-02 11:05:07.525637+00	2026-04-02 11:05:07.919713+00
d2e6ca58-d448-41ca-abbd-d2aaf28897f7	007fa688-f363-46bd-bf05-3bfdf046a0e9_1775128821735	007fa688-f363-46bd-bf05-3bfdf046a0e9	19f448cf-74ad-4b61-be38-629ab335b592	8d7a6b88-d83c-43c7-9301-9ca8ca96f091	1	1	0	COMPLETED	2026-04-02 11:20:21.909491+00	2026-04-02 11:20:22.325225+00	\N	2026-04-02 11:20:21.909491+00	2026-04-02 11:20:22.325225+00
4fec3939-d81a-42da-8fbd-3a1320f4b402	f1743967-a96e-4461-ba11-ca87c71a1800_1775129453743	f1743967-a96e-4461-ba11-ca87c71a1800	88df4340-15df-441f-9475-78508bee0fec	c40eebe9-131c-472c-817a-5ffe488bcb48	1	1	0	COMPLETED	2026-04-02 11:30:53.929467+00	2026-04-02 11:30:54.292957+00	\N	2026-04-02 11:30:53.929467+00	2026-04-02 11:30:54.292957+00
d63b9448-933e-4a83-ad6c-a1be50d5f70a	e355197c-b412-4eae-b044-804684f13def_1775129644720	e355197c-b412-4eae-b044-804684f13def	e10163e4-3c2a-4264-b497-26a982824147	e09893ce-8ea4-4bea-8d41-91f470e75a77	1	1	0	COMPLETED	2026-04-02 11:34:05.082135+00	2026-04-02 11:34:05.352488+00	\N	2026-04-02 11:34:05.082135+00	2026-04-02 11:34:05.352488+00
b4a5ac80-faa0-46af-92b9-7875920b4e2e	26e1edc7-faed-4fcf-861e-1cf192e175eb_1775130077124	26e1edc7-faed-4fcf-861e-1cf192e175eb	3aa4557b-e230-4eba-80e9-7a021d90bca4	a0ed9e67-877a-4b85-af5a-d63707551280	1	1	0	COMPLETED	2026-04-02 11:41:17.527172+00	2026-04-02 11:41:17.838393+00	\N	2026-04-02 11:41:17.527172+00	2026-04-02 11:41:17.838393+00
53c763e4-ab56-4625-b4b3-53ae3f6d0a15	90468c94-ea33-4349-9b72-397fbbefbc99_1775131360540	90468c94-ea33-4349-9b72-397fbbefbc99	055877d2-8ffd-4e84-8473-942ec9a51466	0b35123d-8a5e-4d31-a62e-b369a56aba32	1	1	0	COMPLETED	2026-04-02 12:02:40.947538+00	2026-04-02 12:02:49.659301+00	\N	2026-04-02 12:02:40.947538+00	2026-04-02 12:02:49.659301+00
4732d33a-ae6c-4fea-9f0a-0c8f0f075569	141e0e0c-5e61-4886-9c01-b7e7345185a4	33333333-3333-3333-3333-333333333333	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	2	2	0	COMPLETED	2026-04-08 07:34:55.670408+00	2026-04-08 07:34:58.009696+00	\N	2026-04-08 07:34:55.670408+00	2026-04-08 07:34:58.009696+00
881564ff-bec1-4d4a-8c8b-9cef805e2cb2	5bbdf129-1e3f-458d-b40e-f2ed5b0e1d7b	33333333-3333-3333-3333-333333333333	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	2	2	0	COMPLETED	2026-04-08 07:53:30.81751+00	2026-04-08 07:53:33.014429+00	\N	2026-04-08 07:53:30.81751+00	2026-04-08 07:53:33.014429+00
070eab72-950e-4714-807c-bd34713e4b7b	edec48f0-fefe-402a-b3de-10f47e7f3b19	33333333-3333-3333-3333-333333333333	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	2	2	0	COMPLETED	2026-04-08 08:08:38.809983+00	2026-04-08 08:08:40.987181+00	\N	2026-04-08 08:08:38.809983+00	2026-04-08 08:08:40.987181+00
4238d74c-2b67-4318-b9c8-775412fc2228	4427a5c5-8267-4776-aa61-47f17946e9b5	33333333-3333-3333-3333-333333333333	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	2	2	0	COMPLETED	2026-04-08 08:09:09.647838+00	2026-04-08 08:09:11.826734+00	\N	2026-04-08 08:09:09.647838+00	2026-04-08 08:09:11.826734+00
ae4ca038-8554-472e-bd5b-28166d67a358	920c3c17-26ae-41f2-85d2-5a6a6ab159e6	11111111-1111-1111-1111-111111111111	00000000-0000-0000-0000-000000000000	22222222-2222-2222-2222-222222222222	2	2	0	COMPLETED	2026-04-08 09:35:46.798898+00	2026-04-08 09:35:49.001463+00	\N	2026-04-08 09:35:46.798898+00	2026-04-08 09:35:49.001463+00
73dfa897-3c08-4a2a-a2b1-26cea940a3b8	dfdb9fe0-0ed6-471c-8ce6-6bedaaef0e02	11111111-1111-1111-1111-111111111111	00000000-0000-0000-0000-000000000000	22222222-2222-2222-2222-222222222222	2	2	0	COMPLETED	2026-04-08 12:17:18.245745+00	2026-04-08 12:17:20.469747+00	\N	2026-04-08 12:17:18.245745+00	2026-04-08 12:17:20.469747+00
569c68a5-ec5c-4473-b822-684e22e8d8bd	exec_1776518794567	session_1776518794567	1f64eb51-306b-4623-b05f-65f62f79ad9c	79e26f27-40a1-4694-8230-dc1833beab87	0	0	0	RECORDING	2026-04-18 13:26:35.084485+00	\N	\N	2026-04-18 13:26:35.084485+00	2026-04-18 13:26:35.084485+00
2c43302e-b2dd-4bcb-afc1-6e60aafc8e2d	exec_1776518795420	session_1776518795420	2df97367-a77f-4a4b-b8b6-65dab6de2357	8c7dcbfa-350f-43d8-b91a-07f4af6db5a4	0	0	0	RECORDING	2026-04-18 13:26:35.469122+00	\N	\N	2026-04-18 13:26:35.469122+00	2026-04-18 13:26:35.469122+00
d97e2b16-d4f1-49bb-a311-c95bdd1d77df	exec_1776518795514	session_1776518795514	24cc26ff-fd1a-4aba-90a9-c2c83c591283	e4d14514-4017-4df9-a1c0-153c240fe15c	1	1	0	REPLAYED	2026-04-18 13:26:35.565366+00	2026-04-18 13:26:35.681919+00	2026-04-18 13:26:35.807045+00	2026-04-18 13:26:35.565366+00	2026-04-18 13:26:35.807045+00
940d8ee3-fcd0-4e85-83e3-524822abae2e	exec_1776518795871	session_1776518795871	4890bc93-49d5-4ec8-96ff-c59f426e60e7	810171ac-3d3c-4168-807c-59928f39a3bb	3	2	1	COMPLETED	2026-04-18 13:26:35.925755+00	2026-04-18 13:26:36.141387+00	\N	2026-04-18 13:26:35.925755+00	2026-04-18 13:26:36.141387+00
b989a165-3a2b-46be-84d5-a25e28d1e1f6	exec_1776518796176	session_1776518796176	53cb950f-403b-4f0d-bfe6-2a6ed8fc5d46	ef93506c-da51-4395-ba6e-3c5311dabb49	2	1	1	COMPLETED	2026-04-18 13:26:36.223608+00	2026-04-18 13:26:36.387699+00	\N	2026-04-18 13:26:36.223608+00	2026-04-18 13:26:36.387699+00
7a40b874-196b-48a0-ad0f-a7885b6a787e	exec_1776518796467	session_1776518796467	5146bd9c-cb81-4316-948e-60f63c9f56ea	0b8b2404-b7cc-4257-a542-4a1bd099db69	0	0	0	RECORDING	2026-04-18 13:26:36.515466+00	\N	\N	2026-04-18 13:26:36.515466+00	2026-04-18 13:26:36.515466+00
881eaab0-2950-480a-bf6c-f2f5507251b7	exec_1776518796641	session_1776518796641	467e3dbd-6fa8-4d77-87b9-5b6b3aea3e74	3aa48f0c-a628-4e9d-a3a0-42a5acedbf73	0	0	0	RECORDING	2026-04-18 13:26:36.689582+00	\N	\N	2026-04-18 13:26:36.689582+00	2026-04-18 13:26:36.689582+00
9438681b-a367-4aa2-a166-250f87cd71b5	exec_1776518796906	session_1776518796906	4dd61b4c-3a02-4dec-b16d-b009ae0ccb14	b65c0c66-396c-4c6f-a579-6da3472e459f	0	0	0	RECORDING	2026-04-18 13:26:36.954443+00	\N	\N	2026-04-18 13:26:36.954443+00	2026-04-18 13:26:36.954443+00
6d212bc0-96ca-4c42-bf9c-7f284644747d	exec_1776518797056	session_1776518797056	4b817452-83d1-401a-b172-87f6b7a52430	f8c84c23-071f-4f4a-b5a6-6871c71b880c	0	0	0	RECORDING	2026-04-18 13:26:37.105744+00	\N	\N	2026-04-18 13:26:37.105744+00	2026-04-18 13:26:37.105744+00
cb634ca6-a326-4cb0-b997-f4704f701e60	exec_1776518892339	session_1776518892339	e257b688-2ef2-4f6f-a97f-4270d876628e	2e858bca-66e4-48dd-991e-3f6adf0fe1e0	0	0	0	RECORDING	2026-04-18 13:28:12.906298+00	\N	\N	2026-04-18 13:28:12.906298+00	2026-04-18 13:28:12.906298+00
1c985a90-61c8-417b-be41-91946e714865	exec_1776518893239	session_1776518893239	854bd4eb-1014-4037-9b6e-37d43c8314e5	4817ae53-d7ec-419c-af32-33e3eb7ec332	0	0	0	RECORDING	2026-04-18 13:28:13.29321+00	\N	\N	2026-04-18 13:28:13.29321+00	2026-04-18 13:28:13.29321+00
446a3f92-c7fe-4334-9d3c-42bb8b5fe101	exec_1776518893343	session_1776518893343	6deb623b-fd87-45d5-a661-fc0d3f2f998b	576c1d24-e121-4277-a609-5aed2835d01e	1	1	0	REPLAYED	2026-04-18 13:28:13.398974+00	2026-04-18 13:28:13.513752+00	2026-04-18 13:28:13.645452+00	2026-04-18 13:28:13.398974+00	2026-04-18 13:28:13.645452+00
cdf0b827-bc5e-4b08-afdb-23d2e1ee4909	exec_1776518893721	session_1776518893721	553ef381-67a2-4b3f-8a83-4ed4ef06d6f7	5e8efd25-74fb-471b-ab59-4f3fa1facd77	3	2	1	COMPLETED	2026-04-18 13:28:13.777588+00	2026-04-18 13:28:14.01477+00	\N	2026-04-18 13:28:13.777588+00	2026-04-18 13:28:14.01477+00
b029f142-4325-4e82-8e21-50fac7f09932	exec_1776518894048	session_1776518894048	5608a949-9dc7-4086-b7f0-a56921bc991a	6f31560c-b7d3-47be-817c-2ef5ff69d82a	2	1	1	COMPLETED	2026-04-18 13:28:14.101587+00	2026-04-18 13:28:14.26675+00	\N	2026-04-18 13:28:14.101587+00	2026-04-18 13:28:14.26675+00
2c5d08f5-8e30-46b9-8243-01b74b2c5a74	exec_1776518894357	session_1776518894357	58f6b7f3-8dd2-45e2-9764-76d2740c3bcd	9227d7d8-1495-4d18-9bff-6448cf43b420	0	0	0	RECORDING	2026-04-18 13:28:14.411604+00	\N	\N	2026-04-18 13:28:14.411604+00	2026-04-18 13:28:14.411604+00
4e948a2c-c217-460d-88ee-c46cbbe39c2e	exec_1776518894536	session_1776518894536	26c3097d-daad-4a66-97a3-692aa88e063b	e1624a59-b2cc-43e7-9152-6ae70349533d	0	0	0	RECORDING	2026-04-18 13:28:14.585135+00	\N	\N	2026-04-18 13:28:14.585135+00	2026-04-18 13:28:14.585135+00
9c2cddc0-9d63-46ef-8427-65611c9facd6	exec_1776518894817	session_1776518894817	9d473053-02d5-4553-a9a4-ebc648a389d7	cb99de3e-d7f5-4696-ba5e-f752bee8e230	0	0	0	RECORDING	2026-04-18 13:28:14.868544+00	\N	\N	2026-04-18 13:28:14.868544+00	2026-04-18 13:28:14.868544+00
93fddd6b-5c9f-4e1c-88ec-8429bc6b57b5	exec_1776518894984	session_1776518894984	3d35fd09-d746-42ce-a401-142f0fc96f40	84c01112-8400-4b9d-b51d-ca10226b6a89	0	0	0	RECORDING	2026-04-18 13:28:15.033353+00	\N	\N	2026-04-18 13:28:15.033353+00	2026-04-18 13:28:15.033353+00
667c4bbb-76ec-483e-957a-f2dc7c8894b3	exec_1776519081141	session_1776519081141	5a94e59d-b346-49b3-916a-dc99bdab4435	7e509433-b953-4861-bf4f-9624ef9a1122	0	0	0	RECORDING	2026-04-18 13:31:21.698203+00	\N	\N	2026-04-18 13:31:21.698203+00	2026-04-18 13:31:21.698203+00
149dbd24-7afb-40ec-ae94-f0e6043912be	exec_1776519081987	session_1776519081987	653d0bd0-095d-4d16-8bef-0658c07fa088	00e66a87-a72b-4ae9-b7db-461db7cabc82	0	0	0	RECORDING	2026-04-18 13:31:22.039008+00	\N	\N	2026-04-18 13:31:22.039008+00	2026-04-18 13:31:22.039008+00
99b4aa80-073d-40ac-85f1-057118b2bdf1	exec_1776519082092	session_1776519082092	1b77adcb-ea37-4ab5-86d9-c3729d99cdb2	2c9de916-a4bb-43df-ae38-90af3e103334	1	1	0	REPLAYED	2026-04-18 13:31:22.143758+00	2026-04-18 13:31:22.28239+00	2026-04-18 13:31:22.400297+00	2026-04-18 13:31:22.143758+00	2026-04-18 13:31:22.400297+00
06588610-1cae-45a1-aadf-422c43994ce2	exec_1776519082468	session_1776519082468	b64e430e-ca8d-433c-9298-8aa817ec86b5	0eecccb5-7c3e-4c54-8527-ec8a1304aee9	3	2	1	COMPLETED	2026-04-18 13:31:22.524067+00	2026-04-18 13:31:22.755752+00	\N	2026-04-18 13:31:22.524067+00	2026-04-18 13:31:22.755752+00
b26825f2-6b09-42af-a0c5-2ba6b6925ea9	exec_1776519082790	session_1776519082790	c50ff049-ff37-4da0-a3e4-e282142b936a	11acc9e9-3c62-40a4-a182-703d5d030cb3	2	1	1	COMPLETED	2026-04-18 13:31:22.844127+00	2026-04-18 13:31:23.015881+00	\N	2026-04-18 13:31:22.844127+00	2026-04-18 13:31:23.015881+00
1d71b53f-1b14-4c63-9e03-364c3152d20a	exec_1776519083092	session_1776519083092	98a1a0cb-fadf-4a51-88e4-812729ef010d	e5c3997d-fc1b-4954-a869-e8891e8c0134	0	0	0	RECORDING	2026-04-18 13:31:23.146056+00	\N	\N	2026-04-18 13:31:23.146056+00	2026-04-18 13:31:23.146056+00
3f632696-691d-4e20-a3f6-769bf3e42383	exec_1776519083265	session_1776519083265	97711915-b1c1-48ec-bcf9-0170f12c9aa1	d73a7a17-8142-4e9b-abbc-8cc4ab81d77d	0	0	0	RECORDING	2026-04-18 13:31:23.315849+00	\N	\N	2026-04-18 13:31:23.315849+00	2026-04-18 13:31:23.315849+00
e6df2297-cbcc-4757-8715-d9ab8e5e9004	exec_1776519083526	session_1776519083526	ce43c4ec-a849-42f9-bb7c-f0e347283b61	48fafafe-45a2-4bc1-840c-ff878b51fdd0	0	0	0	RECORDING	2026-04-18 13:31:23.57456+00	\N	\N	2026-04-18 13:31:23.57456+00	2026-04-18 13:31:23.57456+00
dd7125f4-b72a-4b14-bdde-ac35a16e6ee1	exec_1776519083682	session_1776519083682	2cb5fe82-4494-41e2-95d2-24e19ea0ca17	d206ac2f-b58b-44aa-b906-46855081b278	0	0	0	RECORDING	2026-04-18 13:31:23.727856+00	\N	\N	2026-04-18 13:31:23.727856+00	2026-04-18 13:31:23.727856+00
f062fbc9-e152-4c00-a0e4-e1105fffd1ff	exec_1776520618053	session_1776520618053	ec66e3ab-f4d0-4cad-9b08-b8353faa4f0e	c5b549db-3f29-4d39-abe9-411a7586e5f8	0	0	0	RECORDING	2026-04-18 13:56:58.65648+00	\N	\N	2026-04-18 13:56:58.65648+00	2026-04-18 13:56:58.65648+00
342fc88d-c453-4a4d-b94f-dbb60d7ef759	exec_1776520618965	session_1776520618965	0222eef0-15fe-4597-9f6f-650ffa1c5840	b7968a55-7d95-449a-ab61-0d6ed2f38f8d	0	0	0	RECORDING	2026-04-18 13:56:59.012573+00	\N	\N	2026-04-18 13:56:59.012573+00	2026-04-18 13:56:59.012573+00
ee03db47-dfb8-4132-a7c1-34053c7d9d7b	exec_1776520619067	session_1776520619067	63943bed-0dce-44ee-8871-7b3bfc393e58	dbbe20c8-6664-4c83-8957-a66067849fb6	1	1	0	REPLAYED	2026-04-18 13:56:59.121701+00	2026-04-18 13:56:59.260009+00	2026-04-18 13:56:59.404926+00	2026-04-18 13:56:59.121701+00	2026-04-18 13:56:59.404926+00
a21eeebb-772b-4207-b6f9-f7f5f1ad7536	exec_1776520619476	session_1776520619476	a2490bfa-7534-4a5a-8e23-6eaa92425102	00293bb2-85b9-4415-8404-e5f2dbee4f98	3	2	1	COMPLETED	2026-04-18 13:56:59.539568+00	2026-04-18 13:56:59.748481+00	\N	2026-04-18 13:56:59.539568+00	2026-04-18 13:56:59.748481+00
9ca38a17-95da-446d-8287-ebc14cda0b74	exec_1776520619784	session_1776520619784	6b845d45-8cca-482f-bc98-a2ebbbd17b36	df4c8327-c0f3-4bae-8fbf-4bee47a6921c	2	1	1	COMPLETED	2026-04-18 13:56:59.832714+00	2026-04-18 13:56:59.986461+00	\N	2026-04-18 13:56:59.832714+00	2026-04-18 13:56:59.986461+00
fb21b5c3-35ea-4af1-aa22-d0cd429ee4b9	exec_1776520620062	session_1776520620062	81cc34c1-d021-4350-8e3a-f3e6c78c2fbd	b0f0f890-255f-4dfa-89d5-951c9fe86169	0	0	0	RECORDING	2026-04-18 13:57:00.11022+00	\N	\N	2026-04-18 13:57:00.11022+00	2026-04-18 13:57:00.11022+00
0b42000f-50bb-4683-9bbb-3414d957f23d	exec_1776520620223	session_1776520620223	1d0b3f22-fb01-4917-9854-9ed7ff3e62c8	f12ecb24-80ff-48a0-9238-c58ba06ac1ee	0	0	0	RECORDING	2026-04-18 13:57:00.269204+00	\N	\N	2026-04-18 13:57:00.269204+00	2026-04-18 13:57:00.269204+00
9add48b2-334b-4462-b53d-3b552c262d55	exec_1776520620473	session_1776520620473	8102924f-78f7-4a12-8d83-34364d22446c	95bd1c30-32a4-4277-a4da-560d79c5ed1e	0	0	0	RECORDING	2026-04-18 13:57:00.521219+00	\N	\N	2026-04-18 13:57:00.521219+00	2026-04-18 13:57:00.521219+00
25e01a6c-2b27-40e3-b70b-fade2e3cd97c	exec_1776520620626	session_1776520620626	fa8fc7da-0dad-4534-b3c7-88d254cb5299	191e3bbb-2f22-4ba8-a8b1-7c28bf213a8f	0	0	0	RECORDING	2026-04-18 13:57:00.676682+00	\N	\N	2026-04-18 13:57:00.676682+00	2026-04-18 13:57:00.676682+00
\.


--
-- Data for Name: flyway_schema_history; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) FROM stdin;
1	1	<< Flyway Baseline >>	BASELINE	<< Flyway Baseline >>	\N	voixuser	2026-04-01 07:23:23.901221	0	t
2	2	create commerce tables	SQL	V2__create_commerce_tables.sql	-1861867712	voixuser	2026-04-01 07:23:24.620708	1096	t
3	3	enable rls	SQL	V3__enable_rls.sql	1637773429	voixuser	2026-04-01 07:24:26.740077	417	t
4	5	create execution traces if missing	SQL	V5__create_execution_traces_if_missing.sql	130473999	voixuser	2026-04-06 06:33:23.906408	206	t
5	6	create execution step logs if missing	SQL	V6__create_execution_step_logs_if_missing.sql	-611912064	voixuser	2026-04-06 06:33:24.3633	139	t
6	7	create audit events if missing	SQL	V7__create_audit_events_if_missing.sql	901725859	voixuser	2026-04-06 06:33:24.719079	262	t
7	8	add roles to identity users if missing	SQL	V8__add_roles_to_identity_users_if_missing.sql	1776746236	voixuser	2026-04-08 09:09:07.708049	185	t
8	9	add agent version to execution logs	SQL	V9__add_agent_version_to_execution_logs.sql	-1896158472	voixuser	2026-04-08 11:50:13.578931	171	t
9	10	create conversation sessions	SQL	V10__create_conversation_sessions.sql	-1616051652	voixuser	2026-04-10 13:13:06.740487	365	t
10	11	seed default tenant	SQL	V11__seed_default_tenant.sql	-782097617	voixuser	2026-04-10 13:18:35.292162	135	t
11	12	add roles to identity users	SQL	V12__add_roles_to_identity_users.sql	1115100484	voixuser	2026-04-11 05:22:34.226829	156	t
\.


--
-- Data for Name: llm_audit; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.llm_audit (audit_id, blocked, correlation_id, endpoint, error_message, error_type, event_timestamp, model, prompt_hash, provider, request_id, sanitization_action, sanitization_rules, sanitized_prompt, schema_version, session_id, status, tenant_id, token_usage_reference, use_case) FROM stdin;
\.


--
-- Data for Name: llm_usage; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.llm_usage (id, cached_content_tokens, captured_at, completion_tokens, endpoint, estimated_cost, model, prompt_tokens, provider, request_id, session_id, tenant_id, thoughts_tokens, tool_use_prompt_tokens, total_tokens, use_case) FROM stdin;
\.


--
-- Data for Name: memory_snapshots; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.memory_snapshots (id, tenant_id, session_id, context, token_count, created_at, snapshot_id, context_json) FROM stdin;
\.


--
-- Data for Name: sessions; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.sessions (id, tenant_id, user_id, started_at, last_active_at, ended_at, created_at, updated_at, session_id) FROM stdin;
1452890f-46b9-44e3-aef4-de50a7ecd5c5	6c7bc338-3af3-4cd8-a9f0-4268cb068f54	47811f40-235f-473b-bbc5-77b298f53f77	2026-04-02 11:03:08.852529+00	2026-04-02 11:03:08.852529+00	\N	2026-04-02 11:03:08.852529+00	2026-04-02 11:03:08.852529+00	1452890f-46b9-44e3-aef4-de50a7ecd5c5
b6dc5e5b-9568-4ba2-aa21-b89dc153f9b1	1e155056-7d0a-4e7f-ad3e-95fbe2cc62ed	28d69b1c-7759-4b86-86ea-cf75acea68fa	2026-04-02 11:05:07.327524+00	2026-04-02 11:05:07.327524+00	\N	2026-04-02 11:05:07.327524+00	2026-04-02 11:05:07.327524+00	b6dc5e5b-9568-4ba2-aa21-b89dc153f9b1
007fa688-f363-46bd-bf05-3bfdf046a0e9	19f448cf-74ad-4b61-be38-629ab335b592	8d7a6b88-d83c-43c7-9301-9ca8ca96f091	2026-04-02 11:20:21.688401+00	2026-04-02 11:20:21.688401+00	\N	2026-04-02 11:20:21.688401+00	2026-04-02 11:20:21.688401+00	007fa688-f363-46bd-bf05-3bfdf046a0e9
f1743967-a96e-4461-ba11-ca87c71a1800	88df4340-15df-441f-9475-78508bee0fec	c40eebe9-131c-472c-817a-5ffe488bcb48	2026-04-02 11:30:53.684713+00	2026-04-02 11:30:53.684713+00	\N	2026-04-02 11:30:53.684713+00	2026-04-02 11:30:53.684713+00	f1743967-a96e-4461-ba11-ca87c71a1800
e355197c-b412-4eae-b044-804684f13def	e10163e4-3c2a-4264-b497-26a982824147	e09893ce-8ea4-4bea-8d41-91f470e75a77	2026-04-02 11:34:04.629588+00	2026-04-02 11:34:04.629588+00	\N	2026-04-02 11:34:04.629588+00	2026-04-02 11:34:04.629588+00	e355197c-b412-4eae-b044-804684f13def
26e1edc7-faed-4fcf-861e-1cf192e175eb	3aa4557b-e230-4eba-80e9-7a021d90bca4	a0ed9e67-877a-4b85-af5a-d63707551280	2026-04-02 11:41:17.03664+00	2026-04-02 11:41:17.03664+00	\N	2026-04-02 11:41:17.03664+00	2026-04-02 11:41:17.03664+00	26e1edc7-faed-4fcf-861e-1cf192e175eb
90468c94-ea33-4349-9b72-397fbbefbc99	055877d2-8ffd-4e84-8473-942ec9a51466	0b35123d-8a5e-4d31-a62e-b369a56aba32	2026-04-02 12:02:40.343161+00	2026-04-02 12:02:40.343161+00	\N	2026-04-02 12:02:40.343161+00	2026-04-02 12:02:40.343161+00	90468c94-ea33-4349-9b72-397fbbefbc99
33333333-3333-3333-3333-333333333333	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	2026-04-08 07:05:00.236866+00	2026-04-08 07:05:00.236866+00	\N	2026-04-08 07:05:00.236866+00	2026-04-08 07:05:00.236866+00	33333333-3333-3333-3333-333333333333
11111111-1111-1111-1111-111111111111	00000000-0000-0000-0000-000000000000	22222222-2222-2222-2222-222222222222	2026-04-08 09:35:09.943354+00	2026-04-08 09:35:09.943354+00	\N	2026-04-08 09:35:09.943354+00	2026-04-08 09:35:09.943354+00	11111111-1111-1111-1111-111111111111
03c48ff7-5eb6-45f2-91b6-c40fdd6932f8	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	2026-04-17 07:25:06.38754+00	2026-04-17 07:25:06.38754+00	\N	2026-04-17 07:25:06.38754+00	2026-04-17 07:25:06.38754+00	03c48ff7-5eb6-45f2-91b6-c40fdd6932f8
460c6344-dfce-4771-b3f4-33abcc4aecd7	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	2026-04-17 09:13:08.215837+00	2026-04-17 09:13:08.215837+00	\N	2026-04-17 09:13:08.215837+00	2026-04-17 09:13:08.215837+00	460c6344-dfce-4771-b3f4-33abcc4aecd7
eee9347c-54ae-4d94-963e-bfc11f6dd688	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	2026-04-17 14:37:49.633407+00	2026-04-17 14:37:49.633407+00	\N	2026-04-17 14:37:49.633407+00	2026-04-17 14:37:49.633407+00	eee9347c-54ae-4d94-963e-bfc11f6dd688
5323049e-3879-463e-8277-6a0174f2152f	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	2026-04-23 06:40:53.292478+00	2026-04-23 06:40:53.292478+00	\N	2026-04-23 06:40:53.292478+00	2026-04-23 06:40:53.292478+00	5323049e-3879-463e-8277-6a0174f2152f
62586ecd-de37-4c84-a20b-5df373ee65ac	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	2026-04-23 09:07:44.135633+00	2026-04-23 09:07:44.135633+00	\N	2026-04-23 09:07:44.135633+00	2026-04-23 09:07:44.135633+00	62586ecd-de37-4c84-a20b-5df373ee65ac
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
2ad130fe-d7a9-46a3-b4a7-63e2b659ab13	Execution Trace Probe Tenant	probe-tenant-2ad130fe	probe	t	2026-04-02 11:01:25.507062+00	2026-04-02 11:01:25.507062+00
6c7bc338-3af3-4cd8-a9f0-4268cb068f54	Execution Trace Probe Tenant	probe-tenant-6c7bc338	probe	t	2026-04-02 11:03:08.011251+00	2026-04-02 11:03:08.011251+00
1e155056-7d0a-4e7f-ad3e-95fbe2cc62ed	Execution Trace Probe Tenant	probe-tenant-1e155056	probe	t	2026-04-02 11:05:06.323293+00	2026-04-02 11:05:06.323293+00
19f448cf-74ad-4b61-be38-629ab335b592	Execution Trace Probe Tenant	probe-tenant-19f448cf	probe	t	2026-04-02 11:20:20.819653+00	2026-04-02 11:20:20.819653+00
88df4340-15df-441f-9475-78508bee0fec	Execution Trace Probe Tenant	probe-tenant-88df4340	probe	t	2026-04-02 11:30:52.770443+00	2026-04-02 11:30:52.770443+00
e10163e4-3c2a-4264-b497-26a982824147	Execution Trace Probe Tenant	probe-tenant-e10163e4	probe	t	2026-04-02 11:34:03.76024+00	2026-04-02 11:34:03.76024+00
3aa4557b-e230-4eba-80e9-7a021d90bca4	Execution Trace Probe Tenant	probe-tenant-3aa4557b	probe	t	2026-04-02 11:41:16.092489+00	2026-04-02 11:41:16.092489+00
055877d2-8ffd-4e84-8473-942ec9a51466	Execution Trace Probe Tenant	probe-tenant-055877d2	probe	t	2026-04-02 12:02:39.31654+00	2026-04-02 12:02:39.31654+00
11111111-1111-1111-1111-111111111111	Postman Test Tenant	postman-test-tenant	dev	t	2026-04-08 07:03:42.266304+00	2026-04-08 07:03:42.266304+00
00000000-0000-0000-0000-000000000000	Default Tenant	default-tenant	free	t	2026-04-08 09:34:21.403218+00	2026-04-08 09:34:21.403218+00
1f64eb51-306b-4623-b05f-65f62f79ad9c	Integration Test Tenant	tenant-1f64eb51-306b-4623-b05f-65f62f79ad9c	test	t	2026-04-18 13:26:35.970485+00	2026-04-18 13:26:35.970485+00
2df97367-a77f-4a4b-b8b6-65dab6de2357	Integration Test Tenant	tenant-2df97367-a77f-4a4b-b8b6-65dab6de2357	test	t	2026-04-18 13:26:36.372737+00	2026-04-18 13:26:36.372737+00
24cc26ff-fd1a-4aba-90a9-c2c83c591283	Integration Test Tenant	tenant-24cc26ff-fd1a-4aba-90a9-c2c83c591283	test	t	2026-04-18 13:26:36.468726+00	2026-04-18 13:26:36.468726+00
4890bc93-49d5-4ec8-96ff-c59f426e60e7	Integration Test Tenant	tenant-4890bc93-49d5-4ec8-96ff-c59f426e60e7	test	t	2026-04-18 13:26:36.825536+00	2026-04-18 13:26:36.825536+00
53cb950f-403b-4f0d-bfe6-2a6ed8fc5d46	Integration Test Tenant	tenant-53cb950f-403b-4f0d-bfe6-2a6ed8fc5d46	test	t	2026-04-18 13:26:37.126976+00	2026-04-18 13:26:37.126976+00
5146bd9c-cb81-4316-948e-60f63c9f56ea	Integration Test Tenant	tenant-5146bd9c-cb81-4316-948e-60f63c9f56ea	test	t	2026-04-18 13:26:37.419539+00	2026-04-18 13:26:37.419539+00
467e3dbd-6fa8-4d77-87b9-5b6b3aea3e74	Integration Test Tenant	tenant-467e3dbd-6fa8-4d77-87b9-5b6b3aea3e74	test	t	2026-04-18 13:26:37.593272+00	2026-04-18 13:26:37.593272+00
4dd61b4c-3a02-4dec-b16d-b009ae0ccb14	Integration Test Tenant	tenant-4dd61b4c-3a02-4dec-b16d-b009ae0ccb14	test	t	2026-04-18 13:26:37.858576+00	2026-04-18 13:26:37.858576+00
4b817452-83d1-401a-b172-87f6b7a52430	Integration Test Tenant	tenant-4b817452-83d1-401a-b172-87f6b7a52430	test	t	2026-04-18 13:26:38.009564+00	2026-04-18 13:26:38.009564+00
e257b688-2ef2-4f6f-a97f-4270d876628e	Integration Test Tenant	tenant-e257b688-2ef2-4f6f-a97f-4270d876628e	test	t	2026-04-18 13:28:13.797999+00	2026-04-18 13:28:13.797999+00
854bd4eb-1014-4037-9b6e-37d43c8314e5	Integration Test Tenant	tenant-854bd4eb-1014-4037-9b6e-37d43c8314e5	test	t	2026-04-18 13:28:14.191157+00	2026-04-18 13:28:14.191157+00
6deb623b-fd87-45d5-a661-fc0d3f2f998b	Integration Test Tenant	tenant-6deb623b-fd87-45d5-a661-fc0d3f2f998b	test	t	2026-04-18 13:28:14.296903+00	2026-04-18 13:28:14.296903+00
553ef381-67a2-4b3f-8a83-4ed4ef06d6f7	Integration Test Tenant	tenant-553ef381-67a2-4b3f-8a83-4ed4ef06d6f7	test	t	2026-04-18 13:28:14.676487+00	2026-04-18 13:28:14.676487+00
5608a949-9dc7-4086-b7f0-a56921bc991a	Integration Test Tenant	tenant-5608a949-9dc7-4086-b7f0-a56921bc991a	test	t	2026-04-18 13:28:15+00	2026-04-18 13:28:15+00
58f6b7f3-8dd2-45e2-9764-76d2740c3bcd	Integration Test Tenant	tenant-58f6b7f3-8dd2-45e2-9764-76d2740c3bcd	test	t	2026-04-18 13:28:15.310802+00	2026-04-18 13:28:15.310802+00
26c3097d-daad-4a66-97a3-692aa88e063b	Integration Test Tenant	tenant-26c3097d-daad-4a66-97a3-692aa88e063b	test	t	2026-04-18 13:28:15.488505+00	2026-04-18 13:28:15.488505+00
9d473053-02d5-4553-a9a4-ebc648a389d7	Integration Test Tenant	tenant-9d473053-02d5-4553-a9a4-ebc648a389d7	test	t	2026-04-18 13:28:15.772316+00	2026-04-18 13:28:15.772316+00
3d35fd09-d746-42ce-a401-142f0fc96f40	Integration Test Tenant	tenant-3d35fd09-d746-42ce-a401-142f0fc96f40	test	t	2026-04-18 13:28:15.936556+00	2026-04-18 13:28:15.936556+00
5a94e59d-b346-49b3-916a-dc99bdab4435	Integration Test Tenant	tenant-5a94e59d-b346-49b3-916a-dc99bdab4435	test	t	2026-04-18 13:31:22.592087+00	2026-04-18 13:31:22.592087+00
653d0bd0-095d-4d16-8bef-0658c07fa088	Integration Test Tenant	tenant-653d0bd0-095d-4d16-8bef-0658c07fa088	test	t	2026-04-18 13:31:22.939483+00	2026-04-18 13:31:22.939483+00
1b77adcb-ea37-4ab5-86d9-c3729d99cdb2	Integration Test Tenant	tenant-1b77adcb-ea37-4ab5-86d9-c3729d99cdb2	test	t	2026-04-18 13:31:23.0428+00	2026-04-18 13:31:23.0428+00
b64e430e-ca8d-433c-9298-8aa817ec86b5	Integration Test Tenant	tenant-b64e430e-ca8d-433c-9298-8aa817ec86b5	test	t	2026-04-18 13:31:23.424006+00	2026-04-18 13:31:23.424006+00
c50ff049-ff37-4da0-a3e4-e282142b936a	Integration Test Tenant	tenant-c50ff049-ff37-4da0-a3e4-e282142b936a	test	t	2026-04-18 13:31:23.743908+00	2026-04-18 13:31:23.743908+00
98a1a0cb-fadf-4a51-88e4-812729ef010d	Integration Test Tenant	tenant-98a1a0cb-fadf-4a51-88e4-812729ef010d	test	t	2026-04-18 13:31:24.044785+00	2026-04-18 13:31:24.044785+00
97711915-b1c1-48ec-bcf9-0170f12c9aa1	Integration Test Tenant	tenant-97711915-b1c1-48ec-bcf9-0170f12c9aa1	test	t	2026-04-18 13:31:24.217778+00	2026-04-18 13:31:24.217778+00
ce43c4ec-a849-42f9-bb7c-f0e347283b61	Integration Test Tenant	tenant-ce43c4ec-a849-42f9-bb7c-f0e347283b61	test	t	2026-04-18 13:31:24.479186+00	2026-04-18 13:31:24.479186+00
2cb5fe82-4494-41e2-95d2-24e19ea0ca17	Integration Test Tenant	tenant-2cb5fe82-4494-41e2-95d2-24e19ea0ca17	test	t	2026-04-18 13:31:24.633565+00	2026-04-18 13:31:24.633565+00
ec66e3ab-f4d0-4cad-9b08-b8353faa4f0e	Integration Test Tenant	tenant-ec66e3ab-f4d0-4cad-9b08-b8353faa4f0e	test	t	2026-04-18 13:56:59.552271+00	2026-04-18 13:56:59.552271+00
0222eef0-15fe-4597-9f6f-650ffa1c5840	Integration Test Tenant	tenant-0222eef0-15fe-4597-9f6f-650ffa1c5840	test	t	2026-04-18 13:56:59.931234+00	2026-04-18 13:56:59.931234+00
63943bed-0dce-44ee-8871-7b3bfc393e58	Integration Test Tenant	tenant-63943bed-0dce-44ee-8871-7b3bfc393e58	test	t	2026-04-18 13:57:00.03261+00	2026-04-18 13:57:00.03261+00
a2490bfa-7534-4a5a-8e23-6eaa92425102	Integration Test Tenant	tenant-a2490bfa-7534-4a5a-8e23-6eaa92425102	test	t	2026-04-18 13:57:00.443291+00	2026-04-18 13:57:00.443291+00
6b845d45-8cca-482f-bc98-a2ebbbd17b36	Integration Test Tenant	tenant-6b845d45-8cca-482f-bc98-a2ebbbd17b36	test	t	2026-04-18 13:57:00.750396+00	2026-04-18 13:57:00.750396+00
81cc34c1-d021-4350-8e3a-f3e6c78c2fbd	Integration Test Tenant	tenant-81cc34c1-d021-4350-8e3a-f3e6c78c2fbd	test	t	2026-04-18 13:57:01.028864+00	2026-04-18 13:57:01.028864+00
1d0b3f22-fb01-4917-9854-9ed7ff3e62c8	Integration Test Tenant	tenant-1d0b3f22-fb01-4917-9854-9ed7ff3e62c8	test	t	2026-04-18 13:57:01.188919+00	2026-04-18 13:57:01.188919+00
8102924f-78f7-4a12-8d83-34364d22446c	Integration Test Tenant	tenant-8102924f-78f7-4a12-8d83-34364d22446c	test	t	2026-04-18 13:57:01.440259+00	2026-04-18 13:57:01.440259+00
fa8fc7da-0dad-4534-b3c7-88d254cb5299	Integration Test Tenant	tenant-fa8fc7da-0dad-4534-b3c7-88d254cb5299	test	t	2026-04-18 13:57:01.591129+00	2026-04-18 13:57:01.591129+00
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
758b14b1-16c7-48c7-a474-4d00c8fa361d	2ad130fe-d7a9-46a3-b4a7-63e2b659ab13	probe-user-758b14b1-16c7-48c7-a474-4d00c8fa361d	Execution Trace Probe User	2026-04-02 11:01:26.622241+00	2026-04-02 11:01:26.622241+00
47811f40-235f-473b-bbc5-77b298f53f77	6c7bc338-3af3-4cd8-a9f0-4268cb068f54	probe-user-47811f40-235f-473b-bbc5-77b298f53f77	Execution Trace Probe User	2026-04-02 11:03:08.823886+00	2026-04-02 11:03:08.823886+00
28d69b1c-7759-4b86-86ea-cf75acea68fa	1e155056-7d0a-4e7f-ad3e-95fbe2cc62ed	probe-user-28d69b1c-7759-4b86-86ea-cf75acea68fa	Execution Trace Probe User	2026-04-02 11:05:07.291779+00	2026-04-02 11:05:07.291779+00
8d7a6b88-d83c-43c7-9301-9ca8ca96f091	19f448cf-74ad-4b61-be38-629ab335b592	probe-user-8d7a6b88-d83c-43c7-9301-9ca8ca96f091	Execution Trace Probe User	2026-04-02 11:20:21.640939+00	2026-04-02 11:20:21.640939+00
c40eebe9-131c-472c-817a-5ffe488bcb48	88df4340-15df-441f-9475-78508bee0fec	probe-user-c40eebe9-131c-472c-817a-5ffe488bcb48	Execution Trace Probe User	2026-04-02 11:30:53.638654+00	2026-04-02 11:30:53.638654+00
e09893ce-8ea4-4bea-8d41-91f470e75a77	e10163e4-3c2a-4264-b497-26a982824147	probe-user-e09893ce-8ea4-4bea-8d41-91f470e75a77	Execution Trace Probe User	2026-04-02 11:34:04.585112+00	2026-04-02 11:34:04.585112+00
a0ed9e67-877a-4b85-af5a-d63707551280	3aa4557b-e230-4eba-80e9-7a021d90bca4	probe-user-a0ed9e67-877a-4b85-af5a-d63707551280	Execution Trace Probe User	2026-04-02 11:41:16.989864+00	2026-04-02 11:41:16.989864+00
0b35123d-8a5e-4d31-a62e-b369a56aba32	055877d2-8ffd-4e84-8473-942ec9a51466	probe-user-0b35123d-8a5e-4d31-a62e-b369a56aba32	Execution Trace Probe User	2026-04-02 12:02:40.301722+00	2026-04-02 12:02:40.301722+00
22222222-2222-2222-2222-222222222222	11111111-1111-1111-1111-111111111111	postman-user	Postman User	2026-04-08 07:03:42.298468+00	2026-04-08 07:03:42.298468+00
cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	00000000-0000-0000-0000-000000000000	cedabdc0-d32b-477f-8d80-ac7f9c1ee46b	conversation-session-user	2026-04-17 07:25:06.38754+00	2026-04-17 07:25:06.38754+00
79e26f27-40a1-4694-8230-dc1833beab87	1f64eb51-306b-4623-b05f-65f62f79ad9c	user-79e26f27-40a1-4694-8230-dc1833beab87	Integration Test User	2026-04-18 13:26:36.007064+00	2026-04-18 13:26:36.007064+00
8c7dcbfa-350f-43d8-b91a-07f4af6db5a4	2df97367-a77f-4a4b-b8b6-65dab6de2357	user-8c7dcbfa-350f-43d8-b91a-07f4af6db5a4	Integration Test User	2026-04-18 13:26:36.395506+00	2026-04-18 13:26:36.395506+00
e4d14514-4017-4df9-a1c0-153c240fe15c	24cc26ff-fd1a-4aba-90a9-c2c83c591283	user-e4d14514-4017-4df9-a1c0-153c240fe15c	Integration Test User	2026-04-18 13:26:36.491635+00	2026-04-18 13:26:36.491635+00
810171ac-3d3c-4168-807c-59928f39a3bb	4890bc93-49d5-4ec8-96ff-c59f426e60e7	user-810171ac-3d3c-4168-807c-59928f39a3bb	Integration Test User	2026-04-18 13:26:36.852689+00	2026-04-18 13:26:36.852689+00
ef93506c-da51-4395-ba6e-3c5311dabb49	53cb950f-403b-4f0d-bfe6-2a6ed8fc5d46	user-ef93506c-da51-4395-ba6e-3c5311dabb49	Integration Test User	2026-04-18 13:26:37.149745+00	2026-04-18 13:26:37.149745+00
0b8b2404-b7cc-4257-a542-4a1bd099db69	5146bd9c-cb81-4316-948e-60f63c9f56ea	user-0b8b2404-b7cc-4257-a542-4a1bd099db69	Integration Test User	2026-04-18 13:26:37.442391+00	2026-04-18 13:26:37.442391+00
3aa48f0c-a628-4e9d-a3a0-42a5acedbf73	467e3dbd-6fa8-4d77-87b9-5b6b3aea3e74	user-3aa48f0c-a628-4e9d-a3a0-42a5acedbf73	Integration Test User	2026-04-18 13:26:37.616147+00	2026-04-18 13:26:37.616147+00
b65c0c66-396c-4c6f-a579-6da3472e459f	4dd61b4c-3a02-4dec-b16d-b009ae0ccb14	user-b65c0c66-396c-4c6f-a579-6da3472e459f	Integration Test User	2026-04-18 13:26:37.881538+00	2026-04-18 13:26:37.881538+00
f8c84c23-071f-4f4a-b5a6-6871c71b880c	4b817452-83d1-401a-b172-87f6b7a52430	user-f8c84c23-071f-4f4a-b5a6-6871c71b880c	Integration Test User	2026-04-18 13:26:38.032648+00	2026-04-18 13:26:38.032648+00
2e858bca-66e4-48dd-991e-3f6adf0fe1e0	e257b688-2ef2-4f6f-a97f-4270d876628e	user-2e858bca-66e4-48dd-991e-3f6adf0fe1e0	Integration Test User	2026-04-18 13:28:13.829632+00	2026-04-18 13:28:13.829632+00
4817ae53-d7ec-419c-af32-33e3eb7ec332	854bd4eb-1014-4037-9b6e-37d43c8314e5	user-4817ae53-d7ec-419c-af32-33e3eb7ec332	Integration Test User	2026-04-18 13:28:14.219033+00	2026-04-18 13:28:14.219033+00
576c1d24-e121-4277-a609-5aed2835d01e	6deb623b-fd87-45d5-a661-fc0d3f2f998b	user-576c1d24-e121-4277-a609-5aed2835d01e	Integration Test User	2026-04-18 13:28:14.324195+00	2026-04-18 13:28:14.324195+00
5e8efd25-74fb-471b-ab59-4f3fa1facd77	553ef381-67a2-4b3f-8a83-4ed4ef06d6f7	user-5e8efd25-74fb-471b-ab59-4f3fa1facd77	Integration Test User	2026-04-18 13:28:14.702781+00	2026-04-18 13:28:14.702781+00
6f31560c-b7d3-47be-817c-2ef5ff69d82a	5608a949-9dc7-4086-b7f0-a56921bc991a	user-6f31560c-b7d3-47be-817c-2ef5ff69d82a	Integration Test User	2026-04-18 13:28:15.027172+00	2026-04-18 13:28:15.027172+00
9227d7d8-1495-4d18-9bff-6448cf43b420	58f6b7f3-8dd2-45e2-9764-76d2740c3bcd	user-9227d7d8-1495-4d18-9bff-6448cf43b420	Integration Test User	2026-04-18 13:28:15.33804+00	2026-04-18 13:28:15.33804+00
e1624a59-b2cc-43e7-9152-6ae70349533d	26c3097d-daad-4a66-97a3-692aa88e063b	user-e1624a59-b2cc-43e7-9152-6ae70349533d	Integration Test User	2026-04-18 13:28:15.512176+00	2026-04-18 13:28:15.512176+00
cb99de3e-d7f5-4696-ba5e-f752bee8e230	9d473053-02d5-4553-a9a4-ebc648a389d7	user-cb99de3e-d7f5-4696-ba5e-f752bee8e230	Integration Test User	2026-04-18 13:28:15.795354+00	2026-04-18 13:28:15.795354+00
84c01112-8400-4b9d-b51d-ca10226b6a89	3d35fd09-d746-42ce-a401-142f0fc96f40	user-84c01112-8400-4b9d-b51d-ca10226b6a89	Integration Test User	2026-04-18 13:28:15.9599+00	2026-04-18 13:28:15.9599+00
7e509433-b953-4861-bf4f-9624ef9a1122	5a94e59d-b346-49b3-916a-dc99bdab4435	user-7e509433-b953-4861-bf4f-9624ef9a1122	Integration Test User	2026-04-18 13:31:22.624094+00	2026-04-18 13:31:22.624094+00
00e66a87-a72b-4ae9-b7db-461db7cabc82	653d0bd0-095d-4d16-8bef-0658c07fa088	user-00e66a87-a72b-4ae9-b7db-461db7cabc82	Integration Test User	2026-04-18 13:31:22.966765+00	2026-04-18 13:31:22.966765+00
2c9de916-a4bb-43df-ae38-90af3e103334	1b77adcb-ea37-4ab5-86d9-c3729d99cdb2	user-2c9de916-a4bb-43df-ae38-90af3e103334	Integration Test User	2026-04-18 13:31:23.071259+00	2026-04-18 13:31:23.071259+00
0eecccb5-7c3e-4c54-8527-ec8a1304aee9	b64e430e-ca8d-433c-9298-8aa817ec86b5	user-0eecccb5-7c3e-4c54-8527-ec8a1304aee9	Integration Test User	2026-04-18 13:31:23.451477+00	2026-04-18 13:31:23.451477+00
11acc9e9-3c62-40a4-a182-703d5d030cb3	c50ff049-ff37-4da0-a3e4-e282142b936a	user-11acc9e9-3c62-40a4-a182-703d5d030cb3	Integration Test User	2026-04-18 13:31:23.771344+00	2026-04-18 13:31:23.771344+00
e5c3997d-fc1b-4954-a869-e8891e8c0134	98a1a0cb-fadf-4a51-88e4-812729ef010d	user-e5c3997d-fc1b-4954-a869-e8891e8c0134	Integration Test User	2026-04-18 13:31:24.072897+00	2026-04-18 13:31:24.072897+00
d73a7a17-8142-4e9b-abbc-8cc4ab81d77d	97711915-b1c1-48ec-bcf9-0170f12c9aa1	user-d73a7a17-8142-4e9b-abbc-8cc4ab81d77d	Integration Test User	2026-04-18 13:31:24.244256+00	2026-04-18 13:31:24.244256+00
48fafafe-45a2-4bc1-840c-ff878b51fdd0	ce43c4ec-a849-42f9-bb7c-f0e347283b61	user-48fafafe-45a2-4bc1-840c-ff878b51fdd0	Integration Test User	2026-04-18 13:31:24.502315+00	2026-04-18 13:31:24.502315+00
d206ac2f-b58b-44aa-b906-46855081b278	2cb5fe82-4494-41e2-95d2-24e19ea0ca17	user-d206ac2f-b58b-44aa-b906-46855081b278	Integration Test User	2026-04-18 13:31:24.657243+00	2026-04-18 13:31:24.657243+00
c5b549db-3f29-4d39-abe9-411a7586e5f8	ec66e3ab-f4d0-4cad-9b08-b8353faa4f0e	user-c5b549db-3f29-4d39-abe9-411a7586e5f8	Integration Test User	2026-04-18 13:56:59.59332+00	2026-04-18 13:56:59.59332+00
b7968a55-7d95-449a-ab61-0d6ed2f38f8d	0222eef0-15fe-4597-9f6f-650ffa1c5840	user-b7968a55-7d95-449a-ab61-0d6ed2f38f8d	Integration Test User	2026-04-18 13:56:59.954072+00	2026-04-18 13:56:59.954072+00
dbbe20c8-6664-4c83-8957-a66067849fb6	63943bed-0dce-44ee-8871-7b3bfc393e58	user-dbbe20c8-6664-4c83-8957-a66067849fb6	Integration Test User	2026-04-18 13:57:00.059301+00	2026-04-18 13:57:00.059301+00
00293bb2-85b9-4415-8404-e5f2dbee4f98	a2490bfa-7534-4a5a-8e23-6eaa92425102	user-00293bb2-85b9-4415-8404-e5f2dbee4f98	Integration Test User	2026-04-18 13:57:00.480348+00	2026-04-18 13:57:00.480348+00
df4c8327-c0f3-4bae-8fbf-4bee47a6921c	6b845d45-8cca-482f-bc98-a2ebbbd17b36	user-df4c8327-c0f3-4bae-8fbf-4bee47a6921c	Integration Test User	2026-04-18 13:57:00.773265+00	2026-04-18 13:57:00.773265+00
b0f0f890-255f-4dfa-89d5-951c9fe86169	81cc34c1-d021-4350-8e3a-f3e6c78c2fbd	user-b0f0f890-255f-4dfa-89d5-951c9fe86169	Integration Test User	2026-04-18 13:57:01.051261+00	2026-04-18 13:57:01.051261+00
f12ecb24-80ff-48a0-9238-c58ba06ac1ee	1d0b3f22-fb01-4917-9854-9ed7ff3e62c8	user-f12ecb24-80ff-48a0-9238-c58ba06ac1ee	Integration Test User	2026-04-18 13:57:01.211166+00	2026-04-18 13:57:01.211166+00
95bd1c30-32a4-4277-a4da-560d79c5ed1e	8102924f-78f7-4a12-8d83-34364d22446c	user-95bd1c30-32a4-4277-a4da-560d79c5ed1e	Integration Test User	2026-04-18 13:57:01.463114+00	2026-04-18 13:57:01.463114+00
191e3bbb-2f22-4ba8-a8b1-7c28bf213a8f	fa8fc7da-0dad-4534-b3c7-88d254cb5299	user-191e3bbb-2f22-4ba8-a8b1-7c28bf213a8f	Integration Test User	2026-04-18 13:57:01.614307+00	2026-04-18 13:57:01.614307+00
\.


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
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);


--
-- Name: llm_usage idx_llm_usage_request_id; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.llm_usage
    ADD CONSTRAINT idx_llm_usage_request_id UNIQUE (request_id);


--
-- Name: llm_audit llm_audit_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.llm_audit
    ADD CONSTRAINT llm_audit_pkey PRIMARY KEY (audit_id);


--
-- Name: llm_usage llm_usage_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.llm_usage
    ADD CONSTRAINT llm_usage_pkey PRIMARY KEY (id);


--
-- Name: memory_snapshots memory_snapshots_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.memory_snapshots
    ADD CONSTRAINT memory_snapshots_pkey PRIMARY KEY (id);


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
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);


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
-- Name: idx_ct_session_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_ct_session_id ON public.conversation_turns USING btree (session_id);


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
-- Name: idx_llm_audit_correlation_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_llm_audit_correlation_id ON public.llm_audit USING btree (correlation_id);


--
-- Name: idx_llm_audit_provider_model; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_llm_audit_provider_model ON public.llm_audit USING btree (provider, model);


--
-- Name: idx_llm_audit_request_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_llm_audit_request_id ON public.llm_audit USING btree (request_id);


--
-- Name: idx_llm_audit_session_id; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_llm_audit_session_id ON public.llm_audit USING btree (session_id);


--
-- Name: idx_llm_audit_tenant_time; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_llm_audit_tenant_time ON public.llm_audit USING btree (tenant_id, event_timestamp);


--
-- Name: idx_llm_usage_model; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_llm_usage_model ON public.llm_usage USING btree (provider, model);


--
-- Name: idx_llm_usage_tenant_time; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_llm_usage_tenant_time ON public.llm_usage USING btree (tenant_id, captured_at);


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
-- Name: conversation_turn; Type: ROW SECURITY; Schema: core_schema; Owner: -
--

ALTER TABLE core_schema.conversation_turn ENABLE ROW LEVEL SECURITY;

--
-- Name: memory_context; Type: ROW SECURITY; Schema: core_schema; Owner: -
--

ALTER TABLE core_schema.memory_context ENABLE ROW LEVEL SECURITY;

--
-- Name: session; Type: ROW SECURITY; Schema: core_schema; Owner: -
--

ALTER TABLE core_schema.session ENABLE ROW LEVEL SECURITY;

--
-- Name: conversation_turn tenant_conversation_turns; Type: POLICY; Schema: core_schema; Owner: -
--

CREATE POLICY tenant_conversation_turns ON core_schema.conversation_turn USING ((session_id IN ( SELECT session.session_id
   FROM core_schema.session
  WHERE (session.tenant_id = (current_setting('app.tenant_id'::text))::uuid))));


--
-- Name: memory_context tenant_memory_context; Type: POLICY; Schema: core_schema; Owner: -
--

CREATE POLICY tenant_memory_context ON core_schema.memory_context USING ((session_id IN ( SELECT session.session_id
   FROM core_schema.session
  WHERE (session.tenant_id = (current_setting('app.tenant_id'::text))::uuid))));


--
-- Name: session tenant_sessions; Type: POLICY; Schema: core_schema; Owner: -
--

CREATE POLICY tenant_sessions ON core_schema.session USING ((tenant_id = (current_setting('app.tenant_id'::text))::uuid));


--
-- Name: users tenant_users; Type: POLICY; Schema: identity_schema; Owner: -
--

CREATE POLICY tenant_users ON identity_schema.users USING ((tenant_id = (current_setting('app.tenant_id'::text))::uuid));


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

\unrestrict uEVC9Mozl6jzIDJv18ZpxHhkibru7rmxz9xQ7dvWSHnUc5LNA7nApjbHbVRHC2d

