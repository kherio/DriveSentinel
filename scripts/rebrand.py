#!/usr/bin/env python3
"""Replace the visible name "Gearslip" with "DriveSentinel".

Run from the repository root, and again after merging upstream. Only English and translated
strings, and string literals in Kotlin, change. Identifiers, packages, comments, the changelog,
the SDK prompt, and the strings that credit the original project stay as they are.
"""
import pathlib
import re

NAME = re.compile(r"Gearslip(?![A-Za-z0-9_])")
NEW = "DriveSentinel"
MAIN = pathlib.Path("gearslip/src/main")

# These refer to the original project or its author.
KEEP_STRINGS = {"settings_support", "settings_support_footer", "donate_body",
                "works_with_gearslip", "about_translate"}
KEEP_FILES = {"Changelog.kt", "SelfSignedCert.kt"}
LITERAL = re.compile(r'"(?:\\.|[^"\\\n])*"')

def strings(path):
    def swap(m):
        return m[0] if m[1] in KEEP_STRINGS else NAME.sub(NEW, m[0])
    text = path.read_text(encoding="utf-8")
    return re.sub(r'<string name="([^"]+)"[^>]*>.*?</string>', swap, text, flags=re.S)

def kotlin(path):
    out, in_raw = [], False
    for line in path.read_text(encoding="utf-8").split("\n"):
        quotes = line.count('"""')
        skip = (in_raw or quotes or "fork of Gearslip" in line
                or line.lstrip().startswith(("*", "//", "/*")))
        if quotes % 2:
            in_raw = not in_raw
        out.append(line if skip else LITERAL.sub(lambda m: NAME.sub(NEW, m[0]), line))
    return "\n".join(out)

def write(path, text):
    if text != path.read_text(encoding="utf-8"):
        path.write_text(text, encoding="utf-8", newline="")
        print(path)

for f in sorted(MAIN.glob("res/values*/strings.xml")):
    write(f, strings(f))
for f in sorted(MAIN.glob("java/**/*.kt")):
    if f.name not in KEEP_FILES:
        write(f, kotlin(f))
manifest = MAIN / "AndroidManifest.xml"
write(manifest, re.sub(r'android:label="Gearslip', f'android:label="{NEW}', manifest.read_text(encoding="utf-8")))
