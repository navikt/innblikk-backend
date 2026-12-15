# Database schema

Generated from Flyway migrations up to V1.16.0. Do not edit; run `./gradlew updateSchemaSnapshot`.

```mermaid
erDiagram
    canvas_locks {
        integer frame_graph_id PK
        bigint dashboard_id PK
        varchar_255 owner_id
        varchar_255 owner_label
        timestamptz expires_at
    }
    canvas_ws_tickets {
        uuid id PK
        varchar_255 user_id
        varchar_255 user_name
        timestamptz created_at
        timestamptz expires_at
    }
    changes {
        bigint id PK
        varchar_32 entity_type
        bigint entity_id
        varchar_32 change_type
        timestamp updated_at
        varchar_255 changed_by_email
        varchar_255 changed_by_name
        varchar_32 changed_by_nav_ident
    }
    cohort_nodes {
        bigint id PK
        bigint cohort_id FK
        bigint parent_id FK
        varchar_32 node_type
        integer ordering
        varchar_8 combinator
        boolean negated
        varchar_32 occurrence_operator
        integer occurrence_count
        varchar_255 field
        varchar_255 param_key
        varchar_32 condition_type
        text value
        bigint referenced_cohort_id
        varchar_32 sequence_relation
        integer sequence_window_value
        varchar_16 sequence_window_unit
        varchar_16 sequence_role
        timestamp updated_at
    }
    cohorts {
        bigint id PK
        uuid website_id
        varchar_255 name
        text description
        timestamp deleted_at
        timestamp updated_at
    }
    dashboards {
        bigint id PK
        bigint project_id FK, UK
        varchar_255 name UK
        text description
        timestamp updated_at
    }
    graph_categories {
        bigint id PK
        bigint dashboard_id FK, UK
        varchar_255 name UK
        integer ordering
        timestamp updated_at
    }
    graphs {
        bigint id PK
        varchar_255 name UK
        varchar_32 graph_type
        timestamp updated_at
        integer width
        integer ordering
        bigint category_id FK, UK
        text description
    }
    projects {
        bigint id PK
        varchar_255 name UK
        text description
        timestamp updated_at
    }
    queries {
        bigint id PK
        bigint graph_id FK, UK
        varchar_255 name UK
        text sql_text
        timestamp updated_at
        integer ordering
        bigint version
    }
    sidegroups {
        bigint id PK
        varchar_255 name UK
        varchar_255 description
        uuid website_id
        text_array include
        text_array exclude
        text_array exact
        text_array start_with
        text_array end_with
        timestamp updated_at
    }
    user_setting_values {
        bigint id PK
        varchar_32 nav_ident FK, UK
        varchar_100 setting_key UK
        text value
        timestamptz created_at
        timestamptz updated_at
    }
    user_settings {
        varchar_32 nav_ident PK
        timestamptz created_at
        timestamptz updated_at
    }
    cohort_nodes |o--o{ cohort_nodes : "parent_id"
    cohorts ||--o{ cohort_nodes : "cohort_id"
    dashboards ||--o{ graph_categories : "dashboard_id"
    graph_categories ||--o{ graphs : "category_id"
    graphs ||--o{ queries : "graph_id"
    projects ||--o{ dashboards : "project_id"
    user_settings ||--o{ user_setting_values : "nav_ident"
```

## canvas_locks

| Column | Type | Nullable | Default |
|---|---|---|---|
| `frame_graph_id` | `integer` | no |  |
| `dashboard_id` | `bigint` | no |  |
| `owner_id` | `character varying(255)` | no |  |
| `owner_label` | `character varying(255)` | no | `'En kollega'::character varying` |
| `expires_at` | `timestamp with time zone` | no |  |

**Constraints**

- `canvas_locks_pkey`: `PRIMARY KEY (frame_graph_id, dashboard_id)`

**Indexes**

- `canvas_locks_pkey`: `CREATE UNIQUE INDEX canvas_locks_pkey ON public.canvas_locks USING btree (frame_graph_id, dashboard_id)`
- `idx_canvas_locks_expires`: `CREATE INDEX idx_canvas_locks_expires ON public.canvas_locks USING btree (expires_at)`

