# Tools & Extra Abilities 01

- Added a Tools & Abilities entry on the main screen.
- Added a local Tools Hub with quick actions for opening HTTP/HTTPS websites, opening the phone dialer with a prefilled number, composing email, sharing user-entered text, and copying text to the clipboard.
- Reuses the project's registered Dial and ShareText AppIntent implementations where applicable.
- Website input is restricted to HTTP/HTTPS URLs with a host. Phone input is limited to common phone-number characters.
- Calls are not placed automatically. Emails and messages are not sent automatically; the user reviews and completes those actions in Android's target app.
- No new permissions, paid APIs, or network services are required by the Tools Hub itself.
