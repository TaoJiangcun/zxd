package com.semple.zhixiaoduo.model.excel;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 人员管理导出行。
 *
 * @author zengzhewen
 */
@Data
public class ChannelUserExportRow {

    /**
     * 人员 ID，仅用于批量组装。
     */
    @ExcelIgnore
    private Long channelUserId;
    /**
     * 人员状态编码，仅用于翻译。
     */
    @ExcelIgnore
    private Integer employeeStatusCode;
    /**
     * 收款方式编码，仅用于转换现有枚举名称。
     */
    @ExcelIgnore
    private Integer paymentMethodCode;
    /**
     * 离职账清标志，仅用于翻译。
     */
    @ExcelIgnore
    private Integer settledCode;
    /**
     * 身份证正面图片地址，仅用于组装。
     */
    @ExcelIgnore
    private String idCardFrontUrl;
    /**
     * 身份证背面图片地址，仅用于组装。
     */
    @ExcelIgnore
    private String idCardBackUrl;
    /**
     * 合同文件 JSON，仅用于组装。
     */
    @ExcelIgnore
    private String contractFileUrls;
    /**
     * 人员名称。
     */
    @ExcelProperty("人员名称")
    private String userName;
    /**
     * 人员状态。
     */
    @ExcelProperty("人员状态")
    private String employeeStatus;
    /**
     * 员工编号。
     */
    @ExcelProperty("员工编号")
    private String employeeNo;
    /**
     * 联系方式。
     */
    @ExcelProperty("联系方式")
    private String contactPhone;
    /**
     * 身份证号。
     */
    @ExcelProperty("身份证号")
    private String idCardNo;
    /**
     * 所属工厂。
     */
    @ExcelProperty("所属工厂")
    private String factoryName;
    /**
     * 所属渠道。
     */
    @ExcelProperty("所属渠道")
    private String channelName;
    /**
     * 通过人员 add_Id 关联的录入人姓名，紧邻录入时间之前导出。
     */
    @ExcelProperty("录入人")
    private String addName;
    /**
     * 录入时间。
     */
    @ExcelProperty("录入时间")
    private String createTime;
    /**
     * 人员备注，紧邻录入时间之后导出，与放弃入职原因独立。
     */
    @ExcelProperty("备注说明")
    private String personnelRemark;
    /**
     * 人员政策。
     */
    @ExcelProperty("人员政策")
    private String userPolicyDetail;
    /**
     * 渠道政策。
     */
    @ExcelProperty("渠道政策")
    private String channelPolicyDetail;
    /**
     * 身份证正反面照片地址。
     */
    @ExcelProperty("身份证照片")
    private String idCardPhotos;
    /**
     * 合同签署时间。
     */
    @ExcelProperty("合同签署时间")
    private String contractSignedTime;
    /**
     * 合同文件地址。
     */
    @ExcelProperty("合同文件")
    private String contractFiles;
    /**
     * 入职时间。
     */
    @ExcelProperty("入职时间")
    private String employmentDate;
    /**
     * 收款方式，紧随入职时间导出。
     */
    @ExcelProperty("收款方式")
    private String paymentMethod;
    /**
     * 收款人姓名，使用人员当前保存的收款信息。
     */
    @ExcelProperty("收款人")
    private String payeeName;
    /**
     * 银行卡号，以文本导出以保留长号码精度。
     */
    @ExcelProperty("银行卡号")
    private String bankCardNo;
    /**
     * 收款银行卡所属银行。
     */
    @ExcelProperty("所属银行")
    private String bankName;
    /**
     * 他人代收时的身份证号，以文本导出。
     */
    @ExcelProperty("代收人身份证号")
    private String proxyIdCardNo;
    /**
     * 他人代收时的联系方式。
     */
    @ExcelProperty("代收人联系方式")
    private String proxyPhone;
    /**
     * 离职时间。
     */
    @ExcelProperty("离职时间")
    private String resignationDate;
    /**
     * 人走账清状态。
     */
    @ExcelProperty("人走账清")
    private String settled;
    /**
     * 结算工资。
     */
    @ExcelProperty("结算工资")
    private BigDecimal settlementSalary;
    /**
     * 保险支出。
     */
    @ExcelProperty("保险支出")
    private BigDecimal insuranceExpense;
    /**
     * 绩效支出。
     */
    @ExcelProperty("绩效支出")
    private BigDecimal performanceExpense;
    /**
     * 当前剩余垫付金额。
     */
    @ExcelProperty("垫付金额")
    private BigDecimal advanceAmount;
    /**
     * 当前剩余工资预支。
     */
    @ExcelProperty("工资预支")
    private BigDecimal wageAdvanceAmount;
    /**
     * 实发工资。
     */
    @ExcelProperty("实发工资")
    private BigDecimal actualSalary;
    /**
     * 放弃入职原因。
     */
    @ExcelProperty("备注")
    private String remark;
}
