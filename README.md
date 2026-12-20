# BloodLink

BloodLink is a browser-based React and TypeScript demo for coordinating fictional blood donation offers, requests and appointments. All participants and facilities are simulated. For an actual medical need, contact a healthcare facility directly.

## Run locally

Use Node.js 22.12 or newer.

```sh
npm install
npm run dev
```

Open the local URL printed by Vite. The login form starts with the donor credentials filled in. You can also register a fictional profile or use the four quick-login buttons.

| Role | Demo email | Password |
| --- | --- | --- |
| Donor | donor@bloodlink.demo | Donor@123 |
| Recipient | recipient@bloodlink.demo | Recipient@123 |
| Hospital | hospital@bloodlink.demo | Hospital@123 |
| Administrator | admin@bloodlink.demo | Admin@123 |

## Try a donation

1. Sign in as the donor and publish a donation offer.
2. Switch to Recipient in the sidebar, open Find donors, and request the offer.
3. Switch back to Donor, open Donation offers, and accept the request.
4. Open Appointments, pick a facility, date and time, and confirm the booking. Use Evergreen Medical Centre in Bengaluru to try the default hospital account.
5. Switch to Hospital and confirm the simulated donation under Appointments. The participants can now see it in Donation history and download the certificate.

Recipients can also create a blood request first. A donor with the requested group can respond in Blood requests. The recipient accepts the response in Donation offers. Use Settings → Explore a participant’s view to try an individual seeded participant. Hospitals only manage appointments for the facility selected in their profile.

## Workspace

- Find donors lists published, available offers with search and blood group and city filters.
- Blood requests supports responding, filtering, saving and copying a link to an individual request.
- Blood banks lists fictional facilities and their simulated inventory.
- Appointments supports scheduling, rescheduling, cancellation, hospital confirmation and PDF receipts.
- Messages supports participant conversations, simulated replies, blocking and reporting.
- Notifications supports unread filtering, marking updates as read and deletion.
- Analytics displays community totals and historical trends with CSV export. Administrators can review conversation reports.
- Settings includes profile editing, themes, demo participant selection, simulation controls and local data export and reset.

## Architecture and limitations

Vite serves the frontend. Zustand persists the demo dataset to localStorage. The services under `src/services` apply the workflow rules and simulated latency. Data stays in the same browser and origin. Demo credentials and role switching are intended for exploration. Use fictional information only.

## Checks and deployment

```sh
npm test
npm run test:e2e
npm run build
npm run preview
```

The browser tests use local Google Chrome with isolated profiles and a separate Vite server. Deploy the contents of `dist/` on a static host with SPA fallback to `index.html` for client routes.
