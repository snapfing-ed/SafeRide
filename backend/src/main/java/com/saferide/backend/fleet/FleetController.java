package com.saferide.backend.fleet;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FleetController {

    private final JdbcClient db;

    public record Invite(String email) {}
    public record NewVehicle(String plateNumber, String make, String model) {}
    public record Assign(UUID riderId) {}
    public record Entry(UUID riderId, String type, BigDecimal amount, String note) {}

    private UUID me(Authentication auth) {
        return db.sql("SELECT id FROM users WHERE email = ? AND active AND NOT suspended")
                .param(auth.getName()).query(UUID.class).optional()
                .orElseThrow(() -> new IllegalArgumentException("Account is not active."));
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }

    private boolean isMember(UUID owner, UUID rider) {
        return db.sql("SELECT COUNT(*) FROM fleet_members WHERE owner_id = ? AND rider_id = ? AND status = 'ACTIVE'")
                .params(owner, rider).query(Integer.class).single() > 0;
    }

    // ── Fleet owner ──────────────────────────────────────────

    @PostMapping("/fleet/riders")
    public void invite(Authentication auth, @RequestBody Invite body) {
        require(body.email() != null, "Rider email is required.");
        try {
            int rows = db.sql("""
                    INSERT INTO fleet_members (owner_id, rider_id)
                    SELECT ?, u.id FROM users u JOIN rider_profiles p ON p.user_id = u.id
                    WHERE u.email = ? AND p.verification_status = 'APPROVED'
                    """).params(me(auth), body.email().toLowerCase().trim()).update();
            require(rows == 1, "No approved rider with that email.");
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("That rider has already been invited.");
        }
    }

    @GetMapping("/fleet/riders")
    public List<Map<String, Object>> riders(Authentication auth) {
        return db.sql("""
                SELECT u.id, u.first_name, u.last_name, m.status
                FROM fleet_members m JOIN users u ON u.id = m.rider_id
                WHERE m.owner_id = ? ORDER BY u.first_name
                """).param(me(auth)).query().listOfRows();
    }

    @DeleteMapping("/fleet/riders/{riderId}")
    @Transactional
    public void remove(Authentication auth, @PathVariable UUID riderId) {
        UUID owner = me(auth);
        db.sql("UPDATE fleet_vehicles SET assigned_rider_id = NULL WHERE owner_id = ? AND assigned_rider_id = ?")
                .params(owner, riderId).update();
        db.sql("DELETE FROM fleet_members WHERE owner_id = ? AND rider_id = ?").params(owner, riderId).update();
    }

    @PostMapping("/fleet/vehicles")
    public void addVehicle(Authentication auth, @RequestBody NewVehicle v) {
        require(v.plateNumber() != null && v.make() != null && v.model() != null,
                "Plate number, make and model are required.");
        try {
            db.sql("INSERT INTO fleet_vehicles (owner_id, plate_number, make, model) VALUES (?, ?, ?, ?)")
                    .params(me(auth), v.plateNumber().toUpperCase().trim(), v.make(), v.model()).update();
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("Could not add vehicle. Check the plate is new and fields are not too long.");
        }
    }

    @GetMapping("/fleet/vehicles")
    public List<Map<String, Object>> vehicles(Authentication auth) {
        return db.sql("SELECT id, plate_number, make, model, assigned_rider_id FROM fleet_vehicles WHERE owner_id = ?")
                .param(me(auth)).query().listOfRows();
    }

    /** Send {"riderId": null} to unassign. */
    @PutMapping("/fleet/vehicles/{vehicleId}/rider")
    public void assign(Authentication auth, @PathVariable UUID vehicleId, @RequestBody Assign body) {
        UUID owner = me(auth);
        require(body.riderId() == null || isMember(owner, body.riderId()), "Rider is not an active member of your fleet.");
        try {
            int rows = db.sql("UPDATE fleet_vehicles SET assigned_rider_id = CAST(? AS uuid) WHERE id = ? AND owner_id = ?")
                    .params(body.riderId() == null ? null : body.riderId().toString(), vehicleId, owner).update();
            require(rows == 1, "Vehicle not found.");
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("That rider already has a vehicle assigned.");
        }
    }

    @PostMapping("/fleet/transactions")
    public void record(Authentication auth, @RequestBody Entry e) {
        UUID owner = me(auth);
        require("REMITTANCE".equals(e.type()) || "EXPENSE".equals(e.type()), "Type must be REMITTANCE or EXPENSE.");
        require(e.amount() != null && e.amount().signum() > 0 && e.amount().scale() <= 2
                && e.amount().compareTo(new BigDecimal("1000000")) <= 0, "Enter a valid amount.");
        require(e.riderId() == null || isMember(owner, e.riderId()), "Rider is not an active member of your fleet.");
        require(e.note() == null || e.note().length() <= 255, "Note is too long.");
        db.sql("""
                INSERT INTO fleet_transactions (owner_id, rider_id, type, amount, note)
                VALUES (?, CAST(? AS uuid), ?, ?, ?)
                """).params(owner, e.riderId() == null ? null : e.riderId().toString(), e.type(), e.amount(), e.note())
                .update();
    }

    @GetMapping("/fleet/transactions")
    public Map<String, Object> ledger(Authentication auth) {
        UUID owner = me(auth);
        Map<String, Object> out = new LinkedHashMap<>(db.sql("""
                SELECT COALESCE(SUM(amount) FILTER (WHERE type = 'REMITTANCE'), 0) AS remittances,
                       COALESCE(SUM(amount) FILTER (WHERE type = 'EXPENSE'), 0) AS expenses
                FROM fleet_transactions WHERE owner_id = ?
                """).param(owner).query().singleRow());
        out.put("entries", db.sql("""
                SELECT rider_id, type, amount, note, created_at FROM fleet_transactions
                WHERE owner_id = ? ORDER BY created_at DESC LIMIT 100
                """).param(owner).query().listOfRows());
        return out;
    }

    // ── Rider side: nobody joins a fleet without accepting ───

    @GetMapping("/rider/fleet")
    public List<Map<String, Object>> myFleet(Authentication auth) {
        return db.sql("""
                SELECT m.id, m.status, u.first_name, u.last_name, u.email
                FROM fleet_members m JOIN users u ON u.id = m.owner_id WHERE m.rider_id = ?
                """).param(me(auth)).query().listOfRows();
    }

    @PostMapping("/rider/fleet/{id}/accept")
    public void accept(Authentication auth, @PathVariable UUID id) {
        try {
            int rows = db.sql("UPDATE fleet_members SET status = 'ACTIVE' WHERE id = ? AND rider_id = ? AND status = 'INVITED'")
                    .params(id, me(auth)).update();
            require(rows == 1, "Invitation not found.");
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("Leave your current fleet first.");
        }
    }

    /** Decline an invitation or leave a fleet. */
    @DeleteMapping("/rider/fleet/{id}")
    @Transactional
    public void leave(Authentication auth, @PathVariable UUID id) {
        UUID rider = me(auth);
        db.sql("""
                UPDATE fleet_vehicles SET assigned_rider_id = NULL WHERE assigned_rider_id = ?
                AND owner_id = (SELECT owner_id FROM fleet_members WHERE id = ? AND rider_id = ?)
                """).params(rider, id, rider).update();
        db.sql("DELETE FROM fleet_members WHERE id = ? AND rider_id = ?").params(id, rider).update();
    }
}
