# UX review: Nielsen's 10 usability heuristics

Reviewed on the main screens (customer home, deals, product page, cart, checkout, order; seller dashboard, product, listing/discount, pickups; admin dashboard, seller review, moderation, demo clock) at 360 px width with a headless-Chrome mobile emulation script, plus keyboard-only checks in the markup.

| # | Heuristic | How the app meets it | Fixed during the review |
|---|-----------|----------------------|-------------------------|
| 1 | Visibility of system status | Live countdown chips (green, then orange under 24 h, red under 6 h) on every deal and batch; hold timer on held orders that disables "Confirm" at zero; status badges on orders, listings and sellers; unread badge on the bell; demo-clock banner whenever time is shifted; skeleton cards while a filter search loads; submit buttons show a loading state. | Countdowns use the server's (demo) time, not the phone's clock, so they agree with what the server enforces. |
| 2 | Match with the real world | Taka sign and whole-taka prices, Bangladesh time (Asia/Dhaka), zones named like real pickup points (campus gate, market, neighbourhood), Bangla translation for navigation and the full customer flow, "Cash on Pickup" wording. | Mobile numbers accept `+880`, spaces and dashes and are normalised. |
| 3 | User control and freedom | Free cancellation until the pickup window starts; remove/update cart lines; seller can pause, resume or remove a listing and reject a discount suggestion; demo clock "back to real time"; breadcrumbs on deep pages; "Do this later" on OTP. | Rejecting a suggestion now hides it until the next ladder step instead of nagging on every visit. |
| 4 | Consistency and standards | One design system (tokens, buttons, cards, badges, tables, empty states) and one layout tag for every page; the same deal card everywhere; status badges reuse one colour mapping. | Status badge compared values across different enums; fixed to compare by name. |
| 5 | Error prevention | Server-side validation with inline messages; floor price can never be crossed (server clamps, preview shows it); pickup window must end before expiry; quantity selectors capped at real stock; confirm dialogs on remove, cancel, no-show and clock reset; radius filter disabled until a location is set. | Pickup and batch forms that repeat on one page no longer share field ids or show each other's errors. |
| 6 | Recognition rather than recall | Saved places (Home, University, Office); category chips; current location shown on home and deals; discount form pre-selects the suggestion and shows the resulting price; pickup code shown large on the order page. | |
| 7 | Flexibility and efficiency | One-click "Accept" for discount suggestions on the seller dashboard; pickup-code box on the dashboard and pickups page; sort and filter on deals; low-data mode for slow connections. | |
| 8 | Aesthetic and minimalist design | Customer home is short: location, search, promo, chips, then at most four deals per section with "See all"; one primary action per card and per screen. | Placeholder images were too tall on phones; reduced to a 16:7 strip. The location prompt now stacks its button under the text at 360 px. |
| 9 | Help users recover from errors | Friendly 403/404/500 pages with a way home; flash messages say what happened and what to do ("Your reservation expired ... Please reserve again"); login lockout says how many minutes to wait. | |
| 10 | Help and documentation | "How it works" box at checkout, hints under tricky fields (food type, minimum price, pickup window), explanation of what the demo clock does, savings tracker explains what it counts. | |

## Accessibility checks

- Semantic landmarks (`nav`, `main`, `footer`), one `h1` per page, skip link, `lang` attribute switches to `bn`.
- Every input has a label; errors are linked with `aria-describedby` and `aria-invalid`.
- Visible focus ring (`:focus-visible`), tap targets of at least 44 px, `prefers-reduced-motion` respected.
- Colour tokens chosen for WCAG AA contrast (primary green 6.0:1, accent orange 5.4:1 on white); urgency is never shown by colour alone (the chip also has text).
- Tables have hidden captions; icon-only buttons have visually hidden text.

## Bugs found by the 360 px pass

| Problem | Cause | Fix |
|---------|-------|-----|
| Data tables widened the page to 450-700 px | Absolutely positioned `visually-hidden` labels escaped the scroll container | `.table-responsive { position: relative; }` |
| Missing spaces ("BatchB-1102", "expires22 Nov") | `trim-directive-whitespaces` removed whitespace between tags | Option removed from `web.xml` |
| Browsers kept old CSS after a deploy | Static asset URLs never changed | `?v=` cache-busting token generated at startup |
