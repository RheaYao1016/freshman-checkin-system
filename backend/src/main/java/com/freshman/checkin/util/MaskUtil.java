package com.freshman.checkin.util;

/**
 * 脱敏工具类。对敏感信息（如身份证号）进行部分隐藏处理。
 */
public final class MaskUtil {

    /** 工具类私有构造，禁止实例化 */
    private MaskUtil() {
    }

    /**
     * 对身份证号进行脱敏处理：保留前 4 位和后 4 位，中间用 10 个星号替代。
     * 不足 8 位的字符串直接返回原值。
     *
     * @param idCard 原始身份证号
     * @return 脱敏后的身份证号，如 "1101**********1234"
     */
    public static String maskIdCard(String idCard) {
        // 长度不足 8 位时无法有效脱敏，直接返回原值
        if (idCard == null || idCard.length() < 8) {
            return idCard;
        }
        // 保留前 4 位和后 4 位，中间用 10 个星号隐藏
        return idCard.substring(0, 4) + "**********" + idCard.substring(idCard.length() - 4);
    }
}
