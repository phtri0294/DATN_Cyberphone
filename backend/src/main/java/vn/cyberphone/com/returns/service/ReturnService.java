package cyberphone.com.returns.service;

import java.time.LocalDateTime;
import java.util.List;

public interface ReturnService {
    record Create(long orderId, String reason) {}

    record InspectionInput(Integer receivedQuantity, Integer resalableQuantity,
            String condition, String note) {}

    record Summary(String id, String code, String orderId, String status,
            String reason, LocalDateTime requestedAt, LocalDateTime receivedAt) {}

    record InspectionView(String id, String orderItemId, String deviceUnitId,
            Integer expectedQuantity, Integer receivedQuantity, Integer resalableQuantity,
            String condition, String status, String note) {}

    record Line(String orderItemId, String productName, String sku, boolean phone,
            Integer expectedQuantity, InspectionView inspection) {}

    record Detail(Summary request, List<Line> items) {}

    record Page(List<Summary> items, int page, int size, long totalElements, int totalPages) {}

    Summary create(long actor, Create input);

    Page list(int page, int size);

    Detail detail(long id);

    InspectionView inspect(long actor, long returnId, long orderItemId, InspectionInput input);

    Summary finishInspection(long actor, long returnId);
}
