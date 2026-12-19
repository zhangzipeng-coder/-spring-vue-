package com.shiguang.mall.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * PII 脱敏纯函数测试（5.8）：手机号、身份证、银行卡保留前 3 后 4。
 */
class PiiMaskerTest {
    @Test
    void maskPhoneKeepsFirstThreeAndLastFourDigits() {
        assertEquals("联系电话 138****5678 请查收", PiiMasker.mask("联系电话 13812345678 请查收"));
        assertEquals("138****5678", PiiMasker.mask("13812345678"));
        // 位数不足或非手机号格式不处理
        assertEquals("订单号 20261219001", PiiMasker.mask("订单号 20261219001"));
    }

    @Test
    void maskIdCardAndBankCardDoNotInterfere() {
        String id = "110101199003071234";
        String maskId = PiiMasker.mask("身份证 " + id);
        assertEquals("身份证 110***********1234", maskId);
        assertEquals(3 + 11 + 4, maskId.length() - "身份证 ".length());

        String idX = PiiMasker.mask("11010119900307123X");
        assertEquals("110***********123X", idX);

        String bank = PiiMasker.mask("6222021234567890");
        assertEquals("622*********7890", bank);
        assertEquals(3 + 9 + 4, bank.length());

        String mixed = PiiMasker.mask("手机13812345678，身份证11010119900307123X，银行卡6222021234567890");
        assertTrue(mixed.contains("138****5678"));
        assertTrue(mixed.contains("110***********123X"));
        assertTrue(mixed.contains("622*********7890"));
        assertFalse(mixed.contains("13812345678"));
        assertFalse(mixed.contains("11010119900307123X"));
        assertFalse(mixed.contains("6222021234567890"));
    }

    @Test
    void maskHandlesNullEmptyAndPlainText() {
        assertNull(PiiMasker.mask(null));
        assertEquals("", PiiMasker.mask(""));
        assertEquals("没有敏感信息的普通句子", PiiMasker.mask("没有敏感信息的普通句子"));
    }

    @Test
    void receiverNameAndPhoneAndTruncateHelpers() {
        assertEquals("***", PiiMasker.maskReceiverName(null));
        assertEquals("***", PiiMasker.maskReceiverName(""));
        assertEquals("张*", PiiMasker.maskReceiverName("张"));
        assertEquals("张**", PiiMasker.maskReceiverName("张三丰"));
        assertEquals("138****5678", PiiMasker.maskPhone("13812345678"));
        assertEquals("****", PiiMasker.maskPhone("12345"));
        assertNull(PiiMasker.maskPhone(null));
        assertNull(PiiMasker.truncate(null, 5));
        assertEquals("abc", PiiMasker.truncate("abc", 5));
        assertEquals("abc…", PiiMasker.truncate("abcdef", 3));
        assertEquals("", PiiMasker.truncate("abcdef", 0));
    }
}
