package com.yumorus.wbh.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class VietQrService {

    @Value("${app.vietqr.enabled:true}")
    private boolean enabled;

    @Value("${app.vietqr.bank-bin:}")
    private String bankBin;

    @Value("${app.vietqr.account-no:}")
    private String accountNo;

    @Value("${app.vietqr.account-name:}")
    private String accountName;

    @Value("${app.vietqr.template:compact2}")
    private String template;

    public boolean isReady() {
        return enabled
                && bankBin != null && !bankBin.isBlank()
                && accountNo != null && !accountNo.isBlank();
    }

    public String buildQuickLink(BigDecimal amount, String txnRef) {
        long roundedAmount = amount == null
                ? 0L
                : amount.max(BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP).longValueExact();

        String safeTxnRef = txnRef == null ? "" : txnRef.trim();
        String addInfo = "YUMORUS " + safeTxnRef;
        String safeTemplate = (template == null || template.isBlank()) ? "compact2" : template.trim();

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString("https://img.vietqr.io/image/{bankBin}-{accountNo}-{template}.png")
                .queryParam("amount", roundedAmount)
                .queryParam("addInfo", addInfo);

        if (accountName != null && !accountName.isBlank()) {
            builder.queryParam("accountName", accountName.trim());
        }

        return builder
                .buildAndExpand(bankBin.trim(), accountNo.trim(), safeTemplate)
                .encode()
                .toUriString();
    }
}