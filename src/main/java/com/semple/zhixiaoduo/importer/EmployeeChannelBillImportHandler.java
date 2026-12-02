package com.semple.zhixiaoduo.importer;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.semple.zhixiaoduo.bean.ChannelUser;
import com.semple.zhixiaoduo.config.ImportTaskProperties;
import com.semple.zhixiaoduo.enums.ExceptionEnum;
import com.semple.zhixiaoduo.enums.ImportTypeEnum;
import com.semple.zhixiaoduo.exception.BaseServiceException;
import com.semple.zhixiaoduo.mapper.EmployeeChannelBillDetailMapper;
import com.semple.zhixiaoduo.mapper.ChannelUserMapper;
import com.semple.zhixiaoduo.model.bo.EmployeeChannelBillImportParams;
import com.semple.zhixiaoduo.model.excel.EmployeeChannelBillExcelErrorRow;
import com.semple.zhixiaoduo.model.excel.EmployeeChannelBillExcelRow;
import com.semple.zhixiaoduo.service.EmployeeChannelBillService;
import com.semple.zhixiaoduo.service.ImportSourceFileService;
import com.semple.zhixiaoduo.utils.UserKit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 渠道账单异步 Excel 导入处理器。
 * <p>一份 Excel 对应一张账单。明细校验均按行处理：失败行进入失败明细，
 * 其余有效行由业务服务创建或覆盖账单。</p>
 */
