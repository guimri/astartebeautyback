-- =====================================================================
-- Astarte Beauty - 01_criacao_tabelas.sql
-- Script de criação das tabelas (PostgreSQL 17).
--
-- Uso, com o banco vazio já criado (ver README):
--   psql -U astarte -d astarte_beauty -f 01_criacao_tabelas.sql
-- Depois rode 02_carga_dados.sql.
--
-- Gerado a partir do mapeamento JPA/Hibernate da aplicação
-- (spring.jpa.hibernate.ddl-auto=update), com pg_dump --schema-only.
-- =====================================================================

--
-- PostgreSQL database dump
--


-- Dumped from database version 17.11 (Debian 17.11-1.pgdg13+2)
-- Dumped by pg_dump version 17.11 (Debian 17.11-1.pgdg13+2)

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

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: address_tipos; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.address_tipos (
    address_id uuid NOT NULL,
    tipo character varying(255),
    CONSTRAINT address_tipos_tipo_check CHECK (((tipo)::text = ANY ((ARRAY['ENTREGA'::character varying, 'COBRANCA'::character varying])::text[])))
);


--
-- Name: addresses; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.addresses (
    id uuid NOT NULL,
    bairro character varying(255) NOT NULL,
    cep character varying(9) NOT NULL,
    cidade character varying(255) NOT NULL,
    estado character varying(255) NOT NULL,
    logradouro character varying(255) NOT NULL,
    nome_endereco character varying(255) NOT NULL,
    numero character varying(255) NOT NULL,
    observacoes character varying(255),
    pais character varying(255) NOT NULL,
    tipo_logradouro character varying(255) NOT NULL,
    tipo_residencia character varying(255) NOT NULL,
    customer_id uuid NOT NULL
);


--
-- Name: cart_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.cart_items (
    id uuid NOT NULL,
    adicionado_em timestamp(6) without time zone NOT NULL,
    aviso_expiracao_enviado boolean,
    quantidade integer NOT NULL,
    customer_id uuid NOT NULL,
    product_id uuid NOT NULL
);


--
-- Name: chat_interacao_produtos; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.chat_interacao_produtos (
    interacao_id uuid NOT NULL,
    product_id uuid,
    posicao integer NOT NULL,
    CONSTRAINT chat_interacao_produtos_posicao_check CHECK ((posicao >= 0))
);


--
-- Name: chat_interacoes; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.chat_interacoes (
    id uuid NOT NULL,
    alerta_seguranca text,
    data_avaliacao timestamp(6) without time zone,
    data_hora timestamp(6) without time zone NOT NULL,
    modelo_ia character varying(255) NOT NULL,
    modelo_versao integer,
    pergunta text NOT NULL,
    resposta text NOT NULL,
    util boolean,
    customer_id uuid NOT NULL
);


--
-- Name: credit_cards; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.credit_cards (
    id uuid NOT NULL,
    bandeira character varying(255) NOT NULL,
    cvv character varying(4) NOT NULL,
    nome_titular character varying(255) NOT NULL,
    numero character varying(255) NOT NULL,
    preferencial boolean NOT NULL,
    validade character varying(7) NOT NULL,
    customer_id uuid NOT NULL
);


--
-- Name: cupons; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.cupons (
    id uuid NOT NULL,
    codigo character varying(255) NOT NULL,
    data_geracao timestamp(6) without time zone NOT NULL,
    tipo character varying(255) NOT NULL,
    usado boolean NOT NULL,
    validade timestamp(6) without time zone NOT NULL,
    valor numeric(38,2) NOT NULL,
    customer_id uuid NOT NULL,
    CONSTRAINT cupons_tipo_check CHECK (((tipo)::text = ANY ((ARRAY['TROCA'::character varying, 'PROMOCIONAL'::character varying])::text[])))
);


--
-- Name: customer_preferencias; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.customer_preferencias (
    id uuid NOT NULL,
    data timestamp(6) without time zone NOT NULL,
    origem character varying(255) NOT NULL,
    preferencia character varying(255) NOT NULL,
    customer_id uuid NOT NULL
);


