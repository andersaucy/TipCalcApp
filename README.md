# TipCalcApp
Playing around with Android studio to create a tip calculator.
For when tip is difficult to calculate.

TipCalcApp is a small Android app for splitting a restaurant bill when everyone
did not order the same amount. Enter the check's pre-tax subtotal, tax, party
size, and a 15%, 18%, or 20% tip. The app calculates each diner's equal share of
the tax and tip. On the next screen, add one diner's menu items to that shared
charge to calculate what that person owes.

## How the split works

The tip is calculated from the pre-tax subtotal, which avoids tipping on tax.
Tax and tip are then divided evenly across the party:

```text
shared charge per person = (tax + subtotal × tip percentage) ÷ people
individual total = that diner's items + shared charge per person
```

This works well for a group that wants to pay for its own food while sharing tax
and gratuity evenly. It does not yet support proportional tax/tip allocation,
custom tip percentages, discounts, service charges, or assigning shared dishes.

## Reliability improvements

- Uses decimal arithmetic and rounds currency to cents.
- Rejects zero diners, negative amounts, and malformed input instead of crashing.
- Defaults to the common 18% option and includes 15% and 20% choices.
- Formats money using the device's locale.
- Includes unit tests for bill math and edge cases.

## Project status

Version 2 modernizes the original Android learning project with AndroidX,
Material 3 components, a DayNight money-inspired theme, Java 17, Gradle 9.4.1,
and Android Gradle Plugin 9.2. It targets Android API 36 while supporting
devices back to Android 6.0 (API 23). A future improvement could replace the
four item fields with a dynamic list and support proportional tax allocation.

## Experimental receipt OCR

The `agent/receipt-ocr-splitting` branch adds an on-device receipt workflow.
Photos are optional: subtotal, tax, number of people, and tip can always be
entered manually for an equal split. When OCR finds items, review and edit them,
then assign each unit to a diner or share it equally. Item assignments determine
each diner's proportion while the reviewed subtotal and tax fields remain
authoritative. OCR results are intentionally never treated as final because
folds, blur, unusual fonts, discounts, and handwritten changes can all affect
recognition.

The branch uses ML Kit's unbundled Latin text model to keep the APK small. Google
Play Services prepares the model and the app automatically retries while that
happens. The first scan therefore needs a network connection, while subsequent
OCR runs on-device. Selecting a photo uses the system picker, and taking one
delegates to the system camera app, so the app requests neither broad
photo-library access nor direct camera permission.
