package no.nav.reops.schema

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import org.flywaydb.core.Flyway
import org.junit.jupiter.api.Test
import java.io.File
import java.sql.Connection
import kotlin.test.fail

/**
 * Renders the schema produced by running every Flyway migration against a fresh database
 * and compares it with the committed `docs/schema.md`. Regenerate with
 * `./gradlew updateSchemaSnapshot`.
 */
class SchemaSnapshotTest {

    private val snapshotFile = File("docs/schema.md")

    @Test
    fun `docs schema md matches flyway migrations`() {
        val rendered = EmbeddedPostgres.start().use { pg ->
            val flyway = Flyway.configure()
                .dataSource(pg.postgresDatabase)
                .locations("classpath:db/migration")
                .load()
            flyway.migrate()
            val version = flyway.info().current().version.version
            pg.postgresDatabase.connection.use { render(it, version) }
        }

        val update = System.getProperty("updateSchemaSnapshot") == "true" ||
            System.getenv("updateSchemaSnapshot") == "true"

        if (update) {
            snapshotFile.parentFile.mkdirs()
            snapshotFile.writeText(rendered)
            return
        }

        val committed = if (snapshotFile.exists()) snapshotFile.readText().replace("\r\n", "\n") else null
        if (committed != rendered) {
            fail("docs/schema.md is out of date – run ./gradlew updateSchemaSnapshot and commit")
        }
    }

    private data class Column(
        val name: String,
        val type: String,
        val nullable: Boolean,
        val default: String?,
    )

    private data class Constraint(
        val table: String,
        val name: String,
        val kind: Char,
        val definition: String,
        val columns: List<String>,
        val refTable: String?,
    )

    private data class Index(val table: String, val name: String, val definition: String)

    private fun Connection.query(sql: String, mapper: (java.sql.ResultSet) -> Unit) {
        createStatement().use { st -> st.executeQuery(sql).use { rs -> while (rs.next()) mapper(rs) } }
    }

