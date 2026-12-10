# Changelog

<!-- Update using `git-cliff -u -p CHANGELOG.md -t <TAG>` before creating new tag <TAG> with git. -->

## [9.5.0] - 2026-12-10

### 🚀 Features

- *(incidents)* Role FOREMAN may create, publish and delete incidents

## [9.4.4] - 2026-12-02

### 🐛 Bug Fixes

- *(bulletin)* Reset photo ids when creating a bulletin

## [9.4.3] - 2026-11-30

### 🚀 Features

- *(PdfUtil)* Compact layout: first page with an overview of all bulletins, no page break between bulletins

### 🐛 Bug Fixes

- *(caaml/v6)* Tendency progression: order danger ratings by severity, include cross-border bulletins
- *(blog)* Use `date_gmt` for WordPress search results

## [9.4.2] - 2026-11-25

### 🐛 Bug Fixes

- *(blog)* Fix serialization of Blogger posts

## [9.4.1] - 2026-11-24

### 🚀 Features

- *(i18n)* Update translations

## [9.4.0] - 2026-11-23

### ⚠️ Upgrade notes

- Warnings are reported to GitLab Error Tracking via the Sentry SDK; set `SENTRY_DSN` to enable

### 🚀 Features

- Add Slovenian (sl) language
- *(simple-html)* Link enabled languages of the region
- *(logging)* Report warnings to GitLab Error Tracking via Sentry SDK
- *(logging)* Add timezone offset to log timestamps
- *(i18n)* Update translations

### 🐛 Bug Fixes

- *(incidents)* Allow role FOREMAN to save/edit incidents; check the user's region before editing; harden publish permission checks
- *(newsletter)* Append imprint and unsubscribe link to blog newsletter as well
- *(push)* Delete expired subscriptions on 404/410 without warning
- *(telegram)* Mask bot token in logged request URIs
- *(rapidmail)* Retry and check status when retrieving recipient lists

## [9.3.0] - 2026-11-17

### ⚠️ Upgrade notes

- Database migration `009_000900`: new `regions.PDF_COMPACT_LAYOUT` column, enabled for `ES-AR`

### 🚀 Features

- *(PdfUtil)* Compact PDF layout (per region): more compact first page, bulletins flow continuously
- *(PdfUtil)* Smaller, vertically centered footer logo
- *(ES-AR)* Combined Aragón-AEMET logo
- *(publication)* Skip symbolic link creation when the source directory is missing
- *(i18n)* Update translations, including renamed ES-AR micro-region names

### 🐛 Bug Fixes

- *(pdf-preview)* Draft previews no longer touch the real `html`/`latest` directories; only map images are linked
- *(bulletin)* Return 400 for a missing region on `/publication`
- *(avalanche-bulletin-status)* Return 404 for a missing region
- *(ES-AR)* Strip PNG metadata from Aragón logos

## [9.2.1] - 2026-11-10

### 🐛 Bug Fixes

- *(push)* Restrict subscription endpoints to push services
- *(http)* Set a request timeout on outgoing requests (Telegram `sendPhoto` keeps 80s)
- *(bulletins)* Answer 400 for unknown region IDs

## [9.2.0] - 2026-11-10

### ⚠️ Upgrade notes

- mariadb-java-client 4.0.0 defaults to `sslMode=verify-full`: a `JDBC_URL` without `useSSL=false` (or an explicit `sslMode`) now requires a TLS connection with a valid server certificate

### 🚀 Features

- *(bulletin)* Render travel advisory like the website in email, PDF and simple HTML
  (special alert as headline, advisory description as bullet points)
- *(blog)* Add `/blogs/categories` endpoint, cached with ETag / If-None-Match; its IDs are accepted as `searchCategory` by `/blogs/posts`
- *(incidents)* Add `customData` to incidents, attachments, group information and victim information

### Build

- Upgrade mariadb-java-client to 4.0.0 (fixes GHSA-4jq2-8v3c-97w8, GHSA-fhx5-2xqw-2cgm, GHSA-grfq-r75j-rw9x, GHSA-h599-m3w5-9m7x), guava to 33.7.2-jre

## [9.1.0] - 2026-10-28

### ⚠️ Upgrade notes