## canvas_ws_tickets

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `uuid` | no |  |
| `user_id` | `character varying(255)` | no |  |
| `user_name` | `character varying(255)` | no |  |
| `created_at` | `timestamp with time zone` | no | `now()` |
| `expires_at` | `timestamp with time zone` | no |  |

**Constraints**

- `canvas_ws_tickets_pkey`: `PRIMARY KEY (id)`

**Indexes**

- `canvas_ws_tickets_pkey`: `CREATE UNIQUE INDEX canvas_ws_tickets_pkey ON public.canvas_ws_tickets USING btree (id)`
- `idx_canvas_ws_tickets_expires`: `CREATE INDEX idx_canvas_ws_tickets_expires ON public.canvas_ws_tickets USING btree (expires_at)`

## changes

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `bigint` | no | `nextval('changes_id_seq'::regclass)` |
| `entity_type` | `character varying(32)` | no |  |
| `entity_id` | `bigint` | no |  |
| `change_type` | `character varying(32)` | no |  |
| `updated_at` | `timestamp without time zone` | no | `CURRENT_TIMESTAMP` |
| `changed_by_email` | `character varying(255)` | no | `''::character varying` |
| `changed_by_name` | `character varying(255)` | no | `''::character varying` |
| `changed_by_nav_ident` | `character varying(32)` | no | `''::character varying` |

**Constraints**

- `changes_pkey`: `PRIMARY KEY (id)`

**Indexes**

- `changes_pkey`: `CREATE UNIQUE INDEX changes_pkey ON public.changes USING btree (id)`
- `idx_changes_entity`: `CREATE INDEX idx_changes_entity ON public.changes USING btree (entity_type, entity_id)`
- `idx_changes_updated_at`: `CREATE INDEX idx_changes_updated_at ON public.changes USING btree (updated_at DESC)`

## cohort_nodes

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `bigint` | no | `nextval('cohort_nodes_id_seq'::regclass)` |
| `cohort_id` | `bigint` | no |  |
| `parent_id` | `bigint` | yes |  |
| `node_type` | `character varying(32)` | no |  |
| `ordering` | `integer` | no | `0` |
| `combinator` | `character varying(8)` | yes |  |
| `negated` | `boolean` | no | `false` |
| `occurrence_operator` | `character varying(32)` | yes |  |
| `occurrence_count` | `integer` | yes |  |
| `field` | `character varying(255)` | yes |  |
| `param_key` | `character varying(255)` | yes |  |
| `condition_type` | `character varying(32)` | yes |  |
| `value` | `text` | yes |  |
| `referenced_cohort_id` | `bigint` | yes |  |
| `sequence_relation` | `character varying(32)` | yes |  |
| `sequence_window_value` | `integer` | yes |  |
| `sequence_window_unit` | `character varying(16)` | yes |  |
| `sequence_role` | `character varying(16)` | yes |  |
| `updated_at` | `timestamp without time zone` | no | `CURRENT_TIMESTAMP` |

**Constraints**

- `cohort_nodes_pkey`: `PRIMARY KEY (id)`
- `fk_cohort_nodes_cohort`: `FOREIGN KEY (cohort_id) REFERENCES cohorts(id) ON DELETE CASCADE`
- `fk_cohort_nodes_parent`: `FOREIGN KEY (parent_id) REFERENCES cohort_nodes(id) ON DELETE CASCADE`

**Indexes**

- `cohort_nodes_pkey`: `CREATE UNIQUE INDEX cohort_nodes_pkey ON public.cohort_nodes USING btree (id)`
- `idx_cohort_nodes_cohort_id`: `CREATE INDEX idx_cohort_nodes_cohort_id ON public.cohort_nodes USING btree (cohort_id)`
- `idx_cohort_nodes_parent_id`: `CREATE INDEX idx_cohort_nodes_parent_id ON public.cohort_nodes USING btree (parent_id)`

## cohorts

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `bigint` | no | `nextval('cohorts_id_seq'::regclass)` |
| `website_id` | `uuid` | no |  |
| `name` | `character varying(255)` | no |  |
| `description` | `text` | yes |  |
| `deleted_at` | `timestamp without time zone` | yes |  |
| `updated_at` | `timestamp without time zone` | no | `CURRENT_TIMESTAMP` |

**Constraints**

- `cohorts_pkey`: `PRIMARY KEY (id)`

