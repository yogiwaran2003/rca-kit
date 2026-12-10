# What gets redacted

| Placeholder | Matches |
|---|---|
| EMAIL | addresses, including URL-encoded `%40` |
| TOKEN | JWTs, Bearer and Basic credentials |
| SECRET | values after password, secret, api key, token |
| KEY | AWS, GitHub and `sk-` style keys |
| CARD | masked card fragments, Luhn-valid card numbers |
| IP | IPv4 and IPv6 (loopback IPv4 is kept) |
| PHONE | international, keyed (`phone=`), Indian mobile, US formats |
| ACCOUNT | account references such as `account AB-12345` |
| USER | non-email `user=` / `username=` values |
| NAME | `Customer{name=}`, `customerName`, ticket header lines, `--names` |

Kept on purpose: internal numeric ids, ticket ids, timestamps, stack frames, amounts.

## Limits
- A name that appears only in free text is missed unless listed with `--names`.
- First or last names used alone are missed.
- Postal addresses and national ID numbers are not detected.
