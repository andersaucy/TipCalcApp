# TipCalcApp
Playing around with Android studio to create a tip calculator.
For when tip is difficult to calculate.

TipCalcApp is a small Android app for splitting a restaurant bill when everyone
did not order the same amount. Enter the check's pre-tax subtotal, tax, party
size, and a 15%, 18%, or 20% tip. The first result is an immediate equal-split
starting point for Person A, B, C, and so on. Open **Adjust orders** to replace
those defaults with each diner’s actual pre-tax order subtotal. The app then
allocates tax and tip proportionally and shows each person's orders, tax, tip,
and final amount.

The project demonstrates a modern Android build, a compact responsive
interface, testable domain logic, defensive input handling, and currency-safe
allocation.

## Portfolio highlights

- Compact receipt-ledger interface with light and dark money themes.
- Immediate Person A–L results instead of a single ambiguous bill total.
- Editable equal-split baseline that becomes proportional when actual orders
  are entered.
- Transparent per-person orders, tax, tip, and final-total breakdowns.
- `BigDecimal` calculations and fair largest-remainder penny allocation.
- Android API 36 target, API 23 minimum, Java 17, AndroidX, and Material 3.
- JVM coverage for proportional math, rounding, validation, and receipt parsing.

## How the split works

The tip is calculated from the pre-tax subtotal, which avoids tipping on tax.
Tax and tip follow each diner’s proportion of the pre-tax subtotal:

```text
person ratio = that person's order subtotal ÷ receipt subtotal
person tax = receipt tax × person ratio
person tip = receipt subtotal × tip percentage × person ratio
person total = person's orders + person tax + person tip
```

Shared dishes should be divided among the diners who ate them before entering
their order subtotals. The entered person subtotals must reconcile to the receipt
subtotal so the final shares reconcile to the bill.

The minimum bill details are the pre-tax subtotal, tax, tip percentage, and
number of diners. A fair itemized split additionally needs each person's pre-tax
items, including their fraction of shared dishes. Printed tips and final totals
are not used as inputs because the selected tip is calculated inside the app.

## Reliability improvements

- Uses decimal arithmetic and largest-remainder allocation so all pennies
  reconcile without always charging the last diner.
- Rejects zero diners, negative amounts, and malformed input instead of crashing.
- Defaults to the common 18% option and includes 15% and 20% choices.
- Formats money using the device's locale.
- Includes unit tests for bill math and edge cases.

## Project status

Version 2 uses AndroidX, Material 3 components, a DayNight money-inspired
theme, Java 17, Gradle 9.4.1, and Android Gradle Plugin 9.2. It targets Android
API 36 while supporting devices back to Android 6.0 (API 23). The proportional
split dynamically creates one order-subtotal field for every diner.

## Experimental receipt OCR and roadmap

The `agent/receipt-ocr-splitting` branch adds an on-device receipt workflow.
Photos are optional: subtotal, tax, number of people, and tip can always be
entered manually, followed by each person’s pre-tax order subtotal. When OCR finds items, review and edit them,
then assign each unit to a diner or share it equally. Item assignments determine
each diner's proportion while the reviewed subtotal and tax fields remain
authoritative. OCR results are intentionally never treated as final because
folds, blur, unusual fonts, discounts, and handwritten changes can all affect
recognition.

OCR is intentionally not presented as production-ready in this checkpoint.
The branch includes upload/camera experiments, an on-device ML Kit recognizer,
and parser fixtures, but real receipts still vary too much in folds, lighting,
fonts, discounts, service charges, and layout. Manual bill details remain the
reliable primary workflow.

Future work includes image cropping and perspective correction, confidence-aware
field review, editable item detection, service-charge and discount modeling,
shared-item selection across multiple diners, and broader device testing.
Selecting a photo uses the system picker, and taking one delegates to the system
camera app, so the experiment requests neither broad photo-library access nor
direct camera permission.

## App updates

The compact update control checks this repository's latest stable GitHub
Release. When a release tag contains a higher Android version code, the app can
download its APK into app-private storage, verify GitHub's SHA-256 asset digest,
and open Android's standard update confirmation. It does not request general
file access and cannot install silently.

Release APKs must always use the same private signing key. The tag-driven GitHub
Actions workflow builds and publishes signed releases after the repository's
signing secrets are configured. See [docs/RELEASING.md](docs/RELEASING.md) for
the one-time signing setup and release steps.
