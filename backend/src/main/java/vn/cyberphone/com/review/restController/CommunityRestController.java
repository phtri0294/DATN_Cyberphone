package cyberphone.com.review.restController;

import cyberphone.com.account.service.RequestAccess;
import cyberphone.com.common.dto.Envelope;
import cyberphone.com.favorite.service.FavoriteService;
import cyberphone.com.review.service.ReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class CommunityRestController {
    private final RequestAccess access;
    private final FavoriteService favorites;
    private final ReviewService reviews;

    public CommunityRestController(RequestAccess access, FavoriteService favorites,
            ReviewService reviews) {
        this.access = access; this.favorites = favorites; this.reviews = reviews;
    }

    @GetMapping("/api/v1/me/favorites")
    public Envelope<FavoriteService.Page> favorites(
            @RequestHeader(value="Authorization", required=false) String token,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return new Envelope<>(favorites.list(access.require(token, "CUSTOMER"), page, size));
    }

    @PutMapping("/api/v1/me/favorites/{productId}")
    public ResponseEntity<Void> addFavorite(
            @RequestHeader(value="Authorization", required=false) String token, @PathVariable long productId) {
        favorites.add(access.require(token, "CUSTOMER"), productId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/v1/me/favorites/{productId}")
    public ResponseEntity<Void> removeFavorite(
            @RequestHeader(value="Authorization", required=false) String token, @PathVariable long productId) {
        favorites.remove(access.require(token, "CUSTOMER"), productId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/v1/me/reviews")
    public ResponseEntity<Envelope<ReviewService.Review>> createReview(
            @RequestHeader(value="Authorization", required=false) String token,
            @RequestBody ReviewService.Submit input) {
        return ResponseEntity.status(201).body(new Envelope<>(
                reviews.create(access.require(token, "CUSTOMER"), input)));
    }

    @PatchMapping("/api/v1/me/reviews/{id}")
    public Envelope<ReviewService.Review> updateReview(
            @RequestHeader(value="Authorization", required=false) String token,
            @PathVariable long id, @RequestBody ReviewService.Submit input) {
        return new Envelope<>(reviews.update(access.require(token, "CUSTOMER"), id, input));
    }

    @GetMapping("/api/v1/management/reviews")
    public Envelope<ReviewService.Page> moderationQueue(
            @RequestHeader(value="Authorization", required=false) String token,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        access.requirePermission(token, "REVIEW_MODERATE");
        return new Envelope<>(reviews.moderationQueue(page, size));
    }

    @PostMapping("/api/v1/management/reviews/{id}/approve")
    public Envelope<ReviewService.Review> approveReview(
            @RequestHeader(value="Authorization", required=false) String token, @PathVariable long id) {
        return new Envelope<>(reviews.moderate(access.requirePermission(token, "REVIEW_MODERATE"), id, true));
    }

    @PostMapping("/api/v1/management/reviews/{id}/reject")
    public Envelope<ReviewService.Review> rejectReview(
            @RequestHeader(value="Authorization", required=false) String token, @PathVariable long id) {
        return new Envelope<>(reviews.moderate(access.requirePermission(token, "REVIEW_MODERATE"), id, false));
    }

    @GetMapping("/api/v1/products/{productId}/reviews")
    public Envelope<ReviewService.Page> publicReviews(@PathVariable long productId,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return new Envelope<>(reviews.publicForProduct(productId, page, size));
    }
}