--
-- Name: customers; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.customers (
    id uuid NOT NULL,
    ativo boolean NOT NULL,
    codigo character varying(20) NOT NULL,
    cpf character varying(14) NOT NULL,
    data_nascimento date,
    email character varying(255) NOT NULL,
    genero character varying(255),
    nome character varying(255) NOT NULL,
    perfil character varying(255) NOT NULL,
    ranking integer NOT NULL,
    senha_hash character varying(255) NOT NULL,
    ddd character varying(255),
    numero character varying(255),
    tipo character varying(255),
    CONSTRAINT customers_perfil_check CHECK (((perfil)::text = ANY ((ARRAY['CLIENTE'::character varying, 'ADMINISTRADOR'::character varying, 'GERENTE'::character varying])::text[])))
);


--
-- Name: exchange_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.exchange_items (
    id uuid NOT NULL,
    nome character varying(255) NOT NULL,
    preco_unitario numeric(38,2) NOT NULL,
    product_id uuid NOT NULL,
    quantidade integer NOT NULL,
    exchange_request_id uuid NOT NULL
);


--
-- Name: exchange_requests; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.exchange_requests (
    id uuid NOT NULL,
    compra_completa boolean NOT NULL,
    cupom_gerado_id uuid,
    data_avaliacao timestamp(6) without time zone,
    data_recebimento timestamp(6) without time zone,
    data_solicitacao timestamp(6) without time zone NOT NULL,
    numero character varying(255) NOT NULL,
    retornou_estoque boolean,
    status character varying(255) NOT NULL,
    valor numeric(38,2) NOT NULL,
    customer_id uuid NOT NULL,
    order_id uuid NOT NULL,
    CONSTRAINT exchange_requests_status_check CHECK (((status)::text = ANY ((ARRAY['EM_TROCA'::character varying, 'TROCA_AUTORIZADA'::character varying, 'TROCA_NEGADA'::character varying, 'TROCADO'::character varying])::text[])))
);


--
-- Name: fornecedores; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.fornecedores (
    id uuid NOT NULL,
    nome character varying(255) NOT NULL
);


--
-- Name: grupos_precificacao; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.grupos_precificacao (
    id uuid NOT NULL,
    margem double precision NOT NULL,
    nome character varying(255) NOT NULL
);


--
-- Name: log_entries; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.log_entries (
    id uuid NOT NULL,
    dados text,
    data_hora timestamp(6) without time zone NOT NULL,
    descricao text NOT NULL,
    entidade character varying(255) NOT NULL,
    operacao character varying(255) NOT NULL,
    usuario character varying(255) NOT NULL,
    CONSTRAINT log_entries_operacao_check CHECK (((operacao)::text = ANY ((ARRAY['INSERCAO'::character varying, 'ALTERACAO'::character varying])::text[])))
);


--
-- Name: modelos_recomendacao; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.modelos_recomendacao (
    id uuid NOT NULL,
    acuracia double precision NOT NULL,
    amostras integer NOT NULL,
    assinatura text NOT NULL,
    clientes integer NOT NULL,
    data_treino timestamp(6) without time zone NOT NULL,
    dimensoes integer NOT NULL,
    duracao_ms bigint,
    epocas integer NOT NULL,
    feedbacks_nao_uteis integer,
    feedbacks_uteis integer,
    itens_vendidos integer,
    motivo character varying(255) NOT NULL,
    parametros text NOT NULL,
    pedidos integer NOT NULL,
    perda_final double precision,
    perda_inicial double precision,
    preferencias_clientes integer,
    produtos integer NOT NULL,
    responsavel character varying(255) NOT NULL,
    versao integer NOT NULL
);


--
-- Name: notifications; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notifications (
    id uuid NOT NULL,
    data timestamp(6) without time zone NOT NULL,
    lida boolean NOT NULL,
    mensagem text NOT NULL,
    titulo character varying(255) NOT NULL,
    customer_id uuid NOT NULL
);


--
-- Name: order_cartoes_aplicados; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.order_cartoes_aplicados (
    order_id uuid NOT NULL,
    bandeira character varying(255),
    cartao_id uuid,
    ultimos_digitos character varying(255),
    valor numeric(38,2)
);


--
-- Name: order_cupons_aplicados; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.order_cupons_aplicados (
    order_id uuid NOT NULL,
    codigo character varying(255),
    cupom_id uuid,
    tipo character varying(255),
    valor numeric(38,2),
    CONSTRAINT order_cupons_aplicados_tipo_check CHECK (((tipo)::text = ANY ((ARRAY['TROCA'::character varying, 'PROMOCIONAL'::character varying])::text[])))
);


