# ExpenseWise

## Problem

Tracking spending by hand is tedious, so people stop doing it. Banks already
send an SMS for every card purchase, but those messages sit unread in the inbox
and never add up to a picture of where the money went.

## Success Criteria

- A card purchase SMS from QNB, QIB, CBQ or Doha Bank becomes an expense with
  amount, currency, merchant and category, with no manual entry.
- <TODO: how accurate extraction must be, and how that is measured>
- A user can see spending by category and merchant for a month, and compare it
  with a budget they set.
- A user is reminded before a recurring payment is due.
- <TODO: anything else that has to be true to call this done>

## Non-Goals

- Bank API connections. No open banking or bank logins; SMS is the only
  automatic source.
- Income and balances. The app tracks spending only, not deposits, salary,
  refunds or account balances.

## Constraints

- Native Android: Kotlin, Jetpack Compose, Hilt, Room. Minimum SDK 24.
- Expenses, budgets and chat history are stored on the device in Room.
- Extraction uses Gemini through Firebase AI, so it needs a network connection.
  The app limits itself to 15 requests per minute to fit the API quota.
- Bank SMS text may be sent to a cloud model only after card and account numbers
  are masked.
- Reading transactions depends on the `READ_SMS` and `RECEIVE_SMS` permissions.
- Released through GitHub Releases and Google Play.
