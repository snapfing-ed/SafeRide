# Admin Dashboard — Week 17-18 Status

(.venv) eddy@SNAPFING:~/projects/saferide/backend$ PGPASSWORD='1702' psql -h localhost -U snapfing -d saferide_db -c "\dt"
                 List of relations
 Schema |         Name          | Type  |  Owner   
--------+-----------------------+-------+----------
 public | documents             | table | snapfing
 public | fare_tiers            | table | snapfing
 public | flyway_schema_history | table | snapfing
 public | incident_reports      | table | snapfing
 public | location_history      | table | snapfing
 public | ratings               | table | snapfing
 public | rider_profiles        | table | snapfing
 public | rides                 | table | snapfing
 public | users                 | table | snapfing
 public | vehicles              | table | snapfing
(10 rows)

(.venv) eddy@SNAPFING:~/projects/saferide/backend$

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

## Week 18 Day 3-4 — Rider Management (COMPLETE)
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
- [x] BACKEND ADDITION: GET /api/v1/admin/riders/{id}/rides added to
      AdminController (reuses RideService.getHistory() with the target
      rider's ID instead of admin's own -- no new service logic needed).
      Curl-verified 200 with correct ApiResponse<Page<RideResponse>> shape.
- [x] FIXED: Ride History tab showed "No rides yet" for every rider,
      including riders with confirmed ride data. Root cause: AdminController's
      GET /riders/{id}/rides passed the RiderProfile ID (from the URL path
      variable) straight into RideService.getHistory(), which matches
      against r.rider.id -- the User entity's ID, not RiderProfile's. These
      are two different UUIDs, so the query silently matched nothing for
      every rider, not just Eddie. Fix: added
      AdminService.resolveUserIdForRiderProfile(UUID) (resolves via
      riderProfileRepository.findById(id).getUser().getId(), same lookup
      pattern already proven in getRiderDetail()), and AdminController now
      calls this before rideService.getHistory(). Curl- and
      browser-verified against Eddie Kasongo: 17 real rides now render
      correctly in the drawer (COMPLETED/CANCELLED mix, correct fares,
      addresses, timestamps).
- [x] Vehicle info and profile photo avatar now shown (see Post-Week-18
      Feature Additions below) -- supersedes the earlier "deliberately
      deferred, no backend fields exist" note; vehicle/ package turned out
      to be functional, just not wired into the admin response yet.

## Week 18 Day 5 — Ride Monitoring (COMPLETE)
- [x] BACKEND: GET /api/v1/admin/rides/active added (unscoped, all
      active-status rides platform-wide) via
      RideRepository.findAllActiveRides() + RideService.getAllActiveRides().
      Curl-verified 200 with empty array before real ride data existed,
      then again with a real in-flight ride once one was created.
- [x] FRONTEND: ActiveRidesPage.tsx -- Leaflet + OpenStreetMap (no API key
      needed, avoids exposing the server-side Google Places key in a public
      bundle) map + side list, polls /admin/rides/active every 30s as a
      fallback, plus a live STOMP subscription per active ride's
      /topic/rides/{id}/status topic for real-time status updates without
      a full refetch.
- [x] Emergency alert system: EmergencyAlertsPlaceholder.tsx -- visual-only
      placeholder card (red banner, "Not yet available"), same treatment as
      Analytics/Reports/Incident Management nav items, since incident/
      package is unbuilt on the backend.
- [x] END-TO-END LIVE TEST (this session): full manual flow via curl --
      rider (Eddie) logs in and goes online, customer (Snap Fing) requests
      a ride via POST /rides/request, rider accepts via POST
      /rides/{id}/accept. Confirmed live in the admin browser: Ride
      Monitoring showed "1 Active", correct map pin placed on Cairo Road,
      popup showing rider/customer names and pickup address matching the
      curl payload exactly. Ride was then started and completed via curl;
      both rides now show COMPLETED in Ride History, confirming the full
      request -> accept -> start -> complete lifecycle works end-to-end
      against real data, not just empty-state.
- [ ] STOMP topics remain per-ride only (/topic/rides/{rideId}/status) --
      no platform-wide broadcast channel exists. Frontend compensates by
      opening one subscription per currently-active ride ID, unsubscribing
      as rides leave the active set. Flagging as a scale consideration for
      higher ride volume, not a current blocker.
