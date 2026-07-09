package com.saferide.backend.admin.service;

/**
 * Centralised notification message templates.
 *
 * All rider-facing email/SMS copy lives here so it's easy to update
 * in one place and eventually move to a proper template engine (Thymeleaf/Freemarker).
 */
public final class NotificationTemplates {

    private NotificationTemplates() {}

    public static String approvalEmail(String firstName) {
        return """
                Hi %s,

                Great news! Your SafeRide rider profile has been approved.

                You can now open the app, go online, and start accepting ride requests.

                Ride safe,
                The SafeRide Team
                """.formatted(firstName);
    }

    public static String rejectionEmail(String firstName, String reason) {
        return """
                Hi %s,

                Thank you for applying to ride with SafeRide.

                Unfortunately, your application could not be approved at this time.

                Reason: %s

                You are welcome to resubmit your documents once the issue has been resolved.
                If you believe this is a mistake, please contact support.

                Regards,
                The SafeRide Team
                """.formatted(firstName, reason);
    }

    public static String suspensionEmail(String firstName, String reason) {
        return """
                Hi %s,

                Your SafeRide rider account has been temporarily suspended.

                Reason: %s

                If you believe this decision was made in error, please contact our
                support team and we will review your case.

                Regards,
                The SafeRide Team
                """.formatted(firstName, reason);
    }

    public static String activationEmail(String firstName) {
        return """
                Hi %s,

                Your SafeRide rider account has been reactivated.

                You can now log in, go online, and accept ride requests again.

                Welcome back,
                The SafeRide Team
                """.formatted(firstName);
    }
}