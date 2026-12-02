package com.semple.zhixiaoduo.importer;

import com.semple.zhixiaoduo.enums.ExceptionEnum;
import com.semple.zhixiaoduo.enums.ImportTypeEnum;
import com.semple.zhixiaoduo.exception.BaseServiceException;
import com.semple.zhixiaoduo.model.excel.ChannelUserHistoryExcelErrorRow;
import com.semple.zhixiaoduo.model.excel.ChannelUserHistoryExcelRow;
import com.semple.zhixiaoduo.service.ChannelUserHistoryImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** 历史人员十八列模板处理器，与原七列人员导入独立。 */
@Component
@RequiredArgsConstructor
public class ChannelUserHistoryImportHandler extends AbstractExcelImportHandler<
        ChannelUserHistoryExcelRow, NoImportParams, ChannelUserHistoryExcelErrorRow> {

    private final ChannelUserHistoryImportService historyImportService;

    /** A–R 的固定表头，名称和位置必须完全一致。 */
    private static final List<String> EXPECTED_HEADERS = List.of(
            "人员姓名", "人员状态", "所属工厂", "联系方式", "身份证号", "所属渠道",
            "人员政策类型", "人员政策明细", "渠道政策明细", "交通方式", "交通费用",
            "合同签署时间", "入职时间", "录入时间", "录入人", "身份证正面", "身份证反面", "合同");

    /** 返回独立历史导入编码。 */
    @Override
    public String getImportType() {
        return ImportTypeEnum.CHANNEL_USER_HISTORY.getCode();
    }

    /** 返回历史导入展示名称。 */
    @Override
    public String getImportTypeName() {
        return "历史人员管理";
    }

    /** 返回十八列原始行类型。 */
    @Override
    public Class<ChannelUserHistoryExcelRow> getRowClass() {
        return ChannelUserHistoryExcelRow.class;
    }

    /** 历史模板解析不需要额外业务参数。 */
    @Override
    public Class<NoImportParams> getParamClass() {
        return NoImportParams.class;
    }

    /** 返回保留十八列内容的失败行类型。 */
    @Override
    public Class<ChannelUserHistoryExcelErrorRow> getFailureRowClass() {
        return ChannelUserHistoryExcelErrorRow.class;
    }

    /** 精确校验 A–R 列号与名称，拒绝缺列、多列、错序和展示星号。 */
    @Override
    public void validateHeaders(ImportHeader header) {
        if (header == null || header.getColumns() == null
                || header.getColumns().size() != EXPECTED_HEADERS.size()) {
            throw new BaseServiceException(ExceptionEnum.CHANNEL_USER_IMPORT_HEADER_ERROR);
        }
        for (int index = 0; index < EXPECTED_HEADERS.size(); index++) {
            if (!EXPECTED_HEADERS.get(index).equals(header.getColumns().get(index))) {
                throw new BaseServiceException(ExceptionEnum.CHANNEL_USER_IMPORT_HEADER_ERROR);
            }
        }
    }

    /** 将已解析的十八列历史人员交由专用事务服务处理。 */
    @Override
    protected ImportProcessResult<ChannelUserHistoryExcelErrorRow> processImport(
            List<ChannelUserHistoryExcelRow> rows, ImportContext<NoImportParams> context) {
        return historyImportService.importUsers(rows, context);
    }
}
