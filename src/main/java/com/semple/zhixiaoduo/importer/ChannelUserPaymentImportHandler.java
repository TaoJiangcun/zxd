package com.semple.zhixiaoduo.importer;

import com.semple.zhixiaoduo.enums.ExceptionEnum;
import com.semple.zhixiaoduo.enums.ImportTypeEnum;
import com.semple.zhixiaoduo.exception.BaseServiceException;
import com.semple.zhixiaoduo.model.excel.ChannelUserPaymentExcelErrorRow;
import com.semple.zhixiaoduo.model.excel.ChannelUserPaymentExcelRow;
import com.semple.zhixiaoduo.service.impl.ChannelUserPaymentImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.List;

/** 人员收款信息导入；channel-user-payment 使用 NoImportParams，无额外业务参数。 */
@Component
@RequiredArgsConstructor
public class ChannelUserPaymentImportHandler extends AbstractExcelImportHandler<
        ChannelUserPaymentExcelRow, NoImportParams, ChannelUserPaymentExcelErrorRow> {
    private final ChannelUserPaymentImportService service;
    private static final List<String> HEADERS = List.of("人员姓名", "身份证号", "收款方式（本人收款/他人代收）",
            "收款人", "银行卡号", "所属银行", "代收人身份证号", "代收人联系方式");

    /** 返回全局唯一导入类型。 */
    @Override
    public String getImportType() { return ImportTypeEnum.CHANNEL_USER_PAYMENT.getCode(); }

    /** 返回导入记录展示名称。 */
    @Override
    public String getImportTypeName() { return "人员收款信息"; }

    /** 指定八列文本行模型。 */
    @Override
    public Class<ChannelUserPaymentExcelRow> getRowClass() { return ChannelUserPaymentExcelRow.class; }

    /** 第一行为说明，第二行为表头，第三行开始读取收款数据。 */
    @Override
    public int getHeadRowNumber() { return 2; }

    /** 指定无附加参数。 */
    @Override
    public Class<NoImportParams> getParamClass() { return NoImportParams.class; }

    /** 指定原始八列及失败原因模型。 */
    @Override
    public Class<ChannelUserPaymentExcelErrorRow> getFailureRowClass() { return ChannelUserPaymentExcelErrorRow.class; }

    /** 按统一星号约定校验固定八列表头及顺序。 */
    @Override
    public void validateHeaders(ImportHeader header) {
        if (header == null || !normalizeHeaders(HEADERS).equals(normalizeHeaders(header.names()))) {
            throw new BaseServiceException(ExceptionEnum.CHANNEL_USER_IMPORT_HEADER_ERROR);
        }
    }

    /** 将整份原始行交给事务业务服务，公共框架负责统计和失败文件。 */
    @Override
    protected ImportProcessResult<ChannelUserPaymentExcelErrorRow> processImport(
            List<ChannelUserPaymentExcelRow> rows, ImportContext<NoImportParams> context) {
        return service.importPayments(rows, context);
    }
}
