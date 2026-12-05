package cyberphone.com.warehouse.service;

import java.util.HashSet;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** CODE0078 pure business invariants; no SQL/side effects. */
public final class InventoryWritePolicy {
    private InventoryWritePolicy() {}
    public static void id(long id) {
        if (id < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"positive ID required");
    }
    public static void quantity(Integer value) {
        if(value==null || value<1 || value>200)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"quantity must be 1..200");
    }
    public static void balance(Integer onHand,Integer reserved,int delta) {
        if(onHand==null||reserved==null||onHand<0||reserved<0||reserved>onHand)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"invalid inventory balance");
        long after=(long)onHand+delta;
        if(after<reserved||after<0||after>Integer.MAX_VALUE)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"insufficient unreserved stock or overflow");
    }
    public static void imeis(List<String> values,int quantity) {
        if(values==null||values.size()!=quantity||values.isEmpty()||values.size()>200)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"IMEI count must match receipt quantity");
        HashSet<String> seen=new HashSet<>();
        for(String imei:values) if(imei==null||!imei.matches("[0-9]{15}")||!seen.add(imei))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"IMEI must be unique, 15 digits");
    }
    public static String reason(String value) {
        if(value==null||value.strip().length()<10||value.length()>500 ||
                value.chars().anyMatch(Character::isISOControl))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"void reason must be 10..500 characters");
        return value.strip();
    }
    public static void editable(String state,String expected) {
        if(!expected.equals(state))throw new ResponseStatusException(HttpStatus.CONFLICT,"invalid workflow state");
    }
    public static void enabled(boolean flag) {
        if(!flag)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Sprint 3 stock transition disabled pending SQL integration / G3 review");
    }
}
