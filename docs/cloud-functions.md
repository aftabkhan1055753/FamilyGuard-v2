# Feature 33: Daily activity report

This runs server-side, not inside either app, so it keeps working even if
a phone is off overnight.

A Cloud Function (Firebase free "Spark" plan does **not** include Cloud
Functions on the newer pay-as-you-go requirement - this one piece needs the
Blaze plan, which still has a generous free quota but does ask for a card
on file) scheduled to run once daily:

1. Reads each device's `usageReports/{today}` document
2. Formats a short summary (top 3 apps by time, total screen time, any
   alerts from today)
3. Sends it to the parent via Firebase Cloud Messaging (push notification)

If you want to stay 100% card-free, skip the Cloud Function and instead
have the **parent app itself** query `usageReports` once a day in the
background via WorkManager and build the same summary locally — slightly
less reliable (needs the parent's phone to wake up) but needs no billing
account at all.