--
-- Name: order_historico_status; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.order_historico_status (
    order_id uuid NOT NULL,
    data timestamp(6) without time zone,
    responsavel character varying(255),
    status character varying(255),
    CONSTRAINT order_historico_status_status_check CHECK (((status)::text = ANY ((ARRAY['EM_PROCESSAMENTO'::character varying, 'APROVADA'::character varying, 'REPROVADA'::character varying, 'EM_TRANSPORTE'::character varying, 'ENTREGUE'::character varying, 'EM_TROCA'::character varying, 'TROCA_AUTORIZADA'::character varying, 'TROCADO'::character varying, 'CANCELADA'::character varying])::text[])))
);


--
-- Name: order_item_categorias; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.order_item_categorias (
    order_item_id uuid NOT NULL,
    categoria character varying(255)
);


--
-- Name: order_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.order_items (
    id uuid NOT NULL,
    marca character varying(255) NOT NULL,
    nome character varying(255) NOT NULL,
    preco_unitario numeric(38,2) NOT NULL,
    product_id uuid NOT NULL,
    quantidade integer NOT NULL,
    quantidade_trocada integer NOT NULL,
    order_id uuid NOT NULL
);


--
-- Name: orders; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.orders (
    id uuid NOT NULL,
    aprovado boolean,
    data timestamp(6) without time zone,
    mensagem character varying(255),
    cupom_troca_gerado_id uuid,
    data_criacao timestamp(6) without time zone NOT NULL,
    bairro character varying(255),
    cep character varying(255),
    cidade character varying(255),
    estado character varying(255),
    logradouro character varying(255),
    nome_endereco character varying(255),
    numero character varying(255),
    observacoes character varying(255),
    pais character varying(255),
    tipo_logradouro character varying(255),
    tipo_residencia character varying(255),
    frete numeric(38,2) NOT NULL,
    numero_pedido character varying(255) NOT NULL,
    status character varying(255) NOT NULL,
    subtotal numeric(38,2) NOT NULL,
    total numeric(38,2) NOT NULL,
    customer_id uuid NOT NULL,
    CONSTRAINT orders_status_check CHECK (((status)::text = ANY ((ARRAY['EM_PROCESSAMENTO'::character varying, 'APROVADA'::character varying, 'REPROVADA'::character varying, 'EM_TRANSPORTE'::character varying, 'ENTREGUE'::character varying, 'EM_TROCA'::character varying, 'TROCA_AUTORIZADA'::character varying, 'TROCADO'::character varying, 'CANCELADA'::character varying])::text[])))
);


--
-- Name: product_categorias; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product_categorias (
    product_id uuid NOT NULL,
    categoria character varying(255)
);


--
-- Name: products; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.products (
    id uuid NOT NULL,
    ativo boolean NOT NULL,
    codigo character varying(20) NOT NULL,
    codigo_barras character varying(255) NOT NULL,
    custo numeric(12,2) NOT NULL,
    descricao text,
    altura double precision,
    largura double precision,
    peso double precision,
    profundidade double precision,
    estoque integer NOT NULL,
    fabricante character varying(255) NOT NULL,
    imagem character varying(255),
    indicacao_uso character varying(255),
    marca character varying(255) NOT NULL,
    automatico boolean,
    categoria character varying(255),
    data timestamp(6) without time zone,
    justificativa character varying(255),
    operacao character varying(255),
    nome character varying(255) NOT NULL,
    preco numeric(12,2) NOT NULL,
    reservado integer NOT NULL,
    tipo_produto character varying(255) NOT NULL,
    volume character varying(255),
    grupo_precificacao_id uuid NOT NULL,
    CONSTRAINT products_operacao_check CHECK (((operacao)::text = ANY ((ARRAY['ATIVACAO'::character varying, 'INATIVACAO'::character varying])::text[])))
);


--
-- Name: removed_cart_items; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.removed_cart_items (
    id uuid NOT NULL,
    data timestamp(6) without time zone NOT NULL,
    motivo character varying(255) NOT NULL,
    quantidade integer NOT NULL,
    customer_id uuid NOT NULL,
    product_id uuid NOT NULL,
    CONSTRAINT removed_cart_items_motivo_check CHECK (((motivo)::text = ANY ((ARRAY['EXPIRADO'::character varying, 'SEM_ESTOQUE'::character varying, 'ESTOQUE_REDUZIDO'::character varying])::text[])))
);


