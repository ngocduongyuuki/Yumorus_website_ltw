package com.yumorus.wbh.dto.checkout;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Du lieu gui len khi bam "Dat hang". */
@Data
public class CheckoutForm {
    private List<Long> items = new ArrayList<>();
    private Long addressId;
    private Long carrierId;
    /** COD hoac VNPAY. */
    private String paymentMethod;
    /** Ma giam gia theo tung shop: vouchers[shopId] = code. */
    private Map<Long, String> vouchers = new HashMap<>();
    private String note;
}
