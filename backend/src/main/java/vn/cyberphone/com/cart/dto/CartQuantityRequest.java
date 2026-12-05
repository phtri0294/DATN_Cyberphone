package cyberphone.com.cart.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** FOR FUTURE reviewed @Valid MVC integration ONLY: current PUT uses a strict streaming
 * decoder to reject duplicate JSON keys, unknown fields, oversized bodies and bad UTF-8.
 * Do not replace that wire boundary with a default @RequestBody mapping without review.
 */
public record CartQuantityRequest(@NotNull @Min(1) @Max(20) Integer quantity) { }
