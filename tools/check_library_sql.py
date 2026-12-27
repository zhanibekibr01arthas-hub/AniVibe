"""SQL сұраныстарын уақытша SQLite дерекқорында тексереміз. Kotlin, Room және Android бөлек тексеріледі."""
import json
import re
import sqlite3
import unittest
from pathlib import Path

app = Path(__file__).resolve().parents[1] / "app"
source = (app / "src/main/java/kz/anivibe/Database.kt").read_text(encoding="utf-8")
schemas = app / "schemas/kz.anivibe.LibraryDb"


def schema(version):
    return json.loads((schemas / f"{version}.json").read_text(encoding="utf-8"))["database"]["entities"]


# Сұраныстарды тікелей кодтағы @Query белгісінен аламыз.
queries = re.findall(r'@Query\(("{3}|")(.*?)\1\)\s+[^\n]*?fun (\w+)\(', source, re.S)
sql = {name: query for _, query, name in queries}


def create_table(conn, table):
    for entry in [table, *table["indices"]]:
        conn.execute(entry["createSql"].replace("${TABLE_NAME}", table["tableName"]))


def test_db(version=2):
    conn = sqlite3.connect(":memory:")
    conn.execute("PRAGMA foreign_keys = ON")
    for table in schema(version):
        create_table(conn, table)
    return conn


def put(conn, key, progress, state=0, favorite=0):
    # Бұл сынақта жазуды SQL арқылы орындаймыз. @Upsert әдісін Android құрылғысында тексереміз.
    kind, number = key.split("-")
    conn.execute("""INSERT INTO Saved
        (`key`, progress, state, favorite, updated, id, type, name, original,
         poster, score, year, genres, total, maker, status, volumes)
        VALUES (?, ?, ?, ?, 100, ?, ?, 'Сынақ', '', '', 0.0, '', '', 12, '', '', 0)
        ON CONFLICT(`key`) DO UPDATE SET progress=excluded.progress,
        state=excluded.state, favorite=excluded.favorite""",
        (key, progress, state, favorite, int(number), kind))


def event(conn, key, before, after):
    conn.execute("""INSERT INTO ProgressHistory (titleKey,fromProgress,toProgress,recordedAt)
                    VALUES (?,?,?,100)""", (key, before, after))


