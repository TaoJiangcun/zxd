package com.semple.zhixiaoduo.model.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * 历史人员导入失败行，保留原始十八列并追加失败原因。
 */
@Data
public class ChannelUserHistoryExcelErrorRow {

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
    private String contractSignedTime;

    /** 入职时间。 */
    @ExcelProperty(value = "入职时间", index = 12)
    private String employmentDate;

    /** 录入时间。 */
    @ExcelProperty(value = "录入时间", index = 13)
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

    /** 失败原因。 */
    @ExcelProperty(value = "失败原因", index = 18)
    private String failureReason;

    /** 将原始十八列完整复制到失败行，避免丢失待修正内容。 */
    public ChannelUserHistoryExcelErrorRow(ChannelUserHistoryExcelRow sourceRow, String failureReason) {
        this.userName = sourceRow.getUserName();
        this.employeeStatus = sourceRow.getEmployeeStatus();
        this.factoryName = sourceRow.getFactoryName();
        this.contactPhone = sourceRow.getContactPhone();
        this.idCardNo = sourceRow.getIdCardNo();
        this.channelName = sourceRow.getChannelName();
        this.policyName = sourceRow.getPolicyName();
        this.userPolicyDetail = sourceRow.getUserPolicyDetail();
        this.channelPolicyDetail = sourceRow.getChannelPolicyDetail();
        this.transportType = sourceRow.getTransportType();
        this.transportCost = sourceRow.getTransportCost();
        this.contractSignedTime = sourceRow.getContractSignedTime();
        this.employmentDate = sourceRow.getEmploymentDate();
        this.createTime = sourceRow.getCreateTime();
        this.createUserName = sourceRow.getCreateUserName();
        this.idCardFrontUrl = sourceRow.getIdCardFrontUrl();
        this.idCardBackUrl = sourceRow.getIdCardBackUrl();
        this.contractFileUrls = sourceRow.getContractFileUrls();
        this.failureReason = failureReason;
    }
}