@Component
@RequiredArgsConstructor
public class EmployeeChannelBillImportHandler extends AbstractExcelImportHandler<
        EmployeeChannelBillExcelRow, EmployeeChannelBillImportParams, EmployeeChannelBillExcelErrorRow> {

    private static final List<String> HEADERS = List.of("序号", "姓名", "身份证号");

    /** 渠道账单业务服务。 */
    private final EmployeeChannelBillService employeeChannelBillService;
    /** 公共 Excel 读取组件，用于异步任务创建前检查数据行。 */
    private final ExcelImportReader excelImportReader;
    /** 渠道账单明细数据访问接口，用于检查长短线账单人员冲突。 */
    private final EmployeeChannelBillDetailMapper employeeChannelBillDetailMapper;
    /** 渠道人员数据访问接口，用于校验账单明细人员归属。 */
    private final ChannelUserMapper channelUserMapper;
    /** 导入源文件准备服务，用于提交前完整预校验。 */
    private final ImportSourceFileService importSourceFileService;
    /** 公共导入行数上限配置。 */
    private final ImportTaskProperties importTaskProperties;

    @Override
    public String getImportType() {
        return ImportTypeEnum.EMPLOYEE_CHANNEL_BILL.getCode();
    }

    @Override
    public String getImportTypeName() {
        return "渠道账单导入";
    }

    @Override
    public Class<EmployeeChannelBillExcelRow> getRowClass() {
        return EmployeeChannelBillExcelRow.class;
    }

    @Override
    public Class<EmployeeChannelBillImportParams> getParamClass() {
        return EmployeeChannelBillImportParams.class;
    }

    @Override
    public Class<EmployeeChannelBillExcelErrorRow> getFailureRowClass() {
        return EmployeeChannelBillExcelErrorRow.class;
    }

    /**
     * 严格校验模板前三列表头和顺序。
     *
     * @param header Excel 表头
     */
    @Override
    public void validateHeaders(ImportHeader header) {
        List<String> names = header.names().stream().map(this::normalize).toList();
        if (names.size() < HEADERS.size() || !HEADERS.equals(names.subList(0, HEADERS.size()))) {
            throw new com.semple.zhixiaoduo.exception.BaseServiceException(
                    com.semple.zhixiaoduo.enums.ExceptionEnum.EXCEL_TITLE_ERROR);
        }
    }

    /**
     * 创建 import_record 和提交异步任务前同步检查渠道账单是否包含数据行。
     *
     * @param sourceFile 已准备好的本地 Excel 文件
     */
    @Override
    public void validateSourceFileBeforeSubmission(Path sourceFile) {
        if (!excelImportReader.hasDataRow(sourceFile, getRowClass(), getHeadRowNumber())) {
            throw new BaseServiceException(ExceptionEnum.CHANNEL_BILL_IMPORT_EMPTY_ERROR);
        }
    }

    /**
     * 提交任务前同步校验渠道账单是否允许新增或覆盖。
     *
     * @param enterpriseId 当前企业 ID
     * @param sourceFileUrl 公共导入任务使用的源文件地址
     * @param params 渠道账单导入参数
     */
    @Override
    public void validateSubmission(Long enterpriseId, String sourceFileUrl,
                                   EmployeeChannelBillImportParams params) {
        employeeChannelBillService.validateImportSubmission(enterpriseId, sourceFileUrl, params);
    }

    /**
     * 提交异步任务前完整预校验明细行，用于立即提示“成功 0 条”。
     * <p>本方法只读文件和数据库，不写账单或导入记录；异步任务执行时会再次校验并生成
     * 失败明细文件，因此预校验结果仅作即时提示。</p>
     *
     * @param fileUrl 上传的账单 Excel 地址
     * @param enterpriseId 当前企业 ID
     * @param params 已校验的渠道账单导入参数
     * @return 明细预校验统计
     */
    public EmployeeChannelBillImportPrecheckResult precheckBeforeSubmit(
            String fileUrl, Long enterpriseId, EmployeeChannelBillImportParams params) {
        Long temporaryRecordId = IdUtil.getSnowflakeNextId();
        ImportSourceFile sourceFile = null;
        try {
            // 异步任务会以当前登录账号作为创建人，提交前先校验其企业归属。
            employeeChannelBillService.validateImportOperator(enterpriseId, UserKit.getUserId());
            importSourceFileService.validate(fileUrl);
            sourceFile = importSourceFileService.prepare(temporaryRecordId, fileUrl);
            ExcelImportReadResult<EmployeeChannelBillExcelRow> result = excelImportReader.readAll(
                    sourceFile.getPath(), getRowClass(), getHeadRowNumber(), importTaskProperties.getMaxRows());
            validateHeaders(result.getHeader());
            if (result.getRows() == null || result.getRows().isEmpty()) {
                throw new BaseServiceException(ExceptionEnum.CHANNEL_BILL_IMPORT_EMPTY_ERROR);
            }
            BillRowValidationResult validation = validateRowsForImport(
                    result.getRows(), enterpriseId, params);
            return new EmployeeChannelBillImportPrecheckResult(result.getRows().size(),
                    validation.importableRows().size(), validation.failures().size());
        } catch (BaseServiceException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            // 文件格式或读取内容异常统一转换为模板错误，避免向页面暴露底层异常。
            throw new BaseServiceException(ExceptionEnum.EXCEL_TITLE_ERROR);
        } finally {
            importSourceFileService.cleanup(sourceFile);
            importSourceFileService.cleanup(temporaryRecordId);
        }
    }

    /**
     * 校验账单并保存可导入数据；后一次成功任务覆盖相同业务键的上一版账单。
     *
     * @param rows Excel 数据行
     * @param context 导入上下文
     * @return 导入统计及失败明细
     */
    @Override
    protected ImportProcessResult<EmployeeChannelBillExcelErrorRow> processImport(
            List<EmployeeChannelBillExcelRow> rows,
            ImportContext<EmployeeChannelBillImportParams> context) {
        if (rows.isEmpty()) {
            // 保留异步执行阶段的兜底，防止文件在提交后被替换为空文件。
            throw new BaseServiceException(ExceptionEnum.CHANNEL_BILL_IMPORT_EMPTY_ERROR);
        }

        EmployeeChannelBillImportParams params = context.getParams();
        BillRowValidationResult validation = validateRowsForImport(rows, context.getEnterpriseId(), params);
        List<EmployeeChannelBillExcelRow> importableRows = validation.importableRows();
        List<EmployeeChannelBillExcelErrorRow> failures = new ArrayList<>(validation.failures());

        // 全部行均校验失败时，只生成失败明细，不创建或覆盖渠道账单主记录。
        if (importableRows.isEmpty()) {
            return new ImportProcessResult<>(0, failures);
        }

        try {
            // 至少存在一条有效明细时，创建账单或使用最新一次导入覆盖已有账单。
            employeeChannelBillService.createImportedBill(
                    context.getEnterpriseId(), context.getOperatorId(), context.getRecordId(),
                    context.getSourceFileUrl(), params, importableRows);
            return new ImportProcessResult<>(importableRows.size(), failures);
        } catch (BaseServiceException exception) {
            failures.addAll(importableRows.stream()
                    .map(row -> new EmployeeChannelBillExcelErrorRow(row, exception.getMessage())).toList());
            return new ImportProcessResult<>(0, failures);
        }
    }

    /** 校验姓名、身份证号，并为具体错误行生成失败原因。 */
    private List<String> validateRows(List<EmployeeChannelBillExcelRow> rows) {
        List<String> failureReasons = new ArrayList<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            EmployeeChannelBillExcelRow row = rows.get(index);
            String userName = normalize(row.getUserName());
            String idCardNo = normalize(row.getIdCardNo());
            String reason = null;
            if (userName.isEmpty() || userName.length() > 50) {
                reason = "第" + (index + 2) + "行姓名不能为空且不能超过50个字符";
            } else if (idCardNo.isEmpty() || idCardNo.length() > 50) {
                reason = "第" + (index + 2) + "行身份证号不能为空且不能超过50个字符";
            }
            failureReasons.add(reason);
        }
        return failureReasons;
    }

    /**
     * 按行校验基础字段及长短线账单人员冲突，并分离可导入数据与失败明细。
     */
    private BillRowValidationResult validateRowsForImport(List<EmployeeChannelBillExcelRow> rows,
                                                          Long enterpriseId,
                                                          EmployeeChannelBillImportParams params) {
        List<String> failureReasons = validateRows(rows);
        Set<PersonnelKey> currentChannelPersonnel = findCurrentChannelPersonnel(
                rows, failureReasons, enterpriseId, params.getChannelId());
        Set<String> otherBillTypeIdCardNos = employeeChannelBillDetailMapper.selectOtherBillTypeIdCardNos(
                        enterpriseId, params.getChannelId(), params.getSettleMonth().trim(), params.getBillType())
                .stream()
                .map(this::normalizeIdCardNo)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        List<EmployeeChannelBillExcelRow> importableRows = new ArrayList<>(rows.size());
        List<EmployeeChannelBillExcelErrorRow> failures = new ArrayList<>();
        for (int index = 0; index < rows.size(); index++) {
            EmployeeChannelBillExcelRow row = rows.get(index);
            String failureReason = failureReasons.get(index);
            if (failureReason != null) {
                failures.add(new EmployeeChannelBillExcelErrorRow(row, failureReason));
            } else if (!currentChannelPersonnel.contains(toPersonnelKey(row))) {
                failures.add(new EmployeeChannelBillExcelErrorRow(row,
                        "所属人员不存在或不属于当前渠道"));
            } else if (otherBillTypeIdCardNos.contains(normalizeIdCardNo(row.getIdCardNo()))) {
                failures.add(new EmployeeChannelBillExcelErrorRow(row,
                        "同一结算月份、同一渠道下，该人员已存在于其他账单类型中"));
            } else {
                importableRows.add(row);
            }
        }
        return new BillRowValidationResult(importableRows, failures);
    }

    /**
     * 查询当前企业、当前渠道下的有效人员，并以姓名和身份证号组成匹配键。
     * <p>只查询基础字段已通过校验的身份证号，避免无效数据触发无意义的数据库查询。</p>
     */
    private Set<PersonnelKey> findCurrentChannelPersonnel(List<EmployeeChannelBillExcelRow> rows,
                                                           List<String> failureReasons,
                                                           Long enterpriseId, Long channelId) {
        Set<String> idCardNos = java.util.stream.IntStream.range(0, rows.size())
                .filter(index -> failureReasons.get(index) == null)
                .mapToObj(index -> normalizeIdCardNo(rows.get(index).getIdCardNo()))
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        if (idCardNos.isEmpty()) {
            return Collections.emptySet();
        }
        return channelUserMapper.selectList(Wrappers.<ChannelUser>lambdaQuery()
                        .eq(ChannelUser::getEnterpriseId, enterpriseId)
                        .eq(ChannelUser::getChannelId, channelId)
                        .in(ChannelUser::getIdCardNo, idCardNos))
                .stream()
                .map(user -> new PersonnelKey(normalize(user.getUserName()), normalizeIdCardNo(user.getIdCardNo())))
                .collect(Collectors.toSet());
    }

    /** 将 Excel 人员行转换为企业人员匹配键。 */
    private PersonnelKey toPersonnelKey(EmployeeChannelBillExcelRow row) {
        return new PersonnelKey(normalize(row.getUserName()), normalizeIdCardNo(row.getIdCardNo()));
    }

    /** Excel 文本去除首尾空白，空值统一为空字符串。 */
    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }

    /** 身份证号去除首尾空白并统一大小写，避免末位 x 的书写差异绕过冲突校验。 */
    private String normalizeIdCardNo(String value) {
        return normalize(value).toUpperCase(Locale.ROOT);
    }

    /** 渠道账单行校验的分类结果。 */
    private record BillRowValidationResult(List<EmployeeChannelBillExcelRow> importableRows,
                                           List<EmployeeChannelBillExcelErrorRow> failures) {
    }

    /** 当前渠道人员的姓名、身份证号联合匹配键。 */
    private record PersonnelKey(String userName, String idCardNo) {
    }
}
