# Admin Dashboard — Week 17-18 Status

## Week 17 — Dashboard Foundation (COMPLETE)
- [x] Vite + React + TypeScript scaffolded, admin-dashboard branch
- [x] AntD + Zustand + React Router + Axios + @stomp/stompjs installed
- [x] apiClient.ts: Axios instance, JWT Bearer + X-Api-Key headers, single-flight
      refresh-token interceptor on 401
- [x] authStore.ts: Zustand + persist, dynamic localStorage/sessionStorage split
      for "remember me" (localStorage if checked, sessionStorage otherwise)
- [x] LoginPage.tsx: role check (rejects non-ADMIN logins client-side even
      though backend already enforces hasRole('ADMIN') on /admin/**)
- [x] ProtectedRoute.tsx + router.tsx: protected layout route wrapping AppShell
- [x] AppShell.tsx: sidebar nav (dark navy, matches mockup), Safety Alert/
      Settings/Support/Logout pinned to sidebar bottom via manual flex wrapper
      (AntD Sider's internal children wrapper doesn't reliably inherit flex
      styles applied directly to <Sider> -- own flex div required)
- [x] Dark/light theme toggle via ConfigProvider algorithm + Zustand persist
- [x] Admin account seeded by promoting a registered user's role to ADMIN
      directly in Postgres (no self-registration path to ADMIN exists --
      RegisterRequest.Role only allows RIDER/CUSTOMER)
- [ ] KNOWN GAP: WSL2 -> Windows networking required VITE_API_BASE_URL to
      point at localhost:8080 directly; confirmed working via curl from
      PowerShell before wiring the frontend.

## Week 18 Day 1-2 — Rider Verification (COMPLETE)
- [x] PendingRidersPage.tsx: table + split-pane RiderDetailPanel (not a
      drawer -- this page keeps both visible side by side)
- [x] AuthenticatedImage.tsx: fetches documents as authenticated blobs via
      apiClient (GET /api/v1/files/**), converts to object URL. A plain
      <img src> cannot send the required Bearer token, so this was
      necessary from day one, not a later fix.
- [x] RejectReasonModal.tsx, RiderStatusBadge.tsx (PENDING/APPROVED/
      REJECTED/SUSPENDED -> gold/green/red/volcano tags)
- [x] Approve/reject wired to POST /api/v1/admin/riders/{id}/approve|reject
- [x] Live-tested: approved a real pending rider (Charles Kunda), confirmed
      list refresh and status transition end-to-end

## Week 18 Day 3-4 — Rider Management (IN PROGRESS)
- [x] RiderManagementPage.tsx: full table (all riders, any status), status
      filter dropdown, client-side search (name/license) over the current
      page -- NOTE: backend has no server-side search param yet, so this
      only filters what's already loaded, not the full dataset
- [x] RiderDetailDrawer.tsx: right-side Drawer (not split-pane, unlike
      Pending Riders) with tabs: Profile / Documents / Ride History
- [x] SuspendReasonModal.tsx: reason dropdown + notes, mirrors
      RejectReasonModal pattern
- [x] Suspend/activate wired to POST /api/v1/admin/riders/{id}/suspend|activate
- [x] Live-tested: suspended Charles Kunda, confirmed table refresh to
      SUSPENDED status
- [ ] BACKEND ADDITION: GET /api/v1/admin/riders/{id}/rides added to
      AdminController (reuses RideService.getHistory() with the target
      rider's ID instead of admin's own -- no new service logic needed).
      Curl-verified 200 with correct ApiResponse<Page<RideResponse>> shape.
- [ ] OPEN BUG: Documents tab shows "Failed to load document" for at least
      one rider (Eddie Kasongo) across all 4 document types. Not yet
      diagnosed -- unclear if backend data issue (documents seeded without
      real files) or frontend path bug in fetchDocumentBlobUrl. Network tab
      inspection pending.
- [ ] Deliberately deferred per "only real backend fields" rule: vehicle
      info, rating, earnings, last-active are NOT shown anywhere in Rider
      Management, since no corresponding backend fields exist yet
      (AdminRiderDetailResponse has no vehicle data; vehicle/ package is
      unbuilt). Mockups included these sections; explicitly scoped out
      until backend catches up.

## Week 18 Day 5 — Ride Monitoring (NOT STARTED)
- [ ] BACKEND GAP IDENTIFIED: RideService.getActiveRides(userId) and
      getHistory(userId,...) are both strictly self-scoped (customer's own
      rides or rider's own rides) -- no admin path exists in either. New
      endpoint needed: GET /api/v1/admin/rides/active (unscoped, all
      active-status rides platform-wide). In progress.
- [ ] STOMP topics are per-ride only (/topic/rides/{rideId}/location) --
      no platform-wide broadcast channel exists. Admin real-time map will
      need to fetch the active-rides list via REST, then open one STOMP
      subscription per active ride ID. Flagging as a scale consideration,
      not a blocker at current ride volume.
- [ ] Emergency alert system: no backend support exists (incident/ package
      unbuilt per backend project notes). Likely scoped to a visual
      placeholder for this pass, same treatment as Analytics/Reports/
      Incident Management nav items.

## Deferred to future updates (not started)
- Analytics, Reports, Incident Management: nav items exist and route to a
  shared ComingSoonPage component; no real implementation yet.

## Post-Week-18 Bugfixes (this session)
- [x] FIXED: Documents tab "Failed to load document" -- root cause was
      fetchDocumentBlobUrl stripping a /api/v1 prefix that was never
      present. Backend's AdminRiderDetailResponse.documents[].fileUrl is a
      BARE relative path (e.g. "licenses/uuid.jpg"), not prefixed with
      /api/v1 or /files/ at all. Fix: build the full path explicitly as
      `/files/${fileUrl}` instead of attempting to strip a prefix.
- [x] CONFIRMED WORKING: Ride History tab was never actually broken -- an
      earlier screenshot showing "No rides yet" for Eddie Kasongo was taken
      before the first real end-to-end ride test ran. Verified via direct
      curl: GET /admin/riders/{id}/rides correctly returns 17 real rides
      (mix of COMPLETED/CANCELLED) once real ride data existed.
- [ ] OPEN: GET /api/v1/admin/rides/active returned a 401 during one
      browser session after being open a while -- suspected access-token
      expiry (15 min TTL) not being caught by the refresh interceptor for
      this specific polling call. Not yet reproduced/confirmed as a real
      bug vs. a one-off. Revisit if it recurs.
- [ ] NEW SCOPE IDENTIFIED (not yet built): Vehicle details ARE populated
      on the backend (confirmed via mobile app screenshot -- Toyota Camry,
      plate ABC 1234) even though AdminRiderDetailResponse does not
      currently expose vehicle fields. Contradicts earlier assumption that
      vehicle/ package was entirely unbuilt -- it is functional, just not
      wired into the admin detail response yet. Needs: extend
      AdminRiderDetailResponse with vehicle fields (same pattern as
      RideResponse.from(ride, vehicle)), surface in RiderProfileTab.tsx.
- [ ] NEW SCOPE IDENTIFIED (not yet built): Profile photo should render as
      the drawer header avatar, not just another entry in the Documents
      grid -- filter documents for documentType === "PROFILE_PHOTO" and
      use it in RiderDetailDrawer's header once fetched as an authenticated
      blob (same AuthenticatedImage pattern).

## Post-Week-18 Feature Additions (this session)
- [x] Backend: AdminRiderDetailResponse extended with vehicleMake/Model/
      Year/Color/PlateNumber/PhotoUrl. AdminService.getRiderDetail() looks
      up via VehicleRepository.findByRiderProfileId(), preferring an active
      vehicle, falling back to any vehicle if none are marked active, null
      if the rider has none on file. Curl-verified against Eddie Kasongo's
      real Toyota Camry (Silver, ABC 1234, 2022).
- [x] Frontend: RiderProfileTab.tsx now shows a "Vehicle Details" card
      beneath Personal Information, matching the mobile app's own profile
      screen layout. Empty state ("No vehicle on file") shown when a rider
      has none.
- [x] Frontend: RiderDetailDrawer.tsx header now shows the rider's
      PROFILE_PHOTO document as a circular avatar (fetched as an
      authenticated blob, same pattern as AuthenticatedImage), falling back
      to a generic user icon if no profile photo document exists.
- [x] FIXED: RiderRideHistoryTab.tsx had corrupted emoji characters (pickup/
      dropoff pin icons, en-dash) from an earlier PowerShell Set-Content
      write without -Encoding UTF8. Replaced with AntD icon components
      (EnvironmentOutlined/FlagOutlined) instead of raw emoji to avoid
      recurrence of this encoding class of bug.