- Database migrations `009_000500` to `009_000800`: passkeys, `users.LAST_USED_AT`, travel advisory textcat, blog configuration region FK dropped
- New settings `ALBINA_WEBAUTHN_RP_ID`, `ALBINA_WEBAUTHN_RP_NAME`, `ALBINA_WEBAUTHN_ORIGIN` (default to `avalanche.report`); set them on instances served from another domain

### 🚀 Features

- *(authentication)* Add passkey (WebAuthn) login
- *(authentication)* Report password strength on login; expose `passkeyCount` and `lastUsedAt` for users
- *(caaml/v6)* Add tendency progression, also for super regions
- *(email, pdf, simple-html)* Redesign bulletin email, PDF and simple HTML to match the website
  (avalanche problems, danger level headline, highlights, tendency), render travel advisory
- *(MapUtil)* Drop above/below elevation split, use max danger rating
- *(i18n)* Shared CAAML/EAWS translation bundle
- *(blog)* Cache blog posts and support ETag / If-None-Match
- *(blog)* Allow blog configurations for regions not hosted by this instance
- *(openapi)* Report the real server version
- Serve images under `/images/**`

### 🐛 Bug Fixes

- *(bulletin)* Persist travel advisory textcat and notes
- *(caaml/v6)* Allow missing danger ratings (e.g. in tendency progression) without breaking the renderers
- *(caaml/v6)* Set the date of super region reports
- *(AT-07)* Fix swapped region names

### Build

- Upgrade to Micronaut 5.2.1, tools.jackson 3.2.3, mariadb-java-client 3.5.10, tomcat-embed-core 11.0.26

## [9.0.1] - 2026-08-12

### 🚀 Features

- *(bulletins)* Add GET /bulletins/tendency endpoint
- *(blog)* Expose Polylang translations of blog items
- *(weather-stations)* Add endpoint redirecting to the latest GeoJSON
- *(weather-stations)* Document the measured value properties via OpenAPI
- *(static)* Document static files via OpenAPI

### 🐛 Bug Fixes

- *(Incident)* Generate valid OpenAPI schemas for arrays of enums

### Build

- Upgrade to Micronaut 5.1.0
- Upgrade tools.jackson to 3.2.1
- *(application.properties)* Default to the albina database (albina_dev does not exist anymore)

## [9.0.0] - 2026-07-26

### 🚀 Features

- *(publication)* Add CAAML-only publication strategy
- *(publication)* Generate simple HTML in the CAAML-only strategy
- *(Region)* Add enableIncidents field
- *(Region)* Add awsomeURL field and column
- *(Incident)* Save incidents as JSON
- *(Incident)* Save attachments
- *(Incident)* Load attachments (return file content)
- *(Incident)* Delete attachments
- *(Incident)* Publish incident reports
- *(Incident)* Filter incidents by date range
- *(Incident)* Add anonymous endpoint for public reports
- *(Incident)* Cache public report and select season by seasonYear
- *(Incident)* Add endpoint to unpublish a public report
- *(Incident)* Serve public report data on the existing GET endpoints
- *(Incident)* Merge public report list into the GET endpoint
- *(Incident)* Expose public report view (id, publishedAt, publicData)
- *(Incident)* Filter public report fields via @JsonView
- *(Incident)* Add records generated from the JSON schema
- *(Incident)* Add records to public service methods
- *(GenericObservation)* Add OpenAPI @Schema descriptions for fields
- *(GenericObservation)* Create eu.albina.model.GenericObservation
- *(GenericObservation)* Create eu.albina.rest.GenericObservationService
- *(GenericObservation)* Use CREATE TABLE IF NOT EXISTS for GENERIC_OBSERVATIONS
- *(SimpleHtmlUtil)* Add alt text for thumbnail map images
- *(SimpleHtmlUtil)* Use data URLs to reduce dependencies
- *(GeoJsonDataset)* Support LineString, MultiLineString and MultiPolygon geometries
- *(GeoJsonDataset)* Encode line/point geometries and switch map layers to GeoJSON
- *(caaml/v6)* Prefix CAAML OpenAPI schema names with Caaml
- *(caaml/v6)* Annotate enum constants with @JsonProperty for OpenAPI
- *(PdfUtil)* Fall back to remote map URL when local map is missing

### 🚜 Refactor

