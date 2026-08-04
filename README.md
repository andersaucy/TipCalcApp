# TipCalcApp
Playing around with Android studio to create a tip calculator.
For when tip is difficult to calculate.

TipCalcApp is a small Android app for splitting a restaurant bill when everyone
did not order the same amount. Enter the check's pre-tax subtotal, tax, party
size, and a 15%, 18%, or 20% tip. On the next screen, enter each diner’s pre-tax
order subtotal. The app allocates tax and tip proportionally and shows what
everyone owes.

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
devices back to Android 6.0 (API 23). The proportional split dynamically creates
one order-subtotal field for every diner.

## Experimental receipt OCR

The `agent/receipt-ocr-splitting` branch adds an on-device receipt workflow.
Photos are optional: subtotal, tax, number of people, and tip can always be
entered manually, followed by each person’s pre-tax order subtotal. When OCR finds items, review and edit them,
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