--
-- Name: stock_entries; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.stock_entries (
    id uuid NOT NULL,
    data_entrada timestamp(6) without time zone NOT NULL,
    origem character varying(10) NOT NULL,
    quantidade integer NOT NULL,
    valor_custo numeric(38,2) NOT NULL,
    fornecedor_id uuid,
    product_id uuid NOT NULL
);


--
-- Name: system_params; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.system_params (
    id uuid NOT NULL,
    aviso_antes_expiracao_minutos integer NOT NULL,
    periodo_analise_maximo_meses integer NOT NULL,
    periodo_analise_minimo_meses integer NOT NULL,
    prazo_bloqueio_carrinho_minutos integer NOT NULL,
    preco_minimo_inativacao numeric(38,2) NOT NULL,
    valor_minimo_por_cartao numeric(38,2) NOT NULL
);


--
-- Name: addresses addresses_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.addresses
    ADD CONSTRAINT addresses_pkey PRIMARY KEY (id);


--
-- Name: cart_items cart_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT cart_items_pkey PRIMARY KEY (id);


--
-- Name: chat_interacao_produtos chat_interacao_produtos_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_interacao_produtos
    ADD CONSTRAINT chat_interacao_produtos_pkey PRIMARY KEY (interacao_id, posicao);


--
-- Name: chat_interacoes chat_interacoes_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_interacoes
    ADD CONSTRAINT chat_interacoes_pkey PRIMARY KEY (id);


--
-- Name: credit_cards credit_cards_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.credit_cards
    ADD CONSTRAINT credit_cards_pkey PRIMARY KEY (id);


--
-- Name: cupons cupons_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cupons
    ADD CONSTRAINT cupons_pkey PRIMARY KEY (id);


--
-- Name: customer_preferencias customer_preferencias_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer_preferencias
    ADD CONSTRAINT customer_preferencias_pkey PRIMARY KEY (id);


--
-- Name: customers customers_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customers
    ADD CONSTRAINT customers_pkey PRIMARY KEY (id);


--
-- Name: exchange_items exchange_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exchange_items
    ADD CONSTRAINT exchange_items_pkey PRIMARY KEY (id);


--
-- Name: exchange_requests exchange_requests_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exchange_requests
    ADD CONSTRAINT exchange_requests_pkey PRIMARY KEY (id);


--
-- Name: fornecedores fornecedores_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fornecedores
    ADD CONSTRAINT fornecedores_pkey PRIMARY KEY (id);


--
-- Name: grupos_precificacao grupos_precificacao_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grupos_precificacao
    ADD CONSTRAINT grupos_precificacao_pkey PRIMARY KEY (id);


--
-- Name: log_entries log_entries_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.log_entries
    ADD CONSTRAINT log_entries_pkey PRIMARY KEY (id);


--
-- Name: modelos_recomendacao modelos_recomendacao_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.modelos_recomendacao
    ADD CONSTRAINT modelos_recomendacao_pkey PRIMARY KEY (id);


--
-- Name: notifications notifications_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (id);


--
-- Name: order_items order_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT order_items_pkey PRIMARY KEY (id);


--
-- Name: orders orders_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_pkey PRIMARY KEY (id);


--
-- Name: products products_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_pkey PRIMARY KEY (id);


--
-- Name: removed_cart_items removed_cart_items_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.removed_cart_items
    ADD CONSTRAINT removed_cart_items_pkey PRIMARY KEY (id);


--
-- Name: stock_entries stock_entries_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_entries
    ADD CONSTRAINT stock_entries_pkey PRIMARY KEY (id);


--
-- Name: system_params system_params_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.system_params
    ADD CONSTRAINT system_params_pkey PRIMARY KEY (id);


--
-- Name: orders uk2gpuss03ci6byvnvdiahiqd4t; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT uk2gpuss03ci6byvnvdiahiqd4t UNIQUE (numero_pedido);


--
-- Name: fornecedores uk63n2okh7dpmg7pjlwgdmfog70; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.fornecedores
    ADD CONSTRAINT uk63n2okh7dpmg7pjlwgdmfog70 UNIQUE (nome);


--
-- Name: customers uk68n0nw8ecycfykqtly33d6d2o; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customers
    ADD CONSTRAINT uk68n0nw8ecycfykqtly33d6d2o UNIQUE (codigo);


--
-- Name: products uk9a5qoqriw8890v2ds8mk6y1qv; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT uk9a5qoqriw8890v2ds8mk6y1qv UNIQUE (codigo_barras);