- [**breaking**] Remove support for CAAML v5
- *(Region)* Remove unused simpleHtmlTemplateName field and column
- *(SimpleHtmlUtil)* Inline template, replace FreeMarker with plain Java, build HTML with PrintWriter.format
- *(SimpleHtmlUtil)* Extract inline CSS into templates/SimpleHtmlUtil.css
- *(SimpleHtmlUtil)* Only support one template
- *(SimpleHtmlUtil)* Only use WebP map (drop JPEG)
- *(SimpleHtmlUtil)* Prefer WebP over SVG (much smaller)
- *(SimpleHtmlUtil)* Add loading=lazy for map
- *(EmailUtil)* Replace FreeMarker template with PrintWriter
- *(EmailUtil)* Extract inline CSS into templates/EmailUtil.css
- *(GeoJsonDataset)* Read eaws-regions from GeoJSON instead of shapefile
- *(MapUtil)* Use avalanche-warning-maps logo
- *(caaml/v6)* Drop @JsonValue toString() overrides
- *(caaml/v6)* Use lowercase enum constants as wire values

### 📚 Documentation

- *(Region)* Add OpenAPI schema descriptions
- *(AvalancheBulletinService)* Annotate CAAML response schema
- *(AvalancheBulletinService)* Use absolute server URLs in OpenAPI
- *(README)* Add sections on functional development, contact and license

### Build

- Run mvn wrapper:wrapper
- Upgrade to Java 25
- Upgrade to Hibernate ORM 7.3.4.Final
- Upgrade to Micronaut 5 and migrate to tools.jackson.dataformat
- *(jackson)* Migrate off Jackson 2 (com.fasterxml) to Jackson 3 (tools.jackson)
- *(jackson)* Upgrade tools.jackson to 3.2.0

## [8.3.3] - 2026-05-21

### 🐛 Bug Fixes

- Add annotation for IO-bound operations, increase read-timeout
- IsUrlAvailable for checking attachmentUrls in social media messages

### 🚀 Features

- Add region config to enable/disable weather maps
- Remove region config to enable/disable weatherbox
- Do not check texts of bulletin if danger rating is no_snow
- Add deployment to www2 in gitlab-ci
- Add none ad danger-rating-modificator
- Check danger-rating-modificator while submit/publish

## [8.3.2] - 2026-04-28

### 🚀 Features

- Store publication checklist in database

### 🐛 Bug Fixes

- Update publication date when republishing

## [8.3.1] - 2026-04-21

### 🐛 Bug Fixes

- Do not trigger updates at 8am for already published bulletins

## [8.3.0] - 2026-04-20

### 🐛 Bug Fixes

- Fix Caaml6: use afternoon only if hasDaytimeDependency
- Add fallback to missing status for AvalancheReport

### 🚀 Features

- Store regionsInProgress while publishing

### ⚙️ Miscellaneous Tasks

- Update guava to 33.6.0

## [8.2.4] - 2026-04-09

### 🐛 Bug Fixes

- Do not remove png maps

## [8.2.3] - 2026-04-09

### 🚜 Refactor

- Remove pdf and png maps

### 🐛 Bug Fixes

- Fix AvalancheBulletinService.getPublishedBulletinsAsPDF

## [8.2.2] - 2026-04-08

### 🚀 Features

- Add Region.enabledEditableFields
- Store images for bulletins
- Added avalanche type to bulletin export in StatisticsController
- Use TravelAdvisoryComment in PDF
- Add /albina_dev/api to OpenAPIDefinition

### 🐛 Bug Fixes

- Fix VR enpoints
- Fix putTexts (jakarta.persistence.EntityExistsException)

### 🚜 Refactor

- Use startDate and endDate instead of year for blogs
- Merge TextcatTextfield into TextPart
- DeleteTempDirectoryOnClose to replace albina.conf.tmpOverride
- Remove unused /publications endpoint
- Remove report in Status object
- Config textfields (free text, textcat) via lists in region object
- Caching Wordpress API
- Caching Blogger API

### ⚙️ Miscellaneous Tasks

- Update micronaut to 4.10.18

## [8.2.1] - 2026-03-10

### 🐛 Bug Fixes

- Fix BulletinStatus ("missing" should turn into "draft")

## [8.2.0] - 2026-03-09

### 🐛 Bug Fixes

- Media file: Do not throw an exception if no mailing list is present for the current language
- Use correct bulletins and images for PDF production

### 🚀 Features

