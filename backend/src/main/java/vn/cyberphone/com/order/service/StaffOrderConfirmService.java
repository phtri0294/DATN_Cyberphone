package cyberphone.com.order.service;

public interface StaffOrderConfirmService {
    record Confirmation(long id, String orderCode, String orderStatus) {}

    Confirmation confirm(long id);
}