--
-- Name: customers ukbuwn90gk0t1t27rrypqmjag9o; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customers
    ADD CONSTRAINT ukbuwn90gk0t1t27rrypqmjag9o UNIQUE (cpf);


--
-- Name: cupons ukfwxbn8wj3xijqpw9x0hevuba6; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cupons
    ADD CONSTRAINT ukfwxbn8wj3xijqpw9x0hevuba6 UNIQUE (codigo);


--
-- Name: products ukglp83g62hbf9v7i6cibudd0p6; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT ukglp83g62hbf9v7i6cibudd0p6 UNIQUE (codigo);


--
-- Name: exchange_requests ukjjs03rqhc6ffywsaiah06eg7k; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exchange_requests
    ADD CONSTRAINT ukjjs03rqhc6ffywsaiah06eg7k UNIQUE (numero);


--
-- Name: customer_preferencias ukkua48vik6vqt51camcicg346a; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer_preferencias
    ADD CONSTRAINT ukkua48vik6vqt51camcicg346a UNIQUE (customer_id, preferencia);


--
-- Name: modelos_recomendacao ukr4bla7p27ql12mdxdvc0k9o32; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.modelos_recomendacao
    ADD CONSTRAINT ukr4bla7p27ql12mdxdvc0k9o32 UNIQUE (versao);


--
-- Name: customers ukrfbvkrffamfql7cjmen8v976v; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customers
    ADD CONSTRAINT ukrfbvkrffamfql7cjmen8v976v UNIQUE (email);


--
-- Name: grupos_precificacao ukyddk6a4ht4wxsgxu9j8kj81f; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.grupos_precificacao
    ADD CONSTRAINT ukyddk6a4ht4wxsgxu9j8kj81f UNIQUE (nome);


--
-- Name: idx_order_item_categorias_item; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_order_item_categorias_item ON public.order_item_categorias USING btree (order_item_id);


--
-- Name: idx_order_items_order; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_order_items_order ON public.order_items USING btree (order_id);


--
-- Name: idx_orders_status_data; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_orders_status_data ON public.orders USING btree (status, data_criacao);


--
-- Name: cart_items fk1re40cjegsfvw58xrkdp6bac6; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT fk1re40cjegsfvw58xrkdp6bac6 FOREIGN KEY (product_id) REFERENCES public.products(id);


--
-- Name: chat_interacao_produtos fk1sy7k2kulnf6taee3d0rp62em; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_interacao_produtos
    ADD CONSTRAINT fk1sy7k2kulnf6taee3d0rp62em FOREIGN KEY (interacao_id) REFERENCES public.chat_interacoes(id);


--
-- Name: order_historico_status fk21xn1kn7wjb8pt90drq3074sg; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_historico_status
    ADD CONSTRAINT fk21xn1kn7wjb8pt90drq3074sg FOREIGN KEY (order_id) REFERENCES public.orders(id);


--
-- Name: notifications fk30dp6ycner3dgso3scgc9vghy; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT fk30dp6ycner3dgso3scgc9vghy FOREIGN KEY (customer_id) REFERENCES public.customers(id);


--
-- Name: removed_cart_items fk3mnp6monb17qwogvjlchr611g; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.removed_cart_items
    ADD CONSTRAINT fk3mnp6monb17qwogvjlchr611g FOREIGN KEY (customer_id) REFERENCES public.customers(id);


--
-- Name: cupons fk5ht1qrwk1lhh301q1quo6g76h; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cupons
    ADD CONSTRAINT fk5ht1qrwk1lhh301q1quo6g76h FOREIGN KEY (customer_id) REFERENCES public.customers(id);


--
-- Name: address_tipos fk7ckb8qw4mpcafkyio763pwqdc; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.address_tipos
    ADD CONSTRAINT fk7ckb8qw4mpcafkyio763pwqdc FOREIGN KEY (address_id) REFERENCES public.addresses(id);


--
-- Name: stock_entries fk8v0x1aaabbwpklu701febdgqr; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_entries
    ADD CONSTRAINT fk8v0x1aaabbwpklu701febdgqr FOREIGN KEY (product_id) REFERENCES public.products(id);


--
-- Name: exchange_requests fkangedqj7gb80u9t3qflk2fmlm; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exchange_requests
    ADD CONSTRAINT fkangedqj7gb80u9t3qflk2fmlm FOREIGN KEY (customer_id) REFERENCES public.customers(id);