- Add title to danger source variant
- Trigger health check at 7:15 AM and 4:15 PM
- Extend PDF endpoint with ?bulletinId= or ?microRegionId= parameters
- Add updateDate to bulletin
- Move server instance configurations to environment variables

### 🚜 Refactor

- Remove LocalServerInstance
- Remove unused AvalancheReport.user
- Simplify DB schema for texts
- Simplify DB schema by usage of SET instead of separate SQL tables
- Use org.apache.pdfbox to transform PDF to PNG (remove gs)
- Improve loading time of province status
- Simplify publication job
- Remove unused AvalancheProblem.terrainFeature
- Remove unused AvalancheBulletinDaytimeDescription.terrainFeature
- Set AvalancheReport status as @Enumerated(EnumType.STRING)
- Remove LocalServerInstance configuration
- Escape comment and uncertainty strings in the statistics export
- Move tmpOverride to GlobalVariables

### ⚙️ Miscellaneous Tasks

- Update micronaut to 4.10.15

## [8.1.1] - 2026-02-16

### 🐛 Bug Fixes

- Fix PDF creation

## [8.1.0] - 2026-02-02

### 🚀 Features

- Add status check for Telegram, WhatsApp and Email publication
- Retry email publication
- Add configuration parameter to enable LINEA export per province

### 🐛 Bug Fixes

- Fix url endpoint to create PDF
- Update micro region names

### ⚙️ Miscellaneous Tasks

- Do not store super-region reports in database

## [8.0.11] - 2026-01-05

### 🚀 Features

- New StatusService: determine API status for WhatsApp, Telegram, blog

### 🐛 Bug Fixes

- Publication: Republish super regions even if published region is not part of the super region

### ⚙️ Miscellaneous Tasks

- Update micronaut to 4.10.6

## [8.0.10] - 2025-12-10

### 🚀 Features

- matrix-parameter: show parameter in pdf only of avalanche type is slab

## [8.0.9] - 2025-12-05

### 🐛 Bug Fixes

- DangerSourceService: remove @Transactional for all GET endpoints
- AvalancheBulletinService: remove unwanted @Transactional
- DangerSourceService: queryParam is single region

## [8.0.8] - 2025-12-02

### 🐛 Bug Fixes

- TextToSpeech: omit region ID in filename
- Restrict overlay map coloring to publication region
- Filter bulletins for super regions in PublicationJob

## [8.0.7] - 2025-11-28

### 🐛 Bug Fixes

- PublicationJob: filter bulletins for super regions
- Fix typo "UPDATE"
- Fix AvalancheReportController.setAvalancheReportFlag

## [8.0.6] - 2025-11-28
- Fix CaamlTest

## [8.0.5] - 2025-11-18

### 🐛 Bug Fixes

- BlogControllerTest: move regionOverride to BlogController
- BlogJob: move regionOverride to BlogController

## [8.0.4] - 2025-11-18

### 🐛 Bug Fixes

- Return empty list instead of null (blogger)
- Danger sources: ON DELETE CASCADE (allow deleting variants)


## [8.0.3] - 2025-11-17

### 🐛 Bug Fixes

- Fix DangerSourceService.replaceVariants


## [8.0.2] - 2025-11-10

### 🐛 Bug Fixes

- Fix publication: getPublicReport in same thread
- Fix NPE in Region.getLanguageConfiguration
- Fix publication of tech blog

### 🚜 Refactor

- Refactor PublicationJob
- Fix RapidMailController (status scheduled)
- Remove com.google.auth dependency


## [8.0.1] - 2025-11-05

### 🐛 Bug Fixes

- BlogController: Fix updating lastPublishedTimestamp

### 🚜 Refactor

- Implement saveOrUpdate method in eu.albina.controller.CrudRepository

### 📚 Documentation

- Remove liquibase specific readme
- Add documentation for deployment (database)
- Document micronaut deployment


## [8.0.0] - 2025-11-04

### Breaking Changes

- This project is now licensed under the GNU Affero General Public License v3.0

### 🚀 Features

- Integrate Liquibase for database migrations
- Add a weather section to bulletins
- Add a general headline to bulletins
- Enable support for WhatsApp channels
- Introduce updated micro-regions
- Add new regions: ES-AR and AT-02
- Migrate to the Micronaut framework (Tomcat no longer required)
- Extend region configuration (languages, website name)
- Allow database configuration via environment variables
- Implement health checks for Telegram, WhatsApp, and Blog integrations
- Improve and extend danger sources
- Add bulletin text generation from danger sources