**Indexes**

- `cohorts_pkey`: `CREATE UNIQUE INDEX cohorts_pkey ON public.cohorts USING btree (id)`

## dashboards

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `bigint` | no | `nextval('dashboards_id_seq'::regclass)` |
| `project_id` | `bigint` | no |  |
| `name` | `character varying(255)` | no |  |
| `description` | `text` | yes |  |
| `updated_at` | `timestamp without time zone` | no | `CURRENT_TIMESTAMP` |

**Constraints**

- `dashboards_pkey`: `PRIMARY KEY (id)`
- `uq_dashboards_project_name`: `UNIQUE (project_id, name)`
- `fk_dashboards_project`: `FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE`

**Indexes**

- `dashboards_pkey`: `CREATE UNIQUE INDEX dashboards_pkey ON public.dashboards USING btree (id)`
- `idx_dashboards_project_id`: `CREATE INDEX idx_dashboards_project_id ON public.dashboards USING btree (project_id)`
- `uq_dashboards_project_name`: `CREATE UNIQUE INDEX uq_dashboards_project_name ON public.dashboards USING btree (project_id, name)`

## graph_categories

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `bigint` | no | `nextval('graph_categories_id_seq'::regclass)` |
| `dashboard_id` | `bigint` | no |  |
| `name` | `character varying(255)` | no |  |
| `ordering` | `integer` | no | `0` |
| `updated_at` | `timestamp without time zone` | no | `CURRENT_TIMESTAMP` |

**Constraints**

- `graph_categories_pkey`: `PRIMARY KEY (id)`
- `uq_graph_categories_dashboard_name`: `UNIQUE (dashboard_id, name)`
- `fk_graph_categories_dashboard`: `FOREIGN KEY (dashboard_id) REFERENCES dashboards(id) ON DELETE CASCADE`

**Indexes**

- `graph_categories_pkey`: `CREATE UNIQUE INDEX graph_categories_pkey ON public.graph_categories USING btree (id)`
- `idx_graph_categories_dashboard_id`: `CREATE INDEX idx_graph_categories_dashboard_id ON public.graph_categories USING btree (dashboard_id)`
- `uq_graph_categories_dashboard_name`: `CREATE UNIQUE INDEX uq_graph_categories_dashboard_name ON public.graph_categories USING btree (dashboard_id, name)`

## graphs

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `bigint` | no | `nextval('graphs_id_seq'::regclass)` |
| `name` | `character varying(255)` | no |  |
| `graph_type` | `character varying(32)` | yes |  |
| `updated_at` | `timestamp without time zone` | no | `CURRENT_TIMESTAMP` |
| `width` | `integer` | no | `50` |
| `ordering` | `integer` | no | `0` |
| `category_id` | `bigint` | no |  |
| `description` | `text` | yes |  |

**Constraints**

- `graphs_pkey`: `PRIMARY KEY (id)`
- `uq_graphs_category_name`: `UNIQUE (category_id, name)`
- `fk_graphs_category`: `FOREIGN KEY (category_id) REFERENCES graph_categories(id) ON DELETE CASCADE`
- `chk_graphs_graph_type`: `CHECK (((graph_type IS NULL) OR ((graph_type)::text = ANY ((ARRAY['LINE'::character varying, 'BAR'::character varying, 'PIE'::character varying, 'TABLE'::character varying, 'TEXT'::character varying])::text[]))))`
- `chk_graphs_width`: `CHECK (((width >= 0) AND (width <= 100)))`

**Indexes**

- `graphs_pkey`: `CREATE UNIQUE INDEX graphs_pkey ON public.graphs USING btree (id)`
- `idx_graphs_category_id`: `CREATE INDEX idx_graphs_category_id ON public.graphs USING btree (category_id)`
- `uq_graphs_category_name`: `CREATE UNIQUE INDEX uq_graphs_category_name ON public.graphs USING btree (category_id, name)`

## projects

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `bigint` | no | `nextval('projects_id_seq'::regclass)` |
| `name` | `character varying(255)` | no |  |
| `description` | `text` | yes |  |
| `updated_at` | `timestamp without time zone` | no | `CURRENT_TIMESTAMP` |

**Constraints**

- `projects_pkey`: `PRIMARY KEY (id)`
- `uq_projects_name`: `UNIQUE (name)`