--
-- Name: removed_cart_items fkbdfjkqibi1he1ivk2v0crqktu; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.removed_cart_items
    ADD CONSTRAINT fkbdfjkqibi1he1ivk2v0crqktu FOREIGN KEY (product_id) REFERENCES public.products(id);


--
-- Name: order_items fkbioxgbv59vetrxe0ejfubep1w; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_items
    ADD CONSTRAINT fkbioxgbv59vetrxe0ejfubep1w FOREIGN KEY (order_id) REFERENCES public.orders(id);


--
-- Name: cart_items fkdagcsk6v6x4n1kxw3rkp57921; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.cart_items
    ADD CONSTRAINT fkdagcsk6v6x4n1kxw3rkp57921 FOREIGN KEY (customer_id) REFERENCES public.customers(id);


--
-- Name: customer_preferencias fkfpq0sx1amao5twlg2dl61elqi; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.customer_preferencias
    ADD CONSTRAINT fkfpq0sx1amao5twlg2dl61elqi FOREIGN KEY (customer_id) REFERENCES public.customers(id);


--
-- Name: addresses fkhrpf5e8dwasvdc5cticysrt2k; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.addresses
    ADD CONSTRAINT fkhrpf5e8dwasvdc5cticysrt2k FOREIGN KEY (customer_id) REFERENCES public.customers(id);


--
-- Name: product_categorias fkhydnw6ixf239x8pflgon79bfy; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product_categorias
    ADD CONSTRAINT fkhydnw6ixf239x8pflgon79bfy FOREIGN KEY (product_id) REFERENCES public.products(id);


--
-- Name: order_item_categorias fki2t6g02tpprxixt26ntjjaykm; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_item_categorias
    ADD CONSTRAINT fki2t6g02tpprxixt26ntjjaykm FOREIGN KEY (order_item_id) REFERENCES public.order_items(id);


--
-- Name: exchange_items fkig6egtys7hc0lxv206of64jdi; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exchange_items
    ADD CONSTRAINT fkig6egtys7hc0lxv206of64jdi FOREIGN KEY (exchange_request_id) REFERENCES public.exchange_requests(id);


--
-- Name: order_cupons_aplicados fkjduu18aff2fih4hjcyb9jx0s6; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_cupons_aplicados
    ADD CONSTRAINT fkjduu18aff2fih4hjcyb9jx0s6 FOREIGN KEY (order_id) REFERENCES public.orders(id);


--
-- Name: exchange_requests fkkcrx2omqp3idkxsuo83q5kc3x; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.exchange_requests
    ADD CONSTRAINT fkkcrx2omqp3idkxsuo83q5kc3x FOREIGN KEY (order_id) REFERENCES public.orders(id);


--
-- Name: chat_interacoes fkn1kf5ulmjhnde9r60mkfc1jl8; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.chat_interacoes
    ADD CONSTRAINT fkn1kf5ulmjhnde9r60mkfc1jl8 FOREIGN KEY (customer_id) REFERENCES public.customers(id);


--
-- Name: order_cartoes_aplicados fkn3bkrnndmwnd6vlrfuwyj98lk; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_cartoes_aplicados
    ADD CONSTRAINT fkn3bkrnndmwnd6vlrfuwyj98lk FOREIGN KEY (order_id) REFERENCES public.orders(id);


--
-- Name: orders fkpxtb8awmi0dk6smoh2vp1litg; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT fkpxtb8awmi0dk6smoh2vp1litg FOREIGN KEY (customer_id) REFERENCES public.customers(id);


--
-- Name: products fkr3k9700tngqsxgsgv5xmydy44; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT fkr3k9700tngqsxgsgv5xmydy44 FOREIGN KEY (grupo_precificacao_id) REFERENCES public.grupos_precificacao(id);


--
-- Name: stock_entries fksbi3c0cwjiiryjyrjnmysadiu; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.stock_entries
    ADD CONSTRAINT fksbi3c0cwjiiryjyrjnmysadiu FOREIGN KEY (fornecedor_id) REFERENCES public.fornecedores(id);


--
-- Name: credit_cards fktchnmemki04fmvtx53e83cuo6; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.credit_cards
    ADD CONSTRAINT fktchnmemki04fmvtx53e83cuo6 FOREIGN KEY (customer_id) REFERENCES public.customers(id);


--
-- PostgreSQL database dump complete
--