class Checks(unittest.TestCase):
    def setUp(self):
        self.db = test_db()
        self.addCleanup(self.db.close)

    def pages(self, times):
        self.db.executemany("INSERT OR REPLACE INTO Shelf VALUES (?, '[]', ?)",
                            [(str(i), t) for i, t in enumerate(times, 1)])
        self.db.execute(sql["trim"])
        return {int(key) for key, in self.db.execute("SELECT `key` FROM Shelf")}

    def test_cache_80(self):
        """Кэште 80 бет болса, барлығы сақталады."""
        self.assertEqual(self.pages(range(80)), set(range(1, 81)))

    def test_cache_boundary_tie(self):
        """Уақыты бірдей екі беттің кейін жазылғаны қалады."""
        self.assertEqual(self.pages([0, 0] + list(range(1, 80))), set(range(2, 82)))

    def test_cache_all_tied(self):
        """Барлық беттің уақыты бірдей болса, соңғы 80 бет қалады."""
        self.assertEqual(self.pages([10] * 81), set(range(2, 82)))

    def test_cache_time_beats_insert_order(self):
        """Уақыттары әртүрлі болса, уақыты жаңарақ беттер қалады."""
        self.assertEqual(self.pages(range(100, 0, -1)), set(range(1, 81)))

    def test_cache_replace_and_read(self):
        """Бет жаңарғаннан кейін оның соңғы мазмұны оқылады."""
        self.pages([0] * 80)
        self.db.execute("INSERT OR REPLACE INTO Shelf VALUES ('1', '[7]', 0)")
        self.db.execute("INSERT INTO Shelf VALUES ('81', '[]', 0)")
        self.db.execute(sql["trim"])
        self.assertEqual(self.db.execute(sql["cached"], {"id": "1"}).fetchone(), ("1", "[7]", 0))
        self.assertIsNone(self.db.execute(sql["cached"], {"id": "2"}).fetchone())

    def test_empty_collection(self):
        """Жинақ бос болса, артық дерек шықпайды."""
        for name in ("observe", "statistics"):
            self.assertEqual(self.db.execute(sql[name]).fetchall(), [])
        self.assertIsNone(self.db.execute(sql["read"], {"id": "anime-7"}).fetchone())

    def test_counts_per_type_without_double_counting(self):
        """Аниме мен манга бөлек саналады, бір шығарма екі рет есептелмейді."""
        put(self.db, "anime-7", 3)
        event(self.db, "anime-7", 0, 3)
        put(self.db, "anime-7", 4, favorite=1)
        event(self.db, "anime-7", 3, 4)
        put(self.db, "anime-8", 0, state=2)
        put(self.db, "manga-7", 12, state=1)
        self.assertEqual(self.db.execute(sql["statistics"]).fetchall(), [
            ("anime", 2, 1, 0, 1, 1, 4), ("manga", 1, 0, 1, 0, 0, 12)])

    def test_history_join_order_and_limit(self):
        """Тарихта атау, өзгерістердің реті және жазба саны дұрыс көрсетіледі."""
        put(self.db, "anime-7", 3)
        for before, after in [(0, 3), (3, 4), (4, 3)]:
            event(self.db, "anime-7", before, after)
        self.assertEqual(self.db.execute(sql["history"], {"limit": 2}).fetchall(), [
            (3, "anime-7", "Сынақ", "anime", 4, 3, 100), (2, "anime-7", "Сынақ", "anime", 3, 4, 100)])

    def test_cascade_only_for_removed_title(self):
        """Тек өшірілген шығарманың тарихы жойылады."""
        for key in ("anime-7", "manga-7"):
            put(self.db, key, 3)
            event(self.db, key, 0, 3)
        self.pages(range(100))
        self.db.execute("DELETE FROM Saved WHERE `key`='anime-7'")
        self.assertEqual(self.db.execute("SELECT titleKey FROM ProgressHistory").fetchall(), [("manga-7",)])

    def test_foreign_key_rollback(self):
        """Сыртқы кілт қате болса, транзакциядағы өзгерістер кері қайтарылады."""
        put(self.db, "anime-7", 3)
        self.db.commit()
        with self.assertRaises(sqlite3.IntegrityError), self.db:
            put(self.db, "anime-7", 4)
            event(self.db, "missing", 3, 4)
        self.assertEqual(self.db.execute(sql["previousProgress"], {"id": "anime-7"}).fetchone(), (3,))

    def test_legacy_v1_without_shelf_is_repaired_without_data_loss(self):
        """Shelf жоқ ерте 1-нұсқада жинақ пен прогресс сақталады."""
        old = sqlite3.connect(":memory:")
        self.addCleanup(old.close)
        old.execute("PRAGMA foreign_keys = ON")
        create_table(old, next(t for t in schema(1) if t["tableName"] == "Saved"))
        put(old, "anime-7", 3, favorite=1)
        create_table(old, next(t for t in schema(2) if t["tableName"] == "ProgressHistory"))
        repair = re.search(r'db\.execSQL\("""(\s*CREATE TABLE IF NOT EXISTS `Shelf`.*?)"""\.trimIndent\(\)\)', source, re.S)
        self.assertIsNotNone(repair, "Legacy Shelf SQL must be present in Kotlin")
        old.execute(repair.group(1))
        expected = test_db(2)
        self.addCleanup(expected.close)
        self.assertEqual(old.execute("PRAGMA table_info(Shelf)").fetchall(),
                         expected.execute("PRAGMA table_info(Shelf)").fetchall())
        self.assertEqual(old.execute(sql["statistics"]).fetchall(), [("anime", 1, 1, 0, 1, 0, 3)])
        self.assertFalse(old.execute(sql["history"], {"limit": 50}).fetchall())
        old.execute("INSERT INTO Shelf VALUES ('top','[]',1)")
        old.execute(repair.group(1))  # Қайталап шақырса да, бар кэш өшпейді.
        self.assertEqual(old.execute(sql["cached"], {"id": "top"}).fetchone(), ("top", "[]", 1))
        self.assertEqual(old.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_schema_delta_keeps_v1_rows(self):
        """Тарих кестесі қосылғанда бұрынғы жинақ пен кэш сақталады."""
        self.assertEqual(schema(1), schema(2)[:2])
        old = test_db(1)
        self.addCleanup(old.close)
        put(old, "anime-7", 3, favorite=1)
        old.execute("INSERT INTO Shelf VALUES ('top','[]',1)")
        create_table(old, schema(2)[2])
        self.assertEqual(old.execute(sql["statistics"]).fetchall(), [("anime", 1, 1, 0, 1, 0, 3)])
        self.assertEqual(old.execute(sql["cached"], {"id": "top"}).fetchone(), ("top", "[]", 1))
        self.assertFalse(old.execute(sql["history"], {"limit": 50}).fetchall())
        self.assertEqual(old.execute("PRAGMA foreign_key_check").fetchall(), [])


if __name__ == "__main__":
    print("SQLite", sqlite3.sqlite_version, "· Тексерілетін DAO сұраныстары —", sorted(sql), flush=True)
    unittest.main(verbosity=2)
