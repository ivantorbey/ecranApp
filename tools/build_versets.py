#!/usr/bin/env python3
"""
Builds app/src/main/assets/versets.json: short, self-contained verses of Psalms and Proverbs
from the Louis Segond 1910 translation (public domain).

Source: getBible API v2, translation "ls1910" (https://getbible.net):
  https://api.getbible.net/v2/ls1910/19.json  (Psaumes)
  https://api.getbible.net/v2/ls1910/20.json  (Proverbes)

Usage: python3 tools/build_versets.py 19.json 20.json > app/src/main/assets/versets.json
"""
import json
import re
import sys

MAX_LENGTH = 160
BOOKS = {19: "Ps", 20: "Pr"}

# Psalm titles ("Au chef des chantres. Psaume de David.") are not verses to display.
TITLE_MARKERS = (
    "au chef des chantres", "psaume de", "psaume d’", "cantique des degrés", "cantique de",
    "maskil", "miktam", "prière de", "prière d’", "louange de", "hymne", "complainte",
)
# Verses that only make sense with the previous one.
DEPENDENT_STARTS = (
    "et ", "car ", "mais ", "pour que", "afin", "lorsque", "quand ", "comme ", "parce", "puisque",
    "alors", "c’est pourquoi", "ainsi ", "aussi ", "ou ", "ni ", "là ", "il ", "ils ", "elle ", "elles ",
    "lui ", "eux ", "leur ", "leurs ", "son ", "sa ", "ses ", "ce ", "cet ", "cette ", "ces ",
    "de peur", "jusqu", "tandis", "pendant", "après", "avant que", "si ", "s’il", "à l’occasion", "à cause",
)
# A family screen in the morning: leave out the harshest verses (adjust freely).
HARSH_WORDS = (
    "méchant", "ennemi", "adversaire", "mort", "sang", "fureur", "colère", "abomination",
    "écras", "détrui", "extermin", "périr", "périss", "massacr", "tuer", "tue ", "glaive", "épée",
    "sépulcre", "séjour des morts", "chacals", "prostituée", "adultère", "vengeance", "venge",
    "ivrogne", "insensé", "stupide", "paresseux", "fouet", "verge", "frappe", "brise", "dents",
)
# "Pause" renders the Hebrew "Sélah"; it is dropped from the text.
PAUSE = re.compile(r"\s*Pause\.\s*$")
SPACES = re.compile(r"\s+")


def clean(text: str) -> str:
    text = PAUSE.sub("", text.strip())
    text = re.sub(r" +([,.])", r"\1", text)  # "poids , deux" -> "poids, deux"
    # Keep French typographic spaces (U+00A0, U+202F) but collapse ordinary whitespace runs.
    return SPACES.sub(lambda m: m.group(0) if m.group(0) in (" ", " ") else " ", text).strip()


SHORT_TITLE = re.compile(
    r"^(de david|de salomon|d’asaph|des fils de koré|psaume|cantique|prière|louange|hymne|complainte|"
    r"maskil|miktam|pour l’|pour la|au chef des chantres|sur |selon |lorsqu|quand |à l’occasion|chantée|au sujet de|du serviteur|pour souvenir|chant d|avec instruments|pour chanter|cantique d)",
    re.IGNORECASE,
)


def strip_psalm_title(text: str) -> str:
    """'De David. Psaume. L’Éternel est mon berger…' -> 'L’Éternel est mon berger…'."""
    sentences = re.split(r"(?<=\.)\s+", text)
    stripped = False
    while len(sentences) > 1 and (SHORT_TITLE.match(sentences[0]) or any(m in sentences[0].lower() for m in TITLE_MARKERS)):
        sentences.pop(0)
        stripped = True
    if len(sentences) == 1 and SHORT_TITLE.match(sentences[0]) and sentences[0].endswith("."):
        return ""  # the whole verse is a title
    return " ".join(sentences) if stripped or sentences else text


def keep(text: str, chapter: int, verse: int, book: int) -> bool:
    if not text or len(text) > MAX_LENGTH:
        return False
    if not (text[0].isupper() or text[0] == "«"):
        return False  # continuation of the previous verse
    if text.rstrip("»   ")[-1] not in ".!?":
        return False  # sentence continues in the next verse
    lower = text.lower()
    if any(m in lower for m in TITLE_MARKERS) or "proverbes de salomon" in lower or "fin des prières" in lower or (book == 19 and verse <= 2 and SHORT_TITLE.match(text)):
        return False
    if lower.startswith(DEPENDENT_STARTS):
        return False
    if lower.startswith(("qui ", "que ", "dont ")) and not text.rstrip("\u202f\u00a0 ").endswith("?"):
        # Relative clause continuing the previous verse, except wishes like "Que le nom… soit célébré !"
        if lower.startswith(("qui ", "dont ")) or not text.rstrip().endswith("!"):
            return False
    if any(w in lower for w in HARSH_WORDS):
        return False
    return True


def main(paths):
    verses = []
    for path in paths:
        with open(path, encoding="utf-8") as f:
            book = json.load(f)
        abbr = BOOKS[book["nr"]]
        for chapter in book["chapters"]:
            for v in chapter["verses"]:
                text = clean(v["text"])
                if book["nr"] == 19 and v["verse"] <= 2:
                    text = strip_psalm_title(text)
                if keep(text, v["chapter"], v["verse"], book["nr"]):
                    verses.append({"r": f"{abbr} {v['chapter']}.{v['verse']}", "t": text})
    json.dump(verses, sys.stdout, ensure_ascii=False, separators=(",", ":"))
    print(f"{len(verses)} verses", file=sys.stderr)


if __name__ == "__main__":
    main(sys.argv[1:])
