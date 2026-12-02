package com.semple.zhixiaoduo.service.impl;

import com.semple.zhixiaoduo.bean.ChannelUser;
import com.semple.zhixiaoduo.enums.ChannelUserStatusEnum;
import com.semple.zhixiaoduo.enums.ExceptionEnum;
import com.semple.zhixiaoduo.enums.PaymentMethodEnum;
import com.semple.zhixiaoduo.exception.BaseServiceException;
import com.semple.zhixiaoduo.importer.ImportContext;
import com.semple.zhixiaoduo.importer.ImportProcessResult;
import com.semple.zhixiaoduo.importer.NoImportParams;
import com.semple.zhixiaoduo.mapper.ChannelUserMapper;
import com.semple.zhixiaoduo.model.ChannelUserPaymentFields;
import com.semple.zhixiaoduo.model.excel.ChannelUserPaymentExcelErrorRow;
import com.semple.zhixiaoduo.model.excel.ChannelUserPaymentExcelRow;
import com.semple.zhixiaoduo.service.ChannelUserPaymentRule;
import com.semple.zhixiaoduo.utils.ChannelUserFieldValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

/** 人员收款导入的匹配、逐行校验和批量覆盖服务。 */
@Service
@RequiredArgsConstructor
public class ChannelUserPaymentImportService {
    private final ChannelUserMapper mapper;
    private final ChannelUserPaymentRule paymentRule;
    private final ChannelUserFieldValidator validator = new ChannelUserFieldValidator();
    private static final int BATCH_SIZE = 1000;
    private static final List<Integer> ALLOWED_STATUSES = List.of(
            ChannelUserStatusEnum.EMPLOYED.getCode(), ChannelUserStatusEnum.RESIGNED.getCode());

    /** 锁定候选人员后按文件顺序校验，业务失败部分成功，系统异常回滚全部更新。 */
    @Transactional(rollbackFor = Exception.class, timeout = 120)
    public ImportProcessResult<ChannelUserPaymentExcelErrorRow> importPayments(
            List<ChannelUserPaymentExcelRow> rows, ImportContext<NoImportParams> context) {
        List<String> cards = rows.stream().map(ChannelUserPaymentExcelRow::getIdCardNo)
                .map(validator::normalizeOptionalText).filter(Objects::nonNull)
                .map(value -> value.toUpperCase(Locale.ROOT)).distinct().sorted().toList();
        List<ChannelUser> candidates = new ArrayList<>();
        for (int start = 0; start < cards.size(); start += BATCH_SIZE) {
            candidates.addAll(mapper.selectPaymentImportUsersForUpdate(context.getEnterpriseId(),
                    cards.subList(start, Math.min(start + BATCH_SIZE, cards.size()))));
        }
        Map<String, List<ChannelUser>> byCard = candidates.stream()
                .collect(Collectors.groupingBy(ChannelUser::getIdCardNo));
        Set<Long> seen = new HashSet<>();
        List<ChannelUser> updates = new ArrayList<>();
        List<ChannelUserPaymentExcelErrorRow> failures = new ArrayList<>();
        for (ChannelUserPaymentExcelRow row : rows) {
            try {
                String name = validator.normalizeRequiredText(row.getUserName(), "人员姓名");
                String card = validator.normalizeMainlandIdCard(row.getIdCardNo());
                List<ChannelUser> matches = byCard.getOrDefault(card, List.of()).stream()
                        .filter(user -> name.equals(user.getUserName())).toList();
                if (matches.isEmpty()) {
                    throw invalid("人员不存在或姓名与身份证号不匹配");
                }
                if (matches.size() != 1) {
                    throw invalid("姓名与身份证号匹配到多个人员，无法确定更新目标");
                }
                ChannelUser target = matches.get(0);
                // 首次出现即占用，不因收款校验或状态校验失败而允许后续补位。
                if (!seen.add(target.getId())) {
                    throw invalid("同一人员重复导入，仅允许首次出现的记录");
                }
                if (!ALLOWED_STATUSES.contains(target.getEmployeeStatus())) {
                    throw invalid("仅允许更新已入职或已离职人员的收款信息");
                }
                String methodName = validator.normalizeRequiredText(row.getPaymentMethod(), "收款方式");
                Integer method;
                if (PaymentMethodEnum.SELF.getName().equals(methodName)) {
                    method = PaymentMethodEnum.SELF.getCode();
                } else if (PaymentMethodEnum.PROXY.getName().equals(methodName)) {
                    method = PaymentMethodEnum.PROXY.getCode();
                    validator.normalizeRequiredText(row.getProxyIdCardNo(), "代收人身份证号");
                    validator.normalizeRequiredText(row.getProxyPhone(), "代收人联系方式");
                } else {
                    throw invalid("收款方式只允许本人收款或他人代收");
                }
                ChannelUserPaymentFields fields = paymentRule.validate(method, null, row.getPayeeName(),
                        row.getBankCardNo(), row.getBankName(), row.getProxyIdCardNo(), row.getProxyPhone(), true);
                ChannelUser update = new ChannelUser();
                BeanUtils.copyProperties(fields, update);
                update.setId(target.getId());
                updates.add(update);
            } catch (BaseServiceException exception) {
                failures.add(new ChannelUserPaymentExcelErrorRow(row, exception.getMessage()));
            }
        }
        // 数据库调用必须在行级业务异常捕获之外，系统失败不能被记为业务失败。
        for (int start = 0; start < updates.size(); start += BATCH_SIZE) {
            List<ChannelUser> batch = updates.subList(start, Math.min(start + BATCH_SIZE, updates.size()));
            if (mapper.updatePaymentImportBatch(context.getEnterpriseId(), batch, ALLOWED_STATUSES,
                    context.getOperatorId()) != batch.size()) {
                throw new BaseServiceException(ExceptionEnum.UPDATE_ERROR);
            }
        }
        return new ImportProcessResult<>(updates.size(), failures);
    }

    /** 构造可作为行失败原因返回的业务校验异常。 */
    private BaseServiceException invalid(String message) {
        return new BaseServiceException(ExceptionEnum.PARAM_ERROR.getCode(), message);
    }
}
