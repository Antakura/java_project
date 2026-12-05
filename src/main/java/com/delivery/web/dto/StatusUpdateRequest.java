package com.delivery.web.dto;

/**
 * Status change request — only the target status travels in the body.
 *
 * <p>The acting user (actor) is NOT part of this DTO: it comes from the
 * authenticated session. The service still checks both the role and, for
 * couriers, district eligibility — but against a trustworthy actor id.</p>
 */
public record StatusUpdateRequest(String status) {
}