- [ ] NOT YET CONFIRMED: whether the map pin updates/disappears live via
      STOMP when a ride's status changes (e.g. on complete), vs. only
      updating on the next 30s poll. The lifecycle test above was run via
      curl without confirming the Ride Monitoring page was open in-browser
      at the exact moment of completion. Worth a deliberate live-observation
      re-test if this matters for the demo.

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
- [ ] OPEN, NEWLY FLAGGED: Documents tab thumbnails/previews now load
      correctly (per the fix above), but clicking into a document to open
      a full-size/expanded view does not work. Unclear yet whether this is
      the same root cause resurfacing (e.g. the full-view component
      building its own URL differently than the thumbnail component) or a
      genuinely separate bug (missing lightbox/modal wiring, wrong click
      handler, etc.). NOT YET DIAGNOSED -- needs DevTools Network tab
      inspection of the specific request fired on click, plus the actual
      component code for whatever renders the expanded view.
- [x] CONFIRMED WORKING: Ride History tab -- see full root-cause writeup
      under Week 18 Day 3-4 above (profile ID vs user ID mismatch, now
      fixed in both AdminService and AdminController).
- [ ] OPEN: GET /api/v1/admin/rides/active returned a 401 during one
      browser session after being open a while -- suspected access-token
      expiry (15 min TTL) not being caught by the refresh interceptor for
      this specific polling call. Not yet reproduced/confirmed as a real
      bug vs. a one-off. Revisit if it recurs.

## Post-Week-18 Feature Additions (this session)
- [x] Backend: AdminRiderDetailResponse extended with vehicleMake/Model/
      Year/Color/PlateNumber/PhotoUrl. AdminService.getRiderDetail() looks
      up via VehicleRepository.findByRiderProfileId(), preferring an active
      vehicle, falling back to any vehicle if none are marked active, null
      if the rider has none on file. Curl-verified against Eddie Kasongo's
      real Toyota Camry (Silver, ABC 1234, 2022). Browser-confirmed
      rendering correctly in the drawer.
- [x] Frontend: RiderProfileTab.tsx now shows a "Vehicle Details" card
      beneath Personal Information, matching the mobile app's own profile
      screen layout. Empty state ("No vehicle on file") shown when a rider
      has none. Browser-confirmed.
- [x] Frontend: RiderDetailDrawer.tsx header now shows the rider's
      PROFILE_PHOTO document as a circular avatar (fetched as an
      authenticated blob, same pattern as AuthenticatedImage), falling back
      to a generic user icon if no profile photo document exists.
      Browser-confirmed.
- [x] FIXED: RiderRideHistoryTab.tsx had corrupted emoji characters (pickup/
      dropoff pin icons, en-dash) from an earlier PowerShell Set-Content
      write without -Encoding UTF8. Replaced with AntD icon components
      (EnvironmentOutlined/FlagOutlined) instead of raw emoji to avoid
      recurrence of this encoding class of bug.
## Week 18 Day 5 — Ride Monitoring: CLOSED (with documented gaps)
- [x] Active rides list -- live, sidebar list showing ID/rider/customer/
      pickup for every currently-active ride platform-wide.
- [x] Map view with all active rides -- Leaflet + OpenStreetMap (no API key
      needed), pin per active ride at pickup coordinates, popup with ride
      summary.
- [x] Real-time updates (WebSocket) -- stompClient.ts subscribes to
      /topic/rides/{id}/status per active ride; live-tested end-to-end with
      a real ride (request -> targeted-accept -> in-progress -> complete),
      confirmed status updates and pin/list removal happen without a
      manual page refresh.
- [~] Ride details panel -- PARTIAL. Current implementation shows ride ID,
      rider, customer, and pickup address in the sidebar list item + map
      marker popup. No dedicated expanded detail view (fare, distance,
      timestamps, dropoff, customer phone) exists yet, unlike
      RiderDetailDrawer's depth for riders. Documented as a fast-follow,
      not blocking Day 5 closure.
- [ ] View route history -- NOT BUILT. This is distinct from a rider's
      Ride History tab (which lists past rides) -- this item is about
      rendering the actual GPS path/polyline a specific ride took, sourced
      from location_history. No backend query or frontend polyline
      rendering exists yet. Documented as a fast-follow.
- [x] Emergency alert system -- scoped to a visual placeholder only
      (EmergencyAlertsPlaceholder.tsx), consistent with how Analytics/
      Reports/Incident Management are handled elsewhere in the nav. No
      backend support exists (incident/ package unbuilt) and building a
      real system was out of scope for this pass.

## Fast-follow backlog (from Week 18)
- Ride details expanded panel (fare/distance/timestamps/dropoff/phone)
- Route history polyline rendering (needs a new backend endpoint querying
  location_history by rideId, plus a Leaflet Polyline layer on
  ActiveRidesMap or a dedicated completed-ride detail view)
- Investigate why broadcast-based ride requests (notifyNearbyRiders) didn't
  reach a genuinely-online rider during testing, while targeted requests
  (notifyTargetedRider, via explicit riderId) worked correctly. Possibly a
  proximity/radius or online-status-detection issue worth a dedicated
  debugging session.
