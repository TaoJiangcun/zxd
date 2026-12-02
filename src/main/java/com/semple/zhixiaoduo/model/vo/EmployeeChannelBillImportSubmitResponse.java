package com.semple.zhixiaoduo.model.vo;

import lombok.Data;

/**
 * 渠道账单异步导入提交结果。
 * <p>预校验统计仅用于页面即时提示，最终结果以导入记录为准。</p>
 */
@Data
public class EmployeeChannelBillImportSubmitResponse {

    /** 导入记录 ID。 */
    private Long recordId;
    /** 是否预校验全部失败。 */
    private Boolean precheckAllRowsFailed;
    /** 预校验可导入行数。 */
    private Integer precheckSuccessCount;
    /** 预校验失败行数。 */
    private Integer precheckFailureCount;
}
