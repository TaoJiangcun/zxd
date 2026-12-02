package com.semple.zhixiaoduo.model.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;

/**
 * 历史人员导入原始行；名称、金额、日期和文件内容保留原始文本，供后续业务校验。
 */
@Data
public class ChannelUserHistoryExcelRow {

    /** 人员姓名。 */
    @ExcelProperty(value = "人员姓名", index = 0)
    private String userName;

    /** 人员状态。 */
    @ExcelProperty(value = "人员状态", index = 1)
    private String employeeStatus;

    /** 所属工厂。 */
    @ExcelProperty(value = "所属工厂", index = 2)
    private String factoryName;

    /** 联系方式。 */
    @ExcelProperty(value = "联系方式", index = 3)
    private String contactPhone;

    /** 身份证号。 */
    @ExcelProperty(value = "身份证号", index = 4)
    private String idCardNo;

    /** 所属渠道。 */
    @ExcelProperty(value = "所属渠道", index = 5)
    private String channelName;

    /** 人员政策类型。 */
    @ExcelProperty(value = "人员政策类型", index = 6)
    private String policyName;

    /** 人员政策明细。 */
    @ExcelProperty(value = "人员政策明细", index = 7)
    private String userPolicyDetail;

    /** 渠道政策明细。 */
    @ExcelProperty(value = "渠道政策明细", index = 8)
    private String channelPolicyDetail;

    /** 交通方式。 */
    @ExcelProperty(value = "交通方式", index = 9)
    private String transportType;

    /** 交通费用。 */
    @ExcelProperty(value = "交通费用", index = 10)
    private String transportCost;

    /** 合同签署时间。 */
    @ExcelProperty(value = "合同签署时间", index = 11)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private String contractSignedTime;

    /** 入职时间。 */
    @ExcelProperty(value = "入职时间", index = 12)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private String employmentDate;

    /** 录入时间。 */
    @ExcelProperty(value = "录入时间", index = 13)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private String createTime;

    /** 录入人。 */
    @ExcelProperty(value = "录入人", index = 14)
    private String createUserName;

    /** 身份证正面。 */
    @ExcelProperty(value = "身份证正面", index = 15)
    private String idCardFrontUrl;

    /** 身份证反面。 */
    @ExcelProperty(value = "身份证反面", index = 16)
    private String idCardBackUrl;

    /** 合同。 */
    @ExcelProperty(value = "合同", index = 17)
    private String contractFileUrls;
}
