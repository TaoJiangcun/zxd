package com.semple.zhixiaoduo.model.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;

/** 收款失败明细，完整保留原始八列并追加原因。 */
@Getter
public class ChannelUserPaymentExcelErrorRow extends ChannelUserPaymentExcelRow {
    @ExcelProperty(value = "失败原因", index = 8)
    private String failureReason;

    /** 复制原始单元格，避免失败文件丢失用户输入。 */
    public ChannelUserPaymentExcelErrorRow(ChannelUserPaymentExcelRow row, String reason) {
        setUserName(row.getUserName());
        setIdCardNo(row.getIdCardNo());
        setPaymentMethod(row.getPaymentMethod());
        setPayeeName(row.getPayeeName());
        setBankCardNo(row.getBankCardNo());
        setBankName(row.getBankName());
        setProxyIdCardNo(row.getProxyIdCardNo());
        setProxyPhone(row.getProxyPhone());
        this.failureReason = reason;
    }
}
