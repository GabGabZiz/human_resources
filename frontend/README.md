This is a [Next.js](https://nextjs.org) project bootstrapped with [`create-next-app`](https://nextjs.org/docs/app/api-reference/cli/create-next-app).

## Backend connection

The Next.js API routes act as a bridge to the Spring Boot backend. Configure the
server-side URL in `.env.local`:

```env
BACKEND_API_URL=http://localhost:8080
```

Start PostgreSQL and Spring Boot before running the frontend. The candidate list
at `/home/candidates` now reads data from `GET /api/candidates` in Spring Boot.
The candidate profile at `/home/candidates/{id}` consumes
`GET /api/candidates/{id}` together with the structured sections of the latest
resume version. Its completion indicator is calculated from persisted personal
data, resume metadata, education, languages, experience, complementary records,
and attached documents; it no longer depends on mock education or skills arrays.
Each completion item is also a shortcut to its edit form, profile section, resume
history, or document tab.

Candidate personal data can be edited from the profile. The Next.js bridge
forwards the complete form to `PUT /api/candidates/{id}` and displays validation,
duplicate-document, and not-found errors returned by Spring Boot.

The candidate list also provides a reusable personal-data form for creating
records through `POST /api/candidates`. A successful response is inserted into
the table without reloading the page.

Candidate search and pagination are server-driven. The Next.js route forwards
`q`, `documentType`, `page`, `size`, and `sort` to
`GET /api/candidates/search`; the UI debounces text input and keeps numbering
consistent across pages.

The candidate profile loads the version history from
`GET /api/candidates/{id}/resumes` and creates new resume metadata through
`POST /api/candidates/{id}/resumes`. Spring Boot assigns the version number.

The profile also loads and creates academic grades and language skills for the
latest resume version through `/api/resumes/{id}/academic-grades` and
`/api/resumes/{id}/language-skills`. Creating a new resume switches these
sections to the new empty version instead of mixing records between versions.

Current employment, professional experience, and teaching experience are also
loaded from the latest resume. The profile can create or update the single
current job and add chronological experience records through the corresponding
Spring Boot endpoints. Optional end dates remain empty for ongoing positions.

Academic grades, languages, professional experience, and teaching experience
can be edited or removed from the candidate profile. Deletions require explicit
confirmation and the UI only removes a record after Spring Boot confirms it.

The current job now supports deletion with the same confirmation flow. Courses
taught are loaded from the latest resume and support creation, editing, and
deletion through `/api/resumes/{id}/courses-taught` and `/api/courses-taught/{id}`.

Publications and distinctions are loaded from the latest resume and provide
complete create, edit, and delete flows. Their forms use the publication type,
distinction class, and distinction type catalogs exposed by Spring Boot instead
of accepting raw numeric identifiers.

Professional affiliations and work references also provide complete CRUD flows
for the latest resume version. Affiliation dates are normalized as Java
`LocalDate` values, while reference email addresses use browser and backend
validation before being persisted.

Relative declarations and audit or consulting activities are available on the
latest resume with complete CRUD actions. Optional entry years are converted to
nullable numbers, and audit activities use the backend `audit-types` catalog.

Resume metadata can be edited without changing its assigned version number.
Versions can also be deleted after confirmation; Spring Boot rejects deletion
when related curriculum records still exist, and the profile reloads the prior
version automatically after a successful deletion.

The candidate profile loads its structured resume versions through
`GET /api/candidates/{id}/resumes`. These records contain version, date, place,
and comment; attached files continue to be handled as a separate resource.

Candidates can also be removed from the list after an explicit confirmation.
The bridge forwards `DELETE /api/candidates/{id}` and preserves the row when the
backend rejects the operation because related records exist.

The convocatory screen is connected to the Spring Boot `/api/calls` resource for
listing, creation, full updates, closing, and deletion. The Next.js bridge maps
the frontend `status` field to the backend `state` field and preserves the
publication date when the UI performs a partial close action. Publication and
deadline dates are validated before submission and again by Spring Boot.

## Getting Started

First, run the development server:

```bash
npm run dev
# or
yarn dev
# or
pnpm dev
# or
bun dev
```

Open [http://localhost:3000](http://localhost:3000) with your browser to see the result.

You can start editing the page by modifying `app/page.tsx`. The page auto-updates as you edit the file.

This project uses [`next/font`](https://nextjs.org/docs/app/building-your-application/optimizing/fonts) to automatically optimize and load [Geist](https://vercel.com/font), a new font family for Vercel.

## Learn More

To learn more about Next.js, take a look at the following resources:

- [Next.js Documentation](https://nextjs.org/docs) - learn about Next.js features and API.
- [Learn Next.js](https://nextjs.org/learn) - an interactive Next.js tutorial.

You can check out [the Next.js GitHub repository](https://github.com/vercel/next.js) - your feedback and contributions are welcome!

## Deploy on Vercel

The easiest way to deploy your Next.js app is to use the [Vercel Platform](https://vercel.com/new?utm_medium=default-template&filter=next.js&utm_source=create-next-app&utm_campaign=create-next-app-readme) from the creators of Next.js.

Check out our [Next.js deployment documentation](https://nextjs.org/docs/app/building-your-application/deploying) for more details.
