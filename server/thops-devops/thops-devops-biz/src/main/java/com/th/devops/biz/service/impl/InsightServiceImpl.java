package com.th.devops.biz.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.th.common.core.utils.BeanUtil;
import com.th.common.core.utils.CollUtil;
import com.th.common.core.utils.StrUtil;
import com.th.devops.api.dto.query.AuditQuery;
import com.th.devops.api.dto.query.StatQuery;
import com.th.devops.api.entity.App;
import com.th.devops.api.entity.Approval;
import com.th.devops.api.entity.AiAnalysis;
import com.th.devops.api.entity.Artifact;
import com.th.devops.api.entity.AuditLog;
import com.th.devops.api.entity.AppEnv;
import com.th.devops.api.entity.Release;
import com.th.devops.api.entity.Run;
import com.th.devops.api.entity.StatDaily;
import com.th.devops.api.enums.AiFeedbackEnum;
import com.th.devops.api.enums.ReleaseStatusEnum;
import com.th.devops.api.enums.ReleaseTypeEnum;
import com.th.devops.api.enums.RunStatusEnum;
import com.th.devops.api.vo.ApprovalVO;
import com.th.devops.api.vo.ArtifactVO;
import com.th.devops.api.vo.AuditVO;
import com.th.devops.api.vo.AiStatVO;
import com.th.devops.api.vo.DoraPointVO;
import com.th.devops.api.vo.DoraVO;
import com.th.devops.api.vo.ReleaseVO;
import com.th.devops.api.vo.RunVO;
import com.th.devops.api.vo.StatVO;
import com.th.devops.api.vo.TraceVO;
import com.th.devops.biz.insight.AuditExportRow;
import com.th.devops.biz.insight.DoraCalculator;
import com.th.devops.biz.insight.StatExportRow;
import com.th.devops.biz.mapper.AppMapper;
import com.th.devops.biz.mapper.ApprovalMapper;
import com.th.devops.biz.mapper.ArtifactMapper;
import com.th.devops.biz.mapper.AiAnalysisMapper;
import com.th.devops.biz.mapper.AuditLogMapper;
import com.th.devops.biz.mapper.AppEnvMapper;
import com.th.devops.biz.mapper.ReleaseMapper;
import com.th.devops.biz.mapper.RunMapper;
import com.th.devops.biz.mapper.StatDailyMapper;
import com.th.devops.biz.service.IInsightService;
import com.th.devops.biz.util.CallbackTimeUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 审计与统计服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InsightServiceImpl implements IInsightService {

    private final AuditLogMapper auditLogMapper;
    private final StatDailyMapper statDailyMapper;
    private final RunMapper runMapper;
    private final ReleaseMapper releaseMapper;
    private final ArtifactMapper artifactMapper;
    private final ApprovalMapper approvalMapper;
    private final AppEnvMapper appEnvMapper;
    private final AiAnalysisMapper aiAnalysisMapper;
    private final AppMapper appMapper;

    @Override
    public IPage<AuditVO> auditPage(AuditQuery body) {
        IPage<AuditLog> page = auditLogMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(body.getCurrent(), body.getSize()),
                auditWrapper(body));
        IPage<AuditVO> result = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(item -> BeanUtil.copy(item, AuditVO.class)).toList());
        return result;
    }

    @Override
    public List<StatVO> stat(StatQuery body) {
        return statRows(body).stream().map(this::toStatVO).toList();
    }

    @Override
    public DoraVO dora(StatQuery body) {
        LocalDate end = StrUtil.isBlank(body.getEndDate()) ? LocalDate.now().minusDays(1)
                : LocalDate.parse(body.getEndDate());
        LocalDate start = StrUtil.isBlank(body.getStartDate()) ? end.minusDays(29)
                : LocalDate.parse(body.getStartDate());
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        List<StatDaily> rows = statDailyMapper.selectList(Wrappers.<StatDaily>lambdaQuery()
                .eq(body.getAppId() != null, StatDaily::getAppId, body.getAppId())
                .ge(StatDaily::getStatDate, start).le(StatDaily::getStatDate, end));
        int releaseTotal = rows.stream().mapToInt(item -> item.getReleaseTotal() == null ? 0 : item.getReleaseTotal()).sum();
        int releaseFail = rows.stream().mapToInt(item -> item.getReleaseFail() == null ? 0 : item.getReleaseFail()).sum();
        DoraVO vo = new DoraVO();
        vo.setDeployFrequency(days == 0 ? 0D : round(releaseTotal / (double) days));
        vo.setChangeFailureRate(releaseTotal == 0 ? 0D : round(releaseFail / (double) releaseTotal));
        vo.setLeadTimeHours(leadTime(start, end, body.getAppId()));
        vo.setRecoveryHours(recoveryTime(start, end, body.getAppId()));
        Map<LocalDate, List<StatDaily>> byDate = rows.stream()
                .collect(Collectors.groupingBy(StatDaily::getStatDate));
        List<DoraPointVO> trend = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            List<StatDaily> daily = byDate.getOrDefault(date, List.of());
            int total = daily.stream().mapToInt(item -> item.getReleaseTotal() == null ? 0 : item.getReleaseTotal()).sum();
            int fail = daily.stream().mapToInt(item -> item.getReleaseFail() == null ? 0 : item.getReleaseFail()).sum();
            DoraPointVO point = new DoraPointVO();
            point.setDate(date);
            point.setDeployFrequency((double) total);
            point.setChangeFailureRate(total == 0 ? 0D : round(fail / (double) total));
            point.setLeadTimeHours(leadTime(date, date, body.getAppId()));
            point.setRecoveryHours(recoveryTime(date, date, body.getAppId()));
            trend.add(point);
        }
        vo.setTrend(trend);
        // 深度看板：分位数、等级、按应用对比
        List<Double> recoveryValues = recoveryValues(start, end, body.getAppId());
        List<Double> leadValues = leadTimeValues(start, end, body.getAppId());
        vo.setRecoveryP50Hours(DoraCalculator.percentile(recoveryValues, 0.50));
        vo.setRecoveryP95Hours(DoraCalculator.percentile(recoveryValues, 0.95));
        vo.setLeadTimeP95Hours(DoraCalculator.percentile(leadValues, 0.95));
        vo.setGrade(DoraCalculator.grade(vo));
        vo.setApps(appComparison(start, end, rows));
        return vo;
    }

    @Override
    public TraceVO trace(Long releaseId) {
        Release release = releaseMapper.selectById(releaseId);
        if (release == null) {
            throw new com.th.common.core.exception.ServiceException("发布单不存在");
        }
        TraceVO vo = new TraceVO();
        ReleaseVO releaseVO = BeanUtil.copy(release, ReleaseVO.class);
        AppEnv env = appEnvMapper.selectById(release.getEnvId());
        if (env != null) {
            releaseVO.setEnvCode(env.getCode());
            releaseVO.setEnvName(env.getName());
        }
        vo.setRelease(releaseVO);
        Artifact artifact = artifactMapper.selectById(release.getArtifactId());
        if (artifact != null) {
            vo.setArtifact(BeanUtil.copy(artifact, ArtifactVO.class));
            if (artifact.getRunId() != null) {
                Run run = runMapper.selectById(artifact.getRunId());
                if (run != null) {
                    RunVO runVO = BeanUtil.copy(run, RunVO.class);
                    vo.setRun(runVO);
                    vo.setTriggerAccount(run.getTriggerAccount());
                    vo.setCommitSha(run.getCommitSha());
                }
            }
        }
        List<Approval> approvals = approvalMapper.selectList(Wrappers.<Approval>lambdaQuery()
                .eq(Approval::getReleaseId, releaseId).orderByAsc(Approval::getLevel));
        vo.setApprovals(approvals.stream().map(item -> BeanUtil.copy(item, ApprovalVO.class)).toList());
        return vo;
    }

    @Override
    public AiStatVO aiStat() {
        List<AiAnalysis> analyses = aiAnalysisMapper.selectList(Wrappers.<AiAnalysis>lambdaQuery());
        AiStatVO vo = new AiStatVO();
        vo.setTotal((long) analyses.size());
        long useful = analyses.stream().filter(item -> AiFeedbackEnum.USEFUL.getCode().equals(item.getFeedback())).count();
        long useless = analyses.stream().filter(item -> AiFeedbackEnum.USELESS.getCode().equals(item.getFeedback())).count();
        vo.setUseful(useful);
        vo.setUseless(useless);
        vo.setAdoptionRate(useful + useless == 0 ? 0D : round(useful / (double) (useful + useless)));
        vo.setCategories(analyses.stream().filter(item -> item.getCategory() != null)
                .collect(Collectors.groupingBy(AiAnalysis::getCategory, Collectors.counting())));
        return vo;
    }

    @Override
    public void exportAudit(AuditQuery body, HttpServletResponse response) {
        prepareResponse(response, "审计日志.xlsx");
        try (OutputStream output = response.getOutputStream();
             ExcelWriter writer = EasyExcel.write(output, AuditExportRow.class).build()) {
            WriteSheet sheet = EasyExcel.writerSheet("审计").build();
            int current = 1;
            while (true) {
                IPage<AuditLog> page = auditLogMapper.selectPage(
                        new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, 5000),
                        auditWrapper(body));
                if (CollUtil.isEmpty(page.getRecords())) {
                    break;
                }
                writer.write(page.getRecords().stream().map(this::toExportRow).toList(), sheet);
                current++;
            }
        } catch (Exception e) {
            log.error("Export audit failed", e);
            throw new com.th.common.core.exception.ServiceException("导出失败");
        }
    }

    @Override
    public void exportStat(StatQuery body, HttpServletResponse response) {
        prepareResponse(response, "构建统计.xlsx");
        try (OutputStream output = response.getOutputStream()) {
            List<StatExportRow> rows = statRows(body).stream().map(item -> {
                StatExportRow row = BeanUtil.copy(item, StatExportRow.class);
                row.setSuccessRate(rate(item.getSuccess(), item.getTotal()));
                row.setReleaseFailRate(rate(item.getReleaseFail(), item.getReleaseTotal()));
                return row;
            }).toList();
            EasyExcel.write(output, StatExportRow.class).sheet("统计").doWrite(rows);
        } catch (Exception e) {
            log.error("Export stat failed", e);
            throw new com.th.common.core.exception.ServiceException("导出失败");
        }
    }

    @Override
    public void aggregate(String date) {
        LocalDate statDate = StrUtil.isBlank(date) ? LocalDate.now().minusDays(1) : LocalDate.parse(date);
        Date start = Date.from(statDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date end = Date.from(statDate.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
        List<Run> runs = runMapper.selectList(Wrappers.<Run>lambdaQuery()
                .ge(Run::getCreateTime, start).lt(Run::getCreateTime, end));
        Map<Long, List<Run>> runGroups = runs.stream()
                .filter(run -> run.getAppId() != null)
                .collect(Collectors.groupingBy(Run::getAppId));
        List<Release> releases = releaseMapper.selectList(Wrappers.<Release>lambdaQuery()
                .ge(Release::getCreateTime, start).lt(Release::getCreateTime, end));
        Map<Long, List<Release>> releaseGroups = releases.stream()
                .filter(release -> release.getAppId() != null)
                .collect(Collectors.groupingBy(Release::getAppId));
        List<Long> appIds = new ArrayList<>(runGroups.keySet());
        releaseGroups.keySet().stream().filter(id -> !runGroups.containsKey(id)).forEach(appIds::add);
        for (Long appId : appIds) {
            List<Run> appRuns = runGroups.getOrDefault(appId, List.of());
            List<Release> appReleases = releaseGroups.getOrDefault(appId, List.of());
            StatDaily stat = new StatDaily();
            stat.setStatDate(statDate);
            stat.setAppId(appId);
            stat.setTotal(appRuns.size());
            stat.setSuccess((int) appRuns.stream()
                    .filter(run -> RunStatusEnum.SUCCESS.getCode().equals(run.getStatus())).count());
            List<Integer> durations = appRuns.stream().map(Run::getDuration)
                    .filter(java.util.Objects::nonNull).sorted().toList();
            stat.setAvgDuration(durations.isEmpty() ? 0
                    : (int) durations.stream().mapToInt(Integer::intValue).average().orElse(0));
            stat.setP95Duration(p95(durations));
            long releaseTotal = appReleases.stream()
                    .filter(release -> ReleaseTypeEnum.RELEASE.getCode().equals(release.getType())).count();
            long releaseFail = appReleases.stream()
                    .filter(release -> ReleaseTypeEnum.RELEASE.getCode().equals(release.getType()))
                    .filter(release -> ReleaseStatusEnum.FAILED.getCode().equals(release.getStatus())).count();
            long rollback = appReleases.stream()
                    .filter(release -> ReleaseTypeEnum.ROLLBACK.getCode().equals(release.getType())).count();
            List<Integer> releaseDurations = appReleases.stream()
                    .filter(release -> ReleaseTypeEnum.RELEASE.getCode().equals(release.getType()))
                    .filter(release -> ReleaseStatusEnum.DEPLOYED.getCode().equals(release.getStatus()))
                    .map(Release::getDuration)
                    .filter(java.util.Objects::nonNull).toList();
            stat.setReleaseTotal((int) releaseTotal);
            stat.setReleaseFail((int) releaseFail);
            stat.setRollback((int) rollback);
            stat.setAvgReleaseDuration(releaseDurations.isEmpty() ? 0
                    : (int) releaseDurations.stream().mapToInt(Integer::intValue).average().orElse(0));
            StatDaily existing = statDailyMapper.selectOne(Wrappers.<StatDaily>lambdaQuery()
                    .eq(StatDaily::getStatDate, statDate).eq(StatDaily::getAppId, appId).last("limit 1"));
            if (existing == null) {
                statDailyMapper.insert(stat);
            } else {
                stat.setId(existing.getId());
                statDailyMapper.updateById(stat);
            }
        }
    }

    private com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AuditLog> auditWrapper(AuditQuery body) {
        return Wrappers.<AuditLog>lambdaQuery()
                .eq(body.getUserId() != null, AuditLog::getUserId, body.getUserId())
                .eq(StrUtil.isNotBlank(body.getAction()), AuditLog::getAction, body.getAction())
                .eq(StrUtil.isNotBlank(body.getTarget()), AuditLog::getTarget, body.getTarget())
                .eq(StrUtil.isNotBlank(body.getTargetId()), AuditLog::getTargetId, body.getTargetId())
                .ge(StrUtil.isNotBlank(body.getStartTime()), AuditLog::getCreateTime,
                        CallbackTimeUtil.parse(body.getStartTime()))
                .le(StrUtil.isNotBlank(body.getEndTime()), AuditLog::getCreateTime,
                        CallbackTimeUtil.parse(body.getEndTime()))
                .orderByDesc(AuditLog::getCreateTime);
    }

    private List<StatDaily> statRows(StatQuery body) {
        return statDailyMapper.selectList(Wrappers.<StatDaily>lambdaQuery()
                .eq(body.getAppId() != null, StatDaily::getAppId, body.getAppId())
                .ge(StrUtil.isNotBlank(body.getStartDate()), StatDaily::getStatDate,
                        StrUtil.isBlank(body.getStartDate()) ? null : LocalDate.parse(body.getStartDate()))
                .le(StrUtil.isNotBlank(body.getEndDate()), StatDaily::getStatDate,
                        StrUtil.isBlank(body.getEndDate()) ? null : LocalDate.parse(body.getEndDate()))
                .orderByAsc(StatDaily::getStatDate));
    }

    private Double leadTime(LocalDate start, LocalDate end, Long appId) {
        List<Double> values = leadTimeValues(start, end, appId);
        return values.isEmpty() ? 0D : round(values.stream().mapToDouble(Double::doubleValue).average().orElse(0));
    }

    private List<Double> leadTimeValues(LocalDate start, LocalDate end, Long appId) {
        List<Release> releases = releaseMapper.selectList(Wrappers.<Release>lambdaQuery()
                .eq(appId != null, Release::getAppId, appId)
                .eq(Release::getStatus, ReleaseStatusEnum.DEPLOYED.getCode())
                .ge(Release::getFinishedAt, Date.from(start.atStartOfDay(ZoneId.systemDefault()).toInstant()))
                .lt(Release::getFinishedAt, Date.from(end.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant())));
        List<Double> values = new ArrayList<>();
        for (Release release : releases) {
            Artifact artifact = artifactMapper.selectById(release.getArtifactId());
            if (artifact != null && artifact.getCreateTime() != null && release.getFinishedAt() != null) {
                values.add(Math.max(0D,
                        (release.getFinishedAt().getTime() - artifact.getCreateTime().getTime()) / 3600000D));
            }
        }
        return values;
    }

    private Double recoveryTime(LocalDate start, LocalDate end, Long appId) {
        List<Double> values = recoveryValues(start, end, appId);
        return values.isEmpty() ? 0D : round(values.stream().mapToDouble(Double::doubleValue).average().orElse(0));
    }

    private List<Double> recoveryValues(LocalDate start, LocalDate end, Long appId) {
        List<Release> failed = releaseMapper.selectList(Wrappers.<Release>lambdaQuery()
                .eq(appId != null, Release::getAppId, appId)
                .in(Release::getStatus, ReleaseStatusEnum.FAILED.getCode(), ReleaseStatusEnum.ROLLED_BACK.getCode())
                .ge(Release::getFinishedAt, Date.from(start.atStartOfDay(ZoneId.systemDefault()).toInstant()))
                .lt(Release::getFinishedAt, Date.from(end.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant())));
        List<Double> values = new ArrayList<>();
        for (Release release : failed) {
            if (release.getFinishedAt() == null) {
                continue;
            }
            Release next = releaseMapper.selectList(Wrappers.<Release>lambdaQuery()
                            .eq(Release::getAppId, release.getAppId())
                            .eq(Release::getEnvId, release.getEnvId())
                            .eq(Release::getStatus, ReleaseStatusEnum.DEPLOYED.getCode())
                            .gt(Release::getFinishedAt, release.getFinishedAt())
                            .orderByAsc(Release::getFinishedAt).last("limit 1"))
                    .stream().findFirst().orElse(null);
            if (next != null && next.getFinishedAt() != null) {
                values.add(Math.max(0D,
                        (next.getFinishedAt().getTime() - release.getFinishedAt().getTime()) / 3600000D));
            }
        }
        return values;
    }

    /**
     * 按应用汇总 DORA 指标，便于横向对比
     */
    private List<com.th.devops.api.vo.DoraAppVO> appComparison(LocalDate start, LocalDate end,
                                                               List<StatDaily> rows) {
        Map<Long, List<StatDaily>> byApp = rows.stream().collect(Collectors.groupingBy(StatDaily::getAppId));
        List<com.th.devops.api.vo.DoraAppVO> result = new ArrayList<>();
        for (Map.Entry<Long, List<StatDaily>> entry : byApp.entrySet()) {
            Long appId = entry.getKey();
            List<StatDaily> daily = entry.getValue();
            long total = daily.stream().mapToLong(item -> item.getReleaseTotal() == null ? 0 : item.getReleaseTotal()).sum();
            long fail = daily.stream().mapToLong(item -> item.getReleaseFail() == null ? 0 : item.getReleaseFail()).sum();
            long days = ChronoUnit.DAYS.between(start, end) + 1;
            com.th.devops.api.vo.DoraAppVO vo = new com.th.devops.api.vo.DoraAppVO();
            vo.setAppId(appId);
            App app = appMapper.selectById(appId);
            vo.setAppName(app == null ? null : app.getName());
            vo.setDeployFrequency(days == 0 ? 0D : round(total / (double) days));
            vo.setChangeFailureRate(total == 0 ? 0D : round(fail / (double) total));
            vo.setLeadTimeHours(leadTime(start, end, appId));
            vo.setRecoveryHours(recoveryTime(start, end, appId));
            result.add(vo);
        }
        result.sort(Comparator.comparing(com.th.devops.api.vo.DoraAppVO::getDeployFrequency,
                Comparator.reverseOrder()));
        return result;
    }

    private int p95(List<Integer> sorted) {
        if (sorted.isEmpty()) {
            return 0;
        }
        int index = (int) Math.ceil(sorted.size() * 0.95) - 1;
        return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
    }

    private StatVO toStatVO(StatDaily stat) {
        StatVO vo = BeanUtil.copy(stat, StatVO.class);
        vo.setSuccessRate(rate(stat.getSuccess(), stat.getTotal()));
        vo.setReleaseFailRate(rate(stat.getReleaseFail(), stat.getReleaseTotal()));
        return vo;
    }

    private Double rate(Integer part, Integer total) {
        if (part == null || total == null || total == 0) {
            return 0D;
        }
        return round(part / (double) total);
    }

    private Double round(double value) {
        return Math.round(value * 100D) / 100D;
    }

    private AuditExportRow toExportRow(AuditLog log) {
        AuditExportRow row = new AuditExportRow();
        row.setUserAccount(log.getUserAccount());
        row.setAction(log.getAction());
        row.setTarget(log.getTarget());
        row.setTargetId(log.getTargetId());
        row.setBeforeValue(log.getBeforeValue());
        row.setAfterValue(log.getAfterValue());
        row.setIp(log.getIp());
        row.setCreateTime(log.getCreateTime());
        return row;
    }

    private void prepareResponse(HttpServletResponse response, String fileName) {
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setCharacterEncoding("UTF-8");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + encoded);
    }
}