### 🚜 Refactor

- Remove WebSocket support
- Use Jackson for JSON serialization and deserialization
- Make map production fully generic
- Improve map generation process

### ⚙️ Miscellaneous Tasks

- Upgrade all dependencies to the latest versions
- Add documentation for deployment and database migration

## [7.1.11] - 2025-04-17

### Bulletins

- Synchronize publication process
- Export draft bulletins with regions on authenticated endpoint

## [7.1.10] - 2025-04-09

### Danger Sources

- Create textcat from danger sources

### Bulletins

- Allow to publish all regions without messages (admin)

## [7.1.9] - 2025-03-18

### Danger Sources

- Add endpoint to export statistics

## [7.1.8] - 2025-03-17

### Bulletins

- Add authenticated endpoint to retrieve non published bulletins in CAAMLv6 format

### 🐛 Bug Fixes

- Set timeout for TTS API calls in addition to connectTimeout
- Do not create a report if no changes happened at 8AM

## [7.1.7] - 2025-03-03

### 🐛 Bug Fixes

- CorsFilter: Allow x-client-version
- Bulletin: Set status from DRAFT to MISSING if no bulletin
- Bulletin: Set status null if status was DRAFT and all bulletins were deleted
- Report: Set report status to missing if all bulletins were deleted

### Danger Sources

- Add average snow height for gliding snow
- Allow partly crusts above/below weak layer
- Extend terrain-types enum
- Extend danger-signs enum
- Extend creation-process enum
- Remove duplicate terrain types

## [7.1.6] - 2025-02-17

### 🐛 Bug Fixes

- Create avalanche reports always at 5pm and 8am regardless of status
- Fix upload of media file

## [7.1.5] - 2025-02-10

### 🚀 Features

- Danger level: add config for elevation dependent danger level (update database: `005_000150_extend_server_instances.sql`)

## [7.1.4] - 2025-01-27

### 🚀 Features

- API: create region bulletin PDF on demand

### ⚙️ Miscellaneous Tasks

- CorsFilter: allow if-none-match
- Update translations

## [7.1.3] - 2025-01-08

### 🐛 Bug Fixes

- Override existing mp3 file

### 📚 Documentation

- Use git-cliff to generate a changelog
- Document and set up workflow for changelog

### ⚙️ Miscellaneous Tasks

- Add region name to email subject
- Update translations

## [7.1.2] - 2024-12-19

### 🐛 Bug Fixes

- Handle super regions only once during publication

### ⚙️ Miscellaneous Tasks

- Update quartz scheduler
- Add HikariCP configuration for connection pooling.

## [7.1.1] - 2024-12-17

### 🐛 Bug Fixes

- Fix issues with publication and bulletin updates involving super regions

## [7.1.0] - 2024-12-17

### 🐛 Bug Fixes

- Synchronize create/delete/update operations

### ⚙️ Miscellaneous Tasks

- Team stress level per region
- Use git-cliff to generate a changelog

## [7.0.6] - 2024-12-09

### 🐛 Bug Fixes

- Fix database tables for DANGER_SIGN/TERRAIN_TYPE of danger sources
- Send notifications (Telegram, etc. ) **after** bulletin is published on website

## [7.0.5] - 2024-12-05

### 🐛 Bug Fixes

- Fix publication date for PDF preview of unpublished bulletins

## [7.0.4] - 2024-12-05 (and [7.0.3] - 2024-12-05)

### 🐛 Bug Fixes

- Fix problems related to HikariPool connections resulting from introduction of tech blog in v7.0.2

## [7.0.2] - 2024-12-02

### 🚀 Features

- Send new tech blogs via email
- Migrate textToSpeech to Google REST API

### ⚙️ Miscellaneous Tasks

- Remove PDF link in email due to dynamic pdf creation

## [7.0.1] - 2024-11-13

### 🐛 Bug Fixes

- Fix PDF preview of bulletins

## [7.0.0] - 2024-11-04

### 🚀 Features

- Enable textToSpeech for ES and CA
- Parallelize publication by region
- Add endpoint to store VR statistics
- Add team stress levels (update database: `005_000100_stress_levels.sql`)
- Create bulletin PDF on demand

<!-- generated by git-cliff -->
