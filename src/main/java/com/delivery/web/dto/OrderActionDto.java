package com.delivery.web.dto;

/**
 * One action the current viewer may perform on an order — a ready-to-render button.
 *
 * <p>Computed server-side by {@code OrderActionPolicy} from the viewer's session role
 * and the order's current status. The frontend renders one button per entry and never
 * guesses permissions itself; hiding a button is cosmetic, while the same policy
 * re-validates every incoming request in {@code OrderService}.</p>
 *
 * @param action       action name (e.g. {@code CANCEL_ORDER}) — lets the UI style actions
 *                     (red cancel button) without comparing human-readable text
 * @param targetStatus status the order moves to; sent back to the status endpoint
 * @param labelRu      Russian button caption
 */
public record OrderActionDto(String action, String targetStatus, String labelRu) {
}
