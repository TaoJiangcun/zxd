package com.semple.zhixiaoduo.model.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * 人员收款信息 Excel 模板行。
 */
@Data
public class ChannelUserPaymentExcelRow {

    /**
     * 人员姓名。
     */
    @ExcelProperty(value = "人员姓名", index = 0)
    private String userName;

    /**
     * 身份证号。
     */
    @ExcelProperty(value = "身份证号", index = 1)
    private String idCardNo;

    /**
     * 收款方式（本人收款/他人代收）。
     */
    @ExcelProperty(value = "收款方式（本人收款/他人代收）", index = 2)
    private String paymentMethod;

    /**
     * 收款人。
     */
    @ExcelProperty(value = "收款人", index = 3)
    private String payeeName;

    /**
     * 银行卡号。
     */
    @ExcelProperty(value = "银行卡号", index = 4)
    private String bankCardNo;

    /**
     * 所属银行。
     */
    @ExcelProperty(value = "所属银行", index = 5)
    private String bankName;

    /**
     * 代收人身份证号。
     */
    @ExcelProperty(value = "代收人身份证号", index = 6)
    private String proxyIdCardNo;

    /**
     * 代收人联系方式。
     */
    @ExcelProperty(value = "代收人联系方式", index = 7)
    private String proxyPhone;
}