    private fun render(conn: Connection, version: String): String {
        val tables = mutableListOf<String>()
        conn.query(
            """
            SELECT c.relname FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
            WHERE n.nspname = 'public' AND c.relkind IN ('r', 'p') AND c.relname <> 'flyway_schema_history'
            ORDER BY c.relname
            """.trimIndent()
        ) { tables += it.getString(1) }

        val columns = tables.associateWith { mutableListOf<Column>() }
        conn.query(
            """
            SELECT c.relname, a.attname, format_type(a.atttypid, a.atttypmod), a.attnotnull,
                   pg_get_expr(d.adbin, d.adrelid)
            FROM pg_attribute a
            JOIN pg_class c ON c.oid = a.attrelid
            JOIN pg_namespace n ON n.oid = c.relnamespace
            LEFT JOIN pg_attrdef d ON d.adrelid = a.attrelid AND d.adnum = a.attnum
            WHERE n.nspname = 'public' AND a.attnum > 0 AND NOT a.attisdropped
            ORDER BY c.relname, a.attnum
            """.trimIndent()
        ) { rs ->
            columns[rs.getString(1)]?.add(Column(rs.getString(2), rs.getString(3), !rs.getBoolean(4), rs.getString(5)))
        }

        val constraints = mutableListOf<Constraint>()
        conn.query(
            """
            SELECT c.relname, con.conname, con.contype, pg_get_constraintdef(con.oid),
                   ARRAY(SELECT a.attname FROM unnest(con.conkey) WITH ORDINALITY k(num, ord)
                         JOIN pg_attribute a ON a.attrelid = con.conrelid AND a.attnum = k.num
                         ORDER BY k.ord)::text[],
                   rc.relname
            FROM pg_constraint con
            JOIN pg_class c ON c.oid = con.conrelid
            JOIN pg_namespace n ON n.oid = c.relnamespace
            LEFT JOIN pg_class rc ON rc.oid = con.confrelid
            WHERE n.nspname = 'public' AND con.contype IN ('p', 'u', 'f', 'c')
            ORDER BY c.relname, con.conname
            """.trimIndent()
        ) { rs ->
            @Suppress("UNCHECKED_CAST")
            val cols = (rs.getArray(5).array as Array<String>).toList()
            constraints += Constraint(
                rs.getString(1), rs.getString(2), rs.getString(3).single(), rs.getString(4), cols, rs.getString(6)
            )
        }
        val constraintsByTable = constraints.filter { it.table in columns }.groupBy { it.table }

        val indexes = mutableListOf<Index>()
        conn.query(
            "SELECT tablename, indexname, indexdef FROM pg_indexes WHERE schemaname = 'public' ORDER BY tablename, indexname"
        ) { rs -> indexes += Index(rs.getString(1), rs.getString(2), rs.getString(3)) }
        val indexesByTable = indexes.filter { it.table in columns }.groupBy { it.table }

        val enums = sortedMapOf<String, MutableList<String>>()
        conn.query(
            """
            SELECT t.typname, e.enumlabel FROM pg_type t
            JOIN pg_enum e ON e.enumtypid = t.oid
            JOIN pg_namespace n ON n.oid = t.typnamespace
            WHERE n.nspname = 'public'
            ORDER BY t.typname, e.enumsortorder
            """.trimIndent()
        ) { rs -> enums.getOrPut(rs.getString(1)) { mutableListOf() } += rs.getString(2) }

        val sb = StringBuilder()
        fun line(s: String = "") = sb.append(s).append('\n')

        line("# Database schema")
        line()
        line("Generated from Flyway migrations up to V$version. Do not edit; run `./gradlew updateSchemaSnapshot`.")
        line()
        line("```mermaid")
        line("erDiagram")
        for (table in tables) {
            val tc = constraintsByTable[table].orEmpty()
            line("    $table {")
            for (col in columns.getValue(table)) {
                val keys = buildList {
                    if (tc.any { it.kind == 'p' && col.name in it.columns }) add("PK")
                    if (tc.any { it.kind == 'f' && col.name in it.columns }) add("FK")
                    if (tc.any { it.kind == 'u' && col.name in it.columns }) add("UK")
                }
                val keyPart = if (keys.isEmpty()) "" else " " + keys.joinToString(", ")
                line("        ${mermaidType(col.type)} ${col.name}$keyPart")
            }
            line("    }")
        }
        constraints.filter { it.kind == 'f' && it.table in columns && it.refTable != null }
            .sortedWith(compareBy({ it.refTable }, { it.table }, { it.name }))
            .forEach { fk ->
                val optional = fk.columns.any { c -> columns.getValue(fk.table).first { it.name == c }.nullable }
                val left = if (optional) "|o" else "||"
                line("    ${fk.refTable} $left--o{ ${fk.table} : \"${fk.columns.joinToString(", ")}\"")
            }
        line("```")

        if (enums.isNotEmpty()) {
            line()
            line("## Enum types")
            line()
            line("| Type | Values |")
            line("|---|---|")
            enums.forEach { (name, values) -> line("| `$name` | ${values.joinToString(", ") { "`$it`" }} |") }
        }

        for (table in tables) {
            line()
            line("## $table")
            line()
            line("| Column | Type | Nullable | Default |")
            line("|---|---|---|---|")
            for (col in columns.getValue(table)) {
                val default = col.default?.let { "`${cell(it)}`" } ?: ""
                line("| `${col.name}` | `${cell(col.type)}` | ${if (col.nullable) "yes" else "no"} | $default |")
            }
            val tc = constraintsByTable[table].orEmpty()
                .sortedWith(compareBy({ "pufc".indexOf(it.kind) }, { it.name }))
            if (tc.isNotEmpty()) {
                line()
                line("**Constraints**")
                line()
                tc.forEach { line("- `${it.name}`: `${it.definition}`") }
            }
            val ti = indexesByTable[table].orEmpty()
            if (ti.isNotEmpty()) {
                line()
                line("**Indexes**")
                line()
                ti.forEach { line("- `${it.name}`: `${it.definition}`") }
            }
        }
        return sb.toString()
    }

    private fun cell(s: String) = s.replace("|", "\\|").replace("\n", " ")

    private fun mermaidType(type: String): String =
        type.replace("[]", "_array")
            .replace("character varying", "varchar")
            .replace("timestamp without time zone", "timestamp")
            .replace("timestamp with time zone", "timestamptz")
            .replace(Regex("[^A-Za-z0-9_]+"), "_")
            .trim('_')
}