**Indexes**

- `projects_pkey`: `CREATE UNIQUE INDEX projects_pkey ON public.projects USING btree (id)`
- `uq_projects_name`: `CREATE UNIQUE INDEX uq_projects_name ON public.projects USING btree (name)`

## queries

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `bigint` | no | `nextval('queries_id_seq'::regclass)` |
| `graph_id` | `bigint` | no |  |
| `name` | `character varying(255)` | no |  |
| `sql_text` | `text` | no |  |
| `updated_at` | `timestamp without time zone` | no | `CURRENT_TIMESTAMP` |
| `ordering` | `integer` | no | `0` |
| `version` | `bigint` | no | `0` |

**Constraints**

- `queries_pkey`: `PRIMARY KEY (id)`
- `uq_queries_graph_name`: `UNIQUE (graph_id, name)`
- `fk_queries_graph`: `FOREIGN KEY (graph_id) REFERENCES graphs(id) ON DELETE CASCADE`

**Indexes**

- `idx_queries_graph_id`: `CREATE INDEX idx_queries_graph_id ON public.queries USING btree (graph_id)`
- `queries_pkey`: `CREATE UNIQUE INDEX queries_pkey ON public.queries USING btree (id)`
- `uq_queries_graph_name`: `CREATE UNIQUE INDEX uq_queries_graph_name ON public.queries USING btree (graph_id, name)`

## sidegroups

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `bigint` | no | `nextval('sidegroups_id_seq'::regclass)` |
| `name` | `character varying(255)` | no |  |
| `description` | `character varying(255)` | yes |  |
| `website_id` | `uuid` | no |  |
| `include` | `text[]` | no | `'{}'::text[]` |
| `exclude` | `text[]` | no | `'{}'::text[]` |
| `exact` | `text[]` | no | `'{}'::text[]` |
| `start_with` | `text[]` | no | `'{}'::text[]` |
| `end_with` | `text[]` | no | `'{}'::text[]` |
| `updated_at` | `timestamp without time zone` | no | `CURRENT_TIMESTAMP` |

**Constraints**

- `sidegroups_pkey`: `PRIMARY KEY (id)`
- `uq_sidegroups_name`: `UNIQUE (name)`

**Indexes**

- `sidegroups_pkey`: `CREATE UNIQUE INDEX sidegroups_pkey ON public.sidegroups USING btree (id)`
- `uq_sidegroups_name`: `CREATE UNIQUE INDEX uq_sidegroups_name ON public.sidegroups USING btree (name)`

## user_setting_values

| Column | Type | Nullable | Default |
|---|---|---|---|
| `id` | `bigint` | no | `nextval('user_setting_values_id_seq'::regclass)` |
| `nav_ident` | `character varying(32)` | no |  |
| `setting_key` | `character varying(100)` | no |  |
| `value` | `text` | no |  |
| `created_at` | `timestamp with time zone` | no | `now()` |
| `updated_at` | `timestamp with time zone` | no | `now()` |

**Constraints**

- `user_setting_values_pkey`: `PRIMARY KEY (id)`
- `user_setting_values_nav_ident_setting_key_key`: `UNIQUE (nav_ident, setting_key)`
- `user_setting_values_nav_ident_fkey`: `FOREIGN KEY (nav_ident) REFERENCES user_settings(nav_ident)`

**Indexes**

- `user_setting_values_nav_ident_setting_key_key`: `CREATE UNIQUE INDEX user_setting_values_nav_ident_setting_key_key ON public.user_setting_values USING btree (nav_ident, setting_key)`
- `user_setting_values_pkey`: `CREATE UNIQUE INDEX user_setting_values_pkey ON public.user_setting_values USING btree (id)`

## user_settings

| Column | Type | Nullable | Default |
|---|---|---|---|
| `nav_ident` | `character varying(32)` | no |  |
| `created_at` | `timestamp with time zone` | no | `now()` |
| `updated_at` | `timestamp with time zone` | no | `now()` |

**Constraints**

- `user_settings_pkey`: `PRIMARY KEY (nav_ident)`

**Indexes**

- `user_settings_pkey`: `CREATE UNIQUE INDEX user_settings_pkey ON public.user_settings USING btree (nav_ident)`
