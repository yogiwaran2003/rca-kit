---
name: sanitize-logs
description: Redacts personal data and secrets from logs, stack traces and ticket text with a deterministic script. Use before reading any production log, customer ticket or bug report, including when asked to investigate or debug a production issue.
---
# Sanitize logs

## Rules
1. Do not open, cat, grep or search a raw log or ticket before redacting it. Work from file paths.
2. Redact all files for one incident in ONE command, so placeholders match across them.
3. Read only the redacted copies.
4. If you still see personal data or a secret, stop. Say which file, line and kind of data, without repeating the value.
5. If raw data was pasted into the chat, say so and ask for it as a file next time.

## Run
    java <this-skill-dir>/scripts/Redact.java [--names names.txt] [--out DIR] FILE...

It prints the redacted file paths and a count per type. It never prints original values.
`--names` takes one name per line, for names that appear only in free text. The user writes this file; do not read it.

See `references/patterns.md` for what is and is not redacted.
