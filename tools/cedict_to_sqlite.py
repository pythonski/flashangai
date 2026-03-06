#!/usr/bin/env python3
"""Convert CC-CEDICT text file to a SQLite database for the Flashcards app.

Usage:
    python3 cedict_to_sqlite.py [input_file] [output_file]

If no input file is given, downloads CC-CEDICT from MDBG.
Output defaults to ../app/src/main/assets/dictionary.db
"""

import gzip
import io
import os
import re
import sqlite3
import sys
import urllib.request

CEDICT_URL = "https://www.mdbg.net/chinese/export/cedict/cedict_1_0_ts_utf-8_mdbg.txt.gz"
ENTRY_RE = re.compile(r"^(\S+)\s+(\S+)\s+\[([^\]]+)\]\s+/(.+)/$")

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
DEFAULT_OUTPUT = os.path.join(SCRIPT_DIR, "..", "app", "src", "main", "assets", "dictionary.db")


def download_cedict():
    """Download and decompress CC-CEDICT."""
    print(f"Downloading CC-CEDICT from {CEDICT_URL} ...")
    response = urllib.request.urlopen(CEDICT_URL)
    compressed = response.read()
    text = gzip.decompress(compressed).decode("utf-8")
    print(f"Downloaded {len(text)} characters.")
    return text


def parse_cedict(text):
    """Parse CC-CEDICT text into a list of (traditional, simplified, pinyin, english) tuples."""
    entries = []
    for line in text.splitlines():
        if line.startswith("#") or not line.strip():
            continue
        m = ENTRY_RE.match(line)
        if m:
            traditional = m.group(1)
            simplified = m.group(2)
            pinyin = m.group(3)
            english = m.group(4)
            entries.append((traditional, simplified, pinyin, english))
    return entries


def create_database(entries, output_path):
    """Create SQLite database matching Room entity schema."""
    os.makedirs(os.path.dirname(output_path), exist_ok=True)

    if os.path.exists(output_path):
        os.remove(output_path)

    conn = sqlite3.connect(output_path)
    c = conn.cursor()

    # Table must match Room entity: DictionaryEntry
    c.execute("""
        CREATE TABLE IF NOT EXISTS dictionary (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            traditional TEXT NOT NULL,
            simplified TEXT NOT NULL,
            pinyin TEXT NOT NULL,
            english TEXT NOT NULL
        )
    """)

    c.execute("CREATE INDEX IF NOT EXISTS index_dictionary_traditional ON dictionary(traditional)")
    c.execute("CREATE INDEX IF NOT EXISTS index_dictionary_simplified ON dictionary(simplified)")

    c.executemany(
        "INSERT INTO dictionary (traditional, simplified, pinyin, english) VALUES (?, ?, ?, ?)",
        entries,
    )

    conn.commit()
    count = c.execute("SELECT COUNT(*) FROM dictionary").fetchone()[0]
    print(f"Inserted {count} entries into {output_path}")

    conn.close()


def main():
    input_file = sys.argv[1] if len(sys.argv) > 1 else None
    output_file = sys.argv[2] if len(sys.argv) > 2 else DEFAULT_OUTPUT

    if input_file:
        with open(input_file, "r", encoding="utf-8") as f:
            text = f.read()
    else:
        text = download_cedict()

    entries = parse_cedict(text)
    print(f"Parsed {len(entries)} entries.")

    create_database(entries, output_file)
    print("Done.")


if __name__ == "__main__":
    main()
