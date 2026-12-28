package dev.lsy.vinylscrobbler.data.db

import com.google.gson.JsonParser
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.sql.Connection
import java.sql.DriverManager

/** Runs the migration SQL on a real SQLite, starting from the schema Room exported for version 4. */
class MigrationTest {

    private val connections = mutableListOf<Connection>()

    private fun databaseAt(version: Int): Connection {
        val db = DriverManager.getConnection("jdbc:sqlite::memory:").also { connections += it }
        val schema = File("schemas/dev.lsy.vinylscrobbler.data.db.VinylDatabase/$version.json")
        JsonParser.parseString(schema.readText()).asJsonObject
            .getAsJsonObject("database").getAsJsonArray("entities")
            .map { it.asJsonObject }
            .forEach { entity ->
                val table = entity.get("tableName").asString
                db.run(entity.get("createSql").asString.replace("\${TABLE_NAME}", table))
            }
        return db
    }

    private fun Connection.run(sql: String) = createStatement().use { it.execute(sql) }

    /** name, type, not null and default of every column: what Room compares when it opens the file. */
    private fun Connection.columns(table: String): Set<List<String?>> =
        createStatement().use { statement ->
            val rows = statement.executeQuery("PRAGMA table_info($table)")
            buildSet { while (rows.next()) add(listOf("name", "type", "notnull", "dflt_value").map { rows.getString(it) }) }
        }

    private fun Connection.outdatedByRecord(): Map<Long, Int> =
        createStatement().use { statement ->
            val rows = statement.executeQuery("SELECT recordId, outdated FROM tracks")
            buildMap { while (rows.next()) put(rows.getLong(1), rows.getInt(2)) }
        }

    @After
    fun close() = connections.forEach { it.close() }

    @Test
    fun `4 to 5 yields the columns of the exported schema`() {
        val migrated = databaseAt(4)
        MIGRATION_4_5_SQL.forEach { migrated.run(it) }

        assertEquals(databaseAt(5).columns("tracks"), migrated.columns("tracks"))
    }

    @Test
    fun `4 to 5 marks real tracklists outdated and leaves demo ones`() {
        val db = databaseAt(4)
        // Only the demo collection has generated covers, so coverStyle tells the two apart.
        db.run("INSERT INTO records (id, title, artist, coverStyle) VALUES (100, 'Homework', 'Daft Punk', 0), (1, 'Demo', 'Demo', 3)")
        db.run("INSERT INTO tracks (recordId, sideName, position, title, sortIndex) VALUES (100, 'A', 'A1', 'Daftendirekt', 0), (1, 'A', 'A1', 'So What', 1)")

        MIGRATION_4_5_SQL.forEach { db.run(it) }

        assertEquals(mapOf(100L to 1, 1L to 0), db.outdatedByRecord())
    }
}
